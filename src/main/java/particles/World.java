package particles;

import java.util.ArrayList;
import java.util.List;

/** The simulation: one per browser connection. */
public class World {
    final Config config;
    List<Ball> balls;

    public World(Config config, List<Ball> balls) {
        this.config = config;
        this.balls = balls;
    }

    /** Advances the simulation by dt seconds: replaces balls with their new state. */
    public void step(double dt) {
        List<Ball> kicked = balls.stream()
                .map(b -> b.withVel(b.vel().plus(acceleration(b).times(dt))))
                .toList();
        balls = collide(moveWithImpacts(new ArrayList<>(kicked), dt)).stream()
                .map(this::bounceOffWalls)  // safety net for anything CCD left unresolved
                .toList();
    }

    private static final int LEFT_RIGHT = -1, BOTTOM_TOP = -2;

    /**
     * Continuous collision detection: moves the balls for dt seconds, jumping from one impact
     * to the next and resolving each exactly when it happens, so fast balls can't tunnel.
     * Each ball remembers its own next impact (time and partner: another ball or a wall);
     * after an impact only the balls that may be affected are recomputed in full.
     */
    private List<Ball> moveWithImpacts(List<Ball> balls, double dt) {
        int n = balls.size();
        double[] next = new double[n];
        int[] partner = new int[n];
        double now = 0;
        for (int k = 0; k < n; k++) nextImpact(balls, k, now, next, partner);
        for (int events = 0; events < 10 * n + 100; events++) {
            int k = -1;
            for (int m = 0; m < n; m++) if (k < 0 || next[m] < next[k]) k = m;
            if (k < 0 || next[k] > dt) break;
            advance(balls, next[k] - now);
            now = next[k];
            int j = partner[k];
            resolve(balls, k, j);
            for (int m = 0; m < n; m++) {
                if (m == k || partner[m] == k || j >= 0 && (m == j || partner[m] == j)) {
                    nextImpact(balls, m, now, next, partner);
                } else {
                    tryPartner(balls, m, k, now, next, partner);
                    if (j >= 0) tryPartner(balls, m, j, now, next, partner);
                }
            }
        }
        advance(balls, dt - now);
        return balls;
    }

    /** Finds ball k's earliest impact with a wall or any other ball. */
    private void nextImpact(List<Ball> balls, int k, double now, double[] next, int[] partner) {
        double r = config.radius();
        Ball b = balls.get(k);
        next[k] = now + wallTime(b.pos().x(), b.vel().x(), r, config.width() - r);
        partner[k] = LEFT_RIGHT;
        double ty = now + wallTime(b.pos().y(), b.vel().y(), r, config.height() - r);
        if (ty < next[k]) { next[k] = ty; partner[k] = BOTTOM_TOP; }
        for (int m = 0; m < balls.size(); m++) {
            if (m != k) tryPartner(balls, k, m, now, next, partner);
        }
    }

    /** Makes ball m the next impact of ball k if they hit sooner than k's current next impact. */
    private void tryPartner(List<Ball> balls, int k, int m, double now, double[] next, int[] partner) {
        double t = now + pairTime(balls.get(k), balls.get(m), 2 * config.radius());
        if (t < next[k]) { next[k] = t; partner[k] = m; }
    }

    /** When a coordinate moving at speed v leaves [lo, hi]; infinity if it never does. */
    private static double wallTime(double x, double v, double lo, double hi) {
        if (v < 0) return Math.max(0, (lo - x) / v);
        if (v > 0) return Math.max(0, (hi - x) / v);
        return Double.POSITIVE_INFINITY;
    }

    /** When two approaching balls come within distance minDist; infinity if they don't. */
    private static double pairTime(Ball a, Ball b, double minDist) {
        Vec2 d = b.pos().minus(a.pos());
        Vec2 v = b.vel().minus(a.vel());
        double dv = d.dot(v);
        if (dv >= 0) return Double.POSITIVE_INFINITY;           // not approaching
        double c = d.dot(d) - minDist * minDist;
        if (c <= 0) return 0;                                   // already touching
        double vv = v.dot(v);
        double disc = dv * dv - vv * c;
        if (disc < 0) return Double.POSITIVE_INFINITY;          // they miss
        return (-dv - Math.sqrt(disc)) / vv;
    }

    private static void advance(List<Ball> balls, double t) {
        if (t <= 0) return;
        balls.replaceAll(b -> b.withPos(b.pos().plus(b.vel().times(t))));
    }

    /** Bounces ball k off ball j, or off a wall when j is LEFT_RIGHT or BOTTOM_TOP. */
    private void resolve(List<Ball> balls, int k, int j) {
        double e = config.restitution();
        Ball a = balls.get(k);
        Vec2 v = a.vel();
        if (j == LEFT_RIGHT) { balls.set(k, a.withVel(new Vec2(-v.x() * e, v.y()))); return; }
        if (j == BOTTOM_TOP) { balls.set(k, a.withVel(new Vec2(v.x(), -v.y() * e))); return; }
        Ball b = balls.get(j);
        Vec2 d = b.pos().minus(a.pos());
        double dist = d.length();
        if (dist == 0) return;
        Vec2 n = d.times(1 / dist);                             // unit vector from a to b
        double approach = a.vel().minus(b.vel()).dot(n);
        if (approach <= 0) return;
        Vec2 impulse = n.times(approach * (1 + e) / 2);
        balls.set(k, a.withVel(a.vel().minus(impulse)));
        balls.set(j, b.withVel(b.vel().plus(impulse)));
    }

    private Vec2 acceleration(Ball b) {
        return switch (config.gravity().mode()) {
            case NONE -> Vec2.ZERO;
            case DOWN -> new Vec2(0, -config.gravity().strength());
            case MUTUAL -> balls.stream()
                    .filter(other -> other != b)
                    .map(other -> {
                        Vec2 d = other.pos().minus(b.pos());
                        double dist = Math.max(d.length(), 2 * config.radius());
                        return d.times(config.gravity().strength() / (dist * dist * dist));
                    })
                    .reduce(Vec2.ZERO, Vec2::plus);
        };
    }

    private List<Ball> collide(List<Ball> balls) {
        List<Ball> result = new ArrayList<>(balls);
        double r = config.radius(), e = config.restitution();
        for (int i = 0; i < result.size(); i++) {
            for (int j = i + 1; j < result.size(); j++) {
                Ball a = result.get(i), b = result.get(j);
                Vec2 d = b.pos().minus(a.pos());
                double dist = d.length();
                if (dist >= 2 * r || dist == 0) continue;
                Vec2 n = d.times(1 / dist);                  // unit vector from a to b
                Vec2 push = n.times((2 * r - dist) / 2);     // half the overlap each
                Vec2 impulse = Vec2.ZERO;
                double approach = a.vel().minus(b.vel()).dot(n);
                if (approach > 0) impulse = n.times(approach * (1 + e) / 2);
                result.set(i, new Ball(a.pos().minus(push), a.vel().minus(impulse)));
                result.set(j, new Ball(b.pos().plus(push), b.vel().plus(impulse)));
            }
        }
        return result;
    }

    private Ball bounceOffWalls(Ball b) {
        double r = config.radius(), e = config.restitution();
        double x = b.pos().x(), y = b.pos().y();
        double vx = b.vel().x(), vy = b.vel().y();
        if (x < r && vx < 0 || x > config.width() - r && vx > 0) vx = -vx * e;
        if (y < r && vy < 0 || y > config.height() - r && vy > 0) vy = -vy * e;
        x = Math.clamp(x, r, config.width() - r);
        y = Math.clamp(y, r, config.height() - r);
        return new Ball(new Vec2(x, y), new Vec2(vx, vy));
    }
}
