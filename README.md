# Pac-Man Game Implementation

## Overview

This project is an implementation of the classic **Pac-Man** game using object-oriented design principles in Java. The game follows key design patterns such as Singleton, Factory Method, Command, and Observer to ensure clean, maintainable, and extensible code.

## Features

- **Pac-Man Movement**: Move Pac-Man in four directions (up, down, left, and right) using keyboard input.
- **Ghost AI**: Ghosts alternate between chase and scatter modes to track Pac-Man's position.
- **Score Tracking**: Keep track of the player's score based on the number of pellets collected.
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
- **Role**: Encapsulates the creation of different game entities (Pacman, Ghosts, Pellets, Walls) in specialized factory classes.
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
