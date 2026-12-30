package pacman.model.maze;

import pacman.Observer.Observer;
import pacman.Observer.Subject;
import pacman.model.entity.dynamic.DynamicEntity;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.ghost.Ghost;
import pacman.model.entity.dynamic.physics.Direction;
import pacman.model.entity.dynamic.player.Pacman;

import java.util.*;


/**
 * Stores and manages the renderables for the Pac-Man game
 */
public class Maze {

    private static final int MAX_CENTER_DISTANCE = 4;
    private final List<Renderable> renderables;
    private Renderable pacman;
    private final List<Renderable> ghosts;
    private final List<Renderable> pellets;
    private final Map<String, Boolean> isWall;
    private int numLives;
    private List<Observer> observers;
    // Grid size in tiles, so pathfinding knows where the maze actually ends
    // rather than treating the unbounded space outside it as open (nothing
    // outside the maze is ever recorded in isWall).
    private int widthTiles;
    private int heightTiles;

    private static Maze instance;

    private Maze() {
        this.renderables = new ArrayList<>();
        this.ghosts = new ArrayList<>();
        this.pellets = new ArrayList<>();
        this.isWall = new HashMap<>();
        this.observers = new ArrayList<>();
    }

    // Public method to provide access to the Singleton instance
    public static Maze getInstance() {
        if (instance == null) {
            instance = new Maze();
        }
        return instance;
    }

    /**
     * Adds the renderable to maze
     * @param renderable renderable to be added
     * @param renderableType the renderable type
     * @param x grid X position
     * @param y grid Y position
     */
    public void addRenderable(Renderable renderable, char renderableType, int x, int y) {
        if (renderable != null){
            if (renderableType == RenderableType.PACMAN){
                this.pacman = renderable;
            } else if (renderableType == RenderableType.GHOST){
                this.ghosts.add(renderable);
            } else if (renderableType == RenderableType.PELLET){
                this.pellets.add(renderable);
            } else {
                this.isWall.put(formatCoordinates(x, y), true);
            }

            this.renderables.add(renderable);
        }
    }

    private static String formatCoordinates(int x, int y){
        // Plain concatenation, not String.format: this is the hot path for
        // every wall lookup, including the BFS pathfinding ghosts now use to
        // pick their next move, and String.format's Formatter machinery is
        // slow enough to dominate the running time of an automated
        // playthrough that calls it millions of times.
        return x + "," + y;
    }

    public List<Renderable> getRenderables() {
        return renderables;
    }

    public Pacman getPacman() {
        return (Pacman) this.pacman;
    }

    public Renderable getControllable() {
        return pacman;
    }

    public List<Renderable> getGhosts() {
        return ghosts;
    }

    public List<Renderable> getPellets() {
        return pellets;
    }

    private int getCenterOfTile(int index){
        return index * MazeCreator.RESIZING_FACTOR + MazeCreator.RESIZING_FACTOR/2;
    }

    /**
     * Updates the possible directions of the dynamic entity based on the maze configuration
     *
     * @return
     */
    public Set<Direction> updatePossibleDirections(DynamicEntity dynamicEntity){
        int xTile = (int) Math.floor(dynamicEntity.getCenter().getX()/MazeCreator.RESIZING_FACTOR);
        int yTile = (int) Math.floor(dynamicEntity.getCenter().getY()/MazeCreator.RESIZING_FACTOR);

        Set<Direction> possibleDirections = new HashSet<>();

        // calculates whether entity is in a position where it is able to turn
        if (Math.abs(getCenterOfTile(xTile) - dynamicEntity.getCenter().getX()) < MAX_CENTER_DISTANCE &&
                Math.abs(getCenterOfTile(yTile) - dynamicEntity.getCenter().getY()) < MAX_CENTER_DISTANCE){

            String aboveCoordinates = formatCoordinates(xTile, yTile - 1);
            if (isWall.get(aboveCoordinates) == null){
                possibleDirections.add(Direction.UP);
            }

            String belowCoordinates = formatCoordinates(xTile, yTile + 1);
            if (isWall.get(belowCoordinates) == null){
                possibleDirections.add(Direction.DOWN);
            }

            String leftCoordinates = formatCoordinates(xTile - 1, yTile);
            if (isWall.get(leftCoordinates) == null){
                possibleDirections.add(Direction.LEFT);
            }

            String rightCoordinates = formatCoordinates(xTile + 1, yTile);
            if (isWall.get(rightCoordinates) == null){
                possibleDirections.add(Direction.RIGHT);
            }
        } else {
            possibleDirections.add(dynamicEntity.getDirection());
            possibleDirections.add(dynamicEntity.getDirection().opposite());
        }

        dynamicEntity.setPossibleDirections(possibleDirections);
        return possibleDirections;
    }

    /**
     * Returns true if possible directions indicates entity is at an intersection (i.e. can turn in at least 2 adjacent directions)
     * @param possibleDirections possible directions of entity
     * @return true, if entity is at intersection
     */
    public static boolean isAtIntersection(Set<Direction> possibleDirections) {
        // can turn
        if (possibleDirections.contains(Direction.LEFT) || possibleDirections.contains(Direction.RIGHT)) {
            return possibleDirections.contains(Direction.UP) ||
                    possibleDirections.contains(Direction.DOWN);
        }

        return false;
    }


    public int getNumLives() {
        return numLives;
    }

    /**
     * Returns true if the given tile is not a wall. Tiles outside the
     * generated maze are never explicitly recorded, so this also reports
     * true for them - the maze's solid border keeps such coordinates
     * unreachable from any search starting inside it, so this doesn't let
     * pathfinding escape the maze.
     *
     * @param x tile X coordinate
     * @param y tile Y coordinate
     */
    public boolean isOpen(int x, int y) {
        if (widthTiles > 0 && (x < 0 || x >= widthTiles)) {
            return false;
        }
        if (heightTiles > 0 && (y < 0 || y >= heightTiles)) {
            return false;
        }
        return isWall.get(formatCoordinates(x, y)) == null;
    }

    /**
     * Records the grid's size in tiles, so {@link #isOpen} can bound a
     * search to the maze's actual extent instead of treating the unbounded
     * space outside it as open.
     */
    public void setDimensions(int widthTiles, int heightTiles) {
        this.widthTiles = widthTiles;
        this.heightTiles = heightTiles;
    }

    public int getWidthTiles() {
        return widthTiles;
    }

    public int getHeightTiles() {
        return heightTiles;
    }

    /**
     * Resets all renderables to starting state
     */
    public void reset(){
        for (Renderable renderable : renderables){
            if (renderable instanceof Ghost || renderable instanceof Pacman) {
                renderable.reset(); // Only reset Ghosts and Pac-Man not pellets
            }
        }
    }

    /**
     * Wipes all entities and wall data so a brand new layout (e.g. a freshly
     * generated random maze) can be built into this singleton from scratch.
     */
    public void clear() {
        renderables.clear();
        ghosts.clear();
        pellets.clear();
        isWall.clear();
        pacman = null;
        widthTiles = 0;
        heightTiles = 0;
    }
}