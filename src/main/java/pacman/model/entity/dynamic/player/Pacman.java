package pacman.model.entity.dynamic.player;

import javafx.scene.image.Image;
import pacman.Observer.Subject;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.ghost.Ghost;
import pacman.model.entity.dynamic.physics.*;
import pacman.model.entity.staticentity.collectable.Collectable;
import pacman.model.level.Level;
import pacman.model.maze.MazeCreator;

import java.util.*;

public class Pacman implements Controllable {

    public static final int PACMAN_IMAGE_SWAP_TICK_COUNT = 8;
    private final Layer layer = Layer.FOREGROUND;
    private final Map<PacmanVisual, Image> images;
    private final BoundingBox boundingBox;
    private final Vector2D startingPosition;
    private KinematicState kinematicState;
    private Image currentImage;
    private Set<Direction> possibleDirections;
    private boolean isClosedImage;
    private Direction desiredDirection;
    private int numLives;
    private List<Observer> observers;

    public Pacman(
            Image currentImage,
            Map<PacmanVisual, Image> images,
            BoundingBox boundingBox,
            KinematicState kinematicState
    ) {
        this.currentImage = currentImage;
        this.images = images;
        this.boundingBox = boundingBox;
        this.kinematicState = kinematicState;
        this.startingPosition = kinematicState.getPosition();
        this.possibleDirections = new HashSet<>();
        this.isClosedImage = false;
        this.desiredDirection = null;
    }

    @Override
    public void setPosition(Vector2D position) {
        this.kinematicState.setPosition(position);
    }

    @Override
    public Image getImage() {
        if (isClosedImage) {
            return images.get(PacmanVisual.CLOSED);
        } else {
            return currentImage;
        }
    }

    @Override
    public Vector2D getPosition() {
        return this.kinematicState.getPosition();
    }

    @Override
    public Vector2D getPositionBeforeLastUpdate() {
        return this.kinematicState.getPreviousPosition();
    }

    public void update() {
        // Check if the desired direction is valid (i.e., no wall blocking the direction)
        if (desiredDirection != null && possibleDirections.contains(desiredDirection)) {
            // If desired direction is valid, update Pac-Man's current direction
            if (desiredDirection != kinematicState.getDirection()) {
                // Snap to the centre of the lane being turned into, so an early turn
                // doesn't leave Pac-Man offset towards whichever wall he was nearest.
                snapToTileCenter(desiredDirection);
            }
            this.kinematicState.setDirection(desiredDirection);
            this.currentImage = images.get(PacmanVisual.valueOf(desiredDirection.name()));  // Update sprite to match direction
        }

        // If Pac-Man's current direction is valid, continue moving in that direction.
        // Otherwise (e.g. momentarily boxed in at a dead end), simply skip movement for
        // this tick rather than touching speed - zeroing it here would be permanent,
        // since nothing ever restores it afterwards (reset() even carries a zeroed
        // speed forward into the next life), freezing Pac-Man for the rest of the game.
        if (kinematicState.getDirection() != null && possibleDirections.contains(kinematicState.getDirection())) {
            kinematicState.update();  // Move Pac-Man
        }

        // Update Pac-Man's bounding box for collision detection
        boundingBox.setTopLeft(kinematicState.getPosition());
    }

    /**
     * Aligns Pac-Man to the centre of his current tile on the axis perpendicular
     * to the new direction, so turning doesn't leave him offset towards a wall.
     */
    private void snapToTileCenter(Direction newDirection) {
        double tileSize = MazeCreator.RESIZING_FACTOR;
        Vector2D position = kinematicState.getPosition();

        if (newDirection == Direction.LEFT || newDirection == Direction.RIGHT) {
            double centerY = boundingBox.getMiddleY();
            double snappedCenterY = Math.floor(centerY / tileSize) * tileSize + tileSize / 2;
            kinematicState.setPosition(new Vector2D(position.getX(), snappedCenterY - boundingBox.getHeight() / 2));
        } else {
            double centerX = boundingBox.getMiddleX();
            double snappedCenterX = Math.floor(centerX / tileSize) * tileSize + tileSize / 2;
            kinematicState.setPosition(new Vector2D(snappedCenterX - boundingBox.getWidth() / 2, position.getY()));
        }

        boundingBox.setTopLeft(kinematicState.getPosition());
    }


    public void setDesiredDirection(Direction newDirection) {
        this.desiredDirection = newDirection;
    }

    @Override
    public void setSpeed(double speed) {
        this.kinematicState.setSpeed(speed);
    }

    // NOTE: these only record the player's requested direction. The actual turn -
    // and the sprite change to match it - is validated against possibleDirections
    // and applied in update() (see snapToTileCenter()), so a keypress into a wall
    // can never force Pac-Man into it, and his sprite never faces a direction he
    // isn't actually moving in.
    @Override
    public void up() {
        setDesiredDirection(Direction.UP);
    }

    @Override
    public void down() {
        setDesiredDirection(Direction.DOWN);
    }

    @Override
    public void left() {
        setDesiredDirection(Direction.LEFT);
    }

    @Override
    public void right() {
        setDesiredDirection(Direction.RIGHT);
    }

    @Override
    public Layer getLayer() {
        return this.layer;
    }

    @Override
    public void collideWith(Level level, Renderable renderable) {
        if (level.isCollectable(renderable)) {
            Collectable collectable = (Collectable) renderable;
            level.collect(collectable);
            collectable.collect();
        }
    }


    @Override
    public boolean collidesWith(Renderable renderable) {
        return boundingBox.collidesWith(kinematicState.getDirection(), renderable.getBoundingBox());
    }

    @Override
    public void reset() {
        this.kinematicState = new KinematicStateImpl.KinematicStateBuilder()
                .setPosition(startingPosition)
                .setSpeed(kinematicState.getSpeed())
                .build();
        left();
    }

    @Override
    public BoundingBox getBoundingBox() {
        return this.boundingBox;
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

    @Override
    public void switchImage() {
        this.isClosedImage = !this.isClosedImage;
    }

}

