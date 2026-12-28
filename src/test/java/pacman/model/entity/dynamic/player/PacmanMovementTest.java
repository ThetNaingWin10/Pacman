package pacman.model.entity.dynamic.player;

import javafx.scene.image.Image;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pacman.model.entity.dynamic.physics.*;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exercises Pacman.update() directly (no maze/rendering involved) to verify:
 *  - a blocked turn is buffered and does not stop straight-line movement
 *  - an accepted turn snaps Pac-Man to the centre of the lane he turns into
 */
class PacmanMovementTest {

    private static final double TILE_SIZE = 16;
    private Map<PacmanVisual, Image> images;

    @BeforeEach
    void setUp() {
        images = new HashMap<>();
    }

    private Pacman newPacman(Vector2D startPosition, Direction startDirection, double speed) {
        BoundingBox boundingBox = new BoundingBoxImpl(startPosition, TILE_SIZE, TILE_SIZE);
        KinematicState kinematicState = new KinematicStateImpl.KinematicStateBuilder()
                .setPosition(startPosition)
                .setSpeed(speed)
                .setDirection(startDirection)
                .build();
        return new Pacman(null, images, boundingBox, kinematicState);
    }

    @Test
    void pressingBlockedTurn_keepsMovingInCurrentDirection() {
        // Pac-Man is moving UP in a corridor; LEFT/RIGHT are walled off (only UP/DOWN are open).
        Pacman pacman = newPacman(new Vector2D(32, 64), Direction.UP, 2.0);
        pacman.setPossibleDirections(EnumSet.of(Direction.UP, Direction.DOWN));

        // Player presses RIGHT, which is blocked.
        pacman.setDesiredDirection(Direction.RIGHT);

        double yBefore = pacman.getPosition().getY();
        for (int i = 0; i < 5; i++) {
            pacman.update();
        }
        double yAfter = pacman.getPosition().getY();

        assertEquals(Direction.UP, pacman.getDirection(),
                "Pac-Man must not turn into a blocked direction");
        assertTrue(yAfter < yBefore,
                "Pac-Man must keep moving up (y decreasing) instead of stopping");
        assertEquals(32, pacman.getPosition().getX(), 0.0001,
                "Pac-Man must not have moved sideways into the wall");
    }

    @Test
    void trulyBoxedIn_stopsCompletely() {
        Pacman pacman = newPacman(new Vector2D(32, 64), Direction.UP, 2.0);
        pacman.setPossibleDirections(EnumSet.noneOf(Direction.class)); // no open directions at all

        pacman.update();

        assertEquals(0.0, pacman.getPosition().getY() - 64, 0.0001,
                "Pac-Man should not move when boxed in on all sides");
    }

    @Test
    void earlyTurnLeft_snapsToLaneCenter() {
        // Moving DOWN, slightly off from the horizontal lane's vertical center (tile row 2: y center = 40).
        // x is at a tile center (tile col 2: x center = 40) so LEFT is a legal turn.
        Vector2D offCenterPosition = new Vector2D(32, 35); // boundingBox center y = 35+8=43, 3px off from 40
        Pacman pacman = newPacman(offCenterPosition, Direction.DOWN, 2.0);
        pacman.setPossibleDirections(EnumSet.of(Direction.DOWN, Direction.UP, Direction.LEFT));
        pacman.setDesiredDirection(Direction.LEFT);

        pacman.update();

        assertEquals(Direction.LEFT, pacman.getDirection());
        double centerYAfterTurn = pacman.getBoundingBox().getMiddleY();
        assertEquals(40.0, centerYAfterTurn, 0.0001,
                "Turning left/right must snap Pac-Man to the vertical center of the lane");
    }

    @Test
    void earlyTurnUp_snapsToLaneCenter() {
        // Moving RIGHT, slightly off from the vertical lane's horizontal center (tile col 2: x center = 40).
        Vector2D offCenterPosition = new Vector2D(35, 32); // boundingBox center x = 35+8=43, 3px off from 40
        Pacman pacman = newPacman(offCenterPosition, Direction.RIGHT, 2.0);
        pacman.setPossibleDirections(EnumSet.of(Direction.RIGHT, Direction.LEFT, Direction.UP));
        pacman.setDesiredDirection(Direction.UP);

        pacman.update();

        assertEquals(Direction.UP, pacman.getDirection());
        double centerXAfterTurn = pacman.getBoundingBox().getMiddleX();
        assertEquals(40.0, centerXAfterTurn, 0.0001,
                "Turning up/down must snap Pac-Man to the horizontal center of the lane");
    }

    @Test
    void pressingUpViaRealInput_whenBlocked_doesNotFreezeInPlace() {
        // Reproduces the real keyboard path: LevelImpl -> Controllable.up()/down(), not
        // setDesiredDirection() directly. Pac-Man is moving RIGHT along a horizontal
        // corridor where UP/DOWN are walled off at this tile (not an intersection).
        Pacman pacman = newPacman(new Vector2D(64, 32), Direction.RIGHT, 2.0);
        pacman.setPossibleDirections(EnumSet.of(Direction.RIGHT, Direction.LEFT));

        pacman.up(); // player presses up, which is blocked here

        double xBefore = pacman.getPosition().getX();
        for (int i = 0; i < 5; i++) {
            // possibleDirections is recomputed by the maze each tick; simulate it still
            // reporting the same walls (i.e. Pac-Man hasn't reached an intersection).
            pacman.setPossibleDirections(EnumSet.of(Direction.RIGHT, Direction.LEFT));
            pacman.update();
        }
        double xAfter = pacman.getPosition().getX();

        assertEquals(Direction.RIGHT, pacman.getDirection(),
                "A blocked keypress must not abandon Pac-Man's current valid direction");
        assertTrue(xAfter > xBefore,
                "Pac-Man must keep moving right instead of freezing in place");
    }

    @Test
    void pressingBlockedDirection_doesNotChangeSpriteUntilTurnIsAccepted() {
        // Pac-Man moving RIGHT; UP is blocked at this tile (not an intersection).
        Pacman pacman = newPacman(new Vector2D(64, 32), Direction.RIGHT, 2.0);
        pacman.setPossibleDirections(EnumSet.of(Direction.RIGHT, Direction.LEFT));

        Image imageBeforeKeypress = pacman.getImage();
        pacman.up(); // player presses up, which is blocked here

        assertSame(imageBeforeKeypress, pacman.getImage(),
                "Sprite must not face a direction Pac-Man isn't actually moving in");

        pacman.setPossibleDirections(EnumSet.of(Direction.RIGHT, Direction.LEFT));
        pacman.update();

        assertSame(imageBeforeKeypress, pacman.getImage(),
                "Sprite must still match the real (unchanged) direction after a blocked turn");
    }

    @Test
    void continuingStraight_doesNotSnapOrJump() {
        // No turn requested: position should only move by the velocity vector, no snapping.
        Vector2D start = new Vector2D(32, 35);
        Pacman pacman = newPacman(start, Direction.DOWN, 2.0);
        pacman.setPossibleDirections(EnumSet.of(Direction.DOWN, Direction.UP));

        pacman.update();

        assertEquals(32, pacman.getPosition().getX(), 0.0001);
        assertEquals(37, pacman.getPosition().getY(), 0.0001); // 35 + speed(2)
    }
}
