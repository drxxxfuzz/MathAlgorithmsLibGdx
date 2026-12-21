package mathvisualisation.algorithms.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.viewport.Viewport;
import mathvisualisation.Canvas;

abstract class ExperimentScreen extends LabScreen {
    private static final float PLOT_TOP = 162;
    private static final float PLOT_HEIGHT = 383;
    private final String title;
    protected record Legend(String title, Color color, boolean dashed) {}
    private final String hint;
    private final MiniGoal[] checklist;
    private final Label[] checks;
    private final Label tip;
    private final Rectangle bounds;

    ExperimentScreen(Canvas canvas, Viewport viewport, String title, String hint, MiniGoal... checklist) {
        super(canvas, viewport);
        bounds = new Rectangle(76, layoutHeight() - PLOT_TOP - PLOT_HEIGHT, 722, PLOT_HEIGHT);
        this.title = title;
        this.hint = hint;
        this.checklist = checklist;
        checks = new Label[checklist.length];
        for (int i = 0; i < checklist.length; i++) checks[i] = legendLabel("○ " + checklist[i].title);
        tip = legendLabel("");
    }

    @Override
    protected final void layout(Table root) {
        var head = new Table();
        head.add(heading(title)).expandX().left();
        head.add(legendLabel(hint)).right().padLeft(8);
        var plot = new Table();
        plot.top().pad(14, 20, 0, 20);
        plot.add(head).growX().height(33);
        var key = new Table();
        for (var entry : legendEntries()) {
            key.add(legendSample(entry)).width(21).height(8).padRight(7);
            key.add(legendLabel(entry.title())).padRight(16);
        }
        var footer = new Table();
        footer.top();
        footer.add(key).height(18).left().row();
        addPlotFooter(footer);
        float footerTop = PLOT_TOP + PLOT_HEIGHT + 16;
        footer.setBounds(52, layoutHeight() - footerTop - 38, 752, 38);
        root.addActor(footer);
        addPlotLabels(root);
        var controls = new Table();
        controls.top().pad(18, 17, 12, 17);
        controls.add(heading("Настройки опыта")).left().growX().height(33).padBottom(12).row();
        var body = new Table();
        addControls(body);
        controls.add(body).growX().row();
        controls.add(checklistPanel()).growX().padTop(3);
        root.add(plot).width(792).padRight(20).growY();
        root.add(controls).width(364).growY();
    }

    private Table checklistPanel() {
        var panel = new Table();
        for (var check : checks) panel.add(check).growX().left().height(15).row();
        panel.add(tip).growX().left().height(15);
        return panel;
    }

    protected final void complete(int index) {
        var item = checklist[index];
        if (!item.done()) {
            item.complete();
            checks[index].setText("✓ " + item.title);
            checks[index].setColor(Canvas.TEAL);
        }
        tip.setText(item.explanation);
    }

    protected final void resetChecklist() {
        for (int i = 0; i < checklist.length; i++) {
            checklist[i].reset();
            checks[i].setText("○ " + checklist[i].title);
            checks[i].setColor(Canvas.MUTED);
        }
        tip.setText("");
    }

    protected void addPlotLabels(Table root) {}
    protected void addPlotFooter(Table footer) {}
    protected abstract Legend[] legendEntries();

    protected abstract void addControls(Table controls);

    protected final Rectangle boardBounds() {
        return bounds;
    }
}
