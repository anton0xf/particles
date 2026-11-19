package particles;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Simulation settings, chosen in the browser.
 *
 * @param width       box width (the box is [0, width] x [0, height], Oy points up)
 * @param height      box height
 * @param radius      radius of every ball
 * @param restitution how bouncy collisions are: 1 = perfectly elastic, 0 = no bounce
 * @param gravity     gravity mode and strength
 */
public record Config(double width, double height, double radius, double restitution, Gravity gravity) {

    public record Gravity(Mode mode, double strength) {}

    public enum Mode {
        @JsonProperty("none") NONE,
        @JsonProperty("down") DOWN,
        @JsonProperty("mutual") MUTUAL
    }
}
