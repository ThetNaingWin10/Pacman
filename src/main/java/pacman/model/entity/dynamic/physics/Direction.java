package pacman.model.entity.dynamic.physics;

/**
 * Represents the cardinal directions allowed for movement in Pac-Man
 */
public enum Direction {
    UP, DOWN, LEFT, RIGHT;

    /**
     * Retrieves the opposite direction
     * @return the opposite direction
     */

    public Vector2D toVector2D() {
        return switch (this) {
            case UP -> new Vector2D(0, -1);      // Move up by 1 unit
            case DOWN -> new Vector2D(0, 1);     // Move down by 1 unit
            case LEFT -> new Vector2D(-1, 0);    // Move left by 1 unit
            case RIGHT -> new Vector2D(1, 0);    // Move right by 1 unit
        };
    }

    public Direction opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
        };
    }
}
