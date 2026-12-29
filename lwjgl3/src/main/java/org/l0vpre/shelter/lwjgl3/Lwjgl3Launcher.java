package org.l0vpre.shelter.lwjgl3;

import java.io.File;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import org.l0vpre.shelter.ShelterPrototype;

public class Lwjgl3Launcher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Shelter Prototype");
        config.setWindowedMode(540, 960);
        config.useVsync(true);
        config.setForegroundFPS(60);
        config.setPauseWhenLostFocus(true);

        boolean noAudio = false;
        File artDirectory = null;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--no-audio")) {
                noAudio = true;
            } else if (args[i].equals("--dev")) {
                if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                    artDirectory = new File(args[++i]);
                } else {
                    artDirectory = new File("art/aseprite");
                }
            }
        }

        boolean audioDisabled = noAudio || Boolean.getBoolean("shelter.audio.disabled");
        if (audioDisabled) {
            System.setProperty("shelter.audio.disabled", "true");
            config.disableAudio(true);
        }

        ShelterPrototype prototype = artDirectory == null
                ? new ShelterPrototype()
                : new DesktopDevPrototype(artDirectory);

        new Lwjgl3Application(prototype, config);
    }
}
