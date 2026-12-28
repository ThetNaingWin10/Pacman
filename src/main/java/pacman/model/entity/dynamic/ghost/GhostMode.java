package pacman.model.entity.dynamic.ghost;

/***
 * Represents the different modes of ghosts, which determines how ghosts choose their target locations
 */
public enum GhostMode {
    SCATTER,
    CHASE,
    // Active for a limited time after Pac-Man eats a power pellet: ghosts flee
    // instead of chasing, and can be eaten by Pac-Man for bonus points.
    FRIGHTENED;

    /**
     * Ghosts alternate between SCATTER and CHASE mode normally
     * @param ghostMode current ghost mode
     * @return next ghost mode
     */
    public static GhostMode getNextGhostMode(GhostMode ghostMode){
       return ghostMode == SCATTER ? CHASE : SCATTER;
    }
}
