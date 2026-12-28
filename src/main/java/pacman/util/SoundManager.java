package pacman.util;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.net.URL;

/**
 * Plays the game's sound effects and theme jingle using javax.sound.sampled,
 * not javafx.scene.media.
 *
 * javafx.scene.media.AudioClip was tried first: it is backed by a native
 * GStreamer player with a limited pool of simultaneous voices. Replaying it
 * very rapidly (once per pellet eaten) eventually exhausted/leaked that
 * pool, so after enough plays the sound silently stopped firing. A fresh
 * MediaPlayer per call was tried for the theme jingle and leaked native
 * threads outright, hanging the process after enough life losses. Clip is
 * pure-JVM and has no such pool, so one reused instance per sound, rewound
 * on each play, stays reliable no matter how many times it is retriggered.
 */
public final class SoundManager {

    private static final Clip CHOMP = loadClip("/sound/chomp.wav");
    private static final Clip POWER_PELLET = loadClip("/sound/power_pellet.wav");
    private static final Clip GHOST_EATEN = loadClip("/sound/ghost_eaten.wav");
    private static final Clip DEATH = loadClip("/sound/death.wav");
    private static final Clip THEME = loadClip("/sound/theme.wav");

    private SoundManager() {
    }

    private static Clip loadClip(String resource) {
        try {
            URL url = SoundManager.class.getResource(resource);
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(url);
            Clip clip = AudioSystem.getClip();
            clip.open(audioIn);
            return clip;
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
            throw new RuntimeException("Failed to load sound: " + resource, e);
        }
    }

    private static void replay(Clip clip) {
        if (clip.isRunning()) {
            clip.stop();
        }
        clip.setFramePosition(0);
        clip.start();
    }

    public static void playPelletEaten() {
        replay(CHOMP);
    }

    public static void playPowerPelletEaten() {
        replay(POWER_PELLET);
    }

    public static void playGhostEaten() {
        replay(GHOST_EATEN);
    }

    public static void playDeath() {
        replay(DEATH);
    }

    /**
     * Plays the intro/theme jingle, as the arcade game does while "READY!"
     * is shown.
     */
    public static void playTheme() {
        replay(THEME);
    }
}
