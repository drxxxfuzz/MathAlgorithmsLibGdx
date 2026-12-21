package mathvisualisation.algorithms.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import java.util.BitSet;
import java.util.List;
import mathvisualisation.Canvas;
import mathvisualisation.algorithms.logic.WeightedAStar.Cell;
import mathvisualisation.algorithms.logic.WeightedAStar.Result;

import static mathvisualisation.Canvas.*;
import static mathvisualisation.algorithms.logic.PathMaps.*;

final class AStarBoard {
    private static final Color PREVIEW = new Color(BLUE.r, BLUE.g, BLUE.b, 0.55f);
    private static final int[][] LOUPE = {{0, 0}, {-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    private final Canvas canvas;
    private final GlyphLayout glyph = new GlyphLayout();
    private final BitSet waveFrontier = new BitSet(WIDTH * HEIGHT);
    private final ShapeRenderer shapes;

    AStarBoard(Canvas canvas, ShapeRenderer shapes) {
        this.canvas = canvas;
        this.shapes = shapes;
    }

    static boolean onBoard(Cell cell) {
        return cell != null && cell.x() >= 0 && cell.x() < WIDTH && cell.y() >= 0 && cell.y() < HEIGHT;
    }

    void draw(Rectangle b, boolean[][] walls, Result result, Cell start, Cell finish,
              int revealed, boolean showingSearchStep, Cell hovered, List<Cell> prefix, List<Cell> suffix) {
        float dx = b.width / WIDTH, dy = b.height / HEIGHT;
        if (dx <= 1 || dy <= 1) return;
        shapes.setColor(GRID);
        shapes.rect(b.x, b.y, b.width, b.height);
        if (showingSearchStep) result.frontierAfter(revealed, waveFrontier);
        for (int y = 0; y < HEIGHT; y++) for (int x = 0; x < WIDTH; x++) {
            float px = b.x + x * dx, py = b.y + y * dy;
            int order = result.visitOrder(x, y);
            shapes.setColor(walls[y][x] ? INK : PLOT_BG);
            shapes.rect(px + 0.5f, py + 0.5f, dx - 1, dy - 1);
            if (order > 0 && order <= revealed) {
                shapes.setColor(BLUE.r, BLUE.g, BLUE.b, 0.08f + 0.36f * order / result.expansions());
                shapes.rect(px + 0.5f, py + 0.5f, dx - 1, dy - 1);
            }
            if (showingSearchStep && waveFrontier.get(y * WIDTH + x)) {
                shapes.setColor(BLUE);
                shapes.rect(px + 2, py + 2, dx - 4, 2);
            }
        }
        if (showingSearchStep && revealed == 0) {
            shapes.setColor(BLUE);
            shapes.rect(b.x + start.x() * dx + 2, b.y + start.y() * dy + 2, dx - 4, 2);
        }
        if (hovered != null) {
            float px = b.x + hovered.x() * dx, py = b.y + hovered.y() * dy;
            shapes.setColor(TEAL);
            shapes.rect(px + 1, py + 1, dx - 2, 2);
            shapes.rect(px + 1, py + dy - 3, dx - 2, 2);
            shapes.rect(px + 1, py + 1, 2, dy - 2);
            shapes.rect(px + dx - 3, py + 1, 2, dy - 2);
        }
        if (hovered != null && !walls[hovered.y()][hovered.x()]) {
            shapes.setColor(TEAL);
            drawPath(prefix, b, dx, dy, 2, false);
            shapes.setColor(PREVIEW);
            drawPath(suffix, b, dx, dy, 2, true);
        } else if (!showingSearchStep) {
            shapes.setColor(BLUE);
            drawPath(result.path(), b, dx, dy, 3.5f, false);
        }
        float radius = Math.min(dx, dy) * 0.32f;
        shapes.setColor(TEAL);
        shapes.circle(b.x + (start.x() + 0.5f) * dx, b.y + (start.y() + 0.5f) * dy, radius);
        shapes.setColor(RED);
        shapes.circle(b.x + (finish.x() + 0.5f) * dx, b.y + (finish.y() + 0.5f) * dy, radius);
    }

    private void drawPath(List<Cell> path, Rectangle b, float dx, float dy, float width, boolean dashed) {
        for (int i = 1; i < path.size(); i++) {
            var a = path.get(i - 1);
            var c = path.get(i);
            float x = b.x + (a.x() + 0.5f) * dx, y = b.y + (a.y() + 0.5f) * dy;
            float sx = (c.x() - a.x()) * dx, sy = (c.y() - a.y()) * dy;
            if (dashed) {
                for (int j = 0; j < 3; j++) {
                    float from = j / 3f, to = from + 0.2f;
                    shapes.rectLine(x + sx * from, y + sy * from, x + sx * to, y + sy * to, width);
                }
            } else {
                shapes.rectLine(x, y, x + sx, y + sy, width);
            }
        }
    }

    void drawLoupe(Batch batch, Rectangle b, boolean[][] walls, Result result,
                   Cell start, Cell finish, Cell hovered, double weight) {
        if (hovered == null) return;
        float dx = b.width / WIDTH, dy = b.height / HEIGHT;
        var font = canvas.small.font();
        var original = font.getColor().toFloatBits();
        for (int[] offset : LOUPE) {
            var cell = new Cell(hovered.x() + offset[0], hovered.y() + offset[1]);
            if (!onBoard(cell)) continue;
            int g = result.gCost(cell.x(), cell.y());
            if (!cell.equals(hovered) && g == Integer.MAX_VALUE) continue;
            boolean wall = walls[cell.y()][cell.x()];
            String value = wall || g == Integer.MAX_VALUE ? "—" : WeightedAStarScreen.format(g + weight * cell.distance(finish));
            font.setColor(wall || cell.equals(start) || cell.equals(finish) ? PAPER : INK);
            glyph.setText(font, value);
            font.draw(batch, glyph, b.x + (cell.x() + 0.5f) * dx - glyph.width / 2,
                    b.y + (cell.y() + 0.5f) * dy + glyph.height / 2);
        }
        Color.abgr8888ToColor(font.getColor(), original);
    }
}
