package mathvisualisation.algorithms.ui;

final class MiniGoal {
    final String title;
    final String explanation;
    private boolean done;

    MiniGoal(String title, String explanation) {
        this.title = title;
        this.explanation = explanation;
    }

    boolean done() { return done; }
    void complete() { done = true; }
    void reset() { done = false; }
}
