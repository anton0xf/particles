package particles;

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
        balls = balls.stream()
                .map(b -> b.withPos(b.pos().plus(b.vel().times(dt))))
                .map(this::bounceOffWalls)
                .toList();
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
