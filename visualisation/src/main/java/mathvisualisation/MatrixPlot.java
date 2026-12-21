package mathvisualisation;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.Viewport;

import static mathvisualisation.Canvas.*;

final class MatrixPlot {
    private static final float LEFT = 76;
    private static final float TOP = 162;
    private static final float WIDTH = 722;
    private static final float HEIGHT = 365;
    private static final float RIGHT = LEFT + WIDTH;
    private static final float BOTTOM = TOP + HEIGHT;
    private static final float CENTER_X = LEFT + WIDTH / 2;
    private static final float CENTER_Y = TOP + HEIGHT / 2;
    private static final float SCALE = 60; // масштаб

    private final Canvas canvas;

    MatrixPlot(Canvas canvas) {
        this.canvas = canvas;
    }

    void draw(double a, double b, double c, double d, Viewport viewport) {
        // Фон
        canvas.shapes.begin(ShapeRenderer.ShapeType.Filled);
        canvas.rect(LEFT, TOP, WIDTH, HEIGHT, PLOT_BG);
        canvas.shapes.end();

        // Scissor
        float sx = viewport.getScreenWidth() / viewport.getWorldWidth();
        float sy = viewport.getScreenHeight() / viewport.getWorldHeight();
        com.badlogic.gdx.Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_SCISSOR_TEST);
        com.badlogic.gdx.graphics.glutils.HdpiUtils.glScissor(
                viewport.getScreenX() + Math.round(LEFT * sx),
                viewport.getScreenY() + Math.round((viewport.getWorldHeight() - BOTTOM) * sy),
                Math.round(WIDTH * sx), Math.round(HEIGHT * sy));

        canvas.shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawGrid();

        // Единичный квадрат (серый, полупрозрачный)
        drawUnitSquare();

        // Преобразованный параллелограмм (синий)
        drawTransformedParallelogram(a, b, c, d);

        // Векторы базиса
        drawBasisVectors(a, b, c, d);

        canvas.shapes.end();
        com.badlogic.gdx.Gdx.gl.glDisable(com.badlogic.gdx.graphics.GL20.GL_SCISSOR_TEST);

        // Подписи
    }

    private void drawGrid() {
        for (int i = -6; i <= 6; i++) {
            float x = CENTER_X + i * SCALE;
            boolean isAxis = i == 0;
            canvas.line(x, TOP, x, BOTTOM, isAxis ? 1.5f : 1, isAxis ? AXIS : GRID);
        }
        for (int i = -3; i <= 3; i++) {
            float y = CENTER_Y + i * SCALE;
            boolean isAxis = i == 0;
            canvas.line(LEFT, y, RIGHT, y, isAxis ? 1.5f : 1, isAxis ? AXIS : GRID);
        }
        // Стрелки осей
        canvas.triangle(RIGHT - 5, CENTER_Y, RIGHT - 13, CENTER_Y - 4, RIGHT - 13, CENTER_Y + 4, AXIS);
        canvas.triangle(CENTER_X, TOP + 5, CENTER_X - 4, TOP + 13, CENTER_X + 4, TOP + 13, AXIS);
    }

    private void drawUnitSquare() {
        // Вершины единичного квадрата: (0,0), (1,0), (1,1), (0,1)
        float x0 = CENTER_X;
        float y0 = CENTER_Y;
        float x1 = CENTER_X + SCALE;
        float y1 = CENTER_Y;
        float x2 = CENTER_X + SCALE;
        float y2 = CENTER_Y - SCALE;
        float x3 = CENTER_X;
        float y3 = CENTER_Y - SCALE;

        Color squareColor = new Color(0.5f, 0.5f, 0.5f, 0.3f); // серый полупрозрачный
        canvas.triangle(x0, y0, x1, y1, x2, y2, squareColor);
        canvas.triangle(x0, y0, x2, y2, x3, y3, squareColor);
    }

    private void drawTransformedParallelogram(double a, double b, double c, double d) {
        // Матрица [[a,b],[c,d]] действует на вершины квадрата
        // (0,0) -> (0,0)
        // (1,0) -> (a,c)
        // (1,1) -> (a+b, c+d)
        // (0,1) -> (b,d)

        float x0 = CENTER_X;
        float y0 = CENTER_Y;
        float x1 = CENTER_X + (float)a * SCALE;
        float y1 = CENTER_Y - (float)c * SCALE;
        float x2 = CENTER_X + (float)(a + b) * SCALE;
        float y2 = CENTER_Y - (float)(c + d) * SCALE;
        float x3 = CENTER_X + (float)b * SCALE;
        float y3 = CENTER_Y - (float)d * SCALE;

        canvas.triangle(x0, y0, x1, y1, x2, y2, BLUE_WASH);
        canvas.triangle(x0, y0, x2, y2, x3, y3, BLUE_WASH);

        // Обводка
        canvas.shapes.setColor(BLUE);
        canvas.line(x0, y0, x1, y1, 2.5f, BLUE);
        canvas.line(x1, y1, x2, y2, 2.5f, BLUE);
        canvas.line(x2, y2, x3, y3, 2.5f, BLUE);
        canvas.line(x3, y3, x0, y0, 2.5f, BLUE);
    }

    private void drawBasisVectors(double a, double b, double c, double d) {
        // Вектор e1' = (a, c) — красный
        float ex1 = CENTER_X + (float)a * SCALE;
        float ey1 = CENTER_Y - (float)c * SCALE;
        drawArrow(CENTER_X, CENTER_Y, ex1, ey1, RED);

        // Вектор e2' = (b, d) — зелёный
        float ex2 = CENTER_X + (float)b * SCALE;
        float ey2 = CENTER_Y - (float)d * SCALE;
        drawArrow(CENTER_X, CENTER_Y, ex2, ey2, TEAL);
    }

    private void drawArrow(float x1, float y1, float x2, float y2, Color color) {
        canvas.line(x1, y1, x2, y2, 3f, color);
        double angle = Math.atan2(-(y2 - y1), x2 - x1);
        float arrowSize = 10;
        float ax1 = x2 - (float)Math.cos(angle - 0.4) * arrowSize;
        float ay1 = y2 + (float)Math.sin(angle - 0.4) * arrowSize;
        float ax2 = x2 - (float)Math.cos(angle + 0.4) * arrowSize;
        float ay2 = y2 + (float)Math.sin(angle + 0.4) * arrowSize;
        canvas.triangle(x2, y2, ax1, ay1, ax2, ay2, color);
    }

    void labels(double a, double b, double c, double d) {
        // Подписи осей
        for (int i = -6; i <= 6; i++) {
            if (i != 0) {
                float xPos = CENTER_X + i * SCALE;
                canvas.centered(canvas.small, String.valueOf(i), xPos, BOTTOM + 10, MUTED);
            }
        }
        for (int i = -3; i <= 3; i++) {
            if (i != 0) {
                float yPos = CENTER_Y + i * SCALE;
                canvas.right(canvas.small, String.valueOf(-i), LEFT - 8, yPos - 5, MUTED);
            }
        }
        canvas.text(canvas.strong, "y", CENTER_X + 9, TOP + 8, MUTED);
        canvas.right(canvas.strong, "x", RIGHT - 10, CENTER_Y + 8, MUTED);

        // Матрица
        canvas.text(canvas.heading, "Матрица A =", LEFT + 10, TOP + 20, INK);
        canvas.text(canvas.body, String.format("[ %.1f  %.1f ]", a, b), LEFT + 10, TOP + 45, BLUE);
        canvas.text(canvas.body, String.format("[ %.1f  %.1f ]", c, d), LEFT + 10, TOP + 65, BLUE);

        // Определитель
        double det = a * d - b * c;
        Color detColor = det >= 0 ? TEAL : RED;
        canvas.text(canvas.strong, String.format("det(A) = %.2f", det), LEFT + 10, TOP + 90, detColor);
    }
}
