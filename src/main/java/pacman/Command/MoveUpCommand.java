package pacman.Command;

import pacman.model.entity.dynamic.player.Pacman;

public class MoveUpCommand implements Command {
    private Pacman pacman;

    public MoveUpCommand(Pacman pacman) {
        this.pacman = pacman;
    }

    public void setPacman(Pacman pacman) {
        this.pacman = pacman;
    }

    @Override
    public void execute() {
        pacman.up();  // Pac-Man moves up
    }
}
