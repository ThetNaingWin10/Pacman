package pacman.Observer;

import javafx.scene.layout.Pane;
import javafx.scene.text.Text;

public class ScoreDisplay implements ScoreObserver {
    private Text scoreText;
    private Pane pane;

    public ScoreDisplay(Pane pane) {
        this.pane = pane;
        scoreText = new Text();
        scoreText.setX(10);  // Position it on the top left or adjust the position as needed
        scoreText.setY(40);
        scoreText.setStyle("-fx-font-size: 40px; -fx-fill: white;");
        pane.getChildren().add(scoreText);
    }

    @Override
    public void update(int score) {
        scoreText.setText(String.valueOf(score)); // Display only the score
    }

}