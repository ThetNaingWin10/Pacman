package pacman.Command;

import pacman.model.entity.dynamic.player.Pacman;

public class MoveDownCommand implements Command {
    private Pacman pacman;

    public MoveDownCommand(Pacman pacman) {
        this.pacman = pacman;
    }

    public void setPacman(Pacman pacman) {
        this.pacman = pacman;
    }

    @Override
    public void execute() {
        pacman.down();  // Pac-Man moves down
    }
}
