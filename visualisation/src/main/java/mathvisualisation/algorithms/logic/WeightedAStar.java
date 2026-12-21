package mathvisualisation.algorithms.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.List;

public final class WeightedAStar {
    public record Cell(int x, int y) {
        public int distance(Cell other) {
            return Math.abs(x - other.x) + Math.abs(y - other.y);
        }
    }

    public record Result(List<Cell> path, int expansions, int width, int[] visitOrder,
                         int[] gCost, int[] parentIdx, int[] wave) {
        public int length() { return path.size() - 1; }

        public int visitOrder(int x, int y) { return visitOrder[y * width + x]; }
        public int gCost(int x, int y) { return gCost[y * width + x]; }

        public List<Cell> pathTo(int x, int y) {
            int idx = y * width + x;
            return gCost[idx] == Integer.MAX_VALUE ? List.of() : buildPath(parentIdx, idx, width);
        }

        // Replay only when drawing the wave, not on every timed search.
        public void frontierAfter(int steps, BitSet frontier) {
            frontier.clear();
            if (steps == expansions && !path.isEmpty()) return;
            for (int i = 0; i < steps; i++) {
                int idx = wave[i] >>> 4;
                frontier.clear(idx);
                for (int mask = wave[i] & 15; mask != 0; mask &= mask - 1) {
                    int dir = Integer.numberOfTrailingZeros(mask);
                    frontier.set(idx + DX[dir] + DY[dir] * width);
                }
            }
        }
    }

    private static final int[] DX = {1, 0, -1, 0}, DY = {0, 1, 0, -1};

    private WeightedAStar() {}

    public static Result search(boolean[][] walls, Cell start, Cell goal, double weight) {
        int height = walls.length, width = walls[0].length, size = width * height;
        int[] gCost = new int[size], parentIdx = new int[size], visitOrder = new int[size];
        // One entry per expansion: cell index above four bits for relaxed neighbors.
        int[] wave = new int[size];
        Arrays.fill(gCost, Integer.MAX_VALUE);
        int startIdx = start.y * width + start.x, goalIdx = goal.y * width + goal.x;
        gCost[startIdx] = 0;
        parentIdx[startIdx] = -1;
        var frontier = new OpenSet(size);
        int h = start.distance(goal);
        frontier.offer(startIdx, weight * h, h);
        int expansions = 0;
        while (!frontier.isEmpty()) {
            int idx = frontier.pop();
            if (expansions == wave.length) wave = Arrays.copyOf(wave, wave.length * 2);
            int event = idx << 4;
            expansions++;
            if (visitOrder[idx] == 0) visitOrder[idx] = expansions;
            if (idx == goalIdx) {
                wave[expansions - 1] = event;
                return new Result(buildPath(parentIdx, idx, width), expansions, width, visitOrder, gCost, parentIdx, wave);
            }
            int col = idx % width, row = idx / width, nextCost = gCost[idx] + 1;
            for (int dir = 0; dir < DX.length; dir++) {
                int x = col + DX[dir], y = row + DY[dir];
                if (x < 0 || x >= width || y < 0 || y >= height || walls[y][x]) continue;
                int next = y * width + x;
                if (nextCost >= gCost[next]) continue;
                gCost[next] = nextCost;
                parentIdx[next] = idx;
                h = Math.abs(x - goal.x) + Math.abs(y - goal.y);
                frontier.offer(next, nextCost + weight * h, h);
                event |= 1 << dir;
            }
            wave[expansions - 1] = event;
        }
        return new Result(List.of(), expansions, width, visitOrder, gCost, parentIdx, wave);
    }

    private static List<Cell> buildPath(int[] parentIdx, int idx, int width) {
        var path = new ArrayList<Cell>();
        for (; idx >= 0; idx = parentIdx[idx]) path.add(new Cell(idx % width, idx / width));
        Collections.reverse(path);
        return Collections.unmodifiableList(path);
    }
}
