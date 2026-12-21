package mathvisualisation.algorithms.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import mathvisualisation.Canvas;
import mathvisualisation.algorithms.logic.PathMaps;
import mathvisualisation.algorithms.logic.SearchBenchmark;
import mathvisualisation.algorithms.logic.WeightedAStar;
import mathvisualisation.algorithms.logic.WeightedAStar.Cell;
import mathvisualisation.algorithms.logic.WeightedAStar.Result;

import static mathvisualisation.Canvas.*;
import static mathvisualisation.algorithms.logic.PathMaps.*;

public final class WeightedAStarScreen extends ExperimentScreen {
    private static final Color VISITED = new Color(BLUE.r, BLUE.g, BLUE.b, 0.30f);
    private final AStarBoard board;
    private final Slider weight, searchStep;
    private final Label weightValue, stepValue, mode, inspection, performance;
    private final Label[] lengths = new Label[3], expansions = new Label[3], timings = new Label[3];
    private final Label currentHeading;
    private final TextButton[] mapButtons = new TextButton[PathMaps.values().length];
    private PathMaps map = COLUMNS;
    private boolean[][] walls = map.walls();
    private Cell start = START, finish = FINISH;
    private Result result, dijkstra, astar;
    private double[] cpuMicros;

    private int revealed;
    private Cell hovered;
    private List<Cell> prefix = Collections.emptyList(), suffix = Collections.emptyList();

    private enum Gesture { START, FINISH, WALL }
    private Gesture gesture;
    private int activePointer = -1;
    private boolean painting, changed;
    private Cell last;

    public WeightedAStarScreen(Canvas canvas, Viewport viewport) {
        super(canvas, viewport, "A* против Дейкстры",
                "Рисуй стены или перетащи старт и финиш.",
                new MiniGoal("Измени стену", "Стены меняют доступные маршруты."),
                new MiniGoal("Передвинь старт или финиш", "Поиск перестроен для новых концов."),
                new MiniGoal("Сдвинь ползунок w", "Вес меняет порядок обхода."));
        board = new AStarBoard(canvas, shapes);
        mode = valueLabel(INK);
        weightValue = valueLabel(BLUE);
        stepValue = valueLabel(BLUE);
        currentHeading = legendLabel("");
        inspection = legendLabel("");
        performance = legendLabel("");
        for (int i = 0; i < lengths.length; i++) {
            lengths[i] = valueLabel(i == 1 ? TEAL : INK);
            expansions[i] = valueLabel(i == 1 ? TEAL : INK);
            timings[i] = legendLabel("");
        }
        weight = slider(0, 3, 0.1f, 1, () -> {
            search();
            complete(2);
        });
        searchStep = slider(0, 1, 1, 1, this::updateSearchStep);
        SearchBenchmark.warmUp(walls, start, finish);
        compareMap();
        search();
    }

    @Override
    protected Legend[] legendEntries() {
        return new Legend[]{new Legend("Стена", INK, false), new Legend("Волна", VISITED, false),
                new Legend("Очередь", BLUE, false), new Legend("Старт", TEAL, false), new Legend("Финиш", RED, false)};
    }

    @Override
    protected void addPlotFooter(Table footer) {
        footer.add(inspection).growX().left().height(20);
    }

    @Override
    protected void addControls(Table controls) {
        controls.defaults().growX().pad(1);
        controls.add(setting("Вес эвристики w", weightValue, weight)).colspan(3)
                .height(43).row();
        controls.add(legendLabel("f = g + w·h")).colspan(3).left().row();

        var maps = new Table();
        maps.defaults().growX().uniformX().height(32).pad(2);
        for (var preset : PathMaps.values()) {
            var choice = option(preset.title, map == preset, () -> selectMap(preset));
            mapButtons[preset.ordinal()] = choice;
            maps.add(choice);
            if (preset.ordinal() % 2 == 1) maps.row();
        }
        controls.add(maps).colspan(3).growX().row();

        var results = resultPanel();
        resultHeading(results);
        resultRow(results, "Режим", mode, false);
        var comparison = new Table();
        comparison.defaults().height(18);
        comparison.columnDefaults(0).width(82);
        comparison.columnDefaults(1).width(70);
        comparison.columnDefaults(2).width(62);
        comparison.columnDefaults(3).width(88);
        comparison.add();
        for (Label heading : new Label[]{legendLabel("Дейкстра"), legendLabel("A* (1)"), currentHeading}) {
            heading.setAlignment(Align.center);
            comparison.add(heading);
        }
        comparison.row();
        addMetricRow(comparison, "Длина", lengths);
        addMetricRow(comparison, "Раскрытий", expansions);
        addMetricRow(comparison, "ЦПУ, мкс", timings);
        results.add(comparison).colspan(2).growX().row();
        results.add(performance).colspan(2).height(21).left();
        controls.add(results).colspan(3).row();
        controls.add(setting("Шаг поиска", stepValue, searchStep)).colspan(3).height(43).row();
    }

    private void addMetricRow(Table table, String title, Label[] values) {
        table.add(legendLabel(title));
        for (var value : values) {
            value.setAlignment(Align.center);
            table.add(value);
        }
        table.row();
    }

    private void selectMap(PathMaps preset) {
        map = preset;
        walls = map.walls();
        start = START;
        finish = FINISH;
        for (var choice : PathMaps.values()) mapButtons[choice.ordinal()].setChecked(choice == map);
        compareMap();
        search();
    }

    private void compareMap() {
        dijkstra = WeightedAStar.search(walls, start, finish, 0);
        astar = WeightedAStar.search(walls, start, finish, 1);
        cpuMicros = SearchBenchmark.benchmarkAllWeights(walls, start, finish);
        showRoute(0, dijkstra);
        showRoute(1, astar);
    }

    private void showRoute(int column, Result route) {
        lengths[column].setText(route == null ? "—" : route.length() < 0 ? "нет" : Integer.toString(route.length()));
        expansions[column].setText(route == null ? "—" : Integer.toString(route.expansions()));
    }

    private int weightIndex() { return Math.round(weight.getValue() * 10); }

    private void search() {
        int index = weightIndex();
        result = index == 0 && cpuMicros != null ? dijkstra : index == 10 && cpuMicros != null ? astar
                : WeightedAStar.search(walls, start, finish, index / 10.0);
        searchStep.setRange(0, result.expansions());
        searchStep.setValue(result.expansions());
        updateSearchStep();
        showSummary();
    }

    private void showSummary() {
        int index = weightIndex();
        String algorithm = index == 0 ? "Дейкстра" : index == 10 ? "A*" : index > 10 ? "Взвешенный A*" : "A*";
        mode.setText(algorithm);
        String currentWeight = format(index / 10.0);
        weightValue.setText(currentWeight);
        currentHeading.setText("Тек. (w=" + currentWeight + ")");
        showRoute(2, result);
        boolean comparable = cpuMicros != null;
        int optimum = comparable ? astar.length() : -1;
        boolean longer = optimum >= 0 && result.length() > optimum;
        lengths[2].setColor(longer ? RED : BLUE);
        expansions[2].setColor(BLUE);
        int[] indexes = {0, 10, index};
        for (int i = 0; i < timings.length; i++) {
            timings[i].setText(comparable ? String.format(Locale.ROOT, "~%.1f", cpuMicros[indexes[i]]) : "—");
        }
        performance.setColor(longer ? RED : TEAL);
        String note = "";
        if (!comparable) note = "Сравнение обновится после отпускания.";
        else if (result.length() < 0) note = "До финиша нет пути.";
        else if (longer) note = "Путь длиннее оптимума!";
        else if (result.length() == optimum && cpuMicros[index] < cpuMicros[0]) {
            note = String.format(Locale.ROOT, "×%.1f быстрее по ЦПУ", cpuMicros[0] / cpuMicros[index]);
        }
        performance.setText(note);
    }

    static String format(double value) {
        if (value == Math.rint(value)) return Integer.toString((int) value);
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private void updateSearchStep() {
        revealed = (int) searchStep.getValue();
        stepValue.setText(revealed + " / " + result.expansions());
        inspect(null);
        if (showingSearchStep()) {
            inspection.setText("Очередь: клетки, которые ждут раскрытия.");
        }
    }

    private boolean showingSearchStep() {
        return revealed < result.expansions();
    }

    private void inspect(Cell cell) {
        if (cell == null) {
            hovered = null;
            prefix = suffix = Collections.emptyList();
            inspection.setText("Наведи на любую клетку, чтобы увидеть её состояние.");
            return;
        }
        if (cell.equals(hovered)) return;
        hovered = cell;
        prefix = suffix = Collections.emptyList();
        int y = cell.y(), x = cell.x();
        if (walls[y][x]) {
            inspection.setText("Стена · клетка (" + x + ", " + y + ") недоступна.");
            return;
        }
        int order = result.visitOrder(x, y), g = result.gCost(x, y), h = cell.distance(finish);
        double w = weightIndex() / 10.0;
        String status = order > 0 ? "Шаг #" + order : g < Integer.MAX_VALUE ? "В очереди" : "Не обнаружена";
        if (g == Integer.MAX_VALUE) {
            inspection.setText(status + " · g = —, h = " + h + " → f = —");
        } else {
            inspection.setText(status + " · g = " + g + ", h = " + h
                    + " → f = " + g + " + " + format(w) + "·" + h + " = " + format(g + w * h));
            prefix = result.pathTo(x, y);
        }
        suffix = WeightedAStar.search(walls, cell, finish, w).path();
    }

    @Override
    protected void hover(float x, float y) {
        if (activePointer != -1) return;
        var cell = cellAt(x, y);
        if (!showingSearchStep()) {
            if (cell != null || hovered != null) inspect(cell);
        } else if (cell != null) {
            int order = result.visitOrder(cell.x(), cell.y());
            String status = walls[cell.y()][cell.x()] ? "Стена"
                    : order > 0 && order <= revealed ? "Шаг #" + order : "Ещё не раскрыта";
            inspection.setText(status + " · клетка (" + cell.x() + ", " + cell.y() + ")");
        } else {
            inspection.setText("Очередь: клетки, которые ждут раскрытия.");
        }
    }

    @Override
    protected boolean down(float x, float y, int pointer, int button) {
        var cell = cellAt(x, y);
        if (activePointer != -1 || cell == null || (button != Input.Buttons.LEFT && button != Input.Buttons.RIGHT)) return false;
        activePointer = pointer;
        last = cell;
        changed = false;
        if (cell.equals(start) || cell.equals(finish)) {
            gesture = cell.equals(start) ? Gesture.START : Gesture.FINISH;
        } else {
            painting = button == Input.Buttons.LEFT && !walls[cell.y()][cell.x()];
            gesture = Gesture.WALL;
            if (edit(cell)) mapEdited();
        }
        return true;
    }

    @Override
    protected boolean drag(float x, float y, int pointer) {
        if (pointer != activePointer) return false;
        var cell = cellAt(x, y);
        if (cell == null) {
            if (gesture == Gesture.WALL) last = null;
            return true;
        }
        if (gesture == Gesture.START || gesture == Gesture.FINISH) {
            if (!walls[cell.y()][cell.x()] && !cell.equals(start) && !cell.equals(finish)) {
                if (gesture == Gesture.START) start = cell;
                else finish = cell;
                complete(1);
                mapEdited();
            }
            return true;
        }

        boolean edited = false;
        if (last == null) {
            edited |= edit(cell);
        } else {
            int dx = cell.x() - last.x(), dy = cell.y() - last.y();
            int steps = Math.max(Math.abs(dx), Math.abs(dy));
            for (int i = 1; i <= steps; i++) {
                edited |= edit(new Cell(last.x() + Math.round((float) dx * i / steps),
                        last.y() + Math.round((float) dy * i / steps)));
            }
        }
        last = cell;
        if (edited) mapEdited();
        return true;
    }

    private void mapEdited() {
        changed = true;
        cpuMicros = null;
        showRoute(0, null);
        showRoute(1, null);
        search();
    }

    @Override
    protected boolean up(int pointer) {
        if (activePointer == -1 || pointer != activePointer) return false;
        activePointer = -1;
        last = null;
        if (changed) {
            compareMap();
            showSummary();
        }
        return true;
    }

    @Override
    protected boolean cancelled(int pointer) {
        gesture = Gesture.WALL;
        return up(pointer);
    }

    @Override
    public void pause() {
        cancelled(activePointer);
    }

    private boolean edit(Cell cell) {
        if (cell.equals(start) || cell.equals(finish) || walls[cell.y()][cell.x()] == painting) return false;
        walls[cell.y()][cell.x()] = painting;
        complete(0);
        return true;
    }

    private Cell cellAt(float x, float y) {
        var b = boardBounds();
        int column = MathUtils.floor((x - b.x) * WIDTH / b.width);
        int row = MathUtils.floor((y - b.y) * HEIGHT / b.height);
        return column >= 0 && column < WIDTH && row >= 0 && row < HEIGHT ? new Cell(column, row) : null;
    }

    @Override
    protected void drawCanvas() {
        board.draw(boardBounds(), walls, result, start, finish, revealed, showingSearchStep(), hovered, prefix, suffix);
    }

    @Override
    protected void drawOverlay(Batch batch) {
        board.drawLoupe(batch, boardBounds(), walls, result, start, finish, hovered, weightIndex() / 10.0);
    }
}
