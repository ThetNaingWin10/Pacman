package pacman.Command;

import pacman.model.entity.dynamic.player.Pacman;

public class MoveRightCommand implements Command {
    private Pacman pacman;

    public MoveRightCommand(Pacman pacman) {
        this.pacman = pacman;
    }

    public void setPacman(Pacman pacman) {
        this.pacman = pacman;
    }

    @Override
    public void execute() {
        pacman.right();  // Pac-Man moves right
    }
}
