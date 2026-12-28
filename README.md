# Pac-Man Game Implementation

## Overview

This project is an implementation of the classic **Pac-Man** game using object-oriented design principles in Java and JavaFX. The game follows key design patterns such as Singleton, Factory Method, Command, and Observer to ensure clean, maintainable, and extensible code.

## Running the game

```
./gradlew run
```

## Features

- **Pac-Man Movement**: Move Pac-Man in four directions (up, down, left, and right) using keyboard input.
- **Random Maze Generation**: Each level's maze is procedurally generated (recursive-backtracker with loop reopening) and validated for full connectivity via BFS, so every pellet and ghost is always reachable.
- **5 Levels**: The game progresses through 5 levels of increasing ghost speed and difficulty, configured in `config.json`.
- **Power Pellets & Frightened Mode**: Eating a power pellet turns all ghosts frightened (blue) for a limited time. Frightened ghosts can be eaten for bonus points and are sent back to their start position instead of costing Pac-Man a life.
- **Classic Ghost Personalities**: Each of the four ghosts has its own distinct hunting behavior based on the original arcade game:
    - **Blinky** (red) — chases Pac-Man's exact position directly.
    - **Pinky** (pink) — ambushes by targeting a few tiles ahead of Pac-Man's current direction.
    - **Inky** (cyan) — targets a point reflected off Blinky's position through a spot ahead of Pac-Man, making its path harder to predict.
    - **Clyde** (orange) — chases like Blinky until close to Pac-Man, then retreats to his own corner.
    - Each ghost also has its own scatter-mode home corner, and all ghosts have a small chance of making a random move instead of their optimal one, so their paths aren't perfectly predictable.
- **Ghost AI**: Ghosts alternate between chase, scatter, and frightened modes to track or flee from Pac-Man.
- **Score Tracking**: Keep track of the player's score based on pellets collected, power pellets, and ghosts eaten while frightened.
- **Lives Tracking**: The number of lives Pac-Man has left is displayed on the UI.
- **Game States**: The game displays states such as "Ready!" and "Game Over" to indicate the current game status.
- **Extensibility**: The design supports the easy addition of new game elements using the implemented design patterns.


## Design Patterns

### Singleton
- **Classes Involved**:
    - `Maze`, `GameEngineImpl`, `GameConfigurationReader`
- **Role**: Ensures that only one instance of critical classes (like the game engine, maze, and configuration reader) exists throughout the game lifecycle.
- **Benefits**: Enforces a single global point of access to critical resources like game state, maze layout, and configuration settings.

### Factory Method
- **Classes Involved**:
    - `GameEntityFactory` (interface), `PacmanFactory`, `GhostFactory`, `PelletFactory`, `WallFactory`
- **Role**: Encapsulates the creation of different game entities (Pacman, Ghosts, Pellets including power pellets, Walls) in specialized factory classes.
- **Benefits**: Simplifies the `MazeCreator` class and makes it easy to add new entity types without modifying the core logic.

### Observer
- **Classes Involved**:
    - `Subject` (interface), `Observer` (interface), `LivesObserver`, `ScoreObserver`, `GameEngineImpl`, `LivesDisplay`, `ScoreDisplay`,`ReadyEndDisplay`
- **Role**: Enables the game engine to notify observers (UI elements) when the game state changes (e.g., lives, score).
- **Benefits**: Decouples the game logic from the UI, allowing the UI to be updated automatically when the game state changes.

### Command
- **Classes Involved**:
    - `Command` (interface), `MoveUpCommand`, `MoveDownCommand`, `MoveLeftCommand`, `MoveRightCommand`, `KeyboardInputHandler`
- **Role**: Encapsulates player input actions (move up, down, left, right) into command objects, allowing for flexible control over character movement.
- **Benefits**: Adds flexibility by decoupling user inputs from their actions, making the code easier to extend or modify for new input methods or commands.

### Ghost Behavior
- **Classes Involved**:
    - `GhostImpl`, `GhostPersonality` (enum: `BLINKY`, `PINKY`, `INKY`, `CLYDE`), `GhostMode` (enum: `CHASE`, `SCATTER`, `FRIGHTENED`)
- **Role**: Each ghost's chase-target calculation is driven by its assigned `GhostPersonality`, giving every ghost a distinct, manual-accurate targeting strategy while sharing a single movement implementation.
- **Benefits**: Keeps all ghosts' pathfinding and mode-switching logic in one place while still producing four visibly different personalities.
