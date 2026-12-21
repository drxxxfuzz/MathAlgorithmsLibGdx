package mathvisualisation.algorithms.logic;

// Positions are one-based; zero means absent. A better g updates the
// existing entry, or reinserts it if the cell was already expanded.
final class OpenSet {
    private final int[] heapIdx, position, heapH, order;
    private final double[] heapF;
    private int size, nextOrder;

    OpenSet(int cells) {
        heapIdx = new int[cells + 1];
        position = new int[cells];
        heapH = new int[cells];
        heapF = new double[cells];
        order = new int[cells];
    }

    boolean isEmpty() { return size == 0; }

    void offer(int idx, double f, int h) {
        int i = position[idx] == 0 ? ++size : position[idx];
        heapF[idx] = f;
        heapH[idx] = h;
        order[idx] = nextOrder++;
        while (i > 1 && before(idx, heapIdx[i / 2])) {
            put(i, heapIdx[i / 2]);
            i /= 2;
        }
        put(i, idx);
    }

    int pop() {
        int head = heapIdx[1], last = heapIdx[size--], i = 1;
        while (i * 2 <= size) {
            int child = i * 2;
            if (child < size && before(heapIdx[child + 1], heapIdx[child])) child++;
            if (!before(heapIdx[child], last)) break;
            put(i, heapIdx[child]);
            i = child;
        }
        if (size > 0) put(i, last);
        position[head] = 0;
        return head;
    }

    private void put(int slot, int idx) {
        heapIdx[slot] = idx;
        position[idx] = slot;
    }

    private boolean before(int a, int b) {
        int f = Double.compare(heapF[a], heapF[b]);
        if (f != 0) return f < 0;
        return heapH[a] == heapH[b] ? order[a] < order[b] : heapH[a] < heapH[b];
    }
}
