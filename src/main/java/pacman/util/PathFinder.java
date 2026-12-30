package pacman.util;

import pacman.model.entity.dynamic.physics.Vector2D;
import pacman.model.maze.Maze;
import pacman.model.maze.MazeCreator;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

/**
 * Estimates the distance, through the maze's open tiles, from one point to
 * another.
 *
 * Ghosts used to compare candidate moves by straight-line distance alone,
 * which has no notion of walls: a dead-end or small loop can be
 * geometrically closer to a ghost's target than the tile that actually
 * leads toward it, so a ghost would walk into the dead end, hit the wall,
 * reverse, and repeat - bouncing for a long time before the small per-move
 * chance of a random turn happened to send it the right way. Breadth-first
 * search over the tile grid gives the true shortest route instead, so a
 * ghost always picks the direction that actually gets it there.
 */
public final class PathFinder {

    private static final int[][] NEIGHBOUR_DELTAS = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};

    // Hard safety cap on tiles explored. Guards against the unlikely case of
    // a genuinely unreachable (but in-bounds and open) tile, e.g. a maze
    // generation bug - BFS would otherwise exhaust every open tile in the
    // maze before giving up, which is still bounded but needlessly slow.
    private static final int MAX_TILES_EXPLORED = 4000;

    private PathFinder() {
    }

    /**
     * The nearest open, in-bounds tile to {@code target} - {@code target}
     * itself if it's already one.
     *
     * A ghost's computed target (e.g. Pinky's "ahead of Pac-Man" or Inky's
     * reflection off Blinky) can land outside the maze or inside a wall, by
     * design - it's an aiming point, not always a literal destination.
     * Resolving it to a single real tile up front, rather than letting each
     * candidate direction separately approximate "closest reachable point"
     * during its own search, keeps every direction being compared against
     * the same destination - otherwise two directions can each converge on
     * a different stand-in tile and tie/alternate forever, which showed up
     * as ghosts (Pinky especially) pacing back and forth instead of
     * closing in.
     */
    public static Vector2D resolveReachableTarget(Vector2D target) {
        if (target == null) {
            // Frightened mode's target is Pac-Man's position, which is null
            // until the first tick reports it - leave it null rather than
            // invent a destination.
            return null;
        }

        Maze maze = Maze.getInstance();
        int targetX = toTile(target.getX());
        int targetY = toTile(target.getY());

        if (maze.isOpen(targetX, targetY)) {
            return target;
        }

        int width = maze.getWidthTiles();
        int height = maze.getHeightTiles();
        if (width <= 0 || height <= 0) {
            return target;
        }

        Vector2D nearest = target;
        double bestDistance = Double.MAX_VALUE;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (!maze.isOpen(x, y)) {
                    continue;
                }
                Vector2D tileCenter = tileCenter(x, y);
                double distance = Vector2D.calculateEuclideanDistance(tileCenter, target);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    nearest = tileCenter;
                }
            }
        }
        return nearest;
    }

    /**
     * Shortest path distance, in the same pixel units as
     * {@link Vector2D#calculateEuclideanDistance}, from {@code from} to
     * {@code to}, routed through the maze's open tiles. {@code to} should
     * already be a reachable tile - see {@link #resolveReachableTarget}.
     */
    public static double tileDistance(Vector2D from, Vector2D to) {
        Maze maze = Maze.getInstance();
        int startX = toTile(from.getX());
        int startY = toTile(from.getY());
        int targetX = toTile(to.getX());
        int targetY = toTile(to.getY());

        if (startX == targetX && startY == targetY) {
            return 0;
        }

        Set<Long> visited = new HashSet<>();
        Queue<int[]> queue = new ArrayDeque<>();
        visited.add(key(startX, startY));
        queue.add(new int[]{startX, startY, 0});

        while (!queue.isEmpty() && visited.size() < MAX_TILES_EXPLORED) {
            int[] current = queue.poll();
            int x = current[0];
            int y = current[1];
            int steps = current[2];

            for (int[] delta : NEIGHBOUR_DELTAS) {
                int nx = x + delta[0];
                int ny = y + delta[1];
                if (nx == targetX && ny == targetY) {
                    // BFS already guarantees this is the shortest possible path.
                    return (steps + 1) * (double) MazeCreator.RESIZING_FACTOR;
                }
                long nKey = key(nx, ny);
                if (visited.contains(nKey) || !maze.isOpen(nx, ny)) {
                    continue;
                }
                visited.add(nKey);
                queue.add(new int[]{nx, ny, steps + 1});
            }
        }

        // Unreachable (shouldn't happen in a connected maze): treat as
        // arbitrarily far rather than breaking the comparison.
        return Double.MAX_VALUE;
    }

    private static Vector2D tileCenter(int tileX, int tileY) {
        return new Vector2D(
                tileX * MazeCreator.RESIZING_FACTOR + MazeCreator.RESIZING_FACTOR / 2.0,
                tileY * MazeCreator.RESIZING_FACTOR + MazeCreator.RESIZING_FACTOR / 2.0);
    }

    private static int toTile(double coordinate) {
        return (int) Math.floor(coordinate / MazeCreator.RESIZING_FACTOR);
    }

    private static long key(int x, int y) {
        return (((long) x) << 32) ^ (y & 0xffffffffL);
    }
}
