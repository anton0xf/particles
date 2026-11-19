package particles;

import com.fasterxml.jackson.annotation.JsonFormat;

/** A 2D vector. In JSON it is an array [x, y]. */
@JsonFormat(shape = JsonFormat.Shape.ARRAY)
public record Vec2(double x, double y) {
    public static final Vec2 ZERO = new Vec2(0, 0);

    public Vec2 plus(Vec2 other) {
        return new Vec2(x + other.x, y + other.y);
    }

    public Vec2 minus(Vec2 other) {
        return new Vec2(x - other.x, y - other.y);
    }

    public Vec2 times(double k) {
        return new Vec2(x * k, y * k);
    }

    public double dot(Vec2 other) {
        return x * other.x + y * other.y;
    }

    public double length() {
        return Math.sqrt(dot(this));
    }
}
