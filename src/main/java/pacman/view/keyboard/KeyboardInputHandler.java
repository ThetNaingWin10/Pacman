package pacman.view.keyboard;

import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import pacman.Command.*;
import pacman.model.entity.dynamic.player.Pacman;

import java.util.HashMap;
import java.util.Map;

/**
 * Responsible for handling keyboard input from player
 */
public class KeyboardInputHandler {

    private Command moveUpCommand;
    private Command moveDownCommand;
    private Command moveLeftCommand;
    private Command moveRightCommand;


    public KeyboardInputHandler(Command moveUp, Command moveDown, Command moveLeft, Command moveRight) {
        this.moveUpCommand = moveUp;
        this.moveDownCommand = moveDown;
        this.moveLeftCommand = moveLeft;
        this.moveRightCommand = moveRight;
    }

    public void handlePressed(KeyEvent keyEvent) { // handling key pressed
        KeyCode keyCode = keyEvent.getCode();
        switch (keyCode) {
            case LEFT:
                moveLeftCommand.execute();
                break;
            case RIGHT:
                moveRightCommand.execute();
                break;
            case DOWN:
                moveDownCommand.execute();
                break;
            case UP:
                moveUpCommand.execute();
                break;
        }
    }
}
