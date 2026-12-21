package mathvisualisation.algorithms.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import mathvisualisation.Canvas;
import mathvisualisation.algorithms.logic.RansacSolver;
import mathvisualisation.algorithms.logic.RansacSolver.Line;
import mathvisualisation.algorithms.logic.RansacSolver.Point;
import mathvisualisation.algorithms.logic.RansacSolver.Sample;

import static mathvisualisation.Canvas.*;
import static mathvisualisation.algorithms.ui.RansacPlot.*;

public final class RansacScreen extends ExperimentScreen {
    private enum Preset {
        CLEAN("Без помех"), CORNER("В углу"), NOISE("Шум 65%");
        final String title;
        Preset(String title) { this.title = title; }
    }

    private final RansacPlot plot = new RansacPlot(shapes);
    private final List<Point> points = new ArrayList<>();
    private final Random random = new Random();
    private final Slider threshold;
    private final Slider attempts;
    private final Label thresholdValue, attemptsValue, inlierValue, pointCount;
    private final TextButton pairButton;
    private final TextButton[] presetButtons = new TextButton[Preset.values().length];
    private Preset preset = Preset.CORNER;
    private long sampleSeed = 17;
    private Line ols, fit;
    private Sample pair;
    private RansacSolver.Fit run;
    private int step = -1;
    private final Label stepStatus;
    private static final Line WALL = new Line(0.45, 20);
    private int inliers;
    private boolean changingPreset;

    public RansacScreen(Canvas canvas, Viewport viewport) {
        super(canvas, viewport, "RANSAC против МНК",
                "Щёлкни по полю, чтобы добавить точку.",
                new MiniGoal("Добавь точку", "Новая точка меняет обе прямые."),
                new MiniGoal("Посмотри 1 пару", "Пара задаёт пробную прямую."),
                new MiniGoal("Измени порог или k", "Порог меняет ширину, k — число проб."));
        thresholdValue = valueLabel(BLUE);
        attemptsValue = valueLabel(BLUE);
        inlierValue = valueLabel(TEAL);
        pointCount = valueLabel(INK);
        threshold = slider(1.5f, 22f, 0.1f, 6, this::slidersChanged);
        attempts = slider(1, 80, 1, 40, this::slidersChanged);
        stepStatus = legendLabel("");
        stepStatus.setWrap(true);
        pairButton = primaryButton("1 случайная пара", () -> {
            var trace = run.attempts();
            if (trace.isEmpty()) return;
            step = (step + 1) % trace.size();
            var attempt = trace.get(step);
            pair = attempt.sample();
            stepStatus.setText("Эта пара: " + attempt.inliers() + " зел. · Лучшая: "
                    + attempt.bestInliers() + " зел.");
            complete(1);
        });
        load(preset);
    }

    @Override
    protected Legend[] legendEntries() {
        return new Legend[]{new Legend("МНК", OLS, true), new Legend("RANSAC", RANSAC, false),
                new Legend("В коридоре", TEAL, false), new Legend("Вне коридора", RED, false)};
    }

    @Override
    protected void addControls(Table controls) {
        controls.defaults().growX().padBottom(6);
        controls.add(setting("Порог коридора t", thresholdValue, threshold)).colspan(3).height(43).row();
        controls.add(setting("Число попыток k", attemptsValue, attempts)).colspan(3).height(43).row();
        controls.add(presetButton(Preset.CLEAN)).height(35).padRight(6);
        controls.add(presetButton(Preset.CORNER)).height(35).padRight(6);
        controls.add(presetButton(Preset.NOISE)).height(35).row();

        var results = resultPanel();
        resultHeading(results);
        resultRow(results, "Точек в коридоре", inlierValue, false);
        resultRow(results, "Всего точек", pointCount, true);
        controls.add(results).colspan(3).padTop(8).padBottom(13).row();

        controls.add(stepStatus).colspan(3).height(23).left().row();
        controls.add(pairButton).colspan(2).height(46).padRight(8);
        controls.add(button("Сброс", this::reset)).height(46).row();
        controls.add(button("Новая выборка", this::restart)).height(34).colspan(2).padRight(8);
        controls.add(button("+4 в угол", this::addCornerNoise)).height(34);
    }

    private void addCornerNoise() {
        for (int i = 0; i < 4; i++) points.add(corner(random));
        complete(0);
        recalculate();
    }

    private TextButton presetButton(Preset option) {
        var button = option(option.title, preset == option, () -> load(option));
        presetButtons[option.ordinal()] = button;
        return button;
    }

    @Override
    protected void addPlotLabels(Table root) {
        var bounds = boardBounds();
        for (int value = firstTick(bounds, 20); value <= rightEdge(bounds); value += 20) {
            var horizontal = legendLabel(Integer.toString(value));
            horizontal.pack();
            horizontal.setPosition(x(bounds, value) - horizontal.getWidth() / 2,
                    bounds.y - horizontal.getHeight() - 3);
            horizontal.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
            root.addActor(horizontal);
        }
        for (int value = 0; value <= 100; value += 20) {
            var vertical = legendLabel(Integer.toString(value));
            vertical.pack();
            vertical.setPosition(bounds.x - vertical.getWidth() - 7,
                    y(bounds, value) - vertical.getHeight() / 2);
            vertical.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
            root.addActor(vertical);
        }
    }

    private void restart() {
        sampleSeed = random.nextLong();
        pair = null;
        recalculate();
    }

    private void reset() {
        load(preset);
        resetChecklist();
    }

    private void load(Preset option) {
        preset = option;
        for (var candidate : Preset.values()) {
            var button = presetButtons[candidate.ordinal()];
            if (button != null) button.setChecked(candidate == preset);
        }
        points.clear();
        pair = null;
        sampleSeed = 17;
        var scene = new Random(54);
        int wall = option == Preset.NOISE ? 22 : 30;
        for (int i = 0; i < wall; i++) {
            double x = 5 + 90.0 * i / (wall - 1);
            points.add(new Point(x, WALL.slope() * x + WALL.intercept() + 5 * scene.nextDouble() - 2.5));
        }
        if (option == Preset.CORNER) for (int i = 0; i < 12; i++) points.add(corner(scene));
        if (option == Preset.NOISE) for (int i = 0; i < 42; i++) {
            points.add(new Point(100 * scene.nextDouble(), 100 * scene.nextDouble()));
        }
        changingPreset = true;
        threshold.setValue(6);
        attempts.setValue(option == Preset.NOISE ? 2 : 40);
        changingPreset = false;
        recalculate();
    }

    private static Point corner(Random source) {
        return new Point(10 + 30 * source.nextDouble(), 72 + 20 * source.nextDouble());
    }

    private void slidersChanged() {
        if (changingPreset) return;
        complete(2);
        pair = null;
        recalculate();
    }

    private void recalculate() {
        ols = RansacSolver.fitOLS(points);
        run = RansacSolver.trace(points, threshold.getValue(), (int) attempts.getValue(), new Random(sampleSeed));
        fit = run.line();
        step = -1;
        pair = null;
        stepStatus.setText("");
        inliers = 0;
        for (var point : points) if (fit.distance(point) <= threshold.getValue()) inliers++;
        thresholdValue.setText(String.format(Locale.forLanguageTag("ru"), "%.1f", threshold.getValue()));
        attemptsValue.setText(Integer.toString((int) attempts.getValue()));
        inlierValue.setText(Integer.toString(inliers));
        pointCount.setText(Integer.toString(points.size()));
    }

    @Override
    protected boolean down(float x, float y, int pointer, int button) {
        var board = boardBounds();
        if (button != Input.Buttons.LEFT || !board.contains(x, y)) return false;
        var point = new Point(leftEdge(board) + 100 * (x - board.x) / board.height,
                100 * (y - board.y) / board.height);
        points.add(point);
        complete(0);
        pair = null;
        recalculate();
        return true;
    }

    @Override
    protected void drawCanvas() {
        plot.draw(boardBounds(), points, ols, fit, pair, threshold.getValue());
    }
}
