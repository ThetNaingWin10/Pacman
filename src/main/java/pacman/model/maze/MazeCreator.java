package pacman.model.maze;

import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import pacman.Factory.*;
import pacman.util.ImageTint;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.ghost.GhostMode;
import pacman.model.entity.dynamic.ghost.GhostPersonality;
import pacman.model.entity.dynamic.physics.Direction;
import pacman.model.entity.dynamic.physics.Vector2D;
import pacman.model.entity.dynamic.player.PacmanVisual;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import static java.lang.System.exit;

public class MazeCreator {

    private final List<String> gridLines;
    public static final int RESIZING_FACTOR = 16;

    // Classic Pac-Man ghost colours (Blinky, Pinky, Inky, Clyde), assigned in
    // the order ghosts are found in the map so every ghost looks distinct.
    private static final Color[] GHOST_COLORS = {
            Color.rgb(255, 0, 0),
            Color.rgb(255, 184, 255),
            Color.rgb(0, 255, 255),
            Color.rgb(255, 184, 82)
    };

    // Each colour above belongs to the same personality, in the same order,
    // per the classic arcade manual (Blinky/Pinky/Inky/Clyde).
    private static final GhostPersonality[] GHOST_PERSONALITIES = {
            GhostPersonality.BLINKY,
            GhostPersonality.PINKY,
            GhostPersonality.INKY,
            GhostPersonality.CLYDE
    };

    /**
     * Builds a maze from a map file on disk, using the same grid format
     * documented on {@link #createMaze()}.
     */
    public MazeCreator(String fileName) {
        this.gridLines = readLines(fileName);
    }

    /**
     * Builds a maze directly from grid lines already in memory (e.g. produced by
     * {@link MazeGenerator}), without reading a file.
     */
    public MazeCreator(List<String> gridLines) {
        this.gridLines = gridLines;
    }

    private static List<String> readLines(String fileName) {
        List<String> lines = new ArrayList<>();
        File f = new File(fileName);

        try {
            Scanner scanner = new Scanner(f);
            while (scanner.hasNextLine()) {
                lines.add(scanner.nextLine());
            }
            scanner.close();
        } catch (FileNotFoundException e) {
            System.out.println("No maze file was found.");
            exit(0);
        }

        return lines;
    }

    public Maze createMaze() {
        Maze maze = Maze.getInstance();

        try {
            int y = 0;
            int ghostIndex = 0;

            // Each ghost's scatter-mode home corner, per the classic arcade
            // layout: Blinky top-right, Pinky top-left, Inky bottom-right,
            // Clyde bottom-left. Computed from the actual grid size so this
            // works for both static map files and freshly generated mazes.
            int mazeWidth = (gridLines.isEmpty() ? 0 : gridLines.get(0).length()) * RESIZING_FACTOR;
            int mazeHeight = gridLines.size() * RESIZING_FACTOR;
            maze.setDimensions(gridLines.isEmpty() ? 0 : gridLines.get(0).length(), gridLines.size());
            Vector2D[] scatterCorners = {
                    new Vector2D(mazeWidth, 0),
                    new Vector2D(0, 0),
                    new Vector2D(mazeWidth, mazeHeight),
                    new Vector2D(0, mazeHeight)
            };

            for (String line : gridLines) {
                char[] row = line.toCharArray();

                for (int x = 0; x < row.length; x++) {
                    Vector2D position = new Vector2D(x * RESIZING_FACTOR, y * RESIZING_FACTOR);
                    Renderable entity = null;

                    switch (row[x]) {
                        case 'p': // Pac-Man
                            PacmanFactory pacmanFactory = new PacmanFactory(loadPacmanImages(), position);
                            entity = pacmanFactory.createEntity();
                            maze.addRenderable(entity, RenderableType.PACMAN, x, y);
                            break;

                        case 'g': // Ghost
                            Color ghostColor = GHOST_COLORS[ghostIndex % GHOST_COLORS.length];
                            GhostPersonality personality = GHOST_PERSONALITIES[ghostIndex % GHOST_PERSONALITIES.length];
                            Vector2D scatterCorner = scatterCorners[ghostIndex % scatterCorners.length];
                            ghostIndex++;
                            GhostFactory ghostFactory = new GhostFactory(loadGhostImages(), position, scatterCorner, GhostMode.SCATTER, Direction.LEFT, ghostColor, personality);
                            entity = ghostFactory.createEntity();
                            maze.addRenderable(entity, RenderableType.GHOST, x, y);
                            break;

                        case '1': // Horizontal Wall
                            WallFactory wallFactoryHorizontal = new WallFactory(position, loadWallImage("HORIZONTAL"));
                            entity = wallFactoryHorizontal.createEntity();
                            maze.addRenderable(entity, RenderableType.HORIZONTAL_WALL, x, y);
                            break;

                        case '2': // Vertical Wall
                            WallFactory wallFactoryVertical = new WallFactory(position, loadWallImage("VERTICAL"));
                            entity = wallFactoryVertical.createEntity();
                            maze.addRenderable(entity, RenderableType.VERTICAL_WALL, x, y);
                            break;

                        case '3': // Corner Wall (up + left)
                            WallFactory wallFactoryCornerUL = new WallFactory(position, loadWallImage("CORNER_UL"));
                            entity = wallFactoryCornerUL.createEntity();
                            maze.addRenderable(entity, RenderableType.UP_LEFT_WALL, x, y);
                            break;

                        case '4': // Corner Wall (up + right)
                            WallFactory wallFactoryCornerUR = new WallFactory(position, loadWallImage("CORNER_UR"));
                            entity = wallFactoryCornerUR.createEntity();
                            maze.addRenderable(entity, RenderableType.UP_RIGHT_WALL, x, y);
                            break;

                        case '5': // Corner Wall (down + left)
                            WallFactory wallFactoryCornerDL = new WallFactory(position, loadWallImage("CORNER_DL"));
                            entity = wallFactoryCornerDL.createEntity();
                            maze.addRenderable(entity, RenderableType.DOWN_LEFT_WALL, x, y);
                            break;

                        case '6': // Corner Wall (down + right)
                            WallFactory wallFactoryCornerDR = new WallFactory(position, loadWallImage("CORNER_DR"));
                            entity = wallFactoryCornerDR.createEntity();
                            maze.addRenderable(entity, RenderableType.DOWN_RIGHT_WALL, x, y);
                            break;

                        case '7': // Pellet
                            PelletFactory pelletFactory = new PelletFactory(position, loadPelletImage(), 100);
                            entity = pelletFactory.createEntity();
                            maze.addRenderable(entity, RenderableType.PELLET, x, y);
                            break;

                        case '8': // Power Pellet
                            PelletFactory powerPelletFactory = new PelletFactory(position, loadPowerPelletImage(), 500, true);
                            entity = powerPelletFactory.createEntity();
                            maze.addRenderable(entity, RenderableType.PELLET, x, y);
                            break;

                        case '0': // Empty Cell (No entity is created)
                            break;

                        default:
                            System.out.println("Unrecognized character in the map: " + row[x]);
                    }
                }

                y += 1;
            }
        } catch (Exception e) {
            System.out.println("Error");
            e.printStackTrace();
            exit(0);
        }

        return maze;
    }

    // Loads Pac-Man images for different directions
    private Map<PacmanVisual, Image> loadPacmanImages() {
        Map<PacmanVisual, Image> pacmanImages = new HashMap<>();

        pacmanImages.put(PacmanVisual.UP, new Image(getClass().getResource("/maze/pacman/playerUp.png").toString()));
        pacmanImages.put(PacmanVisual.DOWN, new Image(getClass().getResource("/maze/pacman/playerDown.png").toString()));
        pacmanImages.put(PacmanVisual.LEFT, new Image(getClass().getResource("/maze/pacman/playerLeft.png").toString()));
        pacmanImages.put(PacmanVisual.RIGHT, new Image(getClass().getResource("/maze/pacman/playerRight.png").toString()));
        pacmanImages.put(PacmanVisual.CLOSED, new Image(getClass().getResource("/maze/pacman/playerClosed.png").toString()));

        return pacmanImages;
    }


    // Loads Ghost images for different directions
    private Map<Direction, Image> loadGhostImages() {
        Map<Direction, Image> ghostImages = new HashMap<>();

        ghostImages.put(Direction.UP, new Image(getClass().getResource("/maze/ghosts/ghost.png").toString()));
        ghostImages.put(Direction.DOWN, new Image(getClass().getResource("/maze/ghosts/ghost.png").toString()));
        ghostImages.put(Direction.LEFT, new Image(getClass().getResource("/maze/ghosts/ghost.png").toString()));
        ghostImages.put(Direction.RIGHT, new Image(getClass().getResource("/maze/ghosts/ghost.png").toString()));

        return ghostImages;
    }


    // Loads Wall images based on the wall type
    private Image loadWallImage(String type) {
        switch (type) {
            case "HORIZONTAL":
                return new Image(getClass().getResource("/maze/walls/horizontal.png").toString());
            case "VERTICAL":
                return new Image(getClass().getResource("/maze/walls/vertical.png").toString());
            case "CORNER_UL":
                return new Image(getClass().getResource("/maze/walls/upLeft.png").toString());
            case "CORNER_UR":
                return new Image(getClass().getResource("/maze/walls/upRight.png").toString());
            case "CORNER_DL":
                return new Image(getClass().getResource("/maze/walls/downLeft.png").toString());
            case "CORNER_DR":
                return new Image(getClass().getResource("/maze/walls/downRight.png").toString());
            default:
                return new Image(getClass().getResource("/maze/walls/default.png").toString()); // Default wall image if needed
        }
    }


    // Loads Pellet image
    private Image loadPelletImage() {
        return new Image("/maze/pellet.png");
    }

    // Power pellets reuse the regular pellet sprite, tinted orange, so they are
    // visually distinct on screen without needing a new art asset.
    private Image loadPowerPelletImage() {
        return ImageTint.tint(loadPelletImage(), Color.rgb(255, 140, 0));
    }
}
