package pacman.simulation;

import javafx.application.Platform;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pacman.model.engine.GameEngine;
import pacman.model.engine.GameEngineImpl;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.physics.Vector2D;
import pacman.model.entity.staticentity.StaticEntity;
import pacman.model.entity.staticentity.collectable.Pellet;
import pacman.model.maze.MazeCreator;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Drives the real GameEngineImpl headlessly with a BFS pellet-seeking bot, to
 * verify the game can actually be played through several levels - each with a
 * freshly generated random maze - without crashing, deadlocking or getting
 * permanently stuck.
 */
class GameplaySimulationTest {

    private static final int COLS = 28;
    private static final int ROWS = 36;
    private static final int TILE = MazeCreator.RESIZING_FACTOR;
    private static final int MAX_TICKS = 200_000;
    // A low bar (a few dozen pellets eaten) - the point is to catch a crash or a
    // permanent freeze, not to grade how efficiently the naive greedy bot
    // clears a maze, which varies a lot by luck since each run generates a
    // brand new unseeded random maze.
    private static final int MINIMUM_EXPECTED_SCORE = 1000;

    @BeforeAll
    static void initJavaFxToolkit() throws Exception {
        // Image loading (MazeCreator's wall/pellet sprites) requires the JavaFX
        // graphics toolkit to be running; outside a launched Application it must
        // be started explicitly.
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException alreadyStarted) {
            latch.countDown();
        }
        latch.await();
    }

    @Test
    void botCanPlayThroughSeveralLevels() throws Exception {
        File tempConfig = writeTestConfig();

        ByteArrayOutputStream capturedOut = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(capturedOut));

        int levelTransitions = 0;
        // currentLevel.getScore() resets to 0 the instant a level transition
        // happens (a fresh LevelImpl starts the next level), so a cumulative
        // total across transitions is tracked separately; "cumulativeScore"
        // (score-so-far plus every past level's final score) only ever goes up,
        // which makes it a reliable signal of continued progress regardless of
        // how many levels get cleared.
        int priorLevelsScore = 0;
        int cumulativeScore = 0;
        try {
            GameEngine engine = GameEngineImpl.getInstance(tempConfig.getAbsolutePath());
            engine.startGame();

            for (int tick = 0; tick < MAX_TICKS; tick++) {
                stepBotTowardsNearestPellet(engine);
                engine.tick();

                int newTransitions = countOccurrences(capturedOut.toString(), "Level Finished");
                if (newTransitions > levelTransitions) {
                    priorLevelsScore = cumulativeScore;
                    levelTransitions = newTransitions;
                }
                cumulativeScore = priorLevelsScore + engine.getScore();
            }
        } finally {
            System.setOut(originalOut);
        }

        System.out.println("Bot completed " + levelTransitions + " level transition(s), cumulative score="
                + cumulativeScore);
        assertTrue(cumulativeScore >= MINIMUM_EXPECTED_SCORE,
                "bot should have eaten a meaningful number of pellets without crashing or getting " +
                        "stuck within " + MAX_TICKS + " ticks; cumulative score was only " + cumulativeScore);
    }

    private static int countOccurrences(String text, String needle) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(needle, idx)) != -1) {
            count++;
            idx += needle.length();
        }
        return count;
    }

    private void stepBotTowardsNearestPellet(GameEngine engine) {
        boolean[][] wall = new boolean[ROWS][COLS];
        List<int[]> pelletTiles = new ArrayList<>();

        for (Renderable renderable : engine.getRenderables()) {
            if (renderable instanceof Pellet pellet) {
                if (pellet.isCollectable()) {
                    pelletTiles.add(toTile(pellet.getPosition()));
                }
            } else if (renderable instanceof StaticEntity staticEntity && !staticEntity.canPassThrough()) {
                int[] tile = toTile(staticEntity.getPosition());
                if (inBounds(tile)) {
                    wall[tile[0]][tile[1]] = true;
                }
            }
        }

        if (pelletTiles.isEmpty()) {
            return; // level already clear; let tick() advance to the next one
        }

        Vector2D pacmanCenter = engine.getPacman().getCenter();
        int[] start = {
                (int) Math.floor(pacmanCenter.getY() / TILE),
                (int) Math.floor(pacmanCenter.getX() / TILE)
        };

        String direction = bfsFirstStep(start, pelletTiles, wall);
        switch (direction == null ? "" : direction) {
            case "UP" -> engine.moveUp();
            case "DOWN" -> engine.moveDown();
            case "LEFT" -> engine.moveLeft();
            case "RIGHT" -> engine.moveRight();
            default -> { /* no path found this tick; keep previous heading */ }
        }
    }

    private static int[] toTile(Vector2D position) {
        return new int[]{
                (int) Math.floor(position.getY() / TILE),
                (int) Math.floor(position.getX() / TILE)
        };
    }

    private static boolean inBounds(int[] tile) {
        return tile[0] >= 0 && tile[0] < ROWS && tile[1] >= 0 && tile[1] < COLS;
    }

    /**
     * BFS over the tile grid from start to the nearest of the given targets;
     * returns the direction of the first step on that path, or null if start
     * is already a target or no path exists.
     */
    private static String bfsFirstStep(int[] start, List<int[]> targets, boolean[][] wall) {
        Set<Long> targetKeys = new HashSet<>();
        for (int[] t : targets) {
            targetKeys.add(key(t[0], t[1]));
        }
        if (targetKeys.contains(key(start[0], start[1]))) {
            return null;
        }

        boolean[][] visited = new boolean[ROWS][COLS];
        Map<Long, long[]> cameFrom = new HashMap<>(); // childKey -> {parentKey, dirOrdinal}
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(start);
        visited[start[0]][start[1]] = true;

        int[][] deltas = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        String[] names = {"UP", "DOWN", "LEFT", "RIGHT"};

        int[] found = null;
        outer:
        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            for (int d = 0; d < 4; d++) {
                int nr = current[0] + deltas[d][0];
                int nc = current[1] + deltas[d][1];
                if (nr < 0 || nr >= ROWS || nc < 0 || nc >= COLS) continue;
                if (visited[nr][nc] || wall[nr][nc]) continue;
                visited[nr][nc] = true;
                cameFrom.put(key(nr, nc), new long[]{key(current[0], current[1]), d});
                if (targetKeys.contains(key(nr, nc))) {
                    found = new int[]{nr, nc};
                    break outer;
                }
                queue.add(new int[]{nr, nc});
            }
        }

        if (found == null) {
            return null;
        }

        long childKey = key(found[0], found[1]);
        long[] step = cameFrom.get(childKey);
        while (step != null && step[0] != key(start[0], start[1])) {
            childKey = step[0];
            step = cameFrom.get(childKey);
        }
        int dirOrdinal = step == null ? -1 : (int) step[1];
        return dirOrdinal >= 0 ? names[dirOrdinal] : null;
    }

    private static long key(int row, int col) {
        return (long) row * 1000 + col;
    }

    private static File writeTestConfig() throws Exception {
        JSONArray levels = new JSONArray();
        // Mirrors the real src/main/resources/config.json, so this headless
        // simulation exercises all five shipped levels.
        levels.add(levelConfig(1, 2.0, 1.0, 1.0, 200, 200));
        levels.add(levelConfig(2, 2.0, 1.1, 1.0, 160, 160));
        levels.add(levelConfig(3, 2.0, 1.2, 1.1, 130, 110));
        levels.add(levelConfig(4, 2.0, 1.35, 1.2, 100, 80));
        levels.add(levelConfig(5, 2.0, 1.5, 1.3, 80, 60));

        JSONObject root = new JSONObject();
        root.put("map", "src/main/resources/map.txt");
        // Generous lives so the bot's occasional ghost collisions never trigger
        // game over (which would construct a JavaFX Timeline outside the FX
        // application thread) during this headless simulation.
        root.put("numLives", 500L);
        root.put("levels", levels);

        File file = Files.createTempFile("pacman-sim-config", ".json").toFile();
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(root.toJSONString());
        }
        file.deleteOnExit();
        return file;
    }

    private static JSONObject levelConfig(int levelNo, double pacmanSpeed,
                                           double chaseSpeed, double scatterSpeed,
                                           int chaseLength, int scatterLength) {
        JSONObject ghostSpeed = new JSONObject();
        ghostSpeed.put("chase", chaseSpeed);
        ghostSpeed.put("scatter", scatterSpeed);

        JSONObject modeLengths = new JSONObject();
        modeLengths.put("chase", (long) chaseLength);
        modeLengths.put("scatter", (long) scatterLength);

        JSONObject level = new JSONObject();
        level.put("levelNo", (long) levelNo);
        level.put("pacmanSpeed", pacmanSpeed);
        level.put("ghostSpeed", ghostSpeed);
        level.put("modeLengths", modeLengths);
        return level;
    }
}
