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

    // Hard safety cap on tiles explored. Tiles outside the generated maze
    // are never recorded as walls (isOpen() has nothing to say no with), so
    // if a target lands outside the maze's bounds the search would otherwise
    // keep expanding into that unbounded exterior forever - this guarantees
    // termination regardless, while comfortably exceeding any real maze's
    // actual open-tile count.
    private static final int MAX_TILES_EXPLORED = 4000;

    private PathFinder() {
    }

    /**
     * Shortest path distance, in the same pixel units as
     * {@link Vector2D#calculateEuclideanDistance}, from {@code from} to
     * {@code to}, routed through the maze's open tiles.
     *
     * A ghost's computed target (e.g. Pinky's "ahead of Pac-Man" or Inky's
     * reflection off Blinky) can land outside the maze or inside a wall, by
     * design - it's an aiming point, not always a literal destination. In
     * that case this returns the shortest path to the open tile nearest
     * that target, plus the remaining straight-line gap, so such targets
     * still steer the ghost sensibly instead of breaking the comparison.
     */
    public static double tileDistance(Vector2D from, Vector2D to) {
        Maze maze = Maze.getInstance();
        int startX = toTile(from.getX());
        int startY = toTile(from.getY());

        Set<Long> visited = new HashSet<>();
        Queue<int[]> queue = new ArrayDeque<>();
        visited.add(key(startX, startY));
        queue.add(new int[]{startX, startY, 0});

        double best = tileEstimate(startX, startY, 0, to);
        int targetX = toTile(to.getX());
        int targetY = toTile(to.getY());

        while (!queue.isEmpty() && visited.size() < MAX_TILES_EXPLORED) {
            int[] current = queue.poll();
            int x = current[0];
            int y = current[1];
            int steps = current[2];

            if (x == targetX && y == targetY) {
                // Exact target tile reached: BFS already guarantees this is
                // the shortest possible path, so no later tile can beat it.
                return steps * (double) MazeCreator.RESIZING_FACTOR;
            }

            for (int[] delta : NEIGHBOUR_DELTAS) {
                int nx = x + delta[0];
                int ny = y + delta[1];
                long nKey = key(nx, ny);
                if (visited.contains(nKey) || !maze.isOpen(nx, ny)) {
                    continue;
                }
                visited.add(nKey);
                int nSteps = steps + 1;
                queue.add(new int[]{nx, ny, nSteps});
                best = Math.min(best, tileEstimate(nx, ny, nSteps, to));
            }
        }

        return best;
    }

    private static double tileEstimate(int tileX, int tileY, int stepsFromStart, Vector2D target) {
        double pathDistance = stepsFromStart * (double) MazeCreator.RESIZING_FACTOR;
        Vector2D tileCenter = new Vector2D(
                tileX * MazeCreator.RESIZING_FACTOR + MazeCreator.RESIZING_FACTOR / 2.0,
                tileY * MazeCreator.RESIZING_FACTOR + MazeCreator.RESIZING_FACTOR / 2.0);
        return pathDistance + Vector2D.calculateEuclideanDistance(tileCenter, target);
    }

    private static int toTile(double coordinate) {
        return (int) Math.floor(coordinate / MazeCreator.RESIZING_FACTOR);
    }

    private static long key(int x, int y) {
        return (((long) x) << 32) ^ (y & 0xffffffffL);
    }
}
