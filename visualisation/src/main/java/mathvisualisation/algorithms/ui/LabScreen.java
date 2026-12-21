package mathvisualisation.algorithms.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.Viewport;
import mathvisualisation.Canvas;

import static mathvisualisation.Canvas.*;

public abstract class LabScreen extends ScreenAdapter {
    protected final ShapeRenderer shapes = new ShapeRenderer();
    private final Viewport viewport;
    private final Stage stage;
    private final Table root = new Table();
    private final Skin skin = new Skin();
    private final Vector2 point = new Vector2();
    private boolean laidOut;

    protected LabScreen(Canvas canvas, Viewport viewport) {
        this.viewport = viewport;
        stage = new Stage(viewport);
        var pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        skin.add("pixel", new Texture(pixel));
        pixel.dispose();
        skin.add("default", new Label.LabelStyle(canvas.body.font(), INK));
        skin.add("heading", new Label.LabelStyle(canvas.heading.font(), INK));
        skin.add("legend", new Label.LabelStyle(canvas.small.font(), MUTED));
        skin.add("result", rounded("result", 10, PLOT_BG, PLOT_BG), Drawable.class);
        var button = new TextButton.TextButtonStyle(rounded("button", 8, PAPER, BORDER),
                rounded("pressed", 8, BLUE_WASH, BORDER), null, canvas.strong.font());
        button.fontColor = INK;
        button.over = rounded("hovered", 8, TEAL_WASH, BORDER);
        button.checked = button.checkedOver = button.down;
        button.checkedFontColor = BLUE;
        skin.add("default", button);
        var primary = new TextButton.TextButtonStyle(button);
        primary.up = rounded("primary", 9, BLUE, BLUE);
        primary.down = primary.over = rounded("primary-hover", 9, INK, INK);
        primary.fontColor = PAPER;
        skin.add("primary", primary);
        skin.add("strong", new Label.LabelStyle(canvas.strong.font(), INK));
        var track = rounded("track", 2, BORDER, BORDER);
        track.setMinHeight(4);
        var knob = new com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable(
                new com.badlogic.gdx.graphics.g2d.TextureRegion(knobTexture()));
        knob.setMinWidth(16);
        knob.setMinHeight(16);
        var slider = new Slider.SliderStyle(track, knob);
        slider.knobBefore = rounded("track-filled", 2, BLUE, BLUE);
        slider.knobBefore.setMinHeight(4);
        skin.add("default-horizontal", slider);
        root.setFillParent(true);
        root.pad(91, 32, 27, 32);
        stage.addActor(root);
    }

    private Texture knobTexture() {
        var pixels = new Pixmap(32, 32, Pixmap.Format.RGBA8888);
        pixels.setColor(BLUE);
        pixels.fillCircle(16, 16, 15);
        pixels.setColor(PAPER);
        pixels.fillCircle(16, 16, 5);
        var texture = new Texture(pixels);
        pixels.dispose();
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        skin.add("slider-knob", texture);
        return texture;
    }

    private Drawable rounded(String name, int radius, Color fill, Color border) {
        int size = 2 * radius + 1;
        var pixels = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            double distance = Math.hypot(x - radius, y - radius);
            if (distance <= radius + 0.4) {
                pixels.drawPixel(x, y, Color.rgba8888(distance > radius - 0.6 ? border : fill));
            }
        }
        var texture = new Texture(pixels);
        skin.add(name + "-texture", texture);
        pixels.dispose();
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        var drawable = new NinePatchDrawable(new NinePatch(texture, radius, radius, radius, radius));
        drawable.setLeftWidth(0);
        drawable.setRightWidth(0);
        drawable.setTopHeight(0);
        drawable.setBottomHeight(0);
        return drawable;
    }

    protected abstract void layout(Table root);
    protected void drawCanvas() {}
    protected void drawOverlay(com.badlogic.gdx.graphics.g2d.Batch batch) {}
    protected void hover(float x, float y) {}
    protected boolean cancelled(int pointer) { return up(pointer); }
    protected boolean down(float x, float y, int pointer, int button) { return false; }
    protected boolean drag(float x, float y, int pointer) { return false; }
    protected boolean up(int pointer) { return false; }

    protected final float layoutHeight() { return viewport.getWorldHeight(); }

    protected final Label label(String text) { return new Label(text, skin); }
    protected final Label heading(String text) { return new Label(text, skin, "heading"); }
    protected final Table resultPanel() {
        var result = new Table();
        result.setBackground(skin.getDrawable("result"));
        result.pad(8, 12, 8, 12);
        return result;
    }

    protected final Label valueLabel(Color color) {
        var value = new Label("", skin, "strong");
        value.setColor(color);
        return value;
    }

    protected final Table setting(String title, Label value, Slider slider) {
        var setting = new Table();
        setting.add(label(title)).growX().left();
        setting.add(value).right().row();
        setting.add(slider).colspan(2).growX().height(22);
        return setting;
    }

    protected final void resultHeading(Table result) {
        result.add(new Label("Результат", skin, "strong")).colspan(2).left().height(24).row();
    }

    protected final void resultRow(Table result, String title, Label value, boolean separator) {
        if (separator) {
            result.add(new Image(skin.newDrawable("pixel", GRID))).colspan(2).growX().height(1).row();
        }
        result.add(caption(title)).left().growX().height(25);
        result.add(value).right().row();
    }

    final Table legendSample(ExperimentScreen.Legend entry) {
        var line = new Table();
        var ink = skin.newDrawable("pixel", entry.color());
        if (entry.dashed()) {
            line.add(new Image(ink)).width(8).height(2.5f).padRight(5);
            line.add(new Image(ink)).width(8).height(2.5f);
        } else {
            line.add(new Image(ink)).width(21).height(2.5f);
        }
        return line;
    }

    protected final Label legendLabel(String text) { return new Label(text, skin, "legend"); }

    protected final Label caption(String text) {
        var caption = label(text);
        caption.setColor(MUTED);
        return caption;
    }

    protected final TextButton option(String text, boolean selected, Runnable click) {
        var result = new TextButton(text, skin);
        result.setProgrammaticChangeEvents(false);
        result.setChecked(selected);
        onChange(result, click);
        return result;
    }

    protected final TextButton button(String text, Runnable click) {
        return button(text, click, "default");
    }

    protected final TextButton primaryButton(String text, Runnable click) {
        return button(text, click, "primary");
    }

    private TextButton button(String text, Runnable click, String style) {
        var result = new TextButton(text, skin, style);
        result.setProgrammaticChangeEvents(false);
        onChange(result, () -> {
            result.setChecked(false);
            click.run();
        });
        return result;
    }

    protected final Slider slider(float min, float max, float step, float value, Runnable change) {
        var slider = new Slider(min, max, step, false, skin);
        slider.setValue(value);
        onChange(slider, change);
        return slider;
    }

    private static void onChange(Actor actor, Runnable change) {
        actor.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor source) { change.run(); }
        });
    }

    public final InputProcessor input() {
        return new InputMultiplexer(stage, new InputAdapter() {
            @Override
            public boolean mouseMoved(int x, int y) {
                viewport.unproject(point.set(x, y));
                hover(point.x, point.y);
                return false;
            }

            @Override
            public boolean touchDown(int x, int y, int pointer, int button) {
                viewport.unproject(point.set(x, y));
                return down(point.x, point.y, pointer, button);
            }

            @Override
            public boolean touchDragged(int x, int y, int pointer) {
                viewport.unproject(point.set(x, y));
                return drag(point.x, point.y, pointer);
            }

            @Override
            public boolean touchUp(int x, int y, int pointer, int button) { return up(pointer); }

            @Override
            public boolean touchCancelled(int x, int y, int pointer, int button) { return cancelled(pointer); }
        });
    }

    @Override
    public void hide() {
        stage.cancelTouchFocus();
        pause();
    }

    @Override
    public void render(float delta) { render(delta, null); }

    public final void render(float delta, Runnable drawShell) {
        ScreenUtils.clear(BG);
        viewport.apply();
        if (drawShell != null) drawShell.run();
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawCanvas();
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        stage.act(delta);
        stage.draw();
        var batch = stage.getBatch();
        batch.begin();
        drawOverlay(batch);
        batch.end();
    }

    @Override
    public void show() {
        if (!laidOut) {
            layout(root);
            laidOut = true;
        }
    }

    @Override
    public void dispose() {
        stage.dispose();
        shapes.dispose();
        skin.dispose();
    }
}
