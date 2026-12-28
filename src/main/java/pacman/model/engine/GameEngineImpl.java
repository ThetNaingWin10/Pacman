package pacman.model.engine;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import pacman.Observer.LivesObserver;
import pacman.Observer.Observer;
import pacman.Observer.ScoreObserver;
import pacman.Observer.Subject;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.ghost.Ghost;
import pacman.model.entity.dynamic.player.Pacman;
import pacman.model.level.Level;
import pacman.model.level.LevelImpl;
import pacman.model.maze.Maze;
import pacman.model.maze.MazeCreator;
import pacman.model.maze.MazeGenerator;
import pacman.util.SoundManager;


import java.util.ArrayList;
import java.util.List;

/**
 * Implementation of GameEngine - responsible for coordinating the Pac-Man model
 */
public class GameEngineImpl implements GameEngine, Subject {
    private static GameEngineImpl instance = null;
    private final List<Observer> observers = new ArrayList<>();
    private Level currentLevel;
    private int numLevels;
    private int currentLevelNo;
    private Maze maze;
    private JSONArray levelConfigs;
    private Pacman pacman;
    private int numLives;
    private boolean showingReady;
    private int readyCounter;
    private boolean showingGameOver;
    private boolean showingYouWin;

    private GameEngineImpl(String configPath) {
        this.currentLevelNo = 0;
        this.maze = Maze.getInstance();
        this.showingReady = true; // Initially showing the READY! message
        this.readyCounter = 0; // Initialize the ready counter
        this.showingGameOver = false;
        this.showingYouWin = false;
        init(GameConfigurationReader.getInstance(configPath)); // using the singleton pattern to read the configuration
    }

    // Public method to provide access to the single instance
    public static GameEngineImpl getInstance(String configPath) {
        if (instance == null) {
            instance = new GameEngineImpl(configPath);
        }
        return instance;
    }

    private void init(GameConfigurationReader gameConfigurationReader) {
        this.numLives = gameConfigurationReader.getNumLives();
        // Get level configurations
        this.levelConfigs = gameConfigurationReader.getLevelConfigs();
        this.numLevels = levelConfigs.size();
        if (levelConfigs.isEmpty()) {
            System.exit(0);
        }
        // Build the first level's maze now, since the view binds to getPacman()
        // before startGame()/startLevel() ever runs.
        generateNewMaze();
    }

    /**
     * Replaces the current maze with a freshly generated random one (walls,
     * pellets, ghosts and Pac-Man all rebuilt from scratch).
     */
    private void generateNewMaze() {
        maze.clear();
        MazeGenerator mazeGenerator = new MazeGenerator();
        MazeCreator mazeCreator = new MazeCreator(mazeGenerator.generate());
        this.maze = mazeCreator.createMaze();
        this.pacman = this.maze.getPacman();
    }

    @Override
    public void addObserver(Observer observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers() {
        for (Observer observer : observers) {
            if (observer instanceof LivesObserver) {
                observer.update(currentLevel.getNumLives());  // Notify lives observers
            } else if (observer instanceof ScoreObserver) {
                observer.update(currentLevel.getScore());  // Notify score observers
            } else {
                // Using state 1 for "READY!", state 2 for "GAME OVER", state 3 for "YOU WIN!", and 0 to hide
                if (showingGameOver) {
                    observer.update(2);  // Notify to show "GAME OVER"
                } else if (showingYouWin) {
                    observer.update(3);  // Notify to show "YOU WIN!"
                } else if (showingReady) {
                    observer.update(1);  // Notify to show "READY!"
                } else {
                    observer.update(0);  // Notify to hide the text
                }
            }
        }
    }

    @Override
    public Pacman getPacman() {
        return this.pacman;  // Provide access to Pacman
    }

    @Override
    public List<Renderable> getRenderables() {
        return this.currentLevel.getRenderables();
    }

    @Override
    public void moveUp() {
        currentLevel.moveUp();
    }

    @Override
    public void moveDown() {
        currentLevel.moveDown();
    }

    @Override
    public void moveLeft() {
        currentLevel.moveLeft();
    }

    @Override
    public void moveRight() {
        currentLevel.moveRight();
    }

    @Override
    public void startGame() {
        startLevel();
        showingReady = true; // Set to show the READY message
        readyCounter = 0;    // Reset the ready counter
        notifyObservers();
        SoundManager.playTheme();
    }

    private void startLevel() {
        JSONObject levelConfig = (JSONObject) levelConfigs.get(currentLevelNo);
        if (currentLevel == null) {
            // First level of the game: reuse the maze generateNewMaze() already
            // built in init() - the view has already bound its controls to it.
            maze.reset();
        } else {
            // A later level: generate a brand new random maze, including a new
            // Pac-Man and ghosts. GameWindow listens for this via the observer
            // mechanism and rebinds the keyboard commands to the new Pac-Man.
            generateNewMaze();
        }
        this.currentLevel = new LevelImpl(levelConfig, maze, numLives, this);
    }

    public void triggerYouWin() {
        showingYouWin = true;  // Set the flag to show the YOU WIN message
        notifyObservers();     // Notify observers to display the YOU WIN message

        // Clear Pac-Man and ghosts from the screen
        currentLevel.getRenderables().removeIf(renderable ->
                renderable instanceof Pacman || renderable instanceof Ghost
        );

        // Set a timer to exit the game after showing YOU WIN for 5 seconds
        Timeline youWinTimeline = new Timeline(new KeyFrame(Duration.seconds(5), e -> System.exit(0)));
        youWinTimeline.play();  // Start the timeline
    }
    public void triggerGameOver() {
        showingGameOver = true;  // Set the flag to show the GAME OVER message
        notifyObservers();  // Notify observers to display the GAME OVER message

        // Set a timer to exit the game after showing GAME OVER for 5 seconds (about 147 ticks at 34ms per tick)
        Timeline gameOverTimeline = new Timeline(new KeyFrame(Duration.seconds(5), e -> System.exit(0)));
        gameOverTimeline.play();  // Start the timeline
    }


    @Override
    public void tick() {
        if (showingGameOver || showingYouWin) {
            return;  // Do not proceed with normal game ticks if the game is over
        }
        // If we're showing the READY! message, update the counter
        if (showingReady) {
            readyCounter++;
            if (readyCounter >= 100) { // After 100 frames, stop showing READY!
                showingReady = false;
                notifyObservers(); // Notify that the READY! message should be hidden
            }
        } else {
            currentLevel.tick(); // Regular game tick
        }

        if (currentLevel.isLevelFinished()) {
            System.out.println("Level Finished. Current Level: " + currentLevelNo + ", Total Levels: " + numLevels);

            if (currentLevelNo < numLevels - 1) {
                moveToNextLevel();
            } else {
                triggerYouWin(); // Trigger YOU WIN! if it's the last level and finished
            }
        }
    }

    private void moveToNextLevel() {
        currentLevelNo++;
//        System.out.println("Moving to next level: " + currentLevelNo);
        startLevel();  //  load the next level
        showingReady = true;
        readyCounter = 0;
        notifyObservers();  // Notify observers to show READY! again
        SoundManager.playTheme();
    }

    public void resetGameAfterCollision() {
        showingReady = true;  // Set to show the READY message
        readyCounter = 0;     // Reset the ready counter
        notifyObservers();    // Notify that READY should be shown

        // Reset the level and positions of ghosts and Pac-Man
        maze.reset();  // Reset all entities to their starting positions
        SoundManager.playTheme();
    }

    @Override
    public Maze getMaze() {
        return this.maze;
    }

    @Override
    public int getNumLives() {
        return this.numLives;
    }

    @Override
    public int getScore() {
        // currentLevel isn't built yet when GameWindow's constructor queries the
        // score for its initial display, before startGame() has run.
        return this.currentLevel == null ? 0 : this.currentLevel.getScore();
    }
}