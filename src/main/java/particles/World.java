package particles;

import java.util.List;

/** The simulation: one per browser connection. */
public record World(Config config, List<Ball> balls) {
    /** Advances the simulation by dt seconds: replaces balls with their new state. */
    public World step(double dt) {
        // live-coded
        return this;
    }
}
