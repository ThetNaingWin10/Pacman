package pacman.model.level;

import javafx.application.Platform;
import org.json.simple.JSONObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pacman.Observer.Observer;
import pacman.Observer.Subject;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.ghost.Ghost;
import pacman.model.entity.dynamic.ghost.GhostMode;
import pacman.model.entity.dynamic.physics.Vector2D;
import pacman.model.entity.staticentity.collectable.Pellet;
import pacman.model.maze.Maze;
import pacman.model.maze.MazeCreator;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exercises the power-pellet "special ability": eating one should frighten
 * every ghost (they flee and become vulnerable) for a limited time, and
 * Pac-Man eating a frightened ghost should score points and send it back to
 * its start, rather than costing Pac-Man a life.
 */
class FrightenedModeTest {

    // A tiny, self-contained map: Pac-Man's corridor (with a regular pellet and
    // a power pellet) is fully walled off from the ghost's own boxed-in cell,
    // so the ghost can never wander into Pac-Man and trigger a collision the
    // test isn't exercising (that's covered by handleGhostEaten() directly).
    private static final List<String> TEST_MAP = Arrays.asList(
            "111111111",
            "1p0708001",
            "111111111",
            "1011g1101",
            "111111111"
    );

    private static final Subject NOOP_SUBJECT = new Subject() {
        @Override
        public void addObserver(Observer observer) {
        }

        @Override
        public void removeObserver(Observer observer) {
        }

        @Override
        public void notifyObservers() {
        }
    };

    private Level level;
    private Ghost ghost;
    private Pellet powerPellet;

    @BeforeAll
    static void initJavaFxToolkit() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException alreadyStarted) {
            latch.countDown();
        }
        latch.await();
    }

    @BeforeEach
    void setUp() {
        Maze.getInstance().clear();
        Maze maze = new MazeCreator(TEST_MAP).createMaze();

        JSONObject levelConfig = levelConfig();
        this.level = new LevelImpl(levelConfig, maze, 3, NOOP_SUBJECT);

        this.ghost = (Ghost) maze.getGhosts().get(0);
        this.powerPellet = findPelletAt(maze, new Vector2D(5 * MazeCreator.RESIZING_FACTOR, MazeCreator.RESIZING_FACTOR));
    }

    @Test
    void eatingPowerPellet_frightensAllGhosts() {
        assertEquals(GhostMode.SCATTER, ghost.getGhostMode(), "ghost should start in its configured default mode");

        level.collect(powerPellet);

        assertEquals(GhostMode.FRIGHTENED, ghost.getGhostMode(),
                "eating a power pellet should frighten every ghost");
    }

    @Test
    void eatingPowerPellet_awardsItsPoints() {
        int scoreBefore = level.getScore();

        level.collect(powerPellet);

        assertEquals(scoreBefore + powerPellet.getPoints(), level.getScore(),
                "power pellet's points should still be added to the score, same as a regular pellet");
    }

    @Test
    void frightenedModeExpires_afterItsDuration() {
        level.collect(powerPellet);
        assertEquals(GhostMode.FRIGHTENED, ghost.getGhostMode());

        // Tick well past the frightened duration; the ghost should return to
        // its normal (non-frightened) mode on its own.
        for (int i = 0; i < 400; i++) {
            level.tick();
        }

        assertNotEquals(GhostMode.FRIGHTENED, ghost.getGhostMode(),
                "frightened mode should expire on its own after its duration");
    }

    @Test
    void eatingFrightenedGhost_scoresPointsAndSendsItHome_insteadOfCostingALife() {
        level.collect(powerPellet);
        assertEquals(GhostMode.FRIGHTENED, ghost.getGhostMode());

        int scoreBefore = level.getScore();
        int livesBefore = level.getNumLives();
        Vector2D startingPosition = ghost.getPosition();

        // Move the ghost away first so we can tell handleGhostEaten() really
        // reset its position, rather than it coincidentally never having moved.
        ghost.setPosition(new Vector2D(startingPosition.getX() + 32, startingPosition.getY()));

        level.handleGhostEaten(ghost);

        assertEquals(scoreBefore + 200, level.getScore(), "eating a frightened ghost should award bonus points");
        assertEquals(livesBefore, level.getNumLives(), "eating a frightened ghost must not cost Pac-Man a life");
        assertEquals(startingPosition.getX(), ghost.getPosition().getX(), 0.001,
                "eaten ghost should be sent back to its starting X position");
        assertEquals(startingPosition.getY(), ghost.getPosition().getY(), 0.001,
                "eaten ghost should be sent back to its starting Y position");
        assertNotEquals(GhostMode.FRIGHTENED, ghost.getGhostMode(), "eaten ghost should no longer be frightened");
    }

    private static Pellet findPelletAt(Maze maze, Vector2D position) {
        for (Renderable renderable : maze.getPellets()) {
            if (renderable instanceof Pellet pellet
                    && pellet.getPosition().getX() == position.getX()
                    && pellet.getPosition().getY() == position.getY()) {
                return pellet;
            }
        }
        throw new AssertionError("expected a pellet at " + position);
    }

    private static JSONObject levelConfig() {
        JSONObject ghostSpeed = new JSONObject();
        ghostSpeed.put("chase", 1.0);
        ghostSpeed.put("scatter", 1.0);
        ghostSpeed.put("frightened", 0.5);

        JSONObject modeLengths = new JSONObject();
        modeLengths.put("chase", 200L);
        modeLengths.put("scatter", 200L);

        JSONObject config = new JSONObject();
        config.put("levelNo", 1L);
        config.put("pacmanSpeed", 2.0);
        config.put("ghostSpeed", ghostSpeed);
        config.put("modeLengths", modeLengths);
        return config;
    }
}
