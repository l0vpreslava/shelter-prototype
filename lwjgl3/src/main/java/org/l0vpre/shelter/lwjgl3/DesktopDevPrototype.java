package org.l0vpre.shelter.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import org.l0vpre.shelter.ShelterPrototype;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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

    private final File artDirectory;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    private record Revision(File file, long modified, long size) { }

    private Revision observed;
    private Revision submitted;
    private long changedAt;
    private long lastPoll;
    private boolean firstScan = true;

    private Future<?> pending;
    private Revision pendingRevision;
    private Path pendingDirectory;
    private Path activeDirectory;

    public DesktopDevPrototype(File artDirectory) {
        this.artDirectory = artDirectory.getAbsoluteFile();
    }

    @Override
    public void create() {
        super.create();
        Gdx.app.log(TAG, "desktop asset watching: " + artDirectory);
    }

    @Override
    public void render() {
        pollSource();
        super.render();
    }

    private Revision sourceRevision() {
        File aseprite = new File(artDirectory, "placeholder.aseprite");
        File ase = new File(artDirectory, "placeholder.ase");
        File source = aseprite;

        if (ase.isFile() && (!aseprite.isFile() || ase.lastModified() > aseprite.lastModified())) {
            source = ase;
        }

        if (!source.isFile()) {
            return null;
        }

        return new Revision(source, source.lastModified(), source.length());
    }

    private void pollSource() {
        if (pending != null && pending.isDone()) {
            finishExport();
        }

        long now = TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
        if (now - lastPoll < POLL_MILLIS) {
            return;
        }
        lastPoll = now;

        Revision revision = sourceRevision();

        if (firstScan || !Objects.equals(revision, observed)) {
            firstScan = false;
            observed = revision;
            changedAt = now;

            if (revision == null) {
                submitted = null;
                Gdx.app.log(TAG, "sprite reload failed: placeholder source not found; keeping current sprite");
            }
            return;
        }

        if (revision == null || revision.equals(submitted) || pending != null
                || now - changedAt < DEBOUNCE_MILLIS) {
            return;
        }

        submitted = revision;

        try {
            pendingDirectory = Files.createTempDirectory("shelter-sprite-");
            pendingRevision = revision;
            Path directory = pendingDirectory;
            pending = worker.submit(() -> {
                export(revision, directory);
                return null;
            });
        } catch (IOException exception) {
            Gdx.app.log(TAG, "sprite reload failed: " + exception.getMessage());
        }
    }

    private void export(Revision revision, Path directory) throws IOException, InterruptedException {
        // CLI читает снимок, а не файл, который художница может сохранить снова.
        boolean shortExtension = revision.file().getName().endsWith(".ase");
        Path snapshot = directory.resolve(shortExtension ? "source.ase" : "source.aseprite");
        Files.copy(revision.file().toPath(), snapshot);

        if (!revision.equals(sourceRevision())) {
            throw new IOException("Source changed during copy");
        }

        String command = System.getenv("ASEPRITE");
        if (command == null || command.isBlank()) {
            command = "aseprite";
        }

        Path png = directory.resolve("placeholder.png");
        Path json = directory.resolve("placeholder.json");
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

        try {
            pending.get();

            // Не публикуем устаревший результат, если уже появился следующий save.
            if (!pendingRevision.equals(sourceRevision())) {
                return;
            }

            FileHandle png = new FileHandle(directory.resolve("placeholder.png").toFile());
            FileHandle json = new FileHandle(directory.resolve("placeholder.json").toFile());
            replaceSprite(png, json);

            deleteExport(activeDirectory);
            activeDirectory = directory;
            Gdx.app.log(TAG, "sprite reloaded: " + pendingRevision.file().getName()
                    + " revision=" + pendingRevision.modified());
        } catch (ExecutionException exception) {
            Gdx.app.log(TAG, "sprite reload failed: " + exception.getCause().getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            Gdx.app.log(TAG, "sprite reload interrupted");
        } catch (RuntimeException exception) {
            Gdx.app.log(TAG, "sprite reload failed: " + exception.getMessage());
        } finally {
            if (!directory.equals(activeDirectory)) {
                deleteExport(directory);
            }
            pending = null;
            pendingRevision = null;
            pendingDirectory = null;
        }
    }

    private void deleteExport(Path directory) {
        if (directory == null) {
            return;
        }

        try {
            for (String name : new String[]{"source.ase", "source.aseprite", "placeholder.png",
                    "placeholder.json", "export.log"}) {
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
        deleteExport(activeDirectory);
    }
}
