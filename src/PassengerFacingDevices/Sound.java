package PassengerFacingDevices;

import java.io.File;
import java.util.HashSet;
import java.util.Set;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

/**
 * Sounds for the panel speakers, played from .mp3 files.
 *
 * If a file is missing or cannot be played, nothing is played.
 * Paths are relative to the folder the program is run from.
 */
final class Sound {

    // Placeholders: put the real sound files at these paths
    static final String BUZZER_FILE = "sounds/buzzer.mp3";
    static final String CHIME_FILE = "sounds/chime.mp3";
    static final String FIRE_ALARM_FILE = "sounds/firealarm.mp3";

    private static final Set<String> warned = new HashSet<>();
    private static MediaPlayer chime;

    /** One fire alarm for the whole building, so ten hall panels turning on play it only once. */
    static final Loop FIRE_ALARM = new Loop(FIRE_ALARM_FILE);

    private Sound() {
    }

    /** Arrival chime for the hall panel. */
    static synchronized void chime() {
        if (chime == null) {
            chime = load(CHIME_FILE);
        }
        if(chime != null) {
            chime.stop();
            play(chime);
        }
    }

    /**
     * Sound that repeats while it is on, like a cabin's buzzer or the fire alarm.
     * Several panels can turn it on; it keeps playing until every one of them turns it off.
     */
    static final class Loop {

        private final String path;
        private final Set<Object> sources = new HashSet<>();
        private MediaPlayer player;

        Loop(String path) {
            this.path = path;
        }

        synchronized void set(Object source, boolean on) {
            if (on) {
                sources.add(source);
            } else {
                sources.remove(source);
            }
            if (player == null) {
                player = load(path);
                if (player == null) {
                    return;
                }
                player.setCycleCount(MediaPlayer.INDEFINITE);
            }
            if (sources.isEmpty()) {
                player.stop();
            } else if (player.getStatus() != MediaPlayer.Status.PLAYING) {
                play(player);
            }
        }
    }

    /** Returns the clip for the file, or null if it is missing or cannot be loaded. */
    private static synchronized MediaPlayer load(String path) {
        File file = new File(path);
        if (!file.isFile()) {
            warnOnce(path, "Sound file " + path + " not found, playing nothing.");
            return null;
        }
        try {
            Media media = new Media(file.toURI().toString());
            MediaPlayer player = new MediaPlayer(media);

            player.setOnError(() ->
                    warnOnce(path, "Could not play " + path + ": " + player.getError())
            );

            return player;
        } catch (RuntimeException e) {
            warnOnce(path, "Could not load " + path + ", playing nothing: " + e.getMessage());
            return null;
        }
    }

    private static void play(MediaPlayer player) {
        if (player == null) {
            return;
        }

        player.play();
    }

    private static synchronized void warnOnce(String key, String message) {
        if (warned.add(key)) {
            System.err.println(message);
        }
    }
}
