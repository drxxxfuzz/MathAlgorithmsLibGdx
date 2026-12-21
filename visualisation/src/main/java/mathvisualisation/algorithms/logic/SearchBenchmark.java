package mathvisualisation.algorithms.logic;

import java.util.Arrays;
import mathvisualisation.algorithms.logic.WeightedAStar.Cell;

public final class SearchBenchmark {
    private static final int WEIGHT_COUNT = 31;
    private static volatile int sink;

    private SearchBenchmark() {}

    public static void warmUp(boolean[][] walls, Cell start, Cell goal) {
        for (int i = 0; i < 100; i++) {
            sink = WeightedAStar.search(walls, start, goal, (i % WEIGHT_COUNT) / 10.0).expansions();
        }
    }

    static int benchmarkWeightIndex(int round, int slot) {
        int position = round % 2 == 0 ? slot : WEIGHT_COUNT - 1 - slot;
        // Put w=1 next to w=0 before reversing the order in odd rounds.
        if (position == 1) return 10;
        return position >= 2 && position <= 10 ? position - 1 : position;
    }

    public static double[] benchmarkAllWeights(boolean[][] walls, Cell start, Cell goal) {
        final int rounds = 10, batch = 10;
        var samples = new double[WEIGHT_COUNT][rounds];
        for (int round = 0; round < rounds; round++) {
            for (int i = 0; i < WEIGHT_COUNT; i++) {
                int index = benchmarkWeightIndex(round, i);
                double weight = index / 10.0;
                long began = System.nanoTime();
                for (int run = 0; run < batch; run++) {
                    sink = WeightedAStar.search(walls, start, goal, weight).expansions();
                }
                samples[index][round] = Math.max(1, System.nanoTime() - began) / (1000.0 * batch);
            }
        }
        var micros = new double[WEIGHT_COUNT];
        for (int i = 0; i < WEIGHT_COUNT; i++) {
            Arrays.sort(samples[i]);
            micros[i] = samples[i][rounds / 4];
        }
        return micros;
    }
}
