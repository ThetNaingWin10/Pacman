package pacman.model.entity.dynamic.ghost;

import pacman.model.entity.dynamic.DynamicEntity;
import pacman.model.entity.dynamic.physics.Direction;
import pacman.model.entity.dynamic.physics.Vector2D;

import java.util.Map;

/**
 * Represents Ghost entity in Pac-Man Game
 */
public interface Ghost extends DynamicEntity {

    /***
     * Sets the speeds of the Ghost for each GhostMode
     * @param speeds speeds of the Ghost for each GhostMode
     */
    void setSpeeds(Map<GhostMode, Double> speeds);

    /**
     * Sets the mode of the Ghost used to calculate target position
     * @param ghostMode mode of the Ghost
     */
    void setGhostMode(GhostMode ghostMode);

    /**
     * Returns the Ghost's current mode
     * @return the Ghost's current mode
     */
    GhostMode getGhostMode();

    /**
     * Returns which of the four classic ghosts this is, which determines how
     * it hunts Pac-Man in CHASE mode.
     * @return the Ghost's personality
     */
    GhostPersonality getPersonality();

    void updatePlayerPosition(Vector2D pacmanPosition);

    /**
     * Tells the Ghost which direction Pac-Man is currently heading, needed by
     * ghosts (e.g. Pinky) that target a point ahead of Pac-Man rather than
     * his exact position.
     * @param pacmanDirection Pac-Man's current direction
     */
    void updatePlayerDirection(Direction pacmanDirection);

    /**
     * Tells the Ghost where Blinky currently is, needed by Inky, whose
     * target depends on Blinky's position as well as Pac-Man's.
     * @param blinkyPosition Blinky's current position
     */
    void updateBlinkyPosition(Vector2D blinkyPosition);
}
