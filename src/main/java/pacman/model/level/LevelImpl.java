package pacman.model.level;

import org.json.simple.JSONObject;
import pacman.ConfigurationParseException;
import pacman.Observer.Observer;
import pacman.Observer.Subject;
import pacman.model.engine.GameEngineImpl;
import pacman.model.entity.Renderable;
import pacman.model.entity.dynamic.DynamicEntity;
import pacman.model.entity.dynamic.ghost.Ghost;
import pacman.model.entity.dynamic.ghost.GhostMode;
import pacman.model.entity.dynamic.ghost.GhostPersonality;
import pacman.model.entity.dynamic.physics.Direction;
import pacman.model.entity.dynamic.physics.PhysicsEngine;
import pacman.model.entity.dynamic.physics.Vector2D;
import pacman.model.entity.dynamic.player.Controllable;
import pacman.model.entity.dynamic.player.Pacman;
import pacman.model.entity.staticentity.StaticEntity;
import pacman.model.entity.staticentity.collectable.Collectable;
import pacman.model.entity.staticentity.collectable.Pellet;
import pacman.model.maze.Maze;
import pacman.util.SoundManager;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Concrete implement of Pac-Man level
 */
public class LevelImpl implements Level {

    private static final int START_LEVEL_TIME = 200;
    // How long ghosts stay frightened after a power pellet is eaten, in ticks.
    private static final int FRIGHTENED_DURATION_TICKS = 150;
    private static final int GHOST_EATEN_POINTS = 200;
    private final List<Observer> observers = new ArrayList<>();
    private final Maze maze;
    private List<Renderable> renderables;
    private Controllable player;
    private List<Ghost> ghosts;
    private int tickCount;
    private Map<GhostMode, Double> ghostSpeeds;
    private Map<GhostMode, Integer> modeLengths;
    private int numLives;
    private List<Renderable> collectables;
    private GhostMode currentGhostMode;
    private final Subject subject;
    private int score;
    private int frightenedTicksRemaining;


    public LevelImpl(JSONObject levelConfiguration,
                     Maze maze,int numLives, Subject subject) {
        this.renderables = new ArrayList<>();
        this.maze = maze;
        this.collectables = new ArrayList<>();
        this.tickCount = 0;
        this.modeLengths = new HashMap<>();
        this.currentGhostMode = GhostMode.SCATTER;
        this.numLives = numLives;
        this.subject =subject;
        this.score = 0;

        initLevel(new LevelConfigurationReader(levelConfiguration));
    }

    private void initLevel(LevelConfigurationReader levelConfigurationReader) {
        // Fetch all renderables for the level
        this.renderables = maze.getRenderables();

        // Set up player
        if (!(maze.getControllable() instanceof Controllable)) {
            throw new ConfigurationParseException("Player entity is not controllable");
        }
        this.player = (Controllable) maze.getControllable();
        this.player.setSpeed(levelConfigurationReader.getPlayerSpeed());

        // Set up ghosts
        this.ghosts = maze.getGhosts().stream()
                .map(element -> (Ghost) element)
                .collect(Collectors.toList());
        this.ghostSpeeds = levelConfigurationReader.getGhostSpeeds();

        for (Ghost ghost : this.ghosts) {
            ghost.setSpeeds(ghostSpeeds);
            ghost.setGhostMode(this.currentGhostMode);
        }
        this.modeLengths = levelConfigurationReader.getGhostModeLengths();

        // Reset and repopulate collectables
        if (this.collectables == null) {
            this.collectables = new ArrayList<>();
        }
        this.collectables.clear();  // Clear the list to reset it for the new level
        this.collectables.addAll(maze.getPellets());
        for (Renderable collectable : this.collectables) {
            if (collectable instanceof Pellet) {
                collectable.reset();  // Reset collectable state of each pellet
            }
        }
    }

    @Override
    public List<Renderable> getRenderables() {
        return this.renderables;
    }

    private List<DynamicEntity> getDynamicEntities() {
        return renderables.stream().filter(e -> e instanceof DynamicEntity).map(e -> (DynamicEntity) e).collect(
                Collectors.toList());
    }

    private List<StaticEntity> getStaticEntities() {
        return renderables.stream().filter(e -> e instanceof StaticEntity).map(e -> (StaticEntity) e).collect(
                Collectors.toList());
    }

    @Override
    public void tick() {
        if (frightenedTicksRemaining > 0) {
            // While frightened, the normal scatter/chase timer is paused - ghosts
            // stay frightened for a fixed duration regardless of where that timer
            // was, then resume whichever mode they were in before.
            frightenedTicksRemaining--;
            if (frightenedTicksRemaining == 0) {
                for (Ghost ghost : this.ghosts) {
                    ghost.setGhostMode(this.currentGhostMode);
                }
            }
        } else if (tickCount == modeLengths.get(currentGhostMode)) {

            // update ghost mode
            this.currentGhostMode = GhostMode.getNextGhostMode(currentGhostMode);
            for (Ghost ghost : this.ghosts) {
                ghost.setGhostMode(this.currentGhostMode);
            }

            tickCount = 0;
        }

        if (tickCount % Pacman.PACMAN_IMAGE_SWAP_TICK_COUNT == 0) {
            this.player.switchImage();
        }

        // Update Pac-Man's position
        Vector2D pacmanPosition = player.getPosition();
        Direction pacmanDirection = player.getDirection();

        // Blinky's position feeds into Inky's targeting (see GhostPersonality),
        // so find it once up front.
        Vector2D blinkyPosition = null;
        for (Ghost ghost : this.ghosts) {
            if (ghost.getPersonality() == GhostPersonality.BLINKY) {
                blinkyPosition = ghost.getPosition();
                break;
            }
        }

        // Pass Pac-Man's position/direction (and Blinky's position) to all
        // ghosts before updating their movement.
        for (Ghost ghost : this.ghosts) {
            ghost.updatePlayerPosition(pacmanPosition);
            ghost.updatePlayerDirection(pacmanDirection);
            if (blinkyPosition != null) {
                ghost.updateBlinkyPosition(blinkyPosition);
            }
        }

        // Update the dynamic entities
        List<DynamicEntity> dynamicEntities = getDynamicEntities();

        for (DynamicEntity dynamicEntity : dynamicEntities) {
            maze.updatePossibleDirections(dynamicEntity);
            dynamicEntity.update();
        }

        for (int i = 0; i < dynamicEntities.size(); ++i) {
            DynamicEntity dynamicEntityA = dynamicEntities.get(i);

            // handle collisions between dynamic entities
            for (int j = i + 1; j < dynamicEntities.size(); ++j) {
                DynamicEntity dynamicEntityB = dynamicEntities.get(j);

                if (dynamicEntityA.collidesWith(dynamicEntityB) ||
                        dynamicEntityB.collidesWith(dynamicEntityA)) {
                    dynamicEntityA.collideWith(this, dynamicEntityB);
                    dynamicEntityB.collideWith(this, dynamicEntityA);
                }
            }

            // handle collisions between dynamic entities and static entities
            for (StaticEntity staticEntity : getStaticEntities()) {
                if (dynamicEntityA.collidesWith(staticEntity)) {
                    dynamicEntityA.collideWith(this, staticEntity);
                    PhysicsEngine.resolveCollision(dynamicEntityA, staticEntity);
                }
            }
        }

        tickCount++;
    }

    @Override
    public boolean isPlayer(Renderable renderable) {
        return renderable == this.player;
    }

    @Override
    public boolean isCollectable(Renderable renderable) {
        return maze.getPellets().contains(renderable) && ((Collectable) renderable).isCollectable();
    }

    @Override
    public void moveLeft() {
        player.left();
    }

    @Override
    public void moveRight() {
        player.right();
    }

    @Override
    public void moveUp() {
        player.up();
    }

    @Override
    public void moveDown() {
        player.down();
    }

    @Override
    public boolean isLevelFinished() {
        long remainingPellets = collectables.stream()
                .filter(renderable -> renderable instanceof Pellet && ((Pellet) renderable).isCollectable())
                .count();

        return remainingPellets == 0;
    }



    @Override
    public int getNumLives() {
        return this.numLives;
    }

    private void setNumLives(int numLives) {
        this.numLives = numLives;
    }

    @Override
    public void handleLoseLife() {
        numLives--;
//        System.out.println("Lives remaining: " + numLives);
        subject.notifyObservers();
        SoundManager.playDeath();

        if (numLives > 0) {
            maze.reset();
            ((GameEngineImpl) subject).resetGameAfterCollision();
            for (Renderable renderable : maze.getGhosts()) {
                if (renderable instanceof Ghost) {  // Check if the renderable is a Ghost
                    Ghost ghost = (Ghost) renderable;  // Cast Renderable to Ghost

                    ghost.setSpeeds(ghostSpeeds);  // Reset speeds
                    ghost.setGhostMode(this.currentGhostMode);  // Reset mode

                    Set<Direction> possibleDirections = maze.updatePossibleDirections(ghost);  // Update valid directions
                    ghost.setPossibleDirections(possibleDirections);  // Apply valid directions
                    ghost.update();  // Update the ghost's position based on the new state
                }
            }
        } else {
//            System.out.println("Game Over!");
            renderables.removeIf(renderable ->
                    renderable instanceof Pacman || renderable instanceof Ghost);
            ((GameEngineImpl) subject).triggerGameOver();
        }
    }

    @Override
    public void handleGameEnd() {
        System.exit(0); //for handling game over for now. dummy implementation
    }

    @Override
    public void collect(Collectable collectable) {
        if (collectable instanceof Pellet) {  // Check if the collectable is a Pellet
            Pellet pellet = (Pellet) collectable;

            // Collect the pellet (this will set it to invisible)
            pellet.collect();
            collectables.remove(pellet);

            // Increase score by the pellet's points
            int pointsEarned = pellet.getPoints();
            score += pointsEarned;

            if (pellet.isPowerPellet()) {
                frightenedTicksRemaining = FRIGHTENED_DURATION_TICKS;
                for (Ghost ghost : this.ghosts) {
                    ghost.setGhostMode(GhostMode.FRIGHTENED);
                }
                SoundManager.playPowerPelletEaten();
            } else {
                SoundManager.playPelletEaten();
            }

            // Notify observers about the score change
            subject.notifyObservers();  // This will notify ScoreDisplay to update the score
        }
    }

    @Override
    public void handleGhostEaten(Ghost ghost) {
        score += GHOST_EATEN_POINTS;
        subject.notifyObservers();
        SoundManager.playGhostEaten();

        // Send the ghost straight back to its starting position and restore its
        // (non-frightened) mode, rather than modelling an "eyes returning home"
        // trek - it stops being vulnerable immediately, so it can't be eaten
        // again for free points until the next power pellet.
        ghost.reset();
        ghost.setGhostMode(this.currentGhostMode);
    }

    @Override
    public int getScore() {
        return this.score;
    }

}