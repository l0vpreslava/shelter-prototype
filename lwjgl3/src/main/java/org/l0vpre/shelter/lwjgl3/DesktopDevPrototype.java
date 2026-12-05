package org.l0vpre.shelter.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import org.l0vpre.shelter.ShelterPrototype;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class DesktopDevPrototype extends ShelterPrototype {
    private static final String TAG = "ShelterPrototype";
    private static final long POLL_MILLIS = 100;
    private static final long DEBOUNCE_MILLIS = 300;
    private static final String[] NAMES = {
            "hero", "enemy-melee", "enemy-ranged", "weapon-pistol", "weapon-grenade", "weapon-bow", "barricade",
            "ui-panel", "ui-button", "ui-button-primary", "ui-slot"
    };

    private record Revision(File file, long modified, long size) { }

    private static class AssetState {
        Revision observed;
        Revision submitted;
        long changedAt;
        Path activeDirectory;
    }

    private final File artDirectory;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Map<String, AssetState> assets = new LinkedHashMap<>();
    private long lastPoll;
    private Future<?> pending;
    private String pendingName;
    private Revision pendingRevision;
    private Path pendingDirectory;

    public DesktopDevPrototype(File artDirectory) {
        this.artDirectory = artDirectory.getAbsoluteFile();
        for (String name : NAMES) {
            assets.put(name, new AssetState());
        }
    }

    @Override
    public void create() {
        super.create();
        Gdx.app.log(TAG, "desktop asset watching: " + artDirectory);
    }

    @Override
    public void render() {
        pollSources();
        super.render();
    }

    private Revision sourceRevision(String name) {
        if (name.equals("hero")) {
            File heroAseprite = new File(artDirectory, "hero.aseprite");
            File heroAse = new File(artDirectory, "hero.ase");
            if (!heroAseprite.isFile() && !heroAse.isFile()) {
                name = "placeholder";
            }
        }
        File sourceDirectory = name.startsWith("ui-")
                ? new File(artDirectory.getParentFile(), "ui-drafts") : artDirectory;
        File aseprite = new File(sourceDirectory, name + ".aseprite");
        File ase = new File(sourceDirectory, name + ".ase");
        File source = aseprite;
        if (ase.isFile() && (!aseprite.isFile() || ase.lastModified() > aseprite.lastModified())) {
            source = ase;
        }
        if (!source.isFile()) {
            return null;
        }
        return new Revision(source, source.lastModified(), source.length());
    }

    private void pollSources() {
        if (pending != null && pending.isDone()) {
            finishExport();
        }
        long now = TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
        if (now - lastPoll < POLL_MILLIS) {
            return;
        }
        lastPoll = now;

        for (Map.Entry<String, AssetState> entry : assets.entrySet()) {
            String name = entry.getKey();
            AssetState state = entry.getValue();
            Revision revision = sourceRevision(name);
            if (!Objects.equals(revision, state.observed)) {
                state.observed = revision;
                state.changedAt = now;
                if (revision == null) {
                    state.submitted = null;
                }
            }
            if (revision == null || revision.equals(state.submitted) || pending != null
                    || now - state.changedAt < DEBOUNCE_MILLIS) {
                continue;
            }
            try {
                Path directory = Files.createTempDirectory("shelter-sprite-");
                pendingName = name;
                pendingDirectory = directory;
                pendingRevision = revision;
                state.submitted = revision;
                pending = worker.submit(() -> {
                    export(name, revision, directory);
                    return null;
                });
            } catch (IOException exception) {
                Gdx.app.log(TAG, "sprite reload failed: " + name + ": " + exception.getMessage());
            }
        }
    }

    private void export(String name, Revision revision, Path directory) throws IOException, InterruptedException {
        boolean shortExtension = revision.file().getName().endsWith(".ase");
        Path snapshot = directory.resolve(shortExtension ? "source.ase" : "source.aseprite");
        Files.copy(revision.file().toPath(), snapshot);
        if (!revision.equals(sourceRevision(name))) {
            throw new IOException("Source changed during copy");
        }
        String command = System.getenv("ASEPRITE");
        if (command == null || command.isBlank()) {
            command = "aseprite";
        }
        Path png = directory.resolve("sprite.png");
        Path json = directory.resolve("sprite.json");
        Path log = directory.resolve("export.log");
        Process process = new ProcessBuilder(command, "-b", snapshot.toString(),
                "--sheet", png.toString(), "--data", json.toString(),
                "--format", "json-array", "--sheet-type", "horizontal",
                "--list-tags", "--list-layers", "--list-slices")
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                throw new IOException("Aseprite export timed out");
            }
            if (process.exitValue() != 0 || !Files.isRegularFile(png) || !Files.isRegularFile(json)
                    || Files.size(png) == 0 || Files.size(json) == 0) {
                throw new IOException("Aseprite did not export a valid PNG/JSON pair");
            }
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    private void finishExport() {
        Path directory = pendingDirectory;
        AssetState state = assets.get(pendingName);
        try {
            pending.get();
            if (!pendingRevision.equals(sourceRevision(pendingName))) {
                return;
            }
            FileHandle png = new FileHandle(directory.resolve("sprite.png").toFile());
            FileHandle json = new FileHandle(directory.resolve("sprite.json").toFile());
            replaceSprite(pendingName, png, json);
            deleteExport(state.activeDirectory);
            state.activeDirectory = directory;
            Gdx.app.log(TAG, "sprite reloaded: " + pendingName);
        } catch (ExecutionException exception) {
            Gdx.app.log(TAG, "sprite reload failed: " + pendingName + ": " + exception.getCause().getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            Gdx.app.log(TAG, "sprite reload interrupted");
        } catch (RuntimeException exception) {
            Gdx.app.log(TAG, "sprite reload failed: " + pendingName + ": " + exception.getMessage());
        } finally {
            if (!directory.equals(state.activeDirectory)) {
                deleteExport(directory);
            }
            pending = null;
            pendingName = null;
            pendingRevision = null;
            pendingDirectory = null;
        }
    }

    private void deleteExport(Path directory) {
        if (directory == null) {
            return;
        }
        try {
            for (String name : new String[]{"source.ase", "source.aseprite", "sprite.png", "sprite.json", "export.log"}) {
                Files.deleteIfExists(directory.resolve(name));
            }
            Files.deleteIfExists(directory);
        } catch (IOException exception) {
            Gdx.app.log(TAG, "could not remove temporary export: " + exception.getMessage());
        }
    }

    @Override
    public void dispose() {
        worker.shutdownNow();
        try {
            worker.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        super.dispose();
        deleteExport(pendingDirectory);
        for (AssetState state : assets.values()) {
            deleteExport(state.activeDirectory);
        }
    }
}
