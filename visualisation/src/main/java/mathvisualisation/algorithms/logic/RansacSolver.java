package mathvisualisation.algorithms.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class RansacSolver {
    public record Point(double x, double y) {}

    public record Line(double slope, double intercept) {
        public double distance(Point p) {
            return Math.abs(slope * p.x - p.y + intercept) / Math.hypot(slope, 1);
        }
    }

    public record Sample(Point first, Point second, Line line) {}

    private RansacSolver() {}

    public static Line fitOLS(List<Point> points) {
        if (points.isEmpty()) return null;
        double meanX = 0, meanY = 0;
        for (var point : points) {
            meanX += point.x;
            meanY += point.y;
        }
        meanX /= points.size();
        meanY /= points.size();
        double variance = 0, covariance = 0;
        for (var point : points) {
            double dx = point.x - meanX;
            variance += dx * dx;
            covariance += dx * (point.y - meanY);
        }
        double slope = variance == 0 ? 0 : covariance / variance;
        return new Line(slope, meanY - slope * meanX);
    }

    public static Line through(Point a, Point b) {
        if (a.x == b.x) return null;
        double slope = (b.y - a.y) / (b.x - a.x);
        return new Line(slope, a.y - slope * a.x);
    }

    public static Sample sample(List<Point> points, Random random) {
        if (points.size() < 2) return null;
        int first = random.nextInt(points.size());
        int second = random.nextInt(points.size() - 1);
        var a = points.get(first);
        var b = points.get(second >= first ? second + 1 : second);
        return new Sample(a, b, through(a, b));
    }

    public record Attempt(Sample sample, int inliers, int bestInliers, boolean improved) {}
    public record Fit(Line line, List<Attempt> attempts) {}

    private record Score(List<Point> inliers, double error) {
        boolean beats(Score other) {
            return inliers.size() > other.inliers.size()
                    || inliers.size() == other.inliers.size() && error < other.error;
        }
    }

    private static Score score(Line line, List<Point> points, double threshold) {
        var inliers = new ArrayList<Point>();
        double error = 0;
        for (var point : points) {
            double distance = line.distance(point);
            if (distance <= threshold) {
                inliers.add(point);
                error += distance * distance;
            }
        }
        return new Score(inliers, error);
    }

    public static Line fitRansac(List<Point> points, double threshold, int attempts, Random random) {
        return trace(points, threshold, attempts, random).line();
    }

    public static Fit trace(List<Point> points, double threshold, int attempts, Random random) {
        var steps = new ArrayList<Attempt>();
        var best = new Score(Collections.emptyList(), Double.POSITIVE_INFINITY);
        Line winner = null;
        int bestInliers = 0;
        for (int i = 0; i < attempts; i++) {
            var sample = sample(points, random);
            if (sample == null) break;
            if (sample.line == null) {
                steps.add(new Attempt(sample, 0, bestInliers, false));
                continue;
            }
            var candidate = score(sample.line, points, threshold);
            boolean improved = candidate.beats(best);
            if (improved) {
                best = candidate;
                winner = sample.line;
                bestInliers = candidate.inliers.size();
            }
            steps.add(new Attempt(sample, candidate.inliers.size(), bestInliers, improved));
        }
        if (winner == null) return new Fit(fitOLS(points), Collections.unmodifiableList(steps));
        var refit = fitOLS(best.inliers);
        if (score(refit, points, threshold).inliers.size() >= best.inliers.size()) winner = refit;
        return new Fit(winner, Collections.unmodifiableList(steps));
    }
}
