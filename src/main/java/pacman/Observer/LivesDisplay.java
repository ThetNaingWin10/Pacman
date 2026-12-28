package pacman.Observer;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

import java.util.ArrayList;
import java.util.List;

public class LivesDisplay implements LivesObserver {

    private Pane pane;
    private List<ImageView> lifeIcons;

    public LivesDisplay(Pane pane) {
        this.pane = pane;
        this.lifeIcons = new ArrayList<>();
    }

    @Override
    public void update(int numLives) {
        // Remove old life icons
        pane.getChildren().removeAll(lifeIcons);
        lifeIcons.clear();

        // Load Pac-Man image for each life
        Image pacmanLifeImage = new Image(getClass().getResource("/maze/pacman/playerRight.png").toString());

        // Add life icons based on numLives
        for (int i = 0; i < numLives; i++) {
            ImageView lifeIcon = new ImageView(pacmanLifeImage);
            lifeIcon.setX(i * 40);  // Adjust horizontal spacing between life icons
            lifeIcon.setY(540);     // Position the icons just below the maze (slightly below 576 to avoid overlap)
            lifeIcon.setFitWidth(30);  // Adjust size to match the expected look
            lifeIcon.setFitHeight(30);
            lifeIcons.add(lifeIcon);
            pane.getChildren().add(lifeIcon);
        }

    }
}