package mathvisualisation;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.Viewport;

import static mathvisualisation.Canvas.*;

final class VectorPlot {
    private static final float LEFT = 76;
    private static final float TOP = 162;
    private static final float WIDTH = 722;
    private static final float HEIGHT = 365;
    private static final float RIGHT = LEFT + WIDTH;
    private static final float BOTTOM = TOP + HEIGHT;
    private static final float CENTER_X = LEFT + WIDTH / 2;
    private static final float CENTER_Y = TOP + HEIGHT / 2;
    private static final float SCALE = 40; // 1 единица = 40 пикселей

    private final Canvas canvas;

    VectorPlot(Canvas canvas) {
        this.canvas = canvas;
    }

    void draw(double vectorX, double vectorY, Viewport viewport) {
        // Фон графика
        canvas.shapes.begin(ShapeRenderer.ShapeType.Filled);
        canvas.rect(LEFT, TOP, WIDTH, HEIGHT, PLOT_BG);
        canvas.shapes.end();

        // Настройка scissor для обрезки
        float sx = viewport.getScreenWidth() / viewport.getWorldWidth();
        float sy = viewport.getScreenHeight() / viewport.getWorldHeight();
        com.badlogic.gdx.Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_SCISSOR_TEST);
        com.badlogic.gdx.graphics.glutils.HdpiUtils.glScissor(
                viewport.getScreenX() + Math.round(LEFT * sx),
                viewport.getScreenY() + Math.round((viewport.getWorldHeight() - BOTTOM) * sy),
                Math.round(WIDTH * sx), Math.round(HEIGHT * sy));

        canvas.shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawGrid();
        drawVector(vectorX, vectorY);
        canvas.shapes.end();
        com.badlogic.gdx.Gdx.gl.glDisable(com.badlogic.gdx.graphics.GL20.GL_SCISSOR_TEST);

        // Подписи осей и значений
        //labels(vectorX, vectorY);
    }

    private void drawGrid() {
        // Вертикальные линии сетки
        for (int i = -9; i <= 9; i++) {
            float x = CENTER_X + i * SCALE;
            boolean isAxis = i == 0;
            canvas.line(x, TOP, x, BOTTOM, isAxis ? 1.5f : 1, isAxis ? AXIS : GRID);
        }
        // Горизонтальные линии сетки
        for (int i = -4; i <= 4; i++) {
            float y = CENTER_Y + i * SCALE;
            boolean isAxis = i == 0;
            canvas.line(LEFT, y, RIGHT, y, isAxis ? 1.5f : 1, isAxis ? AXIS : GRID);
        }
        // Стрелки осей
        canvas.triangle(RIGHT - 5, CENTER_Y, RIGHT - 13, CENTER_Y - 4, RIGHT - 13, CENTER_Y + 4, AXIS);
        canvas.triangle(CENTER_X, TOP + 5, CENTER_X - 4, TOP + 13, CENTER_X + 4, TOP + 13, AXIS);
    }

    private void drawVector(double x, double y) {
        float startX = CENTER_X;
        float startY = CENTER_Y;
        float endX = CENTER_X + (float) x * SCALE;
        float endY = CENTER_Y - (float) y * SCALE; // Y инвертирован

        // Линия вектора
        canvas.line(startX, startY, endX, endY, 3f, BLUE);

        // Стрелка на конце вектора
        double angle = Math.atan2(-(y), x); // Угол вектора
        float arrowSize = 10;
        float arrowX1 = endX - (float) Math.cos(angle - 0.4) * arrowSize;
        float arrowY1 = endY + (float) Math.sin(angle - 0.4) * arrowSize;
        float arrowX2 = endX - (float) Math.cos(angle + 0.4) * arrowSize;
        float arrowY2 = endY + (float) Math.sin(angle + 0.4) * arrowSize;
        canvas.triangle(endX, endY, arrowX1, arrowY1, arrowX2, arrowY2, BLUE);

        // Точка начала вектора
        canvas.circle(startX, startY, 4, BLUE);
    }

    void labels(double x, double y) {
        // Подписи на осях
        for (int i = -9; i <= 9; i++) {
            if (i != 0) {
                float xPos = CENTER_X + i * SCALE;
                canvas.centered(canvas.small, String.valueOf(i), xPos, BOTTOM + 10, MUTED);
            }
        }
        for (int i = -4; i <= 4; i++) {
            if (i != 0) {
                float yPos = CENTER_Y + i * SCALE;
                canvas.right(canvas.small, String.valueOf(-i), LEFT - 8, yPos - 5, MUTED);
            }
        }

        // Подписи осей
        canvas.text(canvas.strong, "y", CENTER_X + 9, TOP + 8, MUTED);
        canvas.right(canvas.strong, "x", RIGHT - 10, CENTER_Y + 8, MUTED);

        // Координаты вектора
        canvas.text(canvas.strong, String.format("x = %.1f", x), LEFT + 10, TOP + 20, BLUE);
        canvas.text(canvas.strong, String.format("y = %.1f", y), LEFT + 10, TOP + 40, BLUE);

        // Длина вектора
        double length = Math.sqrt(x * x + y * y);
        canvas.text(canvas.strong, String.format("|v| = %.2f", length), LEFT + 10, TOP + 60, TEAL);
    }
}