package pacman.model.entity.dynamic.ghost;

/**
 * The four classic Pac-Man ghosts each hunt differently in CHASE mode, per
 * the original arcade manual:
 * <ul>
 *     <li>BLINKY ("Shadow", red): chases Pac-Man's exact current position.</li>
 *     <li>PINKY ("Speedy", pink): ambushes by targeting a few tiles ahead of
 *     wherever Pac-Man is currently heading.</li>
 *     <li>INKY ("Bashful", cyan): targets a point found by reflecting
 *     Blinky's position through a point ahead of Pac-Man, making him flank
 *     unpredictably depending on where Blinky is.</li>
 *     <li>CLYDE ("Pokey", orange): chases like Blinky from a distance, but
 *     loses his nerve and retreats to his own scatter corner once he gets
 *     close to Pac-Man.</li>
 * </ul>
 */
public enum GhostPersonality {
    BLINKY,
    PINKY,
    INKY,
    CLYDE
}
