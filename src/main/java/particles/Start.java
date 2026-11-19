package particles;

import java.util.List;

/** The first message from the browser: settings and the initial balls. */
public record Start(Config config, List<Ball> balls) {}
