package mathvisualisation.algorithms.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.List;
import mathvisualisation.algorithms.logic.RansacSolver.Line;
import mathvisualisation.algorithms.logic.RansacSolver.Point;
import mathvisualisation.algorithms.logic.RansacSolver.Sample;

import static mathvisualisation.Canvas.*;

final class RansacPlot {
    static final Color OLS = Color.valueOf("C28B16");
    static final Color RANSAC = Color.valueOf("2385BE");
    private static final Color BAND = new Color(RANSAC.r, RANSAC.g, RANSAC.b, 0.18f);
    private final ShapeRenderer shapes;

    RansacPlot(ShapeRenderer shapes) { this.shapes = shapes; }

    void draw(Rectangle b, List<Point> points, Line ols, Line fit, Sample pair, double threshold) {
        shapes.setColor(PLOT_BG);
        shapes.rect(b.x, b.y, b.width, b.height);
        shapes.setColor(GRID);
        for (int i = firstTick(b, 10); i <= rightEdge(b); i += 10) {
            shapes.rectLine(x(b, i), b.y, x(b, i), b.y + b.height, 1);
        }
        for (int i = 0; i <= 100; i += 10) {
            shapes.rectLine(b.x, y(b, i), b.x + b.width, y(b, i), 1);
        }
        // Clip in model units before mapping each axis to the display.
        Line shown = pair == null ? fit : pair.line();
        List<Point> polygon = List.of();
        if (shown != null) {
            double spread = threshold * Math.hypot(shown.slope(), 1);
            double left = leftEdge(b), right = rightEdge(b);
            var field = List.of(new Point(left, 0), new Point(right, 0),
                    new Point(right, 100), new Point(left, 100));
            polygon = clip(clip(field, shown, spread, 1), shown, spread, -1);
        }
        shapes.setColor(BAND);
        for (int i = 1; i + 1 < polygon.size(); i++) {
            var a = polygon.get(0);
            var p = polygon.get(i);
            var q = polygon.get(i + 1);
            shapes.triangle(x(b, a.x()), y(b, a.y()), x(b, p.x()), y(b, p.y()), x(b, q.x()), y(b, q.y()));
        }
        line(b, ols, OLS, true);
        line(b, fit, RANSAC, false);
        for (var point : points) {
            shapes.setColor(shown == null ? MUTED : shown.distance(point) <= threshold ? TEAL : RED);
            shapes.circle(x(b, point.x()), y(b, point.y()), 4, 16);
        }
        if (pair != null) {
            if (pair.line() != null) line(b, pair.line(), INK, true);
            shapes.end();
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(INK);
            shapes.circle(x(b, pair.first().x()), y(b, pair.first().y()), 8, 24);
            shapes.circle(x(b, pair.second().x()), y(b, pair.second().y()), 8, 24);
            shapes.end();
            shapes.begin(ShapeRenderer.ShapeType.Filled);
        }
    }

    private static List<Point> clip(List<Point> polygon, Line line, double spread, int sign) {
        var clipped = new ArrayList<Point>();
        for (int i = 0; i < polygon.size(); i++) {
            var a = polygon.get(i);
            var b = polygon.get((i + 1) % polygon.size());
            double da = sign * (a.y() - line.slope() * a.x() - line.intercept()) - spread;
            double db = sign * (b.y() - line.slope() * b.x() - line.intercept()) - spread;
            if (da <= 0) clipped.add(a);
            if ((da <= 0) != (db <= 0)) {
                double t = da / (da - db);
                clipped.add(new Point(a.x() + t * (b.x() - a.x()), a.y() + t * (b.y() - a.y())));
            }
        }
        return clipped;
    }

    private void line(Rectangle b, Line line, Color color, boolean dashed) {
        double left = leftEdge(b), right = rightEdge(b);
        double a = line.slope(), c = line.intercept();
        if (a == 0) {
            if (c < 0 || c > 100) return;
        } else {
            double first = -c / a, last = (100 - c) / a;
            left = Math.max(left, Math.min(first, last));
            right = Math.min(right, Math.max(first, last));
        }
        if (left >= right) return;
        float startX = x(b, left), startY = y(b, a * left + c);
        float endX = x(b, right), endY = y(b, a * right + c);
        shapes.setColor(color);
        if (!dashed) {
            shapes.rectLine(startX, startY, endX, endY, 2.5f);
            return;
        }
        float length = (float) Math.hypot(endX - startX, endY - startY);
        for (float i = 0; i < length; i += 14) {
            float u = i / length, v = Math.min(i + 8, length) / length;
            shapes.rectLine(MathUtils.lerp(startX, endX, u), MathUtils.lerp(startY, endY, u),
                    MathUtils.lerp(startX, endX, v), MathUtils.lerp(startY, endY, v), 2);
        }
    }

    // Keep x=50 centered and give both axes the same units per pixel.
    static double leftEdge(Rectangle b) { return 50 - 50.0 * b.width / b.height; }
    static double rightEdge(Rectangle b) { return 100 - leftEdge(b); }
    static int firstTick(Rectangle b, int step) { return (int) Math.ceil(leftEdge(b) / step) * step; }
    static float x(Rectangle b, double x) { return b.x + b.height * (float) ((x - leftEdge(b)) / 100); }
    static float y(Rectangle b, double y) { return b.y + b.height * (float) (y / 100); }
}
