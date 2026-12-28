package pacman.model.maze;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MazeGeneratorTest {

    private static final Set<Character> WALL_CHARS = Set.of('1', '2', '3', '4', '5', '6');
    // '0' (empty) deliberately excluded: after generation it only appears in the
    // blank background margin rows outside the maze border, same as the static
    // map files - those rows are never meant to be reachable from inside the maze.
    private static final Set<Character> PASSABLE_CHARS = Set.of('7', '8', 'p', 'g');

    @ParameterizedTest
    @ValueSource(longs = {1L, 2L, 42L, 100L, 999L, 12345L, 777L, 2024L})
    void generatedMaze_hasCorrectDimensions(long seed) {
        List<String> grid = new MazeGenerator(seed).generate();

        assertEquals(MazeGenerator.ROWS, grid.size());
        for (String row : grid) {
            assertEquals(MazeGenerator.COLS, row.length());
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, 2L, 42L, 100L, 999L, 12345L, 777L, 2024L})
    void generatedMaze_isFullyEnclosedByWalls(long seed) {
        List<String> grid = new MazeGenerator(seed).generate();

        for (int col = 0; col < MazeGenerator.COLS; col++) {
            assertTrue(WALL_CHARS.contains(grid.get(3).charAt(col)),
                    "top border must be a wall at col " + col);
            assertTrue(WALL_CHARS.contains(grid.get(33).charAt(col)),
                    "bottom border must be a wall at col " + col);
        }
        for (int row = 3; row <= 33; row++) {
            assertTrue(WALL_CHARS.contains(grid.get(row).charAt(0)),
                    "left border must be a wall at row " + row);
            assertTrue(WALL_CHARS.contains(grid.get(row).charAt(27)),
                    "right border must be a wall at row " + row);
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, 2L, 42L, 100L, 999L, 12345L, 777L, 2024L})
    void generatedMaze_hasExactlyOnePacmanAndFourGhosts(long seed) {
        List<String> grid = new MazeGenerator(seed).generate();

        int pacmanCount = 0;
        int ghostCount = 0;
        for (String row : grid) {
            for (char c : row.toCharArray()) {
                if (c == 'p') pacmanCount++;
                if (c == 'g') ghostCount++;
            }
        }

        assertEquals(1, pacmanCount, "there must be exactly one Pac-Man start");
        assertEquals(4, ghostCount, "there must be exactly four ghost starts");
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, 2L, 42L, 100L, 999L, 12345L, 777L, 2024L})
    void generatedMaze_isFullyConnected(long seed) {
        List<String> grid = new MazeGenerator(seed).generate();
        char[][] cells = new char[grid.size()][];
        for (int i = 0; i < grid.size(); i++) {
            cells[i] = grid.get(i).toCharArray();
        }

        int[] start = null;
        int totalPassable = 0;
        for (int row = 0; row < cells.length; row++) {
            for (int col = 0; col < cells[row].length; col++) {
                if (PASSABLE_CHARS.contains(cells[row][col])) {
                    totalPassable++;
                    if (cells[row][col] == 'p') {
                        start = new int[]{row, col};
                    }
                }
            }
        }
        assertNotNull(start, "must have found Pac-Man's start as the BFS origin");

        boolean[][] visited = new boolean[cells.length][cells[0].length];
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(start);
        visited[start[0]][start[1]] = true;
        int reached = 0;
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            reached++;
            for (int[] d : directions) {
                int nr = current[0] + d[0];
                int nc = current[1] + d[1];
                if (nr < 0 || nr >= cells.length || nc < 0 || nc >= cells[nr].length) {
                    continue;
                }
                if (visited[nr][nc] || !PASSABLE_CHARS.contains(cells[nr][nc])) {
                    continue;
                }
                visited[nr][nc] = true;
                queue.add(new int[]{nr, nc});
            }
        }

        assertEquals(totalPassable, reached,
                "every open cell (pellet/Pac-Man/ghost) must be reachable from Pac-Man's start");
    }

    @Test
    void sameSeed_producesSameMaze() {
        List<String> gridA = new MazeGenerator(2468L).generate();
        List<String> gridB = new MazeGenerator(2468L).generate();

        assertEquals(gridA, gridB, "generation must be deterministic for a given seed");
    }

    @Test
    void differentSeeds_produceDifferentMazes() {
        List<String> gridA = new MazeGenerator(1L).generate();
        List<String> gridB = new MazeGenerator(2L).generate();

        assertNotEquals(gridA, gridB, "different seeds should (almost always) produce different layouts");
    }
}
