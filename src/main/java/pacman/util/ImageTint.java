package pacman.util;

import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import java.util.HashMap;
import java.util.Map;

/**
 * Recolours a loaded image's "body" colour (its single most common opaque
 * colour) to a new colour, leaving every other painted detail - like a
 * ghost's white eyes and blue pupils - untouched, so a single sprite can be
 * reused for a visually distinct variant (e.g. a power pellet, a coloured
 * ghost, or a frightened ghost) without needing a separate art asset.
 */
public final class ImageTint {

    private ImageTint() {
    }

    public static Image tint(Image source, Color color) {
        int width = (int) source.getWidth();
        int height = (int) source.getHeight();
        PixelReader reader = source.getPixelReader();

        int bodyColorKey = findMostCommonOpaqueColor(reader, width, height);
        Color newBodyColor = Color.color(color.getRed(), color.getGreen(), color.getBlue());

        WritableImage tinted = new WritableImage(width, height);
        PixelWriter writer = tinted.getPixelWriter();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color original = reader.getColor(x, y);
                if (original.getOpacity() == 0) {
                    writer.setColor(x, y, Color.TRANSPARENT);
                } else if (colorKey(original) == bodyColorKey) {
                    writer.setColor(x, y, Color.color(newBodyColor.getRed(), newBodyColor.getGreen(),
                            newBodyColor.getBlue(), original.getOpacity()));
                } else {
                    writer.setColor(x, y, original);
                }
            }
        }

        return tinted;
    }

    private static int findMostCommonOpaqueColor(PixelReader reader, int width, int height) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color color = reader.getColor(x, y);
                if (color.getOpacity() > 0) {
                    counts.merge(colorKey(color), 1, Integer::sum);
                }
            }
        }
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(0);
    }

    private static int colorKey(Color color) {
        int r = (int) Math.round(color.getRed() * 255);
        int g = (int) Math.round(color.getGreen() * 255);
        int b = (int) Math.round(color.getBlue() * 255);
        return (r << 16) | (g << 8) | b;
    }

    /**
     * Flips an image left-to-right, so a sprite drawn facing one direction
     * can be reused to face the opposite direction (e.g. a ghost's eyes).
     */
    public static Image mirrorHorizontally(Image source) {
        int width = (int) source.getWidth();
        int height = (int) source.getHeight();
        WritableImage mirrored = new WritableImage(width, height);
        PixelReader reader = source.getPixelReader();
        PixelWriter writer = mirrored.getPixelWriter();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                writer.setColor(width - 1 - x, y, reader.getColor(x, y));
            }
        }

        return mirrored;
    }
}
