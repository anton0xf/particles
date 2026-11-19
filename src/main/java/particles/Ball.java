package particles;

/** A ball: position and velocity. All balls have the same radius and mass. */
public record Ball(Vec2 pos, Vec2 vel) {

    public Ball withPos(Vec2 pos) {
        return new Ball(pos, vel);
    }

    public Ball withVel(Vec2 vel) {
        return new Ball(pos, vel);
    }
}
