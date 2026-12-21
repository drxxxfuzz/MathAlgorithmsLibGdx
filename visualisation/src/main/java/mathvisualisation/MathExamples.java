package mathvisualisation;

import java.util.function.DoubleUnaryOperator;

final class MathExamples {
    enum Topic {
        INTEGRAL("Интеграл", "∫", "Определённый интеграл"),
        DERIVATIVE("Производная", "f′", null),
        LIMIT("Предел", "lim", "Двусторонний предел"),
        VECTOR("Вектор", "→", "Векторы на плоскости"),
        MATRIX("Матрица", "A", "Линейное преобразование");

        final String label;
        final String symbol;
        final String title;

        Topic(String label, String symbol, String title) {
            this.label = label;
            this.symbol = symbol;
            this.title = title;
        }

        boolean hasFunctions() {
            return this != VECTOR && this != MATRIX;
        }
    }

    enum Example {
        SQUARE("x²", x -> x * x, x -> x * x * x / 3, x -> 2 * x,
                -3.4, 3.4, -1.5, 10.5, 1, 2),
        SINE("sin x", Math::sin, x -> -Math.cos(x), Math::cos,
                -4.5, 4.5, -1.75, 1.75, 1, 0.5),
        SINC("sin x / x", x -> x == 0 ? Double.NaN : Math.sin(x) / x, null, null,
                -4.5, 4.5, -0.5, 1.5, 1, 0.5),
        JUMP("x / |x|", x -> x == 0 ? Double.NaN : Math.signum(x), null, null,
                -3.4, 3.4, -1.7, 1.7, 1, 0.5);

        final String label;
        final DoubleUnaryOperator function;
        final DoubleUnaryOperator primitive;
        final DoubleUnaryOperator derivative;
        final double minX;
        final double maxX;
        final double minY;
        final double maxY;
        final double stepX;
        final double stepY;

        Example(String label, DoubleUnaryOperator function, DoubleUnaryOperator primitive,
                DoubleUnaryOperator derivative, double minX, double maxX, double minY, double maxY,
                double stepX, double stepY) {
            this.label = label;
            this.function = function;
            this.primitive = primitive;
            this.derivative = derivative;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.stepX = stepX;
            this.stepY = stepY;
        }

        double at(double x) {
            return function.applyAsDouble(x);
        }
    }

    static final int MIN_RECTANGLES = 2;
    static final int MAX_RECTANGLES = 80;
    static final double MIN_H = 0.01;
    static final double MAX_H = 2.0;

    final Topic topic;
    int choice;
    double a;
    double b;
    int rectangles;
    double point;
    double h;

    MathExamples(Topic topic) {
        this.topic = topic;
        reset();
    }

    Example example(int index) {
        if (topic == Topic.LIMIT) {
            return index == 0 ? Example.SINC : Example.JUMP;
        }
        return index == 0 ? Example.SQUARE : Example.SINE;
    }

    Example example() {
        return example(choice);
    }

    void choose(int index) {
        choice = index;
        reset();
    }

    void reset() {
        a = choice == 0 ? 0 : -Math.PI;
        b = choice == 0 ? 2 : Math.PI;
        rectangles = 8;
        point = choice == 0 ? 0.8 : 0.3;
        h = topic == Topic.LIMIT ? 1.8 : 0.85;
    }

    double dx() {
        return (b - a) / rectangles;
    }

    double sampleX(int index) {
        return a + (index + 0.5) * dx();
    }

    double riemannSum() {
        double sum = 0;
        for (int i = 0; i < rectangles; i++) {
            sum += example().at(sampleX(i));
        }
        return sum * dx();
    }

    double integral() {
        var primitive = example().primitive;
        return primitive.applyAsDouble(b) - primitive.applyAsDouble(a);
    }

    double secant() {
        return (example().at(point + h) - example().at(point)) / h;
    }

    double tangent() {
        return example().derivative.applyAsDouble(point);
    }
}
