package pacman.Factory;

import javafx.scene.image.Image;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.physics.*;
import pacman.model.entity.dynamic.player.Pacman;
import pacman.model.entity.dynamic.player.PacmanVisual;
import pacman.model.maze.MazeCreator;

import java.util.Map;

public class PacmanFactory implements GameEntityFactory {

    private final Map<PacmanVisual, Image> images; // Images of the Pacman
    private final Vector2D startingPosition; // Starting position of the Pacman


    public PacmanFactory(Map<PacmanVisual, Image> images, Vector2D startingPosition) {
        this.images = images;
        this.startingPosition = startingPosition; // Set the starting position of the Pacman
    }

    @Override
    public Renderable createEntity() {
        Image defaultImage = images.get(PacmanVisual.LEFT);
        // Hitbox is sized to the maze tile grid (not the raw sprite size) so Pac-Man's
        // collision detection stays aligned with the walls, which are also tile-sized.
        BoundingBox boundingBox = new BoundingBoxImpl(
                startingPosition,
                MazeCreator.RESIZING_FACTOR,
                MazeCreator.RESIZING_FACTOR);
        KinematicState kinematicState = new KinematicStateImpl.KinematicStateBuilder()
                .setPosition(startingPosition)
                .setSpeed(1.0)
                .build();
        return new Pacman(defaultImage, images, boundingBox, kinematicState); // Create a new Pacman object
    }
}
