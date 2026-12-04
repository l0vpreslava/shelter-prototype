package org.l0vpre.shelter;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class ShelterPrototype extends ApplicationAdapter {
    private static final String TAG = "ShelterPrototype";
    private static final int WORLD_WIDTH = 540;
    private static final int WORLD_HEIGHT = 960;
    private static final int FIELD_X = 16;
    private static final int FIELD_Y = 168;
    private static final int FIELD_WIDTH = 508;
    private static final int FIELD_HEIGHT = 720;
    private static final int PANEL_X = 16;
    private static final int PANEL_Y = 16;
    private static final int PANEL_WIDTH = 508;
    private static final int PANEL_HEIGHT = 112;
    private static final int STATUS_X = 16;
    private static final int STATUS_Y = 144;
    private static final int STATUS_WIDTH = 508;
    private static final int STATUS_HEIGHT = 12;
    private static final int BARRICADE_X = 32;
    private static final int BARRICADE_Y = 260;
    private static final int BARRICADE_WIDTH = 476;
    private static final int BARRICADE_HEIGHT = 20;
    private static final int HERO_X = 270;
    private static final int HERO_Y = 210;
    private static final int HERO_SIZE = 64;
    private static final int ENEMY_SIZE = 48;
    private static final float MAX_DELTA = 0.1f;
    private static final int GRID_X = 54;
    private static final int CELL_SIZE = 48;

    private final boolean adaptivePortrait;
    private float worldHeight = WORLD_HEIGHT;
    private FitViewport viewport;
    private final Matrix4 screenProjection = new Matrix4();
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private SpriteSheet sprite;
    private double elapsedMillis;

    private final GameSession session = new GameSession();
    private final Vector2 touch = new Vector2();
    private int selectedRow = -1;
    private int selectedColumn = -1;
    private ItemInstance selectedItem;
    private int previewRow = -1;
    private int previewColumn = -1;
    private boolean invalidMove;
    private boolean noWeapon;
    private boolean confirmingDelete;
    private boolean shelfFull;
    private boolean spaceHeld;
    private boolean paused;
    private boolean skipNextDelta;

    public ShelterPrototype() {
        this(true);
    }

    public ShelterPrototype(boolean adaptivePortrait) {
        this.adaptivePortrait = adaptivePortrait;
    }

    @Override
    public void create() {
        viewport = new FitViewport(WORLD_WIDTH, WORLD_HEIGHT, new OrthographicCamera());
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        font.getData().setScale(1.5f);
        sprite = new SpriteSheet(Gdx.files.internal("sprites/placeholder.png"),
                Gdx.files.internal("sprites/placeholder.json"));

        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (button == Input.Buttons.RIGHT && session.getState() == GameSession.State.PREPARING) {
                    cancelSelection();
                    return true;
                }
                return handleTouch(screenX, screenY);
            }

            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                updatePreview(screenX, screenY);
                return false;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.SPACE) {
                    if (!spaceHeld) {
                        session.useAbility();
                        spaceHeld = true;
                    }
                    return true;
                }
                if (keycode == Input.Keys.ESCAPE) {
                    if (session.getState() == GameSession.State.PREPARING) {
                        if (selectedItem != null) {
                            cancelSelection();
                        }
                    } else if (session.getState() == GameSession.State.PLAYING) {
                        session.pause();
                    } else if (session.getState() == GameSession.State.PAUSED) {
                        continueRun();
                    }
                    return true;
                }
                return false;
            }

            @Override
            public boolean keyUp(int keycode) {
                if (keycode == Input.Keys.SPACE) {
                    spaceHeld = false;
                    return true;
                }
                return false;
            }
        });

        Gdx.app.log(TAG, "create");
    }

    private boolean handleTouch(int screenX, int screenY) {
        touch.set(screenX, screenY);
        viewport.unproject(touch);
        GameSession.State state = session.getState();
        float middle = worldHeight / 2f;

        if (state == GameSession.State.PREPARING) {
            float gridY = middle - 216;
            if (confirmingDelete && touch.y >= gridY - 196 && touch.y <= gridY - 146) {
                if (touch.x >= 54 && touch.x < 260) {
                    session.getInventory().confirmDelete();
                    cancelSelection();
                } else if (touch.x >= 280 && touch.x <= 486) {
                    session.getInventory().cancelDelete();
                    confirmingDelete = false;
                }
                return true;
            }
            if (confirmingDelete) {
                return true;
            }
            if (touch.y >= gridY + 515 && touch.y <= gridY + 565
                    && touch.x >= GRID_X && touch.x < GRID_X + 432) {
                int offer = (int) ((touch.x - GRID_X) / 144);
                if (session.getSupply().getOffer(offer) != null) {
                    shelfFull = !session.getSupply().take(offer, session.getInventory());
                }
                return true;
            }
            if (touch.x >= GRID_X && touch.x < GRID_X + CELL_SIZE * Backpack.SIZE
                    && touch.y >= gridY && touch.y < gridY + CELL_SIZE * Backpack.SIZE) {
                selectedColumn = (int) ((touch.x - GRID_X) / CELL_SIZE);
                selectedRow = Backpack.SIZE - 1 - (int) ((touch.y - gridY) / CELL_SIZE);
                if (selectedItem == null) {
                    selectedItem = session.getBackpack().itemAt(selectedRow, selectedColumn);
                    invalidMove = false;
                } else if (session.getInventory().toBackpack(selectedItem, selectedRow, selectedColumn)) {
                    cancelSelection();
                } else {
                    previewRow = selectedRow;
                    previewColumn = selectedColumn;
                    invalidMove = true;
                }
                return true;
            }
            if (touch.y >= gridY - 58 && touch.y < gridY - 10
                    && touch.x >= GRID_X && touch.x < GRID_X + 432) {
                int slot = (int) ((touch.x - GRID_X) / 72);
                selectedItem = session.getInventory().getShelfItem(slot);
                previewRow = -1;
                previewColumn = -1;
                invalidMove = false;
                return true;
            }
            if (touch.y >= gridY - 126 && touch.y <= gridY - 76) {
                if (touch.x >= 54 && touch.x < 260 && selectedItem != null) {
                    if (session.getInventory().toShelf(selectedItem)) {
                        cancelSelection();
                    } else {
                        invalidMove = true;
                    }
                } else if (touch.x >= 280 && touch.x <= 486 && selectedItem != null) {
                    confirmingDelete = session.getInventory().requestDelete(selectedItem);
                }
                return true;
            }
            if (touch.y >= gridY - 196 && touch.y <= gridY - 146) {
                if (touch.x >= 54 && touch.x < 260) {
                    cancelSelection();
                } else if (touch.x >= 280 && touch.x <= 486) {
                    startWave();
                }
                return true;
            }
            return false;
        }

        if (state == GameSession.State.PLAYING && touch.x >= 340 && touch.x <= 524
                && touch.y >= 184 && touch.y <= 248) {
            session.useAbility();
            return true;
        }

        if (state == GameSession.State.PLAYING && touch.x >= 410 && touch.x <= 524
                && touch.y >= worldHeight - 68 && touch.y <= worldHeight - 8) {
            session.pause();
            return true;
        }

        if (touch.x >= 150 && touch.x <= 390) {
            if (touch.y >= middle && touch.y <= middle + 64) {
                if (state == GameSession.State.PAUSED) {
                    continueRun();
                } else if (state == GameSession.State.WAVE_COMPLETE) {
                    cancelSelection();
                    session.openSupply();
                } else if (state != GameSession.State.PLAYING) {
                    startRun();
                }
                return true;
            }
            if (touch.y >= middle - 84 && touch.y <= middle - 20
                    && state != GameSession.State.MENU && state != GameSession.State.PLAYING) {
                session.menu();
                return true;
            }
        }
        return false;
    }

    private void cancelSelection() {
        selectedItem = null;
        confirmingDelete = false;
        shelfFull = false;
        if (session.getInventory() != null) {
            session.getInventory().cancelDelete();
        }
        previewRow = -1;
        previewColumn = -1;
        selectedRow = -1;
        selectedColumn = -1;
        invalidMove = false;
    }

    private void startWave() {
        cancelSelection();
        noWeapon = !session.startWave();
        skipNextDelta = true;
    }

    private void updatePreview(int screenX, int screenY) {
        if (session.getState() != GameSession.State.PREPARING || selectedItem == null) {
            return;
        }
        touch.set(screenX, screenY);
        viewport.unproject(touch);
        float gridY = worldHeight / 2f - 216;
        if (touch.x >= GRID_X && touch.x < GRID_X + CELL_SIZE * Backpack.SIZE
                && touch.y >= gridY && touch.y < gridY + CELL_SIZE * Backpack.SIZE) {
            previewColumn = (int) ((touch.x - GRID_X) / CELL_SIZE);
            previewRow = Backpack.SIZE - 1 - (int) ((touch.y - gridY) / CELL_SIZE);
            invalidMove = !session.getBackpack().canPlace(selectedItem, previewRow, previewColumn);
        } else {
            previewRow = -1;
            previewColumn = -1;
        }
    }

    private void startRun() {
        session.start();
        noWeapon = false;
        cancelSelection();
        elapsedMillis = 0;
        skipNextDelta = true;
    }

    private void continueRun() {
        noWeapon = !session.resume();
        skipNextDelta = true;
    }

    @Override
    public void render() {
        float delta = Math.min(Gdx.graphics.getDeltaTime(), MAX_DELTA);

        if (paused || skipNextDelta) {
            delta = 0;
            skipNextDelta = false;
        }

        update(delta);
        draw();
    }

    private void update(float delta) {
        session.update(delta, FIELD_Y + FIELD_HEIGHT + worldHeight - WORLD_HEIGHT - ENEMY_SIZE / 2f);
        if (session.getState() == GameSession.State.PLAYING) {
            elapsedMillis += delta * 1000.0;
        }
    }

    private void draw() {
        ScreenUtils.clear(0.12f, 0.16f, 0.17f, 1f);

        int screenWidth = Gdx.graphics.getWidth();
        int screenHeight = Gdx.graphics.getHeight();
        HdpiUtils.glViewport(0, 0, screenWidth, screenHeight);
        screenProjection.setToOrtho2D(0, 0, screenWidth, screenHeight);
        shapes.setProjectionMatrix(screenProjection);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.14f, 0.19f, 0.20f, 1f);
        shapes.rect(0, 0, viewport.getScreenX(), screenHeight);
        int rightEdge = viewport.getScreenX() + viewport.getScreenWidth();
        shapes.rect(rightEdge, 0, screenWidth - rightEdge, screenHeight);
        shapes.end();

        viewport.apply();

        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.09f, 0.12f, 0.16f, 1f);
        shapes.rect(0, 0, WORLD_WIDTH, worldHeight);
        shapes.setColor(0.16f, 0.22f, 0.23f, 1f);
        shapes.rect(FIELD_X, FIELD_Y, FIELD_WIDTH, FIELD_HEIGHT + worldHeight - WORLD_HEIGHT);
        shapes.setColor(0.12f, 0.15f, 0.19f, 1f);
        shapes.rect(PANEL_X, PANEL_Y, PANEL_WIDTH, PANEL_HEIGHT);
        shapes.setColor(0.34f, 0.38f, 0.39f, 1f);
        shapes.rect(STATUS_X, STATUS_Y, STATUS_WIDTH, STATUS_HEIGHT);
        shapes.setColor(0.52f, 0.38f, 0.25f, 1f);
        shapes.rect(BARRICADE_X, BARRICADE_Y, BARRICADE_WIDTH, BARRICADE_HEIGHT);
        Battle battle = session.getBattle();
        if (battle != null && session.getState() != GameSession.State.MENU) {
            for (Enemy enemy : battle.getEnemies()) {
                shapes.setColor(enemy.getRed(), enemy.getGreen(), enemy.getBlue(), 1f);
                shapes.rect(enemy.getX() - ENEMY_SIZE / 2f, enemy.getY() - ENEMY_SIZE / 2f,
                        ENEMY_SIZE, ENEMY_SIZE);
            }
        }
        shapes.end();

        if (battle != null && session.getState() != GameSession.State.MENU
                && session.getWave() != null && battle.isShotVisible()
                && !battle.isGameOver() && !session.getWave().isComplete()) {
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(1f, 0.9f, 0.3f, 1f);
            shapes.line(HERO_X, HERO_Y, battle.getShotX(), battle.getShotY());
            shapes.end();
        }

        if (battle != null && session.getState() != GameSession.State.MENU
                && session.getWave() != null && !battle.isGameOver() && !session.getWave().isComplete()) {
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(0.4f, 0.8f, 1f, 1f);
            for (Enemy enemy : battle.getEnemies()) {
                if (enemy.isShotVisible() && enemy.getHp() > 0) {
                    shapes.line(enemy.getX(), enemy.getY(), enemy.getX(),
                            BARRICADE_Y + BARRICADE_HEIGHT);
                }
            }
            shapes.end();
        }

        TextureRegion frame = sprite.frameAt((long) elapsedMillis);
        float scale = HERO_SIZE / (float) Math.max(frame.getRegionWidth(), frame.getRegionHeight());
        float width = frame.getRegionWidth() * scale;
        float height = frame.getRegionHeight() * scale;

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.draw(frame, HERO_X - width / 2f, HERO_Y - height / 2f, width, height);
        if (battle != null && session.getState() != GameSession.State.MENU) {
            font.draw(batch, "Wave 1 demo   HP: " + session.getBarricade().getHp()
                    + "   Kills: " + battle.getKills(), FIELD_X, worldHeight - 24);
            for (Enemy enemy : battle.getEnemies()) {
                font.draw(batch, "HP: " + enemy.getHp(), enemy.getX() - 28,
                        enemy.getY() + ENEMY_SIZE / 2f + 20);
            }
        }
        font.draw(batch, "Inventory", PANEL_X + 20, PANEL_Y + PANEL_HEIGHT - 24);
        batch.end();

        if (session.getState() == GameSession.State.PREPARING) {
            drawBackpack();
        } else {
            drawControls();
        }
    }

    private void drawBackpack() {
        float gridY = worldHeight / 2f - 216;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.09f, 0.12f, 0.15f, 1f);
        shapes.rect(24, gridY - 210, 492, 790);
        for (int offer = 0; offer < 3; offer++) {
            if (session.getSupply().getOffer(offer) != null) {
                shapes.setColor(0.35f, 0.55f, 0.78f, 1f);
            } else {
                shapes.setColor(0.22f, 0.25f, 0.27f, 1f);
            }
            shapes.rect(GRID_X + offer * 144 + 2, gridY + 515, 140, 50);
        }
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                if (session.getBackpack().isOpen(row, column)) {
                    shapes.setColor(0.38f, 0.55f, 0.45f, 1f);
                } else {
                    shapes.setColor(0.22f, 0.25f, 0.27f, 1f);
                }
                if (session.getBackpack().itemAt(row, column) != null) {
                    shapes.setColor(0.35f, 0.55f, 0.78f, 1f);
                }
                if (selectedItem != null && previewRow >= 0) {
                    for (Cell cell : selectedItem.getDefinition().getCells()) {
                        if (row == previewRow + cell.row() && column == previewColumn + cell.column()) {
                            if (invalidMove) {
                                shapes.setColor(0.75f, 0.25f, 0.25f, 1f);
                            } else {
                                shapes.setColor(0.25f, 0.75f, 0.45f, 1f);
                            }
                        }
                    }
                } else if (row == selectedRow && column == selectedColumn) {
                    shapes.setColor(0.75f, 0.61f, 0.30f, 1f);
                }
                shapes.rect(GRID_X + column * CELL_SIZE + 2,
                        gridY + (Backpack.SIZE - 1 - row) * CELL_SIZE + 2,
                        CELL_SIZE - 4, CELL_SIZE - 4);
            }
        }
        for (int slot = 0; slot < Inventory.SHELF_SIZE; slot++) {
            if (session.getInventory().getShelfItem(slot) == null) {
                shapes.setColor(0.22f, 0.25f, 0.27f, 1f);
            } else if (session.getInventory().getShelfItem(slot) == selectedItem) {
                shapes.setColor(0.75f, 0.61f, 0.30f, 1f);
            } else {
                shapes.setColor(0.35f, 0.55f, 0.78f, 1f);
            }
            shapes.rect(GRID_X + slot * 72 + 2, gridY - 56, 68, 46);
        }
        shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
        if (!confirmingDelete) {
            shapes.rect(54, gridY - 126, 206, 50);
            shapes.rect(280, gridY - 126, 206, 50);
        }
        shapes.rect(54, gridY - 196, 206, 50);
        shapes.rect(280, gridY - 196, 206, 50);
        shapes.end();

        batch.begin();
        String label = "Backpack";
        if (selectedItem != null) {
            label = invalidMove ? "Cannot place here" : "Choose destination";
        } else if (selectedRow >= 0) {
            ItemInstance selected = session.getBackpack().itemAt(selectedRow, selectedColumn);
            if (selected == null) {
                label = "Row: " + selectedRow + "  Column: " + selectedColumn;
            } else {
                label = selected.getDefinition().getName() + "  Quality: " + selected.getQuality();
            }
        }
        if (noWeapon && !session.getBackpack().hasWeapon()) {
            label = "Put a weapon in backpack";
        } else if (confirmingDelete) {
            label = "Delete selected item?";
        } else if (shelfFull) {
            label = "Shelf full";
        }
        for (int offer = 0; offer < 3; offer++) {
            if (session.getSupply().getOffer(offer) != null) {
                font.draw(batch, "Pistol", GRID_X + offer * 144 + 14, gridY + 548);
            }
        }
        font.draw(batch, label, GRID_X, gridY + 470);
        if (selectedItem != null) {
            font.draw(batch, selectedItem.getDefinition().getName() + "  Quality: "
                    + selectedItem.getQuality(), GRID_X, gridY + 495);
        }
        if (confirmingDelete) {
            font.draw(batch, "Confirm", 80, gridY - 162);
            font.draw(batch, "Cancel", 310, gridY - 162);
        } else {
            font.draw(batch, "To shelf", 80, gridY - 92);
            font.draw(batch, "Delete", 310, gridY - 92);
            font.draw(batch, "Cancel", 80, gridY - 162);
            font.draw(batch, "Start wave", 292, gridY - 162);
        }
        batch.end();
    }

    private void drawControls() {
        GameSession.State state = session.getState();
        float middle = worldHeight / 2f;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
        if (state == GameSession.State.PLAYING) {
            shapes.rect(410, worldHeight - 68, 114, 60);
            shapes.rect(340, 184, 184, 64);
        } else {
            shapes.rect(150, middle, 240, 64);
            if (state != GameSession.State.MENU) {
                shapes.rect(150, middle - 84, 240, 64);
            }

        }
        shapes.end();

        batch.begin();
        if (state == GameSession.State.PLAYING) {
            font.draw(batch, "Pause", 425, worldHeight - 28);
            String ability = "Pulse ready";
            if (session.getAbilityCooldown() > 0) {
                ability = "Pulse: " + (int) Math.ceil(session.getAbilityCooldown()) + "s";
            }
            font.draw(batch, ability, 354, 226);
        } else {
            String title = "Shelter Prototype";
            String action = "Play";
            if (state == GameSession.State.PAUSED) {
                title = "Paused";
                action = "Continue";
            } else if (state == GameSession.State.GAME_OVER) {
                title = "Game Over";
                action = "Retry";
            } else if (state == GameSession.State.WAVE_COMPLETE) {
                title = "Wave complete";
                action = "Supply";
            }
            font.draw(batch, title, 160, middle + 125);
            if (state == GameSession.State.PAUSED && noWeapon) {
                font.draw(batch, "Put a weapon in backpack", 95, middle + 90);
            }
            font.draw(batch, action, 195, middle + 43);
            if (state != GameSession.State.MENU) {
                font.draw(batch, "Menu", 195, middle - 41);
            }

        }
        batch.end();
    }

    // Вызывается в потоке отрисовки, только когда новая пара файлов готова.
    protected void replaceSprite(FileHandle png, FileHandle json) {
        SpriteSheet replacement = new SpriteSheet(png, json);
        SpriteSheet previous = sprite;
        sprite = replacement;
        previous.dispose();
    }

    @Override
    public void resize(int width, int height) {
        worldHeight = WORLD_HEIGHT;

        if (adaptivePortrait && width > 0 && height > 0) {
            worldHeight = Math.max(WORLD_HEIGHT, WORLD_WIDTH * (float) height / width);
        }

        viewport.setWorldSize(WORLD_WIDTH, worldHeight);
        viewport.update(width, height, true);
    }

    @Override
    public void pause() {
        paused = true;
        spaceHeld = false;
        session.pause();
        Gdx.app.log(TAG, "pause");
    }

    @Override
    public void resume() {
        paused = false;
        skipNextDelta = true;
        Gdx.app.log(TAG, "resume");
    }

    @Override
    public void dispose() {
        Gdx.input.setInputProcessor(null);
        shapes.dispose();
        batch.dispose();
        font.dispose();
        sprite.dispose();

        Gdx.app.log(TAG, "dispose");
    }
}
