package pacman.model.entity.staticentity.collectable;

import javafx.scene.image.Image;
import pacman.model.entity.dynamic.physics.BoundingBox;
import pacman.model.entity.staticentity.StaticEntityImpl;

/**
 * Represents the Pellet in Pac-Man game
 */
public class Pellet extends StaticEntityImpl implements Collectable {

    private final int points;
    private final boolean powerPellet;
    private boolean isCollectable;

    public Pellet(BoundingBox boundingBox, Layer layer, Image image, int points) {
        this(boundingBox, layer, image, points, false);
    }

    public Pellet(BoundingBox boundingBox, Layer layer, Image image, int points, boolean powerPellet) {
        super(boundingBox, layer, image);
        this.points = points;
        this.powerPellet = powerPellet;
        this.isCollectable = true;
    }

    @Override
    public void collect() {
        this.isCollectable = false;
        setLayer(Layer.INVISIBLE);
    }

    @Override
    public void reset() {
        this.isCollectable = true;
        setLayer(Layer.FOREGROUND);
    }

    @Override
    public boolean isCollectable() {
        return this.isCollectable;
    }

    @Override
    public boolean canPassThrough() {
        return true;
    }

    @Override
    public int getPoints() {
        return this.points;
    }

    @Override
    public boolean isPowerPellet() {
        return this.powerPellet;
    }

}
