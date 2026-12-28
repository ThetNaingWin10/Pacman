package pacman.Factory;

import javafx.scene.image.Image;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.physics.BoundingBoxImpl;
import pacman.model.entity.dynamic.physics.Vector2D;
import pacman.model.entity.staticentity.collectable.Pellet;

public class PelletFactory implements GameEntityFactory {

    private final Vector2D position;
    private final Image pelletImage;
    private final int points; // How many points the pellet gives when collected
    private final boolean powerPellet;

    public PelletFactory(Vector2D position, Image pelletImage, int points) {
        this(position, pelletImage, points, false);
    }

    public PelletFactory(Vector2D position, Image pelletImage, int points, boolean powerPellet) {
        this.position = position;
        this.pelletImage = pelletImage;
        this.points = points;
        this.powerPellet = powerPellet;
    }

    @Override
    public Renderable createEntity() {
        // Set the bounding box size and layer for the pellet
        BoundingBoxImpl boundingBox = new BoundingBoxImpl(position, 16, 16);
        Renderable.Layer layer = Renderable.Layer.FOREGROUND; // Default layer for visible entities

        // Create and return a new Pellet instance
        return new Pellet(boundingBox, layer, pelletImage, points, powerPellet);
    }
}


