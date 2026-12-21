package mathvisualisation.algorithms.logic;

import mathvisualisation.algorithms.logic.WeightedAStar.Cell;

public enum PathMaps {
    COLUMNS("Колонны"), TRAP("П-ловушка"), BLOCKED("Перегородка"), CLEAR("Очистить");

    public static final int WIDTH = 24, HEIGHT = 15;
    public static final Cell START = new Cell(3, 7), FINISH = new Cell(20, 7);
    public final String title;

    PathMaps(String title) { this.title = title; }

    public boolean[][] walls() {
        var walls = new boolean[HEIGHT][WIDTH];
        if (this == BLOCKED) {
            for (int y = 0; y < HEIGHT; y++) walls[y][12] = true;
        } else if (this == TRAP) {
            for (int y = 2; y <= 8; y++) walls[y][12] = true;
            for (int x = 5; x < 12; x++) walls[8][x] = walls[2][x] = true;
            for (int y = 1; y < HEIGHT; y++) walls[y][14] = true;
        } else if (this == COLUMNS) {
            int[] bases = {6, 8, 7, 6};
            for (int i = 0; i < bases.length; i++) {
                for (int y = bases[i]; y < bases[i] + 3; y++) walls[y][7 + 4 * i] = true;
            }
        }
        return walls;
    }
}
