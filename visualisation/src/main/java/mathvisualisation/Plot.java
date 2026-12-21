package mathvisualisation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.Viewport;

import static mathvisualisation.Canvas.*;

final class Plot {
    private static final float LEFT = 76;
    private static final float TOP = 162;
    private static final float WIDTH = 722;
    private static final float HEIGHT = 365;
    private static final float RIGHT = LEFT + WIDTH;
    private static final float BOTTOM = TOP + HEIGHT;
    private static final Color POSITIVE = new Color(0.06f, 0.57f, 0.44f, 0.18f);
    private static final Color NEGATIVE = new Color(0.89f, 0.32f, 0.28f, 0.17f);
    private static final Color POSITIVE_OUTLINE = new Color(0.02f, 0.48f, 0.39f, 0.45f);
    private static final Color NEGATIVE_OUTLINE = new Color(0.72f, 0.26f, 0.23f, 0.45f);

    private final Canvas canvas;
    private MathExamples model;
    private MathExamples.Example example;

    Plot(Canvas canvas) {
        this.canvas = canvas;
    }

    void draw(MathExamples model, Viewport viewport) {
        this.model = model;
        example = model.example();

        canvas.shapes.begin(ShapeRenderer.ShapeType.Filled);
        canvas.rect(LEFT, TOP, WIDTH, HEIGHT, PLOT_BG);
        canvas.shapes.end();

        float sx = viewport.getScreenWidth() / viewport.getWorldWidth();
        float sy = viewport.getScreenHeight() / viewport.getWorldHeight();
        Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
        HdpiUtils.glScissor(
                viewport.getScreenX() + Math.round(LEFT * sx),
                viewport.getScreenY() + Math.round((viewport.getWorldHeight() - BOTTOM) * sy),
                Math.round(WIDTH * sx), Math.round(HEIGHT * sy));

        canvas.shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawGrid();
        switch (model.topic) {
            case INTEGRAL -> drawIntegral();
            case DERIVATIVE -> drawDerivative();
            case LIMIT -> drawLimit();
        }
        canvas.shapes.end();
        Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
    }

    private void drawGrid() {
        for (double value = firstTick(example.minX, example.stepX); value < example.maxX; value += example.stepX) {
            canvas.line(x(value), TOP, x(value), BOTTOM, value == 0 ? 1.5f : 1, value == 0 ? AXIS : GRID);
        }
        for (double value = firstTick(example.minY, example.stepY); value < example.maxY; value += example.stepY) {
            canvas.line(LEFT, y(value), RIGHT, y(value), value == 0 ? 1.5f : 1, value == 0 ? AXIS : GRID);
        }
        canvas.triangle(x(0), TOP + 5, x(0) - 4, TOP + 13, x(0) + 4, TOP + 13, AXIS);
        canvas.triangle(RIGHT - 5, y(0), RIGHT - 13, y(0) - 4, RIGHT - 13, y(0) + 4, AXIS);
    }

    private void drawIntegral() {
        double step = (model.b - model.a) / 180;
        for (int i = 0; i < 180; i++) {
            double left = model.a + i * step;
            shadeArea(left, left + step, example.at(left), example.at(left + step));
        }

        for (int i = 0; i < model.rectangles; i++) {
            float left = x(model.a + i * model.dx());
            float right = x(model.a + (i + 1) * model.dx());
            double value = example.at(model.sampleX(i));
            float top = y(Math.max(value, 0));
            float bottom = y(Math.min(value, 0));
            Color outline = value >= 0 ? POSITIVE_OUTLINE : NEGATIVE_OUTLINE;
            canvas.rect(left, top, right - left, bottom - top, value >= 0 ? POSITIVE : NEGATIVE);
            canvas.line(left, y(0), left, y(value), 1, outline);
            canvas.line(left, y(value), right, y(value), 1, outline);
            canvas.line(right, y(value), right, y(0), 1, outline);
        }
        verticalGuide(model.a, example.at(model.a), TEAL);
        verticalGuide(model.b, example.at(model.b), TEAL);
        drawCurve();
        marker(model.a, example.at(model.a), TEAL, 4.5f);
        marker(model.b, example.at(model.b), TEAL, 4.5f);
    }

    private void shadeArea(double left, double right, double leftY, double rightY) {
        if (leftY * rightY < 0) {
            double crossing = left + (right - left) * -leftY / (rightY - leftY);
            shadeArea(left, crossing, leftY, 0);
            shadeArea(crossing, right, 0, rightY);
            return;
        }
        Color color = leftY + rightY >= 0 ? POSITIVE : NEGATIVE;
        canvas.triangle(x(left), y(0), x(left), y(leftY), x(right), y(rightY), color);
        canvas.triangle(x(left), y(0), x(right), y(rightY), x(right), y(0), color);
    }

    private void drawDerivative() {
        double left = model.point;
        double right = left + model.h;
        double value = example.at(left);
        double otherValue = example.at(right);
        double slope = model.tangent();
        double secant = model.secant();
        canvas.line(x(example.minX), y(value + slope * (example.minX - left)),
                x(example.maxX), y(value + slope * (example.maxX - left)), 2.2f, TEAL);
        dashed(x(example.minX), y(value + secant * (example.minX - left)),
                x(example.maxX), y(value + secant * (example.maxX - left)), 2.2f, RED);

        verticalGuide(left, value, TEAL);
        verticalGuide(right, otherValue, RED);
        drawCurve();
        marker(right, otherValue, RED, 5);
        marker(left, value, TEAL, 5);
    }

    private void drawLimit() {
        boolean removable = example == MathExamples.Example.SINC;
        if (removable) {
            dashed(LEFT, y(1), RIGHT, y(1), 1.5f, TEAL);
        }
        drawCurve();
        openMarker(0, 1);
        if (!removable) {
            openMarker(0, -1);
        }
        double left = -model.h;
        double right = model.h;
        verticalGuide(left, example.at(left), TEAL);
        verticalGuide(right, example.at(right), RED);
        marker(left, example.at(left), TEAL, 5.5f);
        marker(right, example.at(right), RED, 5.5f);
    }

    private void drawCurve() {
        if (model.topic == MathExamples.Topic.LIMIT) {
            curve(example.minX, -0.0001);
            curve(0.0001, example.maxX);
        } else {
            curve(example.minX, example.maxX);
        }
    }

    private void curve(double start, double end) {
        int segments = (int) Math.ceil(x(end) - x(start));
        double previous = start;
        double previousValue = example.at(previous);
        for (int i = 1; i <= segments; i++) {
            double next = start + (end - start) * i / segments;
            double value = example.at(next);
            canvas.line(x(previous), y(previousValue), x(next), y(value), 2.7f, BLUE);
            previous = next;
            previousValue = value;
        }
    }

    private void verticalGuide(double input, double value, Color color) {
        dashed(x(input), y(0), x(input), y(value), 1.35f, color);
    }

    private void dashed(float x1, float y1, float x2, float y2, float width, Color color) {
        float length = (float) Math.hypot(x2 - x1, y2 - y1);
        for (float start = 0; start < length; start += 13) {
            float a = start / length;
            float b = Math.min(start + 7, length) / length;
            canvas.line(x1 + a * (x2 - x1), y1 + a * (y2 - y1),
                    x1 + b * (x2 - x1), y1 + b * (y2 - y1), width, color);
        }
    }

    private void marker(double input, double value, Color fill, float radius) {
        canvas.circle(x(input), y(value), radius + 1.7f, PAPER);
        canvas.circle(x(input), y(value), radius, fill);
    }

    private void openMarker(double input, double value) {
        canvas.circle(x(input), y(value), 6.3f, BLUE);
        canvas.circle(x(input), y(value), 4, PLOT_BG);
    }

    void labels() {
        for (double value = firstTick(example.minX, example.stepX); value < example.maxX; value += example.stepX) {
            canvas.centered(canvas.small, number(value, 0), x(value), BOTTOM + 10, MUTED);
        }
        for (double value = firstTick(example.minY, example.stepY); value < example.maxY; value += example.stepY) {
            if (value != 0) {
                canvas.right(canvas.small, number(value, value % 1 == 0 ? 0 : 1), LEFT - 8, y(value) - 5, MUTED);
            }
        }
        canvas.text(canvas.strong, "y", x(0) + 9, TOP + 8, MUTED);
        canvas.right(canvas.strong, "x", RIGHT - 10, y(0) + 8, MUTED);
    }

    private static double firstTick(double min, double step) {
        return Math.ceil(min / step) * step;
    }

    private float x(double input) {
        return LEFT + (float) ((input - example.minX) / (example.maxX - example.minX) * WIDTH);
    }

    private float y(double value) {
        return BOTTOM - (float) ((value - example.minY) / (example.maxY - example.minY) * HEIGHT);
    }
}
