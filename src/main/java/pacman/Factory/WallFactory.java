package pacman.Factory;

import javafx.scene.image.Image;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.physics.BoundingBoxImpl;
import pacman.model.entity.dynamic.physics.Vector2D;
import pacman.model.entity.staticentity.StaticEntityImpl;

public class WallFactory implements GameEntityFactory {

    private final Vector2D position;
    private final Image wallImage;

    public WallFactory(Vector2D position, Image wallImage) {
        this.position = position;
        this.wallImage = wallImage;
    }

    @Override
    public Renderable createEntity() {
        // Set the bounding box size for the wall (assuming each wall is 16x16)
        BoundingBoxImpl boundingBox = new BoundingBoxImpl(position, 16, 16);

        // Walls are generally in the foreground layer
        Renderable.Layer layer = Renderable.Layer.FOREGROUND;

        // Create and return an instance of StaticEntityImpl to represent the wall
        return new StaticEntityImpl(boundingBox, layer, wallImage);
    }
}

