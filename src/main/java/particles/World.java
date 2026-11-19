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
                .toList();
    }
}
