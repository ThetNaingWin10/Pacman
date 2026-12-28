package pacman.Factory;

import pacman.model.entity.Renderable;

public interface GameEntityFactory {
    Renderable createEntity(); // This method is implemented in the classes that implement this interface
}
