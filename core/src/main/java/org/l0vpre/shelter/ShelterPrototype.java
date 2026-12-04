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
                return handleTouch(screenX, screenY);
            }

            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.ESCAPE) {
                    if (session.getState() == GameSession.State.PLAYING) {
                        session.pause();
                    } else if (session.getState() == GameSession.State.PAUSED) {
                        continueRun();
                    }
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

        if (state == GameSession.State.PLAYING && touch.x >= 410 && touch.x <= 524
                && touch.y >= worldHeight - 108 && touch.y <= worldHeight - 44) {
            session.pause();
            return true;
        }

        if (touch.x >= 150 && touch.x <= 390) {
            if (touch.y >= middle && touch.y <= middle + 64) {
                if (state == GameSession.State.PAUSED) {
                    continueRun();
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

    private void startRun() {
        session.start();
        elapsedMillis = 0;
        skipNextDelta = true;
    }

    private void continueRun() {
        session.resume();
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
        shapes.setColor(0.72f, 0.24f, 0.20f, 1f);
        Battle battle = session.getBattle();
        if (battle != null && session.getState() != GameSession.State.MENU) {
            for (Enemy enemy : battle.getEnemies()) {
                shapes.rect(enemy.getX() - ENEMY_SIZE / 2f, enemy.getY() - ENEMY_SIZE / 2f,
                        ENEMY_SIZE, ENEMY_SIZE);
            }
        }
        shapes.end();

        if (battle != null && session.getState() != GameSession.State.MENU
                && battle.isShotVisible() && !battle.isGameOver() && !session.getWave().isComplete()) {
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(1f, 0.9f, 0.3f, 1f);
            shapes.line(HERO_X, HERO_Y, battle.getShotX(), battle.getShotY());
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
            font.draw(batch, "Wave 1   HP: " + session.getBarricade().getHp()
                    + "   Kills: " + battle.getKills(), FIELD_X, worldHeight - 24);
            for (Enemy enemy : battle.getEnemies()) {
                font.draw(batch, "HP: " + enemy.getHp(), enemy.getX() - 28,
                        enemy.getY() + ENEMY_SIZE / 2f + 20);
            }
        }
        font.draw(batch, "Inventory", PANEL_X + 20, PANEL_Y + PANEL_HEIGHT - 24);
        batch.end();

        drawControls();
    }

    private void drawControls() {
        GameSession.State state = session.getState();
        float middle = worldHeight / 2f;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
        if (state == GameSession.State.PLAYING) {
            shapes.rect(410, worldHeight - 108, 114, 64);
        } else {
            shapes.rect(150, middle, 240, 64);
            if (state != GameSession.State.MENU) {
                shapes.rect(150, middle - 84, 240, 64);
            }
        }
        shapes.end();

        batch.begin();
        if (state == GameSession.State.PLAYING) {
            font.draw(batch, "Pause", 425, worldHeight - 66);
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
                action = "Retry";
            }
            font.draw(batch, title, 160, middle + 125);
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
