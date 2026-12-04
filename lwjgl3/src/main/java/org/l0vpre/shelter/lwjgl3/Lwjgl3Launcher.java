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
        config.disableAudio(true);

        ShelterPrototype prototype = new ShelterPrototype();

        if (args.length > 0 && args[0].equals("--dev")) {
            File artDirectory = new File(args.length > 1 ? args[1] : "art/aseprite");
            prototype = new DesktopDevPrototype(artDirectory);
        }

        new Lwjgl3Application(prototype, config);
    }
}
