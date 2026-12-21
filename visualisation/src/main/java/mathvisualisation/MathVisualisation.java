package mathvisualisation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import mathvisualisation.algorithms.ui.LabScreen;
import mathvisualisation.algorithms.ui.RansacScreen;
import mathvisualisation.algorithms.ui.WeightedAStarScreen;

import java.util.Objects;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;

import static mathvisualisation.Canvas.*;
import static mathvisualisation.MathExamples.*;

/** An interactive LibGDX screen with the seven math and algorithm visualisations. */
public final class MathVisualisation extends ScreenAdapter {
    public static final int WIDTH = 1240;
    public static final int HEIGHT = 628;

    public enum Tab {
        INTEGRAL(Topic.INTEGRAL),
        DERIVATIVE(Topic.DERIVATIVE),
        LIMIT(Topic.LIMIT),
        VECTOR(Topic.VECTOR),
        MATRIX(Topic.MATRIX),
        A_STAR("A* и Дейкстра"),
        RANSAC("RANSAC");

        private final Topic topic;
        private final String label;

        Tab(Topic topic) {
            this.topic = topic;
            label = topic.symbol + "  " + topic.label;
        }

        Tab(String label) {
            topic = null;
            this.label = label;
        }
    }

    private static final Topic[] TOPICS = Topic.values();
    private static final Tab[] TABS = Tab.values();
    private static final Box GRAPH = new Box(32, 91, 792, 510);
    private static final Box CONTROLS = new Box(844, 91, 364, 510);
    private static final Box RESET = new Box(864, 531, 324, 46);
    private static final Box RESULTS = new Box(864, 375, 324, 138);
    private static final float LEGEND_Y = 570;
    private static final float TRACK_LEFT = 871;
    private static final float TRACK_RIGHT = 1181;

    private record Box(float x, float y, float width, float height) {
        boolean contains(float px, float py) {
            return px >= x && px <= x + width && py >= y && py <= y + height;
        }

        void draw(Canvas canvas, float radius, Color fill) {
            canvas.rounded(x, y, width, height, radius, fill);
        }
    }

    private record Slider(String label, double min, double max, double keyStep,
                          DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> format) {
        double value() {
            return get.getAsDouble();
        }

        float knob() {
            return TRACK_LEFT + (TRACK_RIGHT - TRACK_LEFT) * (float) ((value() - min) / (max - min));
        }

        void setValue(double value) {
            set.accept(MathUtils.clamp(value, min, max));
        }

        void slide(float x) {
            double fraction = (x - TRACK_LEFT) / (TRACK_RIGHT - TRACK_LEFT);
            setValue(min + fraction * (max - min));
        }
    }

    private record Legend(float x, String text, Color color, boolean dashed) {}

    private static final Legend FUNCTION = new Legend(54, "Функция", BLUE, false);
    private static final Legend[] INTEGRAL_LEGEND = {
            FUNCTION, new Legend(168, "Выше оси x", TEAL, false), new Legend(302, "Ниже оси x", RED, false)
    };
    private static final Legend[] DERIVATIVE_LEGEND = {
            FUNCTION, new Legend(168, "Касательная", TEAL, false), new Legend(314, "Секущая", RED, true)
    };
    private static final Legend[] LIMIT_LEGEND = {
            FUNCTION, new Legend(168, "Подход слева", TEAL, false), new Legend(314, "Подход справа", RED, false)
    };

    private final MathExamples[] models = new MathExamples[TOPICS.length];
    private final LabScreen[] labs = new LabScreen[TABS.length];
    private final Slider[][] sliders = new Slider[TOPICS.length][];
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT, camera);
    private final Vector2 pointer = new Vector2();
    private final Controls input = new Controls();
    private Canvas canvas;
    private Plot plot;
    private VectorPlot vectorPlot;
    private MatrixPlot matrixPlot;
    private Tab selectedTab;
    private LabScreen activeLab;
    private InputProcessor previousInput;
    private InputProcessor installedInput;
    private boolean disposed;
    private int focusedSlider = -1;
    private int draggedSlider = -1;
    private boolean playing;
    private double rectangleProgress;

    public MathVisualisation() {
        this(Tab.INTEGRAL);
    }

    public MathVisualisation(Tab initialTab) {
        selectedTab = Objects.requireNonNull(initialTab);
    }

    public Tab getSelectedTab() {
        return selectedTab;
    }

    /**
     * Selects a tab before display or on the LibGDX render thread while this screen is in use.
     * Tab settings persist when switching between views.
     */
    public void selectTab(Tab tab) {
        Objects.requireNonNull(tab);
        if (tab == selectedTab) {
            return;
        }
        if (activeLab != null) {
            activeLab.hide();
        }
        selectedTab = tab;
        draggedSlider = -1;
        focusedSlider = -1;
        playing = false;
        if (installedInput != null) {
            activateTab();
        }
    }

    @Override
    public void show() {
        if (disposed) {
            throw new IllegalStateException("The visualisation screen has been disposed");
        }
        if (installedInput != null) {
            return;
        }
        if (canvas == null) {
            createResources();
        }
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        previousInput = Gdx.input.getInputProcessor();
        activateTab();
    }

    private void createResources() {
        canvas = new Canvas(HEIGHT);
        plot = new Plot(canvas);
        vectorPlot = new VectorPlot(canvas);
        matrixPlot = new MatrixPlot(canvas);
        for (Topic topic : TOPICS) {
            var model = new MathExamples(topic);
            models[topic.ordinal()] = model;
            sliders[topic.ordinal()] = switch (topic) {
                case INTEGRAL -> new Slider[]{
                        new Slider("Нижняя граница a", -Math.PI, Math.PI, 0.05, () -> model.a,
                                value -> model.a = Math.min(value, model.b), MathVisualisation::endpoint),
                        new Slider("Верхняя граница b", -Math.PI, Math.PI, 0.05, () -> model.b,
                                value -> model.b = Math.max(value, model.a), MathVisualisation::endpoint),
                        new Slider("Число прямоугольников n", MIN_RECTANGLES, MAX_RECTANGLES, 1,
                                () -> model.rectangles, value -> model.rectangles = (int) Math.round(value),
                                value -> number(value, 0))
                };
                case DERIVATIVE -> new Slider[]{
                        new Slider("Точка касания x₀", -2.4, 1.1, 0.05,
                                () -> model.point, value -> model.point = value, value -> number(value, 2)),
                        hSlider(model, "Шаг секущей h")
                };
                case LIMIT -> new Slider[]{hSlider(model, "Расстояние до нуля h")};
                case VECTOR -> new Slider[]{
                        new Slider("Координата x", -5, 5, 0.1,
                                () -> model.a, value -> model.a = value, value -> number(value, 1)),
                        new Slider("Координата y", -5, 5, 0.1,
                                () -> model.b, value -> model.b = value, value -> number(value, 1))
                };
                case MATRIX -> new Slider[]{
                        new Slider("a (верхний левый)", -2, 2, 0.1,
                                () -> model.a, value -> model.a = value, value -> number(value, 1)),
                        new Slider("b (верхний правый)", -2, 2, 0.1,
                                () -> model.b, value -> model.b = value, value -> number(value, 1)),
                        new Slider("c (нижний левый)", -2, 2, 0.1,
                                () -> model.point, value -> model.point = value, value -> number(value, 1)),
                        new Slider("d (нижний правый)", -2, 2, 0.1,
                                () -> model.h, value -> model.h = value, value -> number(value, 1))
                };
            };
        }
    }

    private static Slider hSlider(MathExamples model, String title) {
        return new Slider(title, MIN_H, MAX_H, 0.01,
                () -> model.h, value -> model.h = value, value -> number(value, 2));
    }

    private static String endpoint(double value) {
        if (Math.abs(Math.abs(value) - Math.PI) < 1e-8) {
            return value < 0 ? "−π" : "π";
        }
        return number(value, 2);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        canvas.project(camera);
    }

    @Override
    public void render(float delta) {
        if (activeLab != null) {
            activeLab.render(delta, this::drawLabShell);
            return;
        }
        advanceAnimation(Math.min(delta, 0.1f));
        ScreenUtils.clear(BG);
        viewport.apply();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        var model = model();
        var legend = switch (model.topic) {
            case INTEGRAL -> INTEGRAL_LEGEND;
            case DERIVATIVE -> DERIVATIVE_LEGEND;
            case LIMIT -> LIMIT_LEGEND;
            case VECTOR, MATRIX -> new Legend[0];
        };

        canvas.shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawPanels();
        drawLegend(legend);
        drawSettingsPanels(model);
        canvas.shapes.end();
        if (model.topic == Topic.VECTOR) {
            vectorPlot.draw(model.a, model.b, viewport);
        } else if (model.topic == Topic.MATRIX) {
            matrixPlot.draw(model.a, model.b, model.point, model.h, viewport);
        } else {
            plot.draw(model, viewport);
        }
        canvas.batch.begin();
        drawTabs();
        drawGraphText(model, legend);
        drawControlText(model);
        canvas.batch.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawLabShell() {
        canvas.shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawPanels();
        canvas.shapes.end();
        canvas.batch.begin();
        drawTabs();
        canvas.batch.end();
    }

    private void drawPanels() {
        for (Tab tab : TABS) {
            Box bounds = tabBounds(tab);
            bounds.draw(canvas, 11, tab == selectedTab ? INK : BORDER);
            if (tab != selectedTab) {
                inset(bounds).draw(canvas, 10, hovered(bounds) ? TEAL_WASH : PAPER);
            }
        }
        GRAPH.draw(canvas, 17, BORDER);
        inset(GRAPH).draw(canvas, 16, PAPER);
        CONTROLS.draw(canvas, 17, BORDER);
        inset(CONTROLS).draw(canvas, 16, PAPER);
    }

    private void drawLegend(Legend[] legend) {
        for (Legend entry : legend) {
            float right = entry.x + 21;
            if (entry.dashed) {
                canvas.line(entry.x, LEGEND_Y, entry.x + 8, LEGEND_Y, 2.5f, entry.color);
                canvas.line(entry.x + 13, LEGEND_Y, right, LEGEND_Y, 2.5f, entry.color);
            } else {
                canvas.line(entry.x, LEGEND_Y, right, LEGEND_Y, 2.5f, entry.color);
            }
        }
    }

    private void drawSettingsPanels(MathExamples model) {
        if (model.topic.hasFunctions()) {
            for (int i = 0; i < 2; i++) {
                Box option = option(i);
                option.draw(canvas, 8, i == model.choice ? BLUE_WASH : BORDER);
                if (i != model.choice) {
                    inset(option).draw(canvas, 7, hovered(option) ? PLOT_BG : PAPER);
                }
            }
            RESULTS.draw(canvas, 11, PLOT_BG);
            canvas.rect(879, 437, 294, 1, GRID);
            canvas.rect(879, 465, 294, 1, GRID);
        }
        var current = currentSliders();
        for (int i = 0; i < current.length; i++) {
            float center = sliderY(i) + 32;
            float knob = current[i].knob();
            canvas.rounded(TRACK_LEFT - 2, center - 2, TRACK_RIGHT - TRACK_LEFT + 4, 4, 2, BORDER);
            canvas.rounded(TRACK_LEFT - 2, center - 2, knob - TRACK_LEFT + 4, 4, 2, BLUE);
            if (focusedSlider == i || sliderBox(i).contains(pointer.x, pointer.y)) {
                canvas.circle(knob, center, 12, BLUE_WASH);
            }
            canvas.circle(knob, center, 8, BLUE);
            canvas.circle(knob, center, 3, PAPER);
        }
        RESET.draw(canvas, 9, BORDER);
        inset(RESET).draw(canvas, 8, hovered(RESET) ? PLOT_BG : PAPER);
    }

    private void drawTabs() {
        for (Tab tab : TABS) {
            Box bounds = tabBounds(tab);
            canvas.centered(canvas.strong, tab.label, bounds.x + bounds.width / 2, bounds.y + 17,
                    tab == selectedTab ? PAPER : INK);
        }
    }

    private void drawGraphText(MathExamples model, Legend[] legend) {
        if (model.topic.title != null) {
            canvas.text(canvas.heading, model.topic.title, 54, 112, INK);
        }
        switch (model.topic) {
            case VECTOR -> vectorPlot.labels(model.a, model.b);
            case MATRIX -> matrixPlot.labels(model.a, model.b, model.point, model.h);
            case INTEGRAL, DERIVATIVE, LIMIT -> {
                canvas.right(canvas.strong, "y = " + model.example().label, 798, 117, BLUE);
                plot.labels();
            }
        }
        for (Legend entry : legend) {
            canvas.text(canvas.small, entry.text, entry.x + 30, LEGEND_Y - 5, MUTED);
        }
    }

    private void drawControlText(MathExamples model) {
        canvas.text(canvas.heading, "Настройки опыта", 864, 112, INK);
        if (model.topic.hasFunctions()) {
            for (int i = 0; i < 2; i++) {
                Box option = option(i);
                canvas.centered(canvas.strong, model.example(i).label, option.x + option.width / 2, option.y + 13,
                        i == model.choice ? BLUE : MUTED);
            }
        }
        var current = currentSliders();
        for (int i = 0; i < current.length; i++) {
            Slider slider = current[i];
            canvas.text(canvas.body, slider.label, 865, sliderY(i), INK);
            canvas.right(canvas.strong, slider.format.apply(slider.value()), 1187, sliderY(i), BLUE);
        }
        switch (model.topic) {
            case INTEGRAL -> drawIntegralResults(model);
            case DERIVATIVE -> drawDerivativeResults(model);
            case LIMIT -> drawLimitResults(model);
        }
        canvas.centered(canvas.strong, "Сбросить", RESET.x + RESET.width / 2, RESET.y + 16, INK);
    }

    private void drawIntegralResults(MathExamples model) {
        double exact = model.integral();
        double estimated = model.riemannSum();
        resultTitle("Результат", "Δx = " + number(model.dx(), 3));
        result("Сумма прямоугольников", number(estimated, 4), 418, INK);
        result("Точный интеграл", number(exact, 4), 446, TEAL);
        result("Абсолютная ошибка", number(Math.abs(exact - estimated), 4), 474, BLUE);
    }

    private void drawDerivativeResults(MathExamples model) {
        double secant = model.secant();
        double tangent = model.tangent();
        canvas.text(canvas.small, "Секущая проходит через точки", 865, 330, MUTED);
        canvas.text(canvas.small, "с абсциссами x₀ и x₀ + h.", 865, 349, MUTED);
        resultTitle("Наклоны прямых", "f′(x₀)");
        result("Секущая", number(secant, 4), 418, RED);
        result("Касательная", number(tangent, 4), 446, TEAL);
        result("Абсолютная разница", number(Math.abs(secant - tangent), 4), 474, BLUE);
    }

    private void drawLimitResults(MathExamples model) {
        boolean exists = model.example() == Example.SINC;
        canvas.text(canvas.body, "Две точки движутся к нулю.", 865, 272, MUTED);
        canvas.text(canvas.body, "Расстояние до нуля одинаково.", 865, 296, MUTED);
        canvas.text(canvas.body, "Сравни их высоты на графике.", 865, 320, MUTED);
        resultTitle("Значения функции", "x → 0");
        result("Слева · f(−h)", number(model.example().at(-model.h), 4), 418, TEAL);
        result("Справа · f(h)", number(model.example().at(model.h), 4), 446, RED);
        result("Двусторонний предел", exists ? "1" : "не существует", 474, exists ? BLUE : RED);
    }

    private void resultTitle(String title, String detail) {
        canvas.text(canvas.strong, title, 879, 391, INK);
        canvas.right(canvas.small, detail, 1173, 394, MUTED);
    }

    private void result(String label, String value, float y, Color color) {
        canvas.text(canvas.body, label, 879, y, MUTED);
        canvas.right(canvas.strong, value, 1173, y, color);
    }

    private void advanceAnimation(float delta) {
        if (!playing) {
            return;
        }
        var model = model();
        if (model.topic == Topic.INTEGRAL) {
            rectangleProgress = Math.min(MAX_RECTANGLES, rectangleProgress + delta * 16);
            model.rectangles = (int) rectangleProgress;
            playing = model.rectangles < MAX_RECTANGLES;
        } else {
            model.h = Math.max(MIN_H, model.h * Math.exp(-delta * 1.12));
            playing = model.h > MIN_H;
        }
    }

    private void toggleAnimation() {
        playing = !playing;
        if (playing) {
            var model = model();
            if (model.topic == Topic.INTEGRAL) {
                if (model.rectangles == MAX_RECTANGLES) {
                    model.rectangles = MIN_RECTANGLES;
                }
                rectangleProgress = model.rectangles;
            } else if (model.h <= MIN_H) {
                model.h = MAX_H;
            }
        }
    }

    private MathExamples model() {
        return models[selectedTab.topic.ordinal()];
    }

    private Slider[] currentSliders() {
        return sliders[selectedTab.topic.ordinal()];
    }

    private void activateTab() {
        activeLab = null;
        installedInput = input;
        if (selectedTab.topic == null) {
            int index = selectedTab.ordinal();
            if (labs[index] == null) {
                labs[index] = switch (selectedTab) {
                    case A_STAR -> new WeightedAStarScreen(canvas, viewport);
                    case RANSAC -> new RansacScreen(canvas, viewport);
                    default -> throw new IllegalStateException("Missing algorithm tab: " + selectedTab);
                };
            }
            activeLab = labs[index];
            activeLab.show();
            installedInput = new InputMultiplexer(input, activeLab.input());
        }
        Gdx.input.setInputProcessor(installedInput);
    }

    private void reset() {
        model().reset();
        draggedSlider = -1;
        playing = false;
    }

    private void updatePointer(int screenX, int screenY) {
        viewport.unproject(pointer.set(screenX, screenY));
        pointer.y = HEIGHT - pointer.y;
    }

    private boolean hovered(Box box) {
        return box.contains(pointer.x, pointer.y);
    }

    private static Box inset(Box box) {
        return new Box(box.x + 1, box.y + 1, box.width - 2, box.height - 2);
    }

    private static Box tabBounds(Tab tab) {
        float gap = 10;
        float width = (WIDTH - 64 - (TABS.length - 1) * gap) / TABS.length;
        return new Box(32 + tab.ordinal() * (width + gap), 27, width, 46);
    }

    private static Box option(int index) {
        return new Box(864 + index * 168, 150, 156, 37);
    }

    private float sliderY(int index) {
        return (model().topic.hasFunctions() ? 207 : 150) + index * 55;
    }

    private Box sliderBox(int index) {
        return new Box(864, sliderY(index) + 16, 324, 31);
    }

    private final class Controls extends InputAdapter {
        @Override
        public boolean mouseMoved(int screenX, int screenY) {
            updatePointer(screenX, screenY);
            return activeLab == null;
        }

        @Override
        public boolean touchDown(int screenX, int screenY, int pointerIndex, int button) {
            if (button != Input.Buttons.LEFT) {
                return false;
            }
            updatePointer(screenX, screenY);
            for (Tab tab : TABS) {
                if (hovered(tabBounds(tab))) {
                    selectTab(tab);
                    return true;
                }
            }
            if (activeLab != null) {
                return false;
            }
            if (model().topic.hasFunctions()) {
                for (int i = 0; i < 2; i++) {
                    if (hovered(option(i))) {
                        if (model().choice != i) {
                            model().choose(i);
                            playing = false;
                        }
                        return true;
                    }
                }
            }
            if (hovered(RESET)) {
                reset();
                return true;
            }
            var current = currentSliders();
            for (int i = 0; i < current.length; i++) {
                if (hovered(sliderBox(i))) {
                    draggedSlider = i;
                    focusedSlider = i;
                    playing = false;
                    current[i].slide(pointer.x);
                    return true;
                }
            }
            focusedSlider = -1;
            return false;
        }

        @Override
        public boolean touchDragged(int screenX, int screenY, int pointerIndex) {
            updatePointer(screenX, screenY);
            if (draggedSlider < 0) {
                return false;
            }
            currentSliders()[draggedSlider].slide(pointer.x);
            return true;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointerIndex, int button) {
            boolean wasDragging = draggedSlider >= 0;
            if (button == Input.Buttons.LEFT) {
                draggedSlider = -1;
            }
            return wasDragging;
        }

        @Override
        public boolean keyDown(int key) {
            int tabIndex = key - Input.Keys.NUM_1;
            if (tabIndex >= 0 && tabIndex < TABS.length) {
                selectTab(TABS[tabIndex]);
                return true;
            }
            if (activeLab != null) {
                if (key == Input.Keys.ESCAPE) {
                    selectTab(Tab.INTEGRAL);
                    return true;
                }
                return false;
            }
            var current = currentSliders();
            switch (key) {
                case Input.Keys.SPACE -> {
                    if (!model().topic.hasFunctions()) {
                        return false;
                    }
                    toggleAnimation();
                }
                case Input.Keys.R -> reset();
                case Input.Keys.TAB -> focusedSlider = (focusedSlider + 1) % current.length;
                case Input.Keys.LEFT, Input.Keys.RIGHT -> {
                    focusedSlider = Math.max(0, focusedSlider);
                    var slider = current[focusedSlider];
                    playing = false;
                    slider.setValue(slider.value() + (key == Input.Keys.LEFT ? -1 : 1) * slider.keyStep);
                }
                default -> {
                    return false;
                }
            }
            return true;
        }
    }

    @Override
    public void hide() {
        if (installedInput == null) {
            return;
        }
        if (activeLab != null) {
            activeLab.hide();
            activeLab = null;
        }
        if (Gdx.input.getInputProcessor() == installedInput) {
            Gdx.input.setInputProcessor(previousInput);
        }
        previousInput = null;
        installedInput = null;
        draggedSlider = -1;
        focusedSlider = -1;
        playing = false;
    }

    @Override
    public void pause() {
        if (activeLab != null) {
            activeLab.pause();
        }
        draggedSlider = -1;
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        hide();
        for (LabScreen lab : labs) {
            if (lab != null) {
                lab.dispose();
            }
        }
        if (canvas != null) {
            canvas.dispose();
        }
        disposed = true;
    }
}
