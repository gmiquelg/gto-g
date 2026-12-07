package com.gtog.solver.equity;

import com.gtog.solver.card.Cards;
import com.gtog.solver.card.HandClass;
import com.gtog.solver.card.HandEvaluator;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;

/**
 * Three-way all-in equity of every triple of hand classes, by Monte Carlo: for each triple, {@code samples} deals of a
 * random combo of each class (sharing no card) and a random board. The standard error of one value is at most
 * {@code 0.5 / sqrt(samples)}: 0.5 % with 10,000 samples. How many combo triples can be dealt together (card removal)
 * is counted exactly.
 *
 * <p>Values are stored per sorted triple ({@code a <= b <= c}, by class index). Computed in about a minute on every
 * core and kept in a cache file, which is not committed: the same seed always gives the same table.
 */
public final class ThreeWayEquity {

    public static final int DEFAULT_SAMPLES = 10_000;
    private static final int N = HandClass.COUNT;
    private static final int MAGIC = 0x47334551; // "G3EQ"

    /** Per sorted triple: the equity of its first, second and third class. */
    private final float[] equity;
    /** Per sorted triple: how many combo triples share no card. */
    private final int[] weight;

    private final int samples;

    private ThreeWayEquity(float[] equity, int[] weight, int samples) {
        this.equity = equity;
        this.weight = weight;
        this.samples = samples;
    }

    /** The number of sorted triples: C(171, 3) = 818,805. */
    public static int tripleCount() {
        return N * (N + 1) * (N + 2) / 6;
    }

    public int samples() {
        return samples;
    }

    /** The equity of class {@code hero} against {@code first} and {@code second} (class indexes, any order). */
    public double equity(int hero, int first, int second) {
        int[] sorted = sort(hero, first, second);
        // Equal classes have the same equity, so any slot holding the hero's class gives its value.
        int slot = sorted[0] == hero ? 0 : sorted[1] == hero ? 1 : 2;
        return equity[index(sorted[0], sorted[1], sorted[2]) * 3 + slot];
    }

    /** How many combo triples of the three classes share no card (seat-assigned: AA, AA, KK counts ordered pairs). */
    public int weight(int a, int b, int c) {
        int[] sorted = sort(a, b, c);
        return weight[index(sorted[0], sorted[1], sorted[2])];
    }

    /** Computes the table on every core; {@code progress} receives the number of triples done after each one. */
    public static ThreeWayEquity compute(int samples, long seed, IntConsumer progress) {
        int count = tripleCount();
        float[] equity = new float[count * 3];
        int[] weight = new int[count];
        int[][] triples = new int[count][];
        int index = 0;
        for (int a = 0; a < N; a++) {
            for (int b = a; b < N; b++) {
                for (int c = b; c < N; c++) {
                    triples[index++] = new int[] {a, b, c};
                }
            }
        }
        AtomicInteger done = new AtomicInteger();
        IntStream.range(0, count).parallel().forEach(slot -> {
            int[] triple = triples[slot];
            int position = index(triple[0], triple[1], triple[2]);
            SplittableRandom random = new SplittableRandom(seed ^ (position * 0x9E3779B97F4A7C15L));
            double[] result = simulate(triple, samples, random);
            for (int member = 0; member < 3; member++) {
                equity[position * 3 + member] = (float) result[member];
            }
            weight[position] = (int) result[3];
            progress.accept(done.incrementAndGet());
        });
        return new ThreeWayEquity(equity, weight, samples);
    }

    /** One triple of class indexes (sorted, {@code a <= b <= c}): the equity of each, then the number of combo triples. */
    static double[] simulateTriple(int a, int b, int c, int samples, long seed) {
        return simulate(new int[] {a, b, c}, samples, new SplittableRandom(seed));
    }

    /** Equity of each member, then the number of combo triples; equities are 0 when no triple can be dealt. */
    private static double[] simulate(int[] triple, int samples, SplittableRandom random) {
        List<long[]> deals = new ArrayList<>();
        for (int[] x : HandClass.all().get(triple[0]).combos()) {
            for (int[] y : HandClass.all().get(triple[1]).combos()) {
                if (HeadsUpEquity.overlaps(x, y)) continue;
                for (int[] z : HandClass.all().get(triple[2]).combos()) {
                    if (HeadsUpEquity.overlaps(x, z) || HeadsUpEquity.overlaps(y, z)) continue;
                    deals.add(new long[] {Cards.mask(x[0], x[1]), Cards.mask(y[0], y[1]), Cards.mask(z[0], z[1])});
                }
            }
        }
        double[] share = new double[3];
        if (deals.isEmpty()) {
            return new double[] {0, 0, 0, 0};
        }
        for (int sample = 0; sample < samples; sample++) {
            long[] deal = deals.get(random.nextInt(deals.size()));
            long used = deal[0] | deal[1] | deal[2];
            long board = 0;
            for (int drawn = 0; drawn < 5; ) {
                long bit = Cards.bit(random.nextInt(Cards.COUNT));
                if ((used & bit) == 0) {
                    used |= bit;
                    board |= bit;
                    drawn++;
                }
            }
            int v0 = HandEvaluator.evaluate(board | deal[0]);
            int v1 = HandEvaluator.evaluate(board | deal[1]);
            int v2 = HandEvaluator.evaluate(board | deal[2]);
            int best = Math.max(v0, Math.max(v1, v2));
            int winners = (v0 == best ? 1 : 0) + (v1 == best ? 1 : 0) + (v2 == best ? 1 : 0);
            double split = 1.0 / winners;
            if (v0 == best) share[0] += split;
            if (v1 == best) share[1] += split;
            if (v2 == best) share[2] += split;
        }
        // Members of the same class are interchangeable: give them the same value.
        if (triple[0] == triple[1] && triple[1] == triple[2]) {
            share[0] = share[1] = share[2] = samples / 3.0;
        } else if (triple[0] == triple[1]) {
            share[0] = share[1] = (share[0] + share[1]) / 2;
        } else if (triple[1] == triple[2]) {
            share[1] = share[2] = (share[1] + share[2]) / 2;
        }
        return new double[] {share[0] / samples, share[1] / samples, share[2] / samples, deals.size()};
    }

    /** Loads the cache file, or computes the table and writes it there. */
    public static ThreeWayEquity loadOrCompute(Path file, int samples, IntConsumer progress) throws IOException {
        if (Files.exists(file)) {
            ThreeWayEquity loaded = load(file);
            if (loaded.samples == samples) {
                return loaded;
            }
        }
        ThreeWayEquity table = compute(samples, 20261206L, progress);
        table.save(file);
        return table;
    }

    public void save(Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (OutputStream raw = Files.newOutputStream(file);
                DataOutputStream out = new DataOutputStream(new BufferedOutputStream(raw))) {
            out.writeInt(MAGIC);
            out.writeInt(samples);
            out.writeInt(weight.length);
            for (float value : equity) out.writeFloat(value);
            for (int value : weight) out.writeInt(value);
        }
    }

    public static ThreeWayEquity load(Path file) throws IOException {
        try (InputStream raw = Files.newInputStream(file);
                DataInputStream in = new DataInputStream(new BufferedInputStream(raw))) {
            if (in.readInt() != MAGIC) {
                throw new IOException(file + " is not a three-way equity table");
            }
            int samples = in.readInt();
            int count = in.readInt();
            if (count != tripleCount()) {
                throw new IOException(file + " has " + count + " triples instead of " + tripleCount());
            }
            float[] equity = new float[count * 3];
            int[] weight = new int[count];
            for (int index = 0; index < equity.length; index++) equity[index] = in.readFloat();
            for (int index = 0; index < count; index++) weight[index] = in.readInt();
            return new ThreeWayEquity(equity, weight, samples);
        }
    }

    /** Position of a sorted triple in the arrays: triples are listed with a, then b, then c increasing. */
    static int index(int a, int b, int c) {
        // Triples before a: those starting with a smaller first class.
        long before = tetra(N) - tetra(N - a);
        // Within a, pairs (b, c) with a <= b <= c: those with a smaller b, then c.
        int m = N - a;
        int rowB = b - a;
        long pairsBefore = (long) rowB * m - (long) rowB * (rowB - 1) / 2;
        return (int) (before + pairsBefore + (c - b));
    }

    /** Number of sorted triples drawn from {@code k} classes: C(k + 2, 3). */
    private static long tetra(int k) {
        return (long) k * (k + 1) * (k + 2) / 6;
    }

    private static int[] sort(int a, int b, int c) {
        int[] sorted = {a, b, c};
        Arrays.sort(sorted);
        return sorted;
    }
}
