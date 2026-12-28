package pacman.Factory;

import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.ghost.GhostImpl;
import pacman.model.entity.dynamic.physics.BoundingBoxImpl;
import pacman.model.entity.dynamic.physics.KinematicState;
import pacman.model.entity.dynamic.physics.KinematicStateImpl;
import pacman.model.entity.dynamic.physics.Vector2D;
import pacman.model.entity.dynamic.physics.Direction;
import pacman.model.entity.dynamic.ghost.GhostMode;
import pacman.model.entity.dynamic.ghost.GhostPersonality;
import pacman.model.maze.MazeCreator;
import pacman.util.ImageTint;

import java.util.Map;

public class GhostFactory implements GameEntityFactory {

    private final Map<Direction, Image> ghostImages;
    private final Vector2D startingPosition;
    private final Vector2D targetCorner; // Assign the corner to ghost in SCATTER mode
    private final GhostMode ghostMode; // Default ghost mode (probably SCATTER)
    private final Direction initialDirection;
    private final Color color; // Tints the shared sprite so each ghost looks distinct
    private final GhostPersonality personality; // Determines how this ghost hunts in CHASE mode

    public GhostFactory(
            Map<Direction, Image> ghostImages,
            Vector2D startingPosition,
            Vector2D targetCorner,
            GhostMode ghostMode,
            Direction initialDirection,
            Color color,
            GhostPersonality personality
    ) {
        this.ghostImages = ghostImages;
        this.startingPosition = startingPosition;
        this.targetCorner = targetCorner;
        this.ghostMode = ghostMode;
        this.initialDirection = initialDirection;
        this.color = color;
        this.personality = personality;
    }

    @Override
    public Renderable createEntity() {
        // Default sprite has no colour of its own - every ghost is tinted, so
        // each one is visually distinct without needing separate art assets.
        Image defaultImage = ImageTint.tint(ghostImages.get(initialDirection), color);
        // The base sprite's eyes face right; mirror it for when the ghost is
        // heading left, the same way Pac-Man has a distinct sprite per direction.
        Image mirroredImage = ImageTint.mirrorHorizontally(defaultImage);
        // Hitbox is sized to the maze tile grid (not the raw sprite size) so ghost
        // collision detection stays aligned with the walls, which are also tile-sized.
        BoundingBoxImpl boundingBox = new BoundingBoxImpl(
                startingPosition,
                MazeCreator.RESIZING_FACTOR,
                MazeCreator.RESIZING_FACTOR);
        KinematicState kinematicState = new KinematicStateImpl.KinematicStateBuilder()
                .setPosition(startingPosition)
                .setSpeed(1.0)
                .build();

        // Blue tint for the frightened state, shared by every ghost (classic
        // Pac-Man behaviour), reusing the same sprite so no separate art
        // asset is needed.
        Image frightenedImage = ImageTint.tint(ghostImages.get(initialDirection), Color.rgb(33, 33, 222));

        // Create a new GhostImpl object
        return new GhostImpl(
                defaultImage,
                mirroredImage,
                frightenedImage,
                boundingBox,
                kinematicState,
                ghostMode,
                targetCorner,
                initialDirection,
                personality
        );
    }
}

