package com.gtog.solver;

import com.gtog.solver.cfr.Realization;
import com.gtog.solver.cfr.Solver;
import com.gtog.solver.cfr.Solver.Exploitability;
import com.gtog.solver.cfr.TerminalValues;
import com.gtog.solver.equity.EquityTable;
import com.gtog.solver.equity.HeadsUpEquity;
import com.gtog.solver.equity.ThreeWayEquity;
import com.gtog.solver.export.MigrationWriter;
import com.gtog.solver.export.StrategyFile;
import com.gtog.solver.game.Action;
import com.gtog.solver.game.ColdCalls;
import com.gtog.solver.game.Format;
import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.PushFoldMenu;
import com.gtog.solver.game.Rake;
import com.gtog.solver.game.SizeProfile;
import com.gtog.solver.game.StandardMenu;
import com.gtog.solver.game.TableState;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Command line of the offline solver. Run from {@code src/solver/}: {@code java -jar target/gtog-solver.jar <command>}. */
public final class Main {

    private static final Path DATA = Path.of("data");
    private static final Path EQUITY_FILE = DATA.resolve("hu-equity.csv");
    private static final Path THREE_WAY_FILE = DATA.resolve("cache").resolve("three-way-equity.bin");
    private static final Path SEED_FOLDER = Path.of("..", "backend", "src", "main", "resources", "db", "seed");

    /** The push/fold formats, in the database's sort order, and the migration version each one is written to. */
    private static final List<String> PUSH_FOLD_FORMATS =
            List.of("mtt-6max-10bb", "mtt-6max-8bb", "mtt-6max-6bb", "mtt-9max-10bb", "mtt-9max-8bb", "mtt-9max-6bb");

    private static final double TARGET_BB_PER_100 = 0.1;
    private static final double BLIND_TARGET_BB_PER_100 = 0.05;
    private static final int BLIND_MAX_ITERATIONS = 20_000;
    /** Full trees: the acceptance target (solver task, "Acceptance criteria"); more than 2 players have no guarantee. */
    private static final double FULL_TARGET_BB_PER_100 = 0.5;

    /** The system property {@code gtog.maxIterations} lowers it for calibration runs. */
    private static final int FULL_MAX_ITERATIONS = Integer.getInteger("gtog.maxIterations", 3000);

    private static final Path SOLVED_FOLDER = DATA.resolve("cache").resolve("solved");
    private static final int MAX_ITERATIONS = 3000;
    private static final int CHECK_EVERY = 50;
    /** Spots reached less often than this are not stored (decision 5). */
    private static final double MIN_REACH = 0.001;

    private Main() {}

    public static void main(String[] args) throws Exception {
        String command = args.length == 0 ? "help" : args[0];
        switch (command) {
            case "equity" -> equity(args.length > 1 ? Path.of(args[1]) : EQUITY_FILE);
            case "pushfold" -> pushFold(args.length > 1 ? Integer.parseInt(args[1]) : 1);
            case "blinds" -> blinds(args.length > 1 ? List.of(args[1]) : BLIND_FORMATS);
            case "tree" -> tree(args.length > 1 ? List.of(args[1]) : OPENING_FORMATS);
            case "full" -> full(args.length > 1 ? List.of(args[1]) : OPENING_FORMATS);
            case "report" -> report(args.length > 1 ? List.of(args[1]) : OPENING_FORMATS);
            case "spot" -> spot(args[1], args.length > 2 ? args[2] : "");
            case "dump" -> dump(args[1], Path.of(args[2]));
            case "values" -> values(args[1], args[2]);
            case "breakdown" -> breakdown(args[1], args[2], Integer.parseInt(args[3]), args[4]);
            case "export" ->
                export(
                        args.length > 1 ? Integer.parseInt(args[1]) : 7,
                        args.length > 2 ? List.of(args[2]) : OPENING_FORMATS,
                        args.length > 3 && args[3].equals("all"));
            default -> help();
        }
    }

    /** The formats whose trees open (12 BB and deeper), in the database's order. */
    private static final List<String> OPENING_FORMATS = Format.all().stream()
            .filter(format -> !format.pushFold())
            .map(Format::code)
            .toList();

    /** Prints the size of each full tree: spots, and terminal nodes by kind and number of players in. */
    private static void tree(List<String> codes) {
        for (String code : codes) {
            Format format = Format.byCode(code);
            GameTree tree = GameTree.build(format.start(), StandardMenu.of(format));
            java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
            for (GameTree.Terminal terminal : tree.terminals()) {
                kinds.merge(terminal.kind() + " " + terminal.activeSeats().length, 1, Integer::sum);
            }
            System.out.printf(
                    "%s: %,d spots, %,d terminal nodes %s%n",
                    code, tree.decisions().size(), tree.terminals().size(), kinds);
            java.util.Map<String, Integer> byRaises = new java.util.TreeMap<>();
            for (GameTree.Terminal terminal : tree.terminals()) {
                if (terminal.activeSeats().length < 3) continue;
                long raises = java.util.Arrays.stream(terminal.path().split(" "))
                        .filter(st -> st.contains(":R") || st.contains(":A"))
                        .count();
                byRaises.merge(terminal.kind() + " r" + raises, 1, Integer::sum);
            }
            System.out.println("  three-way by raises: " + byRaises);
        }
    }

    /**
     * The realization model of a format's solves: version 6 for cash (fitted on the call values of a full postflop
     * solver at cash 6-max 100 BB; the stored cash spots up to V3_40 used version 3), version 5 for the tournaments
     * (calibrated on tournament 6-max 100 BB; version 4's knee made cash fold too much).
     */
    /**
     * The exploration of a format's solves ({@link Solver}): 0 for every stored solve (with it the tournament solves
     * cycled instead of converging). The system property {@code gtog.exploration} sets it for calibration runs only.
     */
    static double explorationOf(Format format) {
        String override = System.getProperty("gtog.exploration");
        if (override != null) {
            return Double.parseDouble(override);
        }
        return 0;
    }

    /**
     * The off-path floor of a format's solves ({@link Solver}): 0.1 % for cash, where it gave the in-position 3-bets
     * back (1 % made the solve stall at about 11 BB/100); 0 for the tournaments until they are solved again with it. The system property {@code gtog.offPath} sets
     * it for calibration runs.
     */
    static double offPathFloorOf(Format format) {
        String override = System.getProperty("gtog.offPath");
        if (override != null) {
            return Double.parseDouble(override);
        }
        return format.tournament() ? 0 : CASH_OFF_PATH_FLOOR;
    }

    private static final double CASH_OFF_PATH_FLOOR = 0.001;

    /**
     * How a format's saved solve was made, checked by {@code export}: the realization model, plus the cold-call rule,
     * the exploration and the off-path floor when they are used.
     */
    static String solveDescription(Format format) {
        String description = realizationOf(format).toString();
        if (ColdCalls.of(format) != ColdCalls.EVERYONE) {
            description += ", cold calls " + ColdCalls.of(format);
        }
        if (explorationOf(format) > 0) {
            description += ", exploration " + explorationOf(format);
        }
        if (offPathFloorOf(format) > 0) {
            description += ", off-path floor " + offPathFloorOf(format);
        }
        if (Rake.of(format) != Rake.NONE) {
            description += ", " + Rake.of(format);
        }
        if (!StandardMenu.of(format).earlyAllIns()) {
            description += ", no all-in before the 4-bet";
        }
        return description;
    }

    static Realization realizationOf(Format format) {
        if (format.tournament()) {
            return Realization.v5();
        }
        // gtog.realization=6 re-values a version 6 solve (V3_49) for comparisons.
        return Integer.getInteger("gtog.realization", 7) == 6 ? Realization.v6() : Realization.v7();
    }

    /** One set of terminal values per realization model and rake, built when first needed. */
    private static final java.util.Map<String, TerminalValues> VALUES = new java.util.HashMap<>();

    private static TerminalValues valuesOf(Format format) throws Exception {
        Realization realization = realizationOf(format);
        Rake rake = Rake.of(format);
        String key = realization + " " + rake;
        TerminalValues values = VALUES.get(key);
        if (values == null) {
            values = terminalValues(realization, rake);
            VALUES.put(key, values);
        }
        return values;
    }

    /**
     * Phase 4: solves the full tree of every format that opens (or one) with its realization model and three-way equity,
     * and prints each spot reached at least 2 % of the time.
     */
    private static void full(List<String> codes) throws Exception {
        for (String code : codes) {
            Format format = Format.byCode(code);
            TerminalValues values = valuesOf(format);
            System.out.println("Solve " + solveDescription(format));
            Instant start = Instant.now();
            GameTree tree = GameTree.build(format.start(), StandardMenu.of(format));
            System.out.printf(
                    "%n%s (%s): %,d spots, %,d terminal nodes%n",
                    code,
                    SizeProfile.of(format).name(),
                    tree.decisions().size(),
                    tree.terminals().size());
            Solver solver = new Solver(tree, values, explorationOf(format), offPathFloorOf(format));
            Exploitability result = solver.solve(
                    FULL_TARGET_BB_PER_100,
                    FULL_MAX_ITERATIONS,
                    // A check costs about two iterations: less often on the big trees.
                    tree.decisions().size() > 50_000 ? 100 : 50,
                    check -> System.out.printf(
                            Locale.ROOT,
                            "  %,d iterations: NashConv %.4f BB/100 (%d s)%n",
                            check.iterations(),
                            check.nashConv(),
                            seconds(start)));
            System.out.printf(
                    Locale.ROOT,
                    "  %d iterations, NashConv %.4f BB/100, %d s%n",
                    result.iterations(),
                    result.nashConv(),
                    seconds(start));
            Path file = SOLVED_FOLDER.resolve(code + ".bin");
            StrategyFile.save(tree, new StrategyFile.Solve(result.iterations(), solveDescription(format)), file);
            System.out.println("  saved " + file);
            Validation.of(tree).forEach(line -> System.out.println("  " + line));
            Validation.checks(tree).forEach(line -> System.out.println("  " + line));
            for (MigrationWriter.Spot spot : MigrationWriter.spots(tree, 0.02)) {
                System.out.printf(
                        Locale.ROOT,
                        "  %-40s %5.1f %%  %s%n",
                        "'" + spot.decision().path().replaceAll("\\S+:F ?", "").trim() + "' "
                                + tree.position(spot.decision().seat()),
                        spot.reach() * 100,
                        Summary.of(spot));
            }
        }
    }

    /** Prints the validation numbers of the full solves saved in {@code data/cache/solved/}, without solving. */
    private static void report(List<String> codes) throws Exception {
        for (String code : codes) {
            Path file = SOLVED_FOLDER.resolve(code + ".bin");
            if (!java.nio.file.Files.exists(file)) {
                System.out.printf("%s: not solved yet%n", code);
                continue;
            }
            Format format = Format.byCode(code);
            GameTree tree = GameTree.build(format.start(), StandardMenu.of(format));
            StrategyFile.load(tree, file);
            System.out.println(code + ":");
            Validation.of(tree).forEach(line -> System.out.println("  " + line));
            Validation.checks(tree).forEach(line -> System.out.println("  " + line));
        }
    }

    /**
     * Writes the saved strategy of every spot of a format to {@code file}, one spot per line, for comparing a solve
     * with reference solutions: path, position, the actions (as in paths) and, hand by hand in hand ID order, the
     * frequency of each action, all separated by tabs.
     */
    private static void dump(String code, Path file) throws Exception {
        Format format = Format.byCode(code);
        GameTree tree = GameTree.build(format.start(), StandardMenu.of(format));
        StrategyFile.load(tree, SOLVED_FOLDER.resolve(code + ".bin"));
        try (java.io.BufferedWriter out = java.nio.file.Files.newBufferedWriter(file)) {
            for (GameTree.Decision decision : tree.decisions()) {
                StringBuilder line = new StringBuilder(decision.path())
                        .append('\t')
                        .append(tree.position(decision.seat()))
                        .append('\t')
                        .append(String.join(
                                " ",
                                decision.actions().stream().map(Action::letter).toList()));
                for (double frequency : decision.averageStrategy()) {
                    line.append('\t').append(String.format(Locale.ROOT, "%.4f", frequency));
                }
                out.write(line.append('\n').toString());
            }
        }
        System.out.printf(
                "%s: %,d spots written to %s%n", code, tree.decisions().size(), file);
    }

    /**
     * Prints, for the spot at {@code path} (the full path, folds included), each hand's strategy and the value of each
     * action relative to folding, in BB per time the hand is there, under the saved average strategies. For comparing
     * with reference solutions hand by hand. The spot's player must have put chips in (the value of folding gives how
     * often the others get there).
     */
    /** Prints where one hand's value of one action at a spot comes from, terminal by terminal. */
    private static void breakdown(String code, String path, int action, String handName) throws Exception {
        Format format = Format.byCode(code);
        GameTree tree = GameTree.build(format.start(), StandardMenu.of(format));
        StrategyFile.load(tree, SOLVED_FOLDER.resolve(code + ".bin"));
        GameTree.Decision decision = tree.decisions().stream()
                .filter(candidate -> candidate.path().equals(path))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No spot at '" + path + "'"));
        int hand = com.gtog.solver.card.HandClass.all().stream()
                .filter(candidate -> candidate.name().equals(handName))
                .findFirst()
                .orElseThrow()
                .index();
        List<String> lines = new Solver(tree, valuesOf(format)).breakdown(decision, action, hand);
        System.out.println("   reach    value  terminal");
        lines.forEach(System.out::println);
    }

    private static void values(String code, String path) throws Exception {
        Format format = Format.byCode(code);
        GameTree tree = GameTree.build(format.start(), StandardMenu.of(format));
        StrategyFile.load(tree, SOLVED_FOLDER.resolve(code + ".bin"));
        GameTree.Decision decision = tree.decisions().stream()
                .filter(candidate -> candidate.path().equals(path))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No spot at '" + path + "'"));
        double[][] values = new Solver(tree, valuesOf(format)).actionValues(decision);
        List<Action> actions = decision.actions();
        double[] average = decision.averageStrategy();
        System.out.println("hand\t"
                + String.join("\t", actions.stream().map(Action::letter).toList()) + "\t"
                + String.join(
                        "\t",
                        actions.stream().map(action -> "ev " + action.letter()).toList()));
        for (com.gtog.solver.card.HandClass hand : com.gtog.solver.card.HandClass.all()) {
            StringBuilder line = new StringBuilder(hand.name());
            for (int action = 0; action < actions.size(); action++) {
                line.append(String.format(Locale.ROOT, "\t%.4f", average[hand.index() * actions.size() + action]));
            }
            for (int action = 0; action < actions.size(); action++) {
                line.append(String.format(Locale.ROOT, "\t%.4f", values[action][hand.index()]));
            }
            System.out.println(line);
        }
    }

    /**
     * Prints the saved strategy of every spot whose path, folds left out, is {@code path} (such as {@code "LJ:R2.2
     * HJ:R6.5"}), reached or not: each choice's share of all hands, and the play of a few strong hands. For checking
     * what the players do in spots the solve never reaches.
     */
    private static void spot(String code, String path) throws Exception {
        Format format = Format.byCode(code);
        GameTree tree = GameTree.build(format.start(), StandardMenu.of(format));
        StrategyFile.load(tree, SOLVED_FOLDER.resolve(code + ".bin"));
        List<String> strong = List.of("AA", "KK", "QQ", "JJ", "TT", "AKs", "AKo", "AQs", "AJs", "KQs", "A5s", "76s");
        for (GameTree.Decision decision : tree.decisions()) {
            if (!decision.path().replaceAll("\\S+:F ?", "").trim().equals(path)) {
                continue;
            }
            List<Action> actions = decision.actions();
            double[] average = decision.averageStrategy();
            StringBuilder line = new StringBuilder("'" + decision.path() + "' " + tree.position(decision.seat()) + ":");
            for (int action = 0; action < actions.size(); action++) {
                double combos = 0;
                for (com.gtog.solver.card.HandClass hand : com.gtog.solver.card.HandClass.all()) {
                    combos += hand.comboCount() * average[hand.index() * actions.size() + action];
                }
                line.append(String.format(
                        Locale.ROOT,
                        " %s %.1f %%",
                        actions.get(action),
                        combos * 100 / com.gtog.solver.card.HandClass.TOTAL_COMBOS));
            }
            System.out.println(line);
            StringBuilder hands = new StringBuilder("   ");
            for (String name : strong) {
                int h = com.gtog.solver.card.HandClass.parse(name).index();
                hands.append(' ').append(name).append('[');
                for (int action = 0; action < actions.size(); action++) {
                    hands.append(action == 0 ? "" : "/").append(Math.round(average[h * actions.size() + action] * 100));
                }
                hands.append(']');
            }
            System.out.println(hands);
        }
    }

    /**
     * Phase 5: writes the saved full solves of the formats that open as migrations {@code V3_<n>__solved_<code>.sql},
     * numbered from {@code firstVersion} in the database's order (a format always gets the same number, also when
     * {@code codes} names only some). Each solve's NashConv is measured again from the saved strategies, which also
     * checks that they load into the same tree.
     */
    private static void export(int firstVersion, List<String> codes, boolean all) throws Exception {
        for (String code : codes) {
            int version = firstVersion + OPENING_FORMATS.indexOf(code);
            Format format = Format.byCode(code);
            Realization realization = realizationOf(format);
            TerminalValues values = valuesOf(format);
            GameTree tree = GameTree.build(format.start(), StandardMenu.of(format));
            StrategyFile.Solve solve = StrategyFile.load(tree, SOLVED_FOLDER.resolve(code + ".bin"));
            if (!solve.realization().equals(solveDescription(format))) {
                throw new IllegalStateException(code + " was solved with " + solve.realization() + ", not "
                        + solveDescription(format) + ": solve it again with `full`");
            }
            Exploitability measured = new Solver(tree, values).exploitability();
            List<MigrationWriter.Spot> spots = MigrationWriter.spots(tree, all ? 0 : MIN_REACH);
            List<String> summary = new ArrayList<>();
            summary.add("Solved on " + LocalDate.now() + ": full tree (opens, SB limp and BB isolation, 3-bets by"
                    + " position, squeezes, 4-bets, 5-bet all-ins; pots of up to 3 players, three-way only up to the"
                    + " 3-bet; cold calls of an open: " + ColdCalls.of(format).description()
                    + (StandardMenu.of(format).earlyAllIns() ? "" : "; no all-in before the 4-bet") + "), "
                    + (format.tournament()
                            ? "1 BB big-blind ante, chip EV."
                            : Rake.of(format) + " of pots that see a flop, off-path floor " + offPathFloorOf(format)
                                    + "."));
            summary.add(String.format(
                    Locale.ROOT,
                    "DCFR, %d iterations, NashConv %.4f BB/100 (sum of every player's best-response gain).",
                    solve.iterations(),
                    measured.nashConv()));
            summary.add(String.format(
                    Locale.ROOT,
                    "Equity: exact heads-up table; three-way Monte Carlo, %d deals per triple; realization model v%d"
                            + " (equity to the power %.2f%s, in position %.2f, out of position %.2f, times"
                            + " playability, faded with the stack-to-pot ratio).",
                    ThreeWayEquity.DEFAULT_SAMPLES,
                    realization.version(),
                    realization.sharpness(),
                    realization.knee() == 0
                            ? ""
                            : String.format(
                                    Locale.ROOT,
                                    ", below %.2f to the power %.2f",
                                    realization.knee(),
                                    realization.lowSharpness()),
                    realization.inPosition(),
                    realization.outOfPosition()));
            if (realization.version() >= 6) {
                summary.add("Heads-up flops: share of the pot fitted to reference solutions (by equity, position, hand"
                        + " shape, each hand and the stack-to-pot ratio"
                        + (realization.version() >= 7 ? ", and the preflop aggressor's initiative" : "")
                        + "); the model above is kept for three-way pots.");
            }
            long reached =
                    spots.stream().filter(spot -> spot.reach() >= MIN_REACH).count();
            summary.add(
                    all
                            ? String.format(
                                    Locale.ROOT,
                                    "All %d spots stored, %d of them reached at least %.1f %% of the time (the others"
                                            + " are rarely or never played, so their strategies are barely trained).",
                                    spots.size(),
                                    reached,
                                    MIN_REACH * 100)
                            : String.format(
                                    Locale.ROOT,
                                    "%d of %d spots stored (reached at least %.1f %% of the time).",
                                    spots.size(),
                                    tree.decisions().size(),
                                    MIN_REACH * 100));
            Path file = SEED_FOLDER.resolve("V3_" + version + "__solved_" + code.replace('-', '_') + ".sql");
            MigrationWriter.write(file, format, spots, summary);
            System.out.printf(
                    Locale.ROOT,
                    "%s: wrote %s, %d spots, NashConv %.4f BB/100%n",
                    code,
                    file.getFileName(),
                    spots.size(),
                    measured.nashConv());
        }
    }

    /** Computes the exact heads-up equity table and saves it. */
    private static void equity(Path file) throws Exception {
        int total = HeadsUpEquity.distinctMatchupCount();
        int step = Math.max(1, total / 20);
        System.out.printf(
                "Computing %,d distinct matchups on %d cores...%n",
                total, Runtime.getRuntime().availableProcessors());
        Instant start = Instant.now();
        EquityTable table = HeadsUpEquity.computeTable(done -> {
            if (done % step == 0 || done == total) {
                System.out.printf("  %,d / %,d (%d s)%n", done, total, seconds(start));
            }
        });
        table.save(file);
        System.out.printf("Saved %s in %d s%n", file, seconds(start));
    }

    /**
     * Solves the six push/fold formats and writes each one as migration {@code V3_<n>__solved_<code>.sql} in the
     * backend's seed folder, numbered from {@code firstVersion}.
     */
    private static void pushFold(int firstVersion) throws Exception {
        TerminalValues values = terminalValues();
        int version = firstVersion;
        for (String code : PUSH_FOLD_FORMATS) {
            Format format = Format.byCode(code);
            Instant start = Instant.now();
            GameTree tree = GameTree.build(format.start(), PushFoldMenu.standard());
            System.out.printf(
                    "%n%s: %d spots, %d terminal nodes%n",
                    code, tree.decisions().size(), tree.terminals().size());
            Solver solver = new Solver(tree, values);
            Exploitability result = solver.solve(
                    TARGET_BB_PER_100,
                    MAX_ITERATIONS,
                    CHECK_EVERY,
                    check -> System.out.printf(
                            Locale.ROOT,
                            "  %5d iterations: NashConv %.4f BB/100%n",
                            check.iterations(),
                            check.nashConv()));
            List<MigrationWriter.Spot> spots = MigrationWriter.spots(tree, MIN_REACH);
            List<String> summary = new ArrayList<>();
            summary.add("Solved on " + LocalDate.now() + ": push/fold tree (open all-in or fold, SB limp, pots up to 3"
                    + " players), 1 BB big-blind ante, chip EV.");
            summary.add(String.format(
                    Locale.ROOT,
                    "DCFR, %d iterations, NashConv %.4f BB/100 (sum of every player's best-response gain).",
                    result.iterations(),
                    result.nashConv()));
            summary.add("Equity: exact heads-up table; three-way Monte Carlo, " + ThreeWayEquity.DEFAULT_SAMPLES
                    + " deals per triple; realization model v"
                    + Realization.v1().version() + ".");
            summary.add(String.format(
                    Locale.ROOT,
                    "%d of %d spots stored (reached at least %.1f %% of the time).",
                    spots.size(),
                    tree.decisions().size(),
                    MIN_REACH * 100));
            Path file = SEED_FOLDER.resolve("V3_" + version + "__solved_" + code.replace('-', '_') + ".sql");
            MigrationWriter.write(file, format, spots, summary);
            System.out.printf(
                    Locale.ROOT,
                    "  wrote %s: %d spots, NashConv %.4f BB/100, %d s%n",
                    file.getFileName(),
                    spots.size(),
                    result.nashConv(),
                    seconds(start));
            version++;
        }
    }

    /** The formats that open, in the database's order: their SB vs BB games are solved by {@link #blinds(List)}. */
    private static final List<String> BLIND_FORMATS = List.of(
            "cash-6max-100bb", "mtt-6max-100bb", "mtt-6max-50bb", "mtt-6max-30bb", "mtt-6max-20bb", "mtt-6max-15bb");

    /**
     * Phase 3: solves the SB vs BB game (everyone else folded) of every format that opens, with realization model v2,
     * and prints each spot reached at least 0.5 % of the time. 9-max has the same blind game (same stacks and ante).
     */
    private static void blinds(List<String> codes) throws Exception {
        TerminalValues values = new TerminalValues(EquityTable.load(EQUITY_FILE), Realization.v2(), null);
        for (String code : codes) {
            Format format = Format.byCode(code);
            Instant start = Instant.now();
            GameTree tree = GameTree.build(foldedToSmallBlind(format), StandardMenu.of(format));
            System.out.printf(
                    "%n%s (%s): %d spots, %d terminal nodes%n",
                    code,
                    SizeProfile.of(format).name(),
                    tree.decisions().size(),
                    tree.terminals().size());
            Solver solver = new Solver(tree, values);
            Exploitability result = solver.solve(BLIND_TARGET_BB_PER_100, BLIND_MAX_ITERATIONS, 100, check -> {
                if (check.iterations() % 1000 == 0) {
                    System.out.printf(
                            Locale.ROOT, "  %,d iterations: %.4f BB/100%n", check.iterations(), check.nashConv());
                }
            });
            System.out.printf(
                    Locale.ROOT,
                    "  %d iterations, exploitability %.4f BB/100, EV SB %+.4f BB, BB %+.4f BB, %d s%n",
                    result.iterations(),
                    result.nashConv(),
                    result.evs()[format.tableSize() - 2],
                    result.evs()[format.tableSize() - 1],
                    seconds(start));
            for (MigrationWriter.Spot spot : MigrationWriter.spots(tree, 0.005)) {
                System.out.printf(
                        Locale.ROOT,
                        "  %-58s %5.1f %%  %s%n",
                        "'" + shortPath(spot.decision().path()) + "'",
                        spot.reach() * 100,
                        Summary.of(spot));
            }
        }
    }

    /** The state where every player before the SB has folded. */
    static TableState foldedToSmallBlind(Format format) {
        TableState state = format.start();
        while (state.actor() < format.tableSize() - 2) {
            state = state.after(Action.fold());
        }
        return state;
    }

    /** The path without the folds before the SB, for reading. */
    private static String shortPath(String path) {
        return path.replaceAll("^(\\S+:F ?)+(?=SB)", "");
    }

    private static TerminalValues terminalValues() throws Exception {
        return terminalValues(Realization.v1());
    }

    private static TerminalValues terminalValues(Realization realization) throws Exception {
        return terminalValues(realization, Rake.NONE);
    }

    private static TerminalValues terminalValues(Realization realization, Rake rake) throws Exception {
        EquityTable table = EquityTable.load(EQUITY_FILE);
        int total = ThreeWayEquity.tripleCount();
        int step = Math.max(1, total / 10);
        Instant start = Instant.now();
        ThreeWayEquity threeWay = ThreeWayEquity.loadOrCompute(THREE_WAY_FILE, ThreeWayEquity.DEFAULT_SAMPLES, done -> {
            if (done % step == 0) {
                System.out.printf("  three-way equity: %,d / %,d (%d s)%n", done, total, seconds(start));
            }
        });
        return new TerminalValues(table, realization, threeWay, rake);
    }

    private static long seconds(Instant start) {
        return Duration.between(start, Instant.now()).toSeconds();
    }

    private static void help() {
        System.out.println("""
                GTO-G offline solver

                Commands:
                  equity [file]        compute the exact heads-up equity table (default data/hu-equity.csv)
                  pushfold [version]   solve the six push/fold formats (6, 8, 10 BB; 6- and 9-max) and write them
                                       as migrations V3_<version>... in ../backend/src/main/resources/db/seed
                  blinds [format]      solve the SB vs BB game of every format that opens (or one) and print its spots
                  tree [format]        print the size of the full trees (spots, terminal nodes by kind and players)
                  full [format]        solve the full trees of the formats that open (or one), save the strategies in
                                       data/cache/solved/ and print the validation numbers and main spots
                  report [format]      print the validation numbers of the saved full solves, without solving
                  export [version] [format] [all]
                                       write the saved full solves (or one) as migrations V3_<version>... (default 7)
                                       in ../backend/src/main/resources/db/seed; with "all", every spot of the tree
                                       instead of those reached at least 0.1 % of the time
                  spot <format> <path> print the saved strategy of the spots at a path (folds left out), reached or not
                  dump <format> <file> write every spot's saved strategy to a file (tab-separated), for comparisons
                """);
    }
}
