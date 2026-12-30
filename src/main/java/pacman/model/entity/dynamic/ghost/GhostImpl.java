package pacman.model.entity.dynamic.ghost;

import javafx.scene.image.Image;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.physics.*;
import pacman.model.level.Level;
import pacman.model.maze.Maze;
import pacman.model.maze.MazeCreator;
import pacman.util.PathFinder;

import java.util.*;

/**
 * Concrete implemention of Ghost entity in Pac-Man Game
 */
public class GhostImpl implements Ghost {

    // Chance, each time a direction is chosen, that the ghost ignores its
    // target and picks a random valid direction instead - keeps ghosts from
    // feeling perfectly robotic while still mostly chasing/fleeing/scattering.
    private static final double RANDOM_MOVE_CHANCE = 0.25;

    // Clyde ("Pokey") behaves like Blinky while far from Pac-Man, but once
    // within this many tiles of him, loses his nerve and retreats to his own
    // scatter corner instead - per the original arcade manual.
    private static final double CLYDE_SHY_DISTANCE = 8 * MazeCreator.RESIZING_FACTOR;
    // Pinky ("Speedy") ambushes by targeting this many tiles ahead of
    // wherever Pac-Man is currently heading.
    private static final int PINKY_AMBUSH_TILES = 4;
    // Inky ("Bashful") looks this many tiles ahead of Pac-Man as the pivot
    // point his target is reflected through.
    private static final int INKY_PIVOT_TILES = 2;

    private final Layer layer = Layer.FOREGROUND;
    private final Image image;
    private final Image mirroredImage;
    private final Image frightenedImage;
    private final BoundingBox boundingBox;
    private final Vector2D startingPosition;
    private final Vector2D targetCorner;
    private final GhostPersonality personality;
    private KinematicState kinematicState;
    private GhostMode ghostMode;
    private Vector2D targetLocation;
    private Direction currentDirection;
    private Set<Direction> possibleDirections;
    private Vector2D playerPosition;
    private Direction playerDirection;
    private Vector2D blinkyPosition;
    private Map<GhostMode, Double> speeds;
    private final Random random = new Random();

    public GhostImpl(Image image, Image mirroredImage, Image frightenedImage, BoundingBox boundingBox,
                      KinematicState kinematicState, GhostMode ghostMode, Vector2D targetCorner,
                      Direction currentDirection, GhostPersonality personality) {
        this.image = image;
        this.mirroredImage = mirroredImage;
        this.frightenedImage = frightenedImage;
        this.boundingBox = boundingBox;
        this.kinematicState = kinematicState;
        this.startingPosition = kinematicState.getPosition();
        this.ghostMode = ghostMode;
        this.currentDirection = currentDirection;
        this.possibleDirections = new HashSet<>();
        this.targetCorner = targetCorner;
        this.personality = personality;
        this.targetLocation = PathFinder.resolveReachableTarget(getTargetLocation());
    }

    @Override
    public void setSpeeds(Map<GhostMode, Double> speeds) {
        this.speeds = speeds;
    }

    @Override
    public Image getImage() {
        if (this.ghostMode == GhostMode.FRIGHTENED) {
            return frightenedImage;
        }
        // The base sprite's eyes face right, so mirror it while heading left,
        // the same way Pac-Man's sprite is swapped per direction.
        return this.currentDirection == Direction.LEFT ? mirroredImage : image;
    }

    @Override
    public void update() {
        this.updateDirection();
        this.kinematicState.update();
        this.boundingBox.setTopLeft(this.kinematicState.getPosition());
    }

    private void updateDirection() {
        // Ghosts update their target location when they reach an intersection
        if (Maze.isAtIntersection(this.possibleDirections)) {
            this.targetLocation = PathFinder.resolveReachableTarget(getTargetLocation());
        }

        this.currentDirection = selectDirection(possibleDirections);

        switch (currentDirection) {
            case LEFT -> this.kinematicState.left();
            case RIGHT -> this.kinematicState.right();
            case UP -> this.kinematicState.up();
            case DOWN -> this.kinematicState.down();
        }
    }
    public void updatePlayerPosition(Vector2D playerPosition) {
        this.playerPosition = playerPosition;
    }

    @Override
    public void updatePlayerDirection(Direction playerDirection) {
        this.playerDirection = playerDirection;
    }

    @Override
    public void updateBlinkyPosition(Vector2D blinkyPosition) {
        this.blinkyPosition = blinkyPosition;
    }

    @Override
    public GhostPersonality getPersonality() {
        return this.personality;
    }

    private Vector2D getTargetLocation() {
        return switch (this.ghostMode) {
            case CHASE -> getChaseTargetLocation();
            // Frightened ghosts flee Pac-Man regardless of personality -
            // selectDirection() picks the direction that maximises (rather than
            // minimises) distance to this target while frightened.
            case FRIGHTENED -> this.playerPosition;
            case SCATTER -> this.targetCorner;
        };
    }

    /**
     * Computes this ghost's CHASE-mode target, per its personality (see
     * {@link GhostPersonality}).
     */
    private Vector2D getChaseTargetLocation() {
        if (this.playerPosition == null) {
            return this.targetCorner;
        }

        return switch (this.personality) {
            case BLINKY -> this.playerPosition;
            case PINKY -> tilesAheadOfPlayer(PINKY_AMBUSH_TILES);
            case INKY -> inkyTargetLocation();
            case CLYDE -> clydeTargetLocation();
        };
    }

    /**
     * A point a number of tiles ahead of Pac-Man, in whichever direction he's
     * currently heading; used by Pinky (and as Inky's pivot point).
     */
    private Vector2D tilesAheadOfPlayer(int tiles) {
        if (this.playerDirection == null) {
            return this.playerPosition;
        }

        double offset = tiles * MazeCreator.RESIZING_FACTOR;
        return switch (this.playerDirection) {
            case UP -> new Vector2D(playerPosition.getX(), playerPosition.getY() - offset);
            case DOWN -> new Vector2D(playerPosition.getX(), playerPosition.getY() + offset);
            case LEFT -> new Vector2D(playerPosition.getX() - offset, playerPosition.getY());
            case RIGHT -> new Vector2D(playerPosition.getX() + offset, playerPosition.getY());
        };
    }

    /**
     * Reflects Blinky's position through a point ahead of Pac-Man, so Inky's
     * target - and therefore his approach - depends on where Blinky is.
     */
    private Vector2D inkyTargetLocation() {
        Vector2D pivot = tilesAheadOfPlayer(INKY_PIVOT_TILES);
        if (this.blinkyPosition == null) {
            return pivot;
        }
        return new Vector2D(
                2 * pivot.getX() - blinkyPosition.getX(),
                2 * pivot.getY() - blinkyPosition.getY());
    }

    /**
     * Chases directly like Blinky while far from Pac-Man, but retreats to his
     * own scatter corner once within {@value #CLYDE_SHY_DISTANCE} px.
     */
    private Vector2D clydeTargetLocation() {
        double distanceToPlayer = Vector2D.calculateEuclideanDistance(this.kinematicState.getPosition(), this.playerPosition);
        return distanceToPlayer > CLYDE_SHY_DISTANCE ? this.playerPosition : this.targetCorner;
    }

    private Direction selectDirection(Set<Direction> possibleDirections) {
        if (possibleDirections.isEmpty()) {
            return currentDirection;
        }

        // ghosts never choose to reverse travel, unless it's the only option
        Set<Direction> candidates = new HashSet<>();
        for (Direction direction : possibleDirections) {
            if (direction != currentDirection.opposite()) {
                candidates.add(direction);
            }
        }

        if (candidates.isEmpty()) {
            // Dead end: the only possible direction was reversing, so take it.
            return currentDirection.opposite();
        }

        // Most ticks a ghost isn't at a real branch - it's mid-corridor with
        // only one non-reverse direction available - so there's nothing to
        // compare and no need to pathfind at all; this is also what keeps
        // a full BFS from running on every single tick of every ghost.
        if (candidates.size() == 1) {
            return candidates.iterator().next();
        }

        if (random.nextDouble() < RANDOM_MOVE_CHANCE) {
            List<Direction> options = new ArrayList<>(candidates);
            return options.get(random.nextInt(options.size()));
        }

        // Pathfind through the maze's open tiles rather than comparing
        // straight-line distance, which has no notion of walls and can send
        // a ghost bouncing into a dead end that's geometrically closer to
        // its target but not actually reachable that way.
        Map<Direction, Double> distances = new HashMap<>();
        for (Direction direction : candidates) {
            distances.put(direction, PathFinder.tileDistance(this.kinematicState.getPotentialPosition(direction), this.targetLocation));
        }

        if (this.ghostMode == GhostMode.FRIGHTENED) {
            // Flee: choose the direction that moves furthest from Pac-Man.
            return Collections.max(distances.entrySet(), Map.Entry.comparingByValue()).getKey();
        }

        // select the direction that will reach the target location fastest
        return Collections.min(distances.entrySet(), Map.Entry.comparingByValue()).getKey();
    }

    @Override
    public void setGhostMode(GhostMode ghostMode) {
        this.ghostMode = ghostMode;
        this.kinematicState.setSpeed(speeds.get(ghostMode));
    }

    @Override
    public GhostMode getGhostMode() {
        return this.ghostMode;
    }

    @Override
    public boolean collidesWith(Renderable renderable) {
        return boundingBox.collidesWith(kinematicState.getDirection(), renderable.getBoundingBox());
    }

    @Override
    public void collideWith(Level level, Renderable renderable) {
        if (level.isPlayer(renderable)) {
            if (this.ghostMode == GhostMode.FRIGHTENED) {
                level.handleGhostEaten(this);
            } else {
                level.handleLoseLife();
            }
        }
    }

    @Override
    public Vector2D getPositionBeforeLastUpdate() {
        return this.kinematicState.getPreviousPosition();
    }

    @Override
    public double getHeight() {
        return this.boundingBox.getHeight();
    }

    @Override
    public double getWidth() {
        return this.boundingBox.getWidth();
    }

    @Override
    public Vector2D getPosition() {
        return this.kinematicState.getPosition();
    }

    @Override
    public void setPosition(Vector2D position) {
        // Apply manual adjustment
        Vector2D adjustedPosition = new Vector2D(position.getX() + 4, position.getY() - 4);
        this.kinematicState.setPosition(adjustedPosition);
    }

    @Override
    public Layer getLayer() {
        return this.layer;
    }

    @Override
    public BoundingBox getBoundingBox() {
        return this.boundingBox;
    }

    @Override
    public void reset() {

        this.kinematicState = new KinematicStateImpl.KinematicStateBuilder()
                .setPosition(startingPosition)  // Reset to the initial starting position
                .setSpeed(1.0)  // Set the speed based on the current mode
                .build();

        this.boundingBox.setTopLeft(startingPosition);

        // Reset the target location based on the current mode
        this.targetLocation = PathFinder.resolveReachableTarget(getTargetLocation());

    }


    @Override
    public void setPossibleDirections(Set<Direction> possibleDirections) {
        this.possibleDirections = possibleDirections;
    }


    @Override
    public Direction getDirection() {
        return this.kinematicState.getDirection();
    }

    @Override
    public Vector2D getCenter() {
        return new Vector2D(boundingBox.getMiddleX(), boundingBox.getMiddleY());
    }
}
