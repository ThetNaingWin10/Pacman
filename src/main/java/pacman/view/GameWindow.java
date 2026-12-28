package pacman.view;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import pacman.Command.MoveDownCommand;
import pacman.Command.MoveLeftCommand;
import pacman.Command.MoveRightCommand;
import pacman.Command.MoveUpCommand;
import pacman.Observer.LivesDisplay;
import pacman.Observer.ReadyEndDisplay;
import pacman.Observer.ScoreDisplay;
import pacman.model.engine.GameEngine;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.player.Pacman;
import pacman.model.maze.Maze;
import pacman.view.background.BackgroundDrawer;
import pacman.view.background.StandardBackgroundDrawer;
import pacman.view.entity.EntityView;
import pacman.view.entity.EntityViewImpl;
import pacman.view.keyboard.KeyboardInputHandler;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Responsible for managing the Pac-Man Game View
 */
public class GameWindow {

    public static final File FONT_FILE = new File("src/main/resources/maze/PressStart2P-Regular.ttf");

    private final Scene scene;
    private final Pane pane;
    private final GameEngine model;
    private final List<EntityView> entityViews;
    private Maze maze;

    private Pacman boundPacman;
    private final MoveUpCommand moveUpCommand;
    private final MoveDownCommand moveDownCommand;
    private final MoveLeftCommand moveLeftCommand;
    private final MoveRightCommand moveRightCommand;


    public GameWindow(GameEngine model, int width, int height) {
        this.model = model;

        this.maze = model.getMaze();

        pane = new Pane();
        scene = new Scene(pane, width, height);

        LivesDisplay livesDisplay = new LivesDisplay(pane);
        ScoreDisplay scoreDisplay = new ScoreDisplay(pane);
        ReadyEndDisplay readyDisplay = new ReadyEndDisplay(pane);

        model.addObserver(livesDisplay);
        model.addObserver(scoreDisplay);
        model.addObserver(readyDisplay);

        livesDisplay.update(model.getNumLives());
        scoreDisplay.update(model.getScore());

        entityViews = new ArrayList<>();

        this.boundPacman = model.getPacman();

        // Pass individual command objects to the KeyboardInputHandler
        moveUpCommand = new MoveUpCommand(boundPacman);
        moveDownCommand = new MoveDownCommand(boundPacman);
        moveLeftCommand = new MoveLeftCommand(boundPacman);
        moveRightCommand = new MoveRightCommand(boundPacman);
        KeyboardInputHandler keyboardInputHandler = new KeyboardInputHandler(
                moveUpCommand,
                moveDownCommand,
                moveLeftCommand,
                moveRightCommand
        );
        scene.setOnKeyPressed(keyboardInputHandler::handlePressed);

        BackgroundDrawer backgroundDrawer = new StandardBackgroundDrawer();
        backgroundDrawer.draw(model, pane);
    }

    /**
     * Each level generates a brand new maze (and so a brand new Pac-Man
     * instance); the keyboard commands were bound to whichever Pac-Man existed
     * when this window was built, so re-point them whenever that changes.
     */
    private void rebindControlsIfPacmanChanged() {
        Pacman currentPacman = model.getPacman();
        if (currentPacman != boundPacman) {
            boundPacman = currentPacman;
            moveUpCommand.setPacman(currentPacman);
            moveDownCommand.setPacman(currentPacman);
            moveLeftCommand.setPacman(currentPacman);
            moveRightCommand.setPacman(currentPacman);
        }
    }

    public Scene getScene() {
        return scene;
    }

    public void run() {
        Timeline timeline = new Timeline(new KeyFrame(Duration.millis(34),
                t -> this.draw()));

        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();

        model.startGame();
    }

    private void draw() {
        model.tick();
        rebindControlsIfPacmanChanged();

        List<Renderable> entities = model.getRenderables();

        entities.sort(Comparator.comparingInt(entity -> entity.getLayer().ordinal()));

        for (EntityView entityView : entityViews) {
            entityView.markForDelete();
        }

        for (Renderable entity : entities) {
            boolean notFound = true;
            for (EntityView view : entityViews) {
                if (view.matchesEntity(entity)) {
                    notFound = false;
                    view.update();
                    break;
                }
            }
            if (notFound) {
                EntityView entityView = new EntityViewImpl(entity);
                entityViews.add(entityView);
                pane.getChildren().add(entityView.getNode());
            }
        }

        for (EntityView entityView : entityViews) {
            if (entityView.isMarkedForDelete()) {
                pane.getChildren().remove(entityView.getNode());
            }
        }

        entityViews.removeIf(EntityView::isMarkedForDelete);
    }
}