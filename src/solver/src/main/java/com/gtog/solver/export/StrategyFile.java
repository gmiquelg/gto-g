package com.gtog.solver.export;

import com.gtog.solver.game.GameTree;
import com.gtog.solver.game.GameTree.Decision;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A solved tree's average strategies on disk, so that a solve that takes an hour is written as a migration (phase 5)
 * without running it again. Each spot is stored with its path, and loading checks that the tree is the same.
 */
public final class StrategyFile {

    private static final int MAGIC = 0x47335355; // "G3SU": version 2, with the solve's description

    /** How the saved strategies were solved: DCFR iterations and the realization model, for the migration header. */
    public record Solve(int iterations, String realization) {}

    private StrategyFile() {}

    public static void save(GameTree tree, Solve solve, Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        try (DataOutputStream out =
                new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file), 1 << 16))) {
            out.writeInt(MAGIC);
            out.writeInt(solve.iterations());
            out.writeUTF(solve.realization());
            out.writeInt(tree.decisions().size());
            for (Decision decision : tree.decisions()) {
                out.writeUTF(decision.path());
                double[] average = decision.averageStrategy();
                out.writeInt(average.length);
                for (double value : average) {
                    out.writeFloat((float) value);
                }
            }
        }
    }

    /** Puts the saved strategies into {@code tree}, whose average strategies then read them back. */
    public static Solve load(GameTree tree, Path file) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file), 1 << 16))) {
            if (in.readInt() != MAGIC) {
                throw new IOException(file + " is not a strategy file (or an older one: solve it again)");
            }
            Solve solve = new Solve(in.readInt(), in.readUTF());
            int count = in.readInt();
            if (count != tree.decisions().size()) {
                throw new IOException(file + " has " + count + " spots, the tree "
                        + tree.decisions().size());
            }
            for (Decision decision : tree.decisions()) {
                String path = in.readUTF();
                int length = in.readInt();
                double[] sums = decision.strategySums();
                if (!path.equals(decision.path()) || length != sums.length) {
                    throw new IOException(file + " does not match the tree at '" + decision.path() + "'");
                }
                for (int index = 0; index < length; index++) {
                    sums[index] = in.readFloat();
                }
            }
            return solve;
        }
    }
}
