package pacman.model.maze;

import java.util.*;

/**
 * Generates a random, fully-connected Pac-Man style maze using the same
 * character grid format as the static map files (see MazeCreator):
 *   0 empty, 1/2 straight walls, 3-6 corner walls, 7 pellet, p Pac-Man, g ghost.
 * <p>
 * The grid is always {@value #ROWS} rows by {@value #COLS} columns, matching
 * the game window's fixed 448x576 size (16px tiles).
 */
public class MazeGenerator {

    public static final int ROWS = 36;
    public static final int COLS = 28;

    private static final int BORDER_TOP = 3;
    private static final int BORDER_BOTTOM = 33;
    private static final int BORDER_LEFT = 0;
    private static final int BORDER_RIGHT = 27;

    private static final int INNER_ROW_START = 4;
    private static final int INNER_ROW_END = 32; // inclusive
    private static final int INNER_COL_START = 1;
    private static final int INNER_COL_END = 26; // inclusive (col 26 is a permanent filler wall)

    private static final int N_CELLS_Y = (INNER_ROW_END - INNER_ROW_START) / 2 + 1;     // 15
    private static final int N_CELLS_X = (INNER_COL_END - INNER_COL_START + 1) / 2;     // 13 (col INNER_COL_END itself is the filler wall)

    private static final double EXTRA_CONNECTION_CHANCE = 0.18;
    private static final int NUM_GHOSTS = 4;
    private static final int MIN_GHOST_PACMAN_DISTANCE = 6;
    private static final int MIN_GHOST_SPACING = 2;
    private static final int NUM_POWER_PELLETS = 4;
    private static final int MIN_POWER_PELLET_SPACING = 4;

    private static final char WALL = '#';
    private static final char OPEN = '0';

    private final Random random;
    private char[][] grid;
    private boolean[][] visitedCell;

    public MazeGenerator() {
        this(new Random());
    }

    public MazeGenerator(long seed) {
        this(new Random(seed));
    }

    public MazeGenerator(Random random) {
        this.random = random;
    }

    /**
     * @return {@value #ROWS} grid lines, each {@value #COLS} characters, ready to be
     * parsed by {@link MazeCreator}.
     */
    public List<String> generate() {
        grid = new char[ROWS][COLS];
        for (char[] row : grid) {
            Arrays.fill(row, OPEN);
        }

        carveBorder();
        carveInterior();
        openExtraConnections();
        placePelletsAndEntities();
        autotileWalls();

        List<String> lines = new ArrayList<>(ROWS);
        for (char[] row : grid) {
            lines.add(new String(row));
        }
        return lines;
    }

    private void carveBorder() {
        for (int col = BORDER_LEFT; col <= BORDER_RIGHT; col++) {
            grid[BORDER_TOP][col] = WALL;
            grid[BORDER_BOTTOM][col] = WALL;
        }
        for (int row = BORDER_TOP; row <= BORDER_BOTTOM; row++) {
            grid[row][BORDER_LEFT] = WALL;
            grid[row][BORDER_RIGHT] = WALL;
        }
        // Permanent filler column: INNER_COL_END (26 cols don't evenly split into cells).
        for (int row = INNER_ROW_START; row <= INNER_ROW_END; row++) {
            grid[row][INNER_COL_END] = WALL;
        }
    }

    private int cellCharRow(int cellY) {
        return INNER_ROW_START + 2 * cellY;
    }

    private int cellCharCol(int cellX) {
        return INNER_COL_START + 2 * cellX;
    }

    /**
     * Randomised depth-first "recursive backtracker": carves a spanning tree over
     * the cell grid, guaranteeing every cell is reachable from every other cell.
     */
    private void carveInterior() {
        visitedCell = new boolean[N_CELLS_Y][N_CELLS_X];

        // Every interior position (including the "diagonal" gaps that are
        // neither a cell nor a slot directly between two cells) starts as a
        // wall; only real cell positions, and passages carved between them,
        // are ever opened up.
        for (int row = INNER_ROW_START; row <= INNER_ROW_END; row++) {
            for (int col = INNER_COL_START; col < INNER_COL_END; col++) {
                grid[row][col] = WALL;
            }
        }
        for (int y = 0; y < N_CELLS_Y; y++) {
            for (int x = 0; x < N_CELLS_X; x++) {
                grid[cellCharRow(y)][cellCharCol(x)] = OPEN;
            }
        }

        Deque<int[]> stack = new ArrayDeque<>();
        int startY = random.nextInt(N_CELLS_Y);
        int startX = random.nextInt(N_CELLS_X);
        visitedCell[startY][startX] = true;
        stack.push(new int[]{startY, startX});

        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        while (!stack.isEmpty()) {
            int[] current = stack.peek();
            int cy = current[0];
            int cx = current[1];

            List<int[]> unvisitedNeighbours = new ArrayList<>();
            for (int[] d : directions) {
                int ny = cy + d[0];
                int nx = cx + d[1];
                if (ny >= 0 && ny < N_CELLS_Y && nx >= 0 && nx < N_CELLS_X && !visitedCell[ny][nx]) {
                    unvisitedNeighbours.add(new int[]{ny, nx});
                }
            }

            if (unvisitedNeighbours.isEmpty()) {
                stack.pop();
                continue;
            }

            int[] next = unvisitedNeighbours.get(random.nextInt(unvisitedNeighbours.size()));
            carvePassage(cy, cx, next[0], next[1]);
            visitedCell[next[0]][next[1]] = true;
            stack.push(next);
        }
    }

    private void carvePassage(int y1, int x1, int y2, int x2) {
        int wallRow = cellCharRow(y1) + (y2 - y1);
        int wallCol = cellCharCol(x1) + (x2 - x1);
        grid[wallRow][wallCol] = OPEN;
    }

    /**
     * A perfect maze (spanning tree) has exactly one path between any two points,
     * which makes for a lot of dead ends. Knock down a random subset of the
     * remaining inner walls to add loops, closer to classic Pac-Man layouts.
     */
    private void openExtraConnections() {
        for (int y = 0; y < N_CELLS_Y; y++) {
            for (int x = 0; x < N_CELLS_X - 1; x++) {
                int wallRow = cellCharRow(y);
                int wallCol = cellCharCol(x) + 1;
                if (grid[wallRow][wallCol] == WALL && random.nextDouble() < EXTRA_CONNECTION_CHANCE) {
                    grid[wallRow][wallCol] = OPEN;
                }
            }
        }
        for (int y = 0; y < N_CELLS_Y - 1; y++) {
            for (int x = 0; x < N_CELLS_X; x++) {
                int wallRow = cellCharRow(y) + 1;
                int wallCol = cellCharCol(x);
                if (grid[wallRow][wallCol] == WALL && random.nextDouble() < EXTRA_CONNECTION_CHANCE) {
                    grid[wallRow][wallCol] = OPEN;
                }
            }
        }
    }

    private void placePelletsAndEntities() {
        List<int[]> openCells = new ArrayList<>();
        for (int row = INNER_ROW_START; row <= INNER_ROW_END; row++) {
            for (int col = INNER_COL_START; col <= INNER_COL_END; col++) {
                if (grid[row][col] == OPEN) {
                    openCells.add(new int[]{row, col});
                    grid[row][col] = '7';
                }
            }
        }

        int[] pacmanCell = choosePacmanCell(openCells);
        grid[pacmanCell[0]][pacmanCell[1]] = 'p';

        List<int[]> ghostCells = chooseGhostCells(openCells, pacmanCell);
        for (int[] ghostCell : ghostCells) {
            grid[ghostCell[0]][ghostCell[1]] = 'g';
        }

        for (int[] powerPelletCell : choosePowerPelletCells(openCells, pacmanCell, ghostCells)) {
            grid[powerPelletCell[0]][powerPelletCell[1]] = '8';
        }
    }

    /**
     * Picks a handful of pellets, spread away from each other and from
     * Pac-Man's start, to upgrade into power pellets (classic Pac-Man mazes
     * put one in each corner).
     */
    private List<int[]> choosePowerPelletCells(List<int[]> openCells, int[] pacmanCell, List<int[]> ghostCells) {
        List<int[]> candidates = new ArrayList<>();
        for (int[] cell : openCells) {
            if (isSameCell(cell, pacmanCell)) {
                continue;
            }
            boolean isGhostCell = false;
            for (int[] ghostCell : ghostCells) {
                if (isSameCell(cell, ghostCell)) {
                    isGhostCell = true;
                    break;
                }
            }
            if (!isGhostCell) {
                candidates.add(cell);
            }
        }

        // Farthest from Pac-Man first, so power pellets tend to land away from
        // the player's starting corner, similar to classic layouts.
        candidates.sort(Comparator.comparingInt((int[] cell) ->
                manhattanDistance(cell, pacmanCell)).reversed());

        List<int[]> chosen = new ArrayList<>();
        for (int[] cell : candidates) {
            if (chosen.size() >= NUM_POWER_PELLETS) {
                break;
            }
            boolean tooCloseToChosen = false;
            for (int[] c : chosen) {
                if (manhattanDistance(c, cell) < MIN_POWER_PELLET_SPACING) {
                    tooCloseToChosen = true;
                    break;
                }
            }
            if (!tooCloseToChosen) {
                chosen.add(cell);
            }
        }
        return chosen;
    }

    private int[] choosePacmanCell(List<int[]> openCells) {
        int midRow = (INNER_ROW_START + INNER_ROW_END) / 2;
        List<int[]> lowerHalf = new ArrayList<>();
        for (int[] cell : openCells) {
            if (cell[0] >= midRow) {
                lowerHalf.add(cell);
            }
        }
        List<int[]> candidates = lowerHalf.isEmpty() ? openCells : lowerHalf;
        return candidates.get(random.nextInt(candidates.size()));
    }

    private List<int[]> chooseGhostCells(List<int[]> openCells, int[] pacmanCell) {
        int centerRow = (INNER_ROW_START + INNER_ROW_END) / 2;
        int centerCol = (INNER_COL_START + INNER_COL_END) / 2;

        List<int[]> candidates = new ArrayList<>();
        for (int[] cell : openCells) {
            if (isSameCell(cell, pacmanCell)) {
                continue;
            }
            if (manhattanDistance(cell, pacmanCell) < MIN_GHOST_PACMAN_DISTANCE) {
                continue;
            }
            candidates.add(cell);
        }
        if (candidates.isEmpty()) {
            for (int[] cell : openCells) {
                if (!isSameCell(cell, pacmanCell)) {
                    candidates.add(cell);
                }
            }
        }

        candidates.sort(Comparator.comparingInt(cell ->
                Math.abs(cell[0] - centerRow) + Math.abs(cell[1] - centerCol)));

        List<int[]> chosen = new ArrayList<>();
        for (int[] cell : candidates) {
            if (chosen.size() >= NUM_GHOSTS) {
                break;
            }
            boolean tooCloseToChosen = false;
            for (int[] c : chosen) {
                if (manhattanDistance(c, cell) < MIN_GHOST_SPACING) {
                    tooCloseToChosen = true;
                    break;
                }
            }
            if (!tooCloseToChosen) {
                chosen.add(cell);
            }
        }
        for (int[] cell : candidates) {
            if (chosen.size() >= NUM_GHOSTS) {
                break;
            }
            boolean alreadyChosen = false;
            for (int[] c : chosen) {
                if (isSameCell(c, cell)) {
                    alreadyChosen = true;
                    break;
                }
            }
            if (!alreadyChosen) {
                chosen.add(cell);
            }
        }
        return chosen;
    }

    private static boolean isSameCell(int[] a, int[] b) {
        return a[0] == b[0] && a[1] == b[1];
    }

    private static int manhattanDistance(int[] a, int[] b) {
        return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]);
    }

    /**
     * Replaces every raw wall marker with the correct straight/corner wall code,
     * based on which of its orthogonal neighbours are also walls.
     */
    private void autotileWalls() {
        boolean[][] wallMask = new boolean[ROWS][COLS];
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                wallMask[row][col] = grid[row][col] == WALL;
            }
        }

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                if (!wallMask[row][col]) {
                    continue;
                }
                boolean up = row > 0 && wallMask[row - 1][col];
                boolean down = row < ROWS - 1 && wallMask[row + 1][col];
                boolean left = col > 0 && wallMask[row][col - 1];
                boolean right = col < COLS - 1 && wallMask[row][col + 1];
                grid[row][col] = classify(up, down, left, right);
            }
        }
    }

    private static char classify(boolean up, boolean down, boolean left, boolean right) {
        // A wall continuing both up and down (e.g. the border column, which also
        // has a wall immediately to its left from the permanent filler column)
        // should always render as a straight vertical piece, even at this kind
        // of three-way junction; otherwise it falls through to the generic
        // fallback below and renders as a horizontal dash poking out sideways.
        if (up && down) {
            return '2';
        }
        if (left && right) {
            return '1';
        }
        if (up && left && !down && !right) {
            return '3';
        }
        if (up && right && !down && !left) {
            return '4';
        }
        if (down && left && !up && !right) {
            return '5';
        }
        if (down && right && !up && !left) {
            return '6';
        }
        // Junctions (3-4 neighbours) and isolated/dead-end wall cells: fall back to
        // whichever straight piece fits; purely cosmetic, collision is unaffected.
        if (left || right) {
            return '1';
        }
        return '2';
    }
}
