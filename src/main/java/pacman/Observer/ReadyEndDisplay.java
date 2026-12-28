package pacman.Observer;

import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.layout.Pane;

public class ReadyEndDisplay implements Observer {
    private Text readyText;
    private Pane pane;

    public ReadyEndDisplay(Pane pane) {
        this.pane = pane;
        this.readyText = new Text("READY!");

        // Load the custom font from the resources folder
        Font customFont = Font.loadFont(getClass().getResource("/maze/PressStart2P-Regular.ttf").toExternalForm(), 20);
        this.readyText.setFont(customFont);  // Apply the font
        this.readyText.setStyle("-fx-fill: yellow;");  // Set the color

        // Initially hidden
        pane.getChildren().add(readyText);
        this.readyText.setVisible(false);
    }

    @Override
    public void update(int state) {
        if (state == 1) {
            // Ready state
            readyText.setText("READY!");
            readyText.setStyle("-fx-fill: yellow;");  // Ready text in yellow
            readyText.setFont(Font.font("Press Start 2P", 20));
            readyText.setX(170);  // Adjust X for "READY!" position //170 for start size 20
            readyText.setY(340);  // Adjust Y for "READY!" position
            readyText.setVisible(true);
        } else if (state == 2) {
            // Game Over state
            readyText.setText("GAME OVER");
            readyText.setStyle("-fx-fill: red;");  // Game Over text in red
            readyText.setFont(Font.font("Press Start 2P", 17));  // Same font size for both
            readyText.setX(150);  // Adjust X for "GAME OVER!" position (further left)
            readyText.setY(340);  // Same Y position as "READY!"
            readyText.setVisible(true);
        } else if (state == 3) {
            // You Win state
            readyText.setText("YOU WIN!");
            readyText.setStyle("-fx-fill: white;");
            readyText.setFont(Font.font("Press Start 2P", 20));
            readyText.setX(150);  // Adjust X for "YOU WIN!" position
            readyText.setY(340);  // Adjust Y for "YOU WIN!" position
            readyText.setVisible(true);
        } else {
            readyText.setVisible(false);
        }
    }
}
