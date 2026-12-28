package pacman.model.level;

import org.json.simple.JSONObject;
import pacman.ConfigurationParseException;
import pacman.model.entity.dynamic.ghost.GhostMode;

import java.util.HashMap;
import java.util.Map;

/**
 * Helper class to read JSONObject to retrieve level configuration details
 */
public class LevelConfigurationReader {

    private final JSONObject levelConfiguration;

    public LevelConfigurationReader(JSONObject levelConfiguration) {
        this.levelConfiguration = levelConfiguration;
    }

    /**
     * Retrieves the player's speed for the level
     * @return the player's speed for the level
     */
    public double getPlayerSpeed(){
        return ((Number) levelConfiguration.get("pacmanSpeed")).doubleValue();
    }

    /**
     * Retrieves the lengths of the ghost modes in seconds
     * @return the lengths of the ghost modes in seconds
     */
    public Map<GhostMode, Integer> getGhostModeLengths(){
        Map<GhostMode, Integer> ghostModeLengths = new HashMap<>();
        JSONObject modeLengthsObject = (JSONObject) levelConfiguration.get("modeLengths");
        ghostModeLengths.put(GhostMode.CHASE, ((Number) modeLengthsObject.get("chase")).intValue());
        ghostModeLengths.put(GhostMode.SCATTER, ((Number) modeLengthsObject.get("scatter")).intValue());
        return ghostModeLengths;
    }


    /**
     * Retrieves the speeds of the ghosts for each ghost mode
     * @return the speeds of the ghosts for each ghost mode
     */
    public Map<GhostMode, Double> getGhostSpeeds(){
        Map<GhostMode, Double> ghostSpeeds = new HashMap<>();
        JSONObject ghostSpeed = (JSONObject) levelConfiguration.get("ghostSpeed");
        double scatterSpeed = ((Number) ghostSpeed.get("scatter")).doubleValue();
        ghostSpeeds.put(GhostMode.CHASE, ((Number) ghostSpeed.get("chase")).doubleValue());
        ghostSpeeds.put(GhostMode.SCATTER, scatterSpeed);

        // Optional: if a level config doesn't specify a frightened speed, fall
        // back to half scatter speed, so ghosts noticeably slow down and become
        // easier to evade/eat while frightened, without requiring every config
        // to list it explicitly.
        Object frightenedSpeed = ghostSpeed.get("frightened");
        ghostSpeeds.put(GhostMode.FRIGHTENED,
                frightenedSpeed != null ? ((Number) frightenedSpeed).doubleValue() : scatterSpeed * 0.5);
        return ghostSpeeds;
    }

}
