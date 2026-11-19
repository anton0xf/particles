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
        List<Ball> moved = balls.stream()
                .map(b -> b.withVel(b.vel().plus(acceleration(b).times(dt))))
                .map(b -> b.withPos(b.pos().plus(b.vel().times(dt))))
                .toList();
        balls = collide(moved).stream()
                .map(this::bounceOffWalls)
                .toList();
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
