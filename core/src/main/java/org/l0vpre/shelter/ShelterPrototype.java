package org.l0vpre.shelter;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class ShelterPrototype extends ApplicationAdapter {
    private static final String TAG = "ShelterPrototype";
    private static final int WORLD_WIDTH = 540;
    private static final int WORLD_HEIGHT = 960;
    private static final int FIELD_X = 16;
    private static final int FIELD_Y = 200;
    private static final int FIELD_WIDTH = 508;
    private static final int FIELD_HEIGHT = 688;
    private static final int PANEL_X = 16;
    private static final float PANEL_Y = CombatLayout.PANEL_Y;
    private static final int PANEL_WIDTH = 508;
    private static final float PANEL_HEIGHT = CombatLayout.PANEL_HEIGHT;
    private static final int STATUS_X = 16;
    private static final int STATUS_Y = 184;
    private static final int STATUS_WIDTH = 508;
    private static final int STATUS_HEIGHT = 12;
    private static final float BARRICADE_X = CombatLayout.BARRICADE_X;
    private static final float BARRICADE_Y = CombatLayout.BARRICADE_Y;
    private static final float BARRICADE_WIDTH = CombatLayout.BARRICADE_WIDTH;
    private static final float BARRICADE_HEIGHT = CombatLayout.BARRICADE_HEIGHT;
    private static final float HERO_X = CombatLayout.HERO_X;
    private static final float HERO_Y = CombatLayout.HERO_Y;
    private static final float HERO_SIZE = CombatLayout.HERO_SIZE;
    private static final float ENEMY_SIZE = CombatLayout.ENEMY_SIZE;
    private static final float MAX_DELTA = 0.1f;
    private static final int GRID_X = PreparationLayout.GRID_X;
    private static final int CELL_SIZE = PreparationLayout.CELL_SIZE;

    private final boolean adaptivePortrait;
    private float worldHeight = WORLD_HEIGHT;
    private FitViewport viewport;
    private PreparationLayout shopLayout;
    private PreparationLayout expansionLayout;
    private final Matrix4 screenProjection = new Matrix4();
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private final GlyphLayout labelLayout = new GlyphLayout();
    private SpriteSheet sprite;
    private final Map<String, SpriteSheet> sprites = new LinkedHashMap<>();
    private double elapsedMillis;
    private final HeroAnimation heroAnimation = new HeroAnimation();
    private final Vector2 uiPointer = new Vector2();

    private final GameSession session = new GameSession();
    private RecordStore records;
    private RunResult recordedResult;
    private boolean newRecord;
    private final Vector2 touch = new Vector2();
    private int selectedRow = -1;
    private int selectedColumn = -1;
    private ItemInstance selectedItem;
    private int previewRow = -1;
    private int previewColumn = -1;
    private boolean backpackPreview;
    private boolean invalidMove;
    private ItemInstance previewFind;
    private boolean noWeapon;
    private int gesturePointer = -1;
    private int strokePointer = -1;
    private ExpansionStroke expansionStroke;
    private long gestureStarted;
    private float gestureX;
    private float gestureY;
    private boolean gestureFromFinds;
    private float shimmerTime;
    private boolean dragged;
    private boolean moved;
    private String inventoryMessage = "";
    private boolean spaceHeld;
    private boolean paused;
    private boolean skipNextDelta;
    private enum TraitView { CHOICES, INVENTORY, OBTAINED }
    private TraitView traitView = TraitView.CHOICES;
    private ItemInstance inspectedItem;
    private int traitScroll;
    private int traitScrollPointer = -1;
    private float traitScrollY;


    public ShelterPrototype() {
        this(true);
    }

    public ShelterPrototype(boolean adaptivePortrait) {
        this.adaptivePortrait = adaptivePortrait;
    }

    @Override
    public void create() {
        try {
            records = new RecordStore(Gdx.app.getPreferences("shelter-prototype-records"));
        } catch (RuntimeException exception) {
            records = new RecordStore(null);
        }
        viewport = new FitViewport(WORLD_WIDTH, WORLD_HEIGHT, new OrthographicCamera());
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        font.getData().setScale(1.5f);
        sprite = new SpriteSheet(Gdx.files.internal("sprites/hero.png"),
                Gdx.files.internal("sprites/hero.json"));
        for (String name : new String[]{"enemy-melee", "enemy-ranged", "weapon-pistol",
                "weapon-grenade", "weapon-bow", "barricade"}) {
            sprites.put(name, new SpriteSheet(Gdx.files.internal("sprites/" + name + ".png"),
                    Gdx.files.internal("sprites/" + name + ".json")));
        }

        for (String name : new String[]{"ui-panel", "ui-button", "ui-button-primary", "ui-slot"}) {
            FileHandle png = Gdx.files.internal("sprites/" + name + ".png");
            FileHandle json = Gdx.files.internal("sprites/" + name + ".json");
            if (png.exists() && json.exists()) {
                sprites.put(name, new SpriteSheet(png, json));
            }
        }

        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (strokePointer >= 0 || traitScrollPointer >= 0) {
                    return true;
                }
                if (button == Input.Buttons.RIGHT && session.getState() == GameSession.State.PREPARING) {
                    cancelSelection();
                    return true;
                }
                if (handleSpeedButton(screenX, screenY)) {
                    return true;
                }
                if (handleTopMenu(screenX, screenY)) {
                    return true;
                }
                if (session.getState() == GameSession.State.CHOOSING_TRAIT
                        && traitView == TraitView.OBTAINED) {
                    touch.set(screenX, screenY);
                    viewport.unproject(touch);
                    if (touch.y > worldHeight - 750 && touch.y < worldHeight - 150) {
                        traitScrollPointer = pointer;
                        traitScrollY = touch.y;
                        return true;
                    }
                }
                if (session.getState() == GameSession.State.EXPANDING
                        && beginExpansionStroke(screenX, screenY, pointer)) {
                    return true;
                }
                if (session.getState() == GameSession.State.PREPARING) {
                    return beginGesture(screenX, screenY, pointer);
                }
                return handleTouch(screenX, screenY);
            }

            @Override
            public boolean touchDragged(int screenX, int screenY, int pointer) {
                if (pointer == traitScrollPointer) {
                    touch.set(screenX, screenY);
                    viewport.unproject(touch);
                    float delta = touch.y - traitScrollY;
                    int rows = (int) (delta / 90);
                    if (rows != 0) {
                        scrollTraits(rows);
                        traitScrollY += rows * 90;
                    }
                    return true;
                }
                if (strokePointer >= 0) {
                    if (pointer == strokePointer) {
                        moveExpansionStroke(screenX, screenY);
                    }
                    return true;
                }
                if (pointer != gesturePointer || selectedItem == null) {
                    return false;
                }
                touch.set(screenX, screenY);
                viewport.unproject(touch);
                float dx = touch.x - gestureX;
                float dy = touch.y - gestureY;
                if (dx * dx + dy * dy > 64) {
                    moved = true;
                }
                if (moved) {
                    dragged = true;
                    updatePreview(screenX, screenY);
                }
                return true;
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                if (pointer == traitScrollPointer) {
                    traitScrollPointer = -1;
                    return true;
                }
                if (strokePointer >= 0) {
                    if (pointer == strokePointer) {
                        moveExpansionStroke(screenX, screenY);
                        endExpansionStroke();
                    }
                    return true;
                }
                if (pointer != gesturePointer || selectedItem == null) {
                    return false;
                }
                touch.set(screenX, screenY);
                viewport.unproject(touch);
                float gridY = preparationLayout().gridY;
                float dx = touch.x - gestureX;
                float dy = touch.y - gestureY;
                if (dx * dx + dy * dy > 64) {
                    moved = true;
                }
                if (moved) {
                    dragged = true;
                }
                if (dragged) {
                    if (touch.x >= GRID_X && touch.x < GRID_X + CELL_SIZE * Backpack.SIZE
                            && touch.y >= gridY && touch.y < gridY + CELL_SIZE * Backpack.SIZE) {
                        Cell anchor = centeredAnchor(selectedItem, touch.x, touch.y, gridY);
                        if (!session.getInventory().drop(selectedItem, anchor.row(), anchor.column())) {
                            if (gestureFromFinds && weaponLimitReached(selectedItem)
                                    && session.getBackpack().canPlace(selectedItem, anchor.row(), anchor.column())) {
                                inventoryMessage = "Weapon limit: " + Inventory.MAX_WEAPONS;
                            } else {
                                inventoryMessage = "No room in backpack";
                            }
                        }
                    } else if (touch.x >= GRID_X && touch.x <= GRID_X + preparationLayout().findsWidth
                            && touch.y >= preparationLayout().findsY
                            && touch.y <= preparationLayout().findsY + preparationLayout().findsHeight) {
                        ItemInstance target = findAt(touch.x, touch.y);
                        if (target != null && target != selectedItem) {
                            if (!session.getInventory().merge(selectedItem, target)) {
                                inventoryMessage = "Cannot merge";
                            }
                        } else if (target == null && !gestureFromFinds
                                && !session.getInventory().leaveHere(selectedItem)) {
                            inventoryMessage = "Finds are full";
                        }
                    }
                } else if (gestureFromFinds && !moved
                        && System.currentTimeMillis() - gestureStarted < 300) {
                    if (!session.getInventory().takeFind(selectedItem)) {
                        inventoryMessage = weaponLimitReached(selectedItem)
                                ? "Weapon limit: " + Inventory.MAX_WEAPONS : "No room in backpack";
                    }
                }
                cancelSelection();
                return true;
            }

            @Override
            public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
                if (pointer == traitScrollPointer) {
                    traitScrollPointer = -1;
                    return true;
                }
                if (pointer == strokePointer) {
                    endExpansionStroke();
                    return true;
                }
                if (pointer == gesturePointer) {
                    cancelSelection();
                    return true;
                }
                return false;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.SPACE) {
                    if (!spaceHeld) {
                        session.useAbility();
                        saveResult();
                        spaceHeld = true;
                    }
                    return true;
                }
                if (keycode == Input.Keys.ESCAPE) {
                    if (session.getState() == GameSession.State.CHOOSING_TRAIT
                            && traitView != TraitView.CHOICES) {
                        traitView = TraitView.CHOICES;
                        traitScrollPointer = -1;
                        return true;
                    }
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
            public boolean scrolled(float amountX, float amountY) {
                if (session.getState() == GameSession.State.CHOOSING_TRAIT
                        && traitView == TraitView.OBTAINED) {
                    if (amountY != 0) {
                        scrollTraits(amountY > 0 ? 1 : -1);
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

    private PreparationLayout preparationLayout() {
        if (session.getState() == GameSession.State.EXPANDING) {
            return expansionLayout;
        }
        return shopLayout;
    }

    private boolean beginExpansionStroke(int screenX, int screenY, int pointer) {
        touch.set(screenX, screenY);
        viewport.unproject(touch);
        float gridY = preparationLayout().gridY;
        if (touch.x < GRID_X || touch.x >= GRID_X + CELL_SIZE * Backpack.SIZE
                || touch.y < gridY || touch.y >= gridY + CELL_SIZE * Backpack.SIZE) {
            return false;
        }
        float row = (gridY + CELL_SIZE * Backpack.SIZE - touch.y) / CELL_SIZE;
        float column = (touch.x - GRID_X) / CELL_SIZE;
        expansionStroke = new ExpansionStroke(session.getExpansion(), row, column);
        strokePointer = pointer;
        return true;
    }

    private void moveExpansionStroke(int screenX, int screenY) {
        touch.set(screenX, screenY);
        viewport.unproject(touch);
        float gridY = preparationLayout().gridY;
        float row = (gridY + CELL_SIZE * Backpack.SIZE - touch.y) / CELL_SIZE;
        float column = (touch.x - GRID_X) / CELL_SIZE;
        expansionStroke.move(row, column);
    }

    private void endExpansionStroke() {
        strokePointer = -1;
        expansionStroke = null;
    }

    private Cell centeredAnchor(ItemInstance item, float x, float y, float gridY) {
        float row = (gridY + CELL_SIZE * Backpack.SIZE - y) / CELL_SIZE;
        float column = (x - GRID_X) / CELL_SIZE;
        return ItemGeometry.centeredAnchor(item, row, column);
    }

    private boolean handleSpeedButton(int screenX, int screenY) {
        GameSession.State state = session.getState();
        if (state == GameSession.State.MENU || state == GameSession.State.GAME_OVER
                || state == GameSession.State.VICTORY) {
            return false;
        }
        touch.set(screenX, screenY);
        viewport.unproject(touch);
        if (touch.x >= 310 && touch.x <= 398
                && touch.y >= worldHeight - 68 && touch.y <= worldHeight - 8) {
            session.cycleSpeed();
            return true;
        }
        return false;
    }

    private boolean handleTopMenu(int screenX, int screenY) {
        GameSession.State state = session.getState();
        if (state != GameSession.State.PLAYING && state != GameSession.State.PREPARING
                && state != GameSession.State.EXPANDING && state != GameSession.State.CHOOSING_TRAIT) {
            return false;
        }
        touch.set(screenX, screenY);
        viewport.unproject(touch);
        if (touch.x >= 410 && touch.x <= 524
                && touch.y >= worldHeight - 68 && touch.y <= worldHeight - 8) {
            endExpansionStroke();
            cancelSelection();
            session.pause();
            return true;
        }
        return false;
    }

    private boolean handleTouch(int screenX, int screenY) {
        touch.set(screenX, screenY);
        viewport.unproject(touch);
        GameSession.State state = session.getState();
        float middle = worldHeight / 2f;

        if (state == GameSession.State.CHOOSING_TRAIT) {
            if (traitView != TraitView.CHOICES) {
                if (touch.y >= worldHeight - 882 && touch.y <= worldHeight - 822
                        && touch.x >= 150 && touch.x <= 390) {
                    traitView = TraitView.CHOICES;
                    traitScrollPointer = -1;
                    return true;
                }
                if (traitView == TraitView.INVENTORY) {
                    float gridY = worldHeight - 684;
                    if (touch.x >= GRID_X && touch.x < GRID_X + CELL_SIZE * Backpack.SIZE
                            && touch.y >= gridY && touch.y < gridY + CELL_SIZE * Backpack.SIZE) {
                        int column = (int) ((touch.x - GRID_X) / CELL_SIZE);
                        int row = Backpack.SIZE - 1 - (int) ((touch.y - gridY) / CELL_SIZE);
                        inspectedItem = session.getBackpack().itemAt(row, column);
                    }
                }
                return true;
            }
            TraitChoiceLayout layout = new TraitChoiceLayout(worldHeight, session.getTraitOffers().size());
            for (int i = 0; i < session.getTraitOffers().size(); i++) {
                if (layout.offer(i).contains(touch.x, touch.y)) {
                    session.selectTrait(i);
                    return true;
                }
            }
            if (layout.inventory.contains(touch.x, touch.y)) {
                inspectedItem = null;
                traitView = TraitView.INVENTORY;
            } else if (layout.obtained.contains(touch.x, touch.y)) {
                traitScroll = 0;
                traitView = TraitView.OBTAINED;
            } else if (layout.select.contains(touch.x, touch.y)) {
                session.confirmTrait();
            }
            return true;
        }

        if (state == GameSession.State.EXPANDING || state == GameSession.State.PREPARING) {
            PreparationLayout layout = preparationLayout();
            if (touch.y >= layout.buttonY && touch.y <= layout.buttonY + layout.buttonHeight) {
                if (touch.x >= layout.leftButtonX && touch.x <= layout.leftButtonX + layout.buttonWidth) {
                    if (state == GameSession.State.EXPANDING) {
                        session.getExpansion().reset();
                    } else if (session.refreshFinds()) {
                        cancelSelection();
                        inventoryMessage = "";
                    }
                    return true;
                }
                if (touch.x >= layout.rightButtonX && touch.x <= layout.rightButtonX + layout.buttonWidth) {
                    if (state == GameSession.State.EXPANDING) {
                        session.confirmExpansion();
                    } else {
                        startWave();
                    }
                    return true;
                }
            }
            return false;
        }

        if (state == GameSession.State.GAME_OVER || state == GameSession.State.VICTORY) {
            if (touch.y >= middle - 230 && touch.y <= middle - 170) {
                if (touch.x >= 54 && touch.x <= 250) {
                    session.menu();
                } else if (touch.x >= 290 && touch.x <= 486) {
                    startRun();
                }
                return true;
            }
            return false;
        }

        if (state == GameSession.State.PLAYING && touch.x >= 340 && touch.x <= 524
                && touch.y >= 220 && touch.y <= 284) {
            session.useAbility();
            saveResult();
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

    private ItemInstance findAt(float x, float y) {
        List<ItemInstance> finds = session.getInventory().getFinds();
        List<FindLayout.Position> positions = FindLayout.arrange(finds, GRID_X, preparationLayout().findsY,
                preparationLayout().findsWidth, preparationLayout().findsHeight);
        for (int i = 0; i < positions.size(); i++) {
            FindLayout.Position position = positions.get(i);
            if (x >= position.x() && x <= position.x() + position.width()
                    && y >= position.y() && y <= position.y() + position.height()) {
                return finds.get(i);
            }
        }
        return null;
    }

    private boolean beginGesture(int screenX, int screenY, int pointer) {
        if (gesturePointer >= 0) {
            return false;
        }
        touch.set(screenX, screenY);
        viewport.unproject(touch);
        float gridY = preparationLayout().gridY;
        ItemInstance item = null;
        boolean fromFinds = false;
        if (touch.x >= GRID_X && touch.x < GRID_X + CELL_SIZE * Backpack.SIZE
                && touch.y >= gridY && touch.y < gridY + CELL_SIZE * Backpack.SIZE) {
            int column = (int) ((touch.x - GRID_X) / CELL_SIZE);
            int row = Backpack.SIZE - 1 - (int) ((touch.y - gridY) / CELL_SIZE);
            item = session.getBackpack().itemAt(row, column);
        } else {
            List<FindLayout.Position> positions = FindLayout.arrange(
                    session.getInventory().getFinds(), GRID_X, preparationLayout().findsY,
                    preparationLayout().findsWidth, preparationLayout().findsHeight);
            for (int i = 0; i < positions.size(); i++) {
                FindLayout.Position position = positions.get(i);
                if (touch.x >= position.x() && touch.x <= position.x() + position.width()
                        && touch.y >= position.y() && touch.y <= position.y() + position.height()) {
                    item = session.getInventory().getFinds().get(i);
                    fromFinds = true;
                    break;
                }
            }
        }
        if (item == null) {
            return handleTouch(screenX, screenY);
        }
        selectedItem = item;
        gesturePointer = pointer;
        gestureStarted = System.currentTimeMillis();
        gestureX = touch.x;
        gestureY = touch.y;
        gestureFromFinds = fromFinds;
        shimmerTime = 0;
        dragged = false;
        moved = false;
        inventoryMessage = "";
        return true;
    }

    private boolean weaponLimitReached(ItemInstance item) {
        return item.getDefinition().isWeapon()
                && session.getBackpack().getWeaponCount() >= Inventory.MAX_WEAPONS;
    }

    private void cancelSelection() {
        selectedItem = null;
        previewFind = null;
        gesturePointer = -1;
        dragged = false;
        moved = false;
        previewRow = -1;
        previewColumn = -1;
        backpackPreview = false;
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
        float gridY = preparationLayout().gridY;
        if (touch.x >= GRID_X && touch.x < GRID_X + CELL_SIZE * Backpack.SIZE
                && touch.y >= gridY && touch.y < gridY + CELL_SIZE * Backpack.SIZE) {
            Cell anchor = centeredAnchor(selectedItem, touch.x, touch.y, gridY);
            backpackPreview = true;
            previewRow = anchor.row();
            previewColumn = anchor.column();
            previewFind = null;
            invalidMove = !session.getInventory().canDrop(selectedItem, previewRow, previewColumn);
        } else {
            previewRow = -1;
            previewColumn = -1;
            backpackPreview = false;
            previewFind = findAt(touch.x, touch.y);
            if (previewFind == selectedItem) {
                previewFind = null;
            }
            if (previewFind != null) {
                invalidMove = !session.getInventory().canMerge(selectedItem, previewFind);
            }
        }
    }

    private void startRun() {
        traitView = TraitView.CHOICES;
        traitScrollPointer = -1;
        endExpansionStroke();
        session.start();
        inventoryMessage = "";
        noWeapon = false;
        cancelSelection();
        elapsedMillis = 0;
        heroAnimation.reset();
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

        if (isHoldingFind()) {
            shimmerTime += delta;
        }
        update(delta);
        draw();
    }

    private void update(float delta) {
        session.update(delta, CombatLayout.spawnY(worldHeight));
        saveResult();
        elapsedMillis += session.getLastSimulatedDelta() * 1000.0;
        Battle battle = session.getBattle();
        if (battle != null) {
            heroAnimation.update(battle.getShotSequence(), session.getLastSimulatedDelta(),
                    sprite.hasTag("shoot"), sprite.duration("shoot"));
        }
    }

    private void saveResult() {
        RunResult result = session.getResult();
        if (result != null && result != recordedResult) {
            newRecord = records.update(result.score());
            recordedResult = result;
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
        Battle battle = session.getBattle();
        if (battle != null && (session.getState() == GameSession.State.PLAYING
                || session.getState() == GameSession.State.PAUSED)) {
            drawWeapons(battle);
        }
        if (session.getProgress() != null && session.getState() != GameSession.State.MENU) {
            shapes.setColor(0.14f, 0.17f, 0.18f, 1f);
            shapes.rect(20, worldHeight - 76, 180, 8);
            float xpFraction = (float) (session.getProgress().getXp() / PrototypeBalance.XP_PER_LEVEL);
            if (session.getProgress().getLevel() == PrototypeBalance.MAX_LEVEL) {
                xpFraction = 1;
            }
            shapes.setColor(0.35f, 0.72f, 0.55f, 1f);
            shapes.rect(20, worldHeight - 76, 180 * xpFraction, 8);
        }
        shapes.setColor(0.34f, 0.38f, 0.39f, 1f);
        shapes.rect(STATUS_X, STATUS_Y, STATUS_WIDTH, STATUS_HEIGHT);
        shapes.end();

        if (battle != null && session.getState() != GameSession.State.MENU
                && session.getWave() != null && battle.isShotVisible()
                && !battle.isGameOver() && !session.getWave().isComplete()) {
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(1f, 0.9f, 0.3f, 1f);
            if (battle.getShotRadius() > 0) {
                shapes.circle(battle.getShotX(), battle.getShotY(), battle.getShotRadius(), 32);
            } else {
                shapes.line(HERO_X, HERO_Y, battle.getShotX(), battle.getShotY());
            }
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

        TextureRegion frame = sprite.frameAt(heroAnimation.tag(), heroAnimation.elapsedMillis((long) elapsedMillis));
        float scale = HERO_SIZE / (float) Math.max(frame.getRegionWidth(), frame.getRegionHeight());
        float width = frame.getRegionWidth() * scale;
        float height = frame.getRegionHeight() * scale;

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        drawPanel(PANEL_X, PANEL_Y, PANEL_WIDTH, PANEL_HEIGHT);
        if (battle != null && (session.getState() == GameSession.State.PLAYING
                || session.getState() == GameSession.State.PAUSED)) {
            drawBattleSlots(battle);
        }
        batch.draw(frame, HERO_X - width / 2f, HERO_Y - height / 2f, width, height);
        drawBarricade();
        if (battle != null && session.getState() != GameSession.State.MENU) {
            for (Enemy enemy : battle.getEnemies()) {
                drawFitted(sprites.get(enemy.getSpriteName()).frameAt((long) elapsedMillis),
                        enemy.getX() - ENEMY_SIZE / 2f, enemy.getY() - ENEMY_SIZE / 2f,
                        ENEMY_SIZE, ENEMY_SIZE);
            }
        }
        if (battle != null && (session.getState() == GameSession.State.PLAYING
                || session.getState() == GameSession.State.PAUSED)) {
            for (int i = 0; i < battle.getActiveWeapons().size(); i++) {
                ItemInstance item = battle.getActiveWeapons().get(i);
                WeaponCardLayout.Position position = WeaponCardLayout.position(i);
                drawItemIcon(item, position.x() + 4, position.y() + 4,
                        WeaponCardLayout.SIZE - 8, WeaponCardLayout.SIZE - 8);
            }
        }
        if (battle != null && session.getState() != GameSession.State.MENU) {
            if (session.getCurrentWave() > 0) {
                font.draw(batch, "Wave " + session.getCurrentWave() + "   HP: "
                        + session.getBarricade().getHp() + "   Kills: " + battle.getKills(),
                        FIELD_X, worldHeight - 24);
            }
            for (Enemy enemy : battle.getEnemies()) {
                font.draw(batch, "HP: " + enemy.getHp(), enemy.getX() - 28,
                        enemy.getY() + ENEMY_SIZE / 2f + 20);
            }
        }
        if (session.getProgress() != null && session.getState() != GameSession.State.MENU) {
            String level = "Level " + session.getProgress().getLevel();
            if (session.getProgress().getLevel() == PrototypeBalance.MAX_LEVEL) {
                level += " MAX";
            }
            font.draw(batch, level + "   Gold " + session.getProgress().getGold(),
                    20, worldHeight - 44);
        }
        if (session.getState() == GameSession.State.MENU) {
            font.draw(batch, "Inventory", PANEL_X + 20, PANEL_Y + PANEL_HEIGHT - 24);
        }
        batch.end();

        if (battle != null && (session.getState() == GameSession.State.PLAYING
                || session.getState() == GameSession.State.PAUSED)) {
            drawWeaponCooldowns(battle);
        }

        if (session.getState() == GameSession.State.CHOOSING_TRAIT) {
            drawTraitBackdrop();
            drawTraitChoice();
        } else if (session.getState() == GameSession.State.EXPANDING) {
            drawExpansion();
        } else if (session.getState() == GameSession.State.PREPARING) {
            drawBackpack();
        } else {
            drawControls();
        }
        drawTopMenu();
        drawSpeedButton();
    }

    private void drawTraitBackdrop() {
        int screenWidth = Gdx.graphics.getWidth();
        int screenHeight = Gdx.graphics.getHeight();
        HdpiUtils.glViewport(0, 0, screenWidth, screenHeight);
        shapes.setProjectionMatrix(screenProjection);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0, 0, 0, 0.18f);
        shapes.rect(0, 0, screenWidth, screenHeight);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);
    }

    private void drawSpeedButton() {
        GameSession.State state = session.getState();
        if (state == GameSession.State.MENU || state == GameSession.State.GAME_OVER
                || state == GameSession.State.VICTORY) {
            return;
        }
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
        shapes.rect(310, worldHeight - 68, 88, 60);
        shapes.end();
        batch.begin();
        drawUiButton(false, false, 310, worldHeight - 68, 88, 60);
        font.draw(batch, session.getSpeed() + "x", 335, worldHeight - 28);
        batch.end();
    }

    private void drawTopMenu() {
        GameSession.State state = session.getState();
        if (state != GameSession.State.PLAYING && state != GameSession.State.PREPARING
                && state != GameSession.State.EXPANDING && state != GameSession.State.CHOOSING_TRAIT) {
            return;
        }
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
        shapes.rect(410, worldHeight - 68, 114, 60);
        shapes.setColor(0.85f, 0.88f, 0.88f, 1f);
        for (int i = 0; i < 3; i++) {
            shapes.rect(450, worldHeight - 30 - i * 10, 34, 4);
        }
        shapes.end();
    }

    private void drawWeapons(Battle battle) {
        List<ItemInstance> weapons = battle.getActiveWeapons();
        for (int i = 0; i < Inventory.MAX_WEAPONS; i++) {
            WeaponCardLayout.Position position = WeaponCardLayout.position(i);
            if (i < weapons.size()) {
                setItemColor(weapons.get(i));
            } else {
                shapes.setColor(0.20f, 0.23f, 0.25f, 1f);
            }
            shapes.rect(position.x(), position.y(), WeaponCardLayout.SIZE, WeaponCardLayout.SIZE);
            shapes.setColor(0.13f, 0.17f, 0.19f, 1f);
            shapes.rect(position.x() + 3, position.y() + 3,
                    WeaponCardLayout.SIZE - 6, WeaponCardLayout.SIZE - 6);
            if (i >= weapons.size()) {
                shapes.setColor(0.26f, 0.29f, 0.30f, 1f);
                shapes.rect(position.x() + 19, position.y() + 26, 19, 4);
            }
        }
    }

    private void drawWeaponCooldowns(Battle battle) {
        List<ItemInstance> weapons = battle.getActiveWeapons();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0, 0, 0, 0.65f);
        for (int i = 0; i < weapons.size(); i++) {
            ItemInstance item = weapons.get(i);
            WeaponCardLayout.Position position = WeaponCardLayout.position(i);
            float remaining = battle.getCooldown(item) / battle.getReloadInterval(item);
            for (float[] triangle : SquareCooldown.triangles(position.x() + 3, position.y() + 3,
                    WeaponCardLayout.SIZE - 6, remaining)) {
                shapes.triangle(triangle[0], triangle[1], triangle[2], triangle[3], triangle[4], triangle[5]);
            }
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void scrollTraits(int amount) {
        int maximum = Math.max(0, session.getProgress().getObtainedTraits().size() - 6);
        traitScroll = Math.max(0, Math.min(maximum, traitScroll + amount));
    }

    private void traitButton(float x, float y, float width) {
        shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
        shapes.rect(x, y, width, 60);
    }

    private void traitButtonLabel(String text, float x, float y, float width) {
        labelLayout.setText(font, text);
        font.draw(batch, labelLayout, x + (width - labelLayout.width) / 2, y + 40);
    }

    private void setTraitColor(TraitRarity rarity) {
        if (rarity == TraitRarity.BLUE) {
            shapes.setColor(0.30f, 0.55f, 0.85f, 1f);
        } else if (rarity == TraitRarity.PURPLE) {
            shapes.setColor(0.65f, 0.32f, 0.78f, 1f);
        } else {
            shapes.setColor(0.95f, 0.72f, 0.18f, 1f);
        }
    }

    private void drawTraitChoice() {
        if (traitView == TraitView.INVENTORY) {
            drawTraitInventory();
            return;
        }
        if (traitView == TraitView.OBTAINED) {
            drawObtainedTraits();
            return;
        }
        TraitChoiceLayout layout = new TraitChoiceLayout(worldHeight, session.getTraitOffers().size());
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.09f, 0.12f, 0.15f, 1f);
        shapes.rect(layout.panel.x(), layout.panel.y(), layout.panel.width(), layout.panel.height());
        for (int i = 0; i < session.getTraitOffers().size(); i++) {
            TraitChoiceLayout.Rect rect = layout.offer(i);
            setTraitColor(session.getTraitOffers().get(i).rarity());
            shapes.rect(rect.x(), rect.y(), rect.width(), rect.height());
            if (session.getSelectedTrait() == i) {
                shapes.setColor(0.30f, 0.50f, 0.39f, 1f);
            } else {
                shapes.setColor(0.17f, 0.21f, 0.24f, 1f);
            }
            shapes.rect(rect.x() + 4, rect.y() + 4, rect.width() - 8, rect.height() - 8);
            setTraitColor(session.getTraitOffers().get(i).rarity());
            shapes.rect(rect.x() + 10, rect.y() + 22, 52, 60);
        }
        for (TraitChoiceLayout.Rect button : new TraitChoiceLayout.Rect[]{layout.inventory, layout.obtained, layout.select}) {
            shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
            shapes.rect(button.x(), button.y(), button.width(), button.height());
        }
        shapes.end();
        batch.begin();
        font.draw(batch, "Select Trait - Level " + session.getTraitLevel(),
                layout.panel.x() + 12, layout.panel.y() + layout.panel.height() - 18);
        for (int i = 0; i < session.getTraitOffers().size(); i++) {
            TraitOffer offer = session.getTraitOffers().get(i);
            TraitChoiceLayout.Rect rect = layout.offer(i);
            String description = offer.description().replace(" (minimum 20% of base)", "");
            font.draw(batch, offer.title(), rect.x() + 76, rect.y() + 92, rect.width() - 86, Align.left, true);
            font.draw(batch, description, rect.x() + 76, rect.y() + 54);
            font.draw(batch, "Applies: " + offer.appliesTo(), rect.x() + 76, rect.y() + 32);
        }
        traitChoiceButtonLabel("Inventory", layout.inventory);
        traitChoiceButtonLabel("Trait Obtained", layout.obtained);
        traitChoiceButtonLabel("Select", layout.select);
        batch.end();
    }

    private void traitChoiceButtonLabel(String text, TraitChoiceLayout.Rect button) {
        labelLayout.setText(font, text);
        font.draw(batch, labelLayout, button.x() + (button.width() - labelLayout.width) / 2,
                button.y() + (button.height() + labelLayout.height) / 2);
    }

    private void drawTraitInventory() {
        float gridY = worldHeight - 684;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.09f, 0.12f, 0.15f, 1f);
        shapes.rect(8, worldHeight - 900, 524, 820);
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                ItemInstance item = session.getBackpack().itemAt(row, column);
                if (item != null) {
                    setItemColor(item);
                } else if (session.getBackpack().isOpen(row, column)) {
                    shapes.setColor(0.38f, 0.55f, 0.45f, 1f);
                } else {
                    shapes.setColor(0.22f, 0.25f, 0.27f, 1f);
                }
                shapes.rect(GRID_X + column * CELL_SIZE + 2,
                        gridY + (Backpack.SIZE - 1 - row) * CELL_SIZE + 2, CELL_SIZE - 4, CELL_SIZE - 4);
            }
        }
        traitButton(150, worldHeight - 882, 240);
        shapes.end();
        batch.begin();
        drawPanel(8, worldHeight - 900, 524, 820);
        drawReadOnlyGridSlots(gridY);
        drawUiButton(false, false, 150, worldHeight - 882, 240, 60);
        drawBackpackIcons(gridY);
        font.draw(batch, "Inventory", 18, worldHeight - 100);
        if (inspectedItem != null) {
            ItemDefinition definition = inspectedItem.getDefinition();
            font.draw(batch, definition.getName() + "  Quality " + inspectedItem.getQuality(),
                    18, worldHeight - 130);
            if (definition.isWeapon()) {
                String category = definition.getAttack().getCategory().toString();
                float damage = session.getBattle().getDamage(inspectedItem);
                float reload = session.getBattle().getReloadInterval(inspectedItem);
                font.draw(batch, String.format(java.util.Locale.ROOT, "%s  Damage %.1f  Reload %.2fs",
                        category, damage, reload), 18, worldHeight - 155);
            }
        }
        traitButtonLabel("Back", 150, worldHeight - 882, 240);
        batch.end();
    }

    private void drawObtainedTraits() {
        List<ObtainedTrait> obtained = session.getProgress().getObtainedTraits();
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.09f, 0.12f, 0.15f, 1f);
        shapes.rect(8, worldHeight - 900, 524, 820);
        for (int i = 0; i < 6 && traitScroll + i < obtained.size(); i++) {
            setTraitColor(obtained.get(traitScroll + i).offer().rarity());
            shapes.rect(18, worldHeight - 240 - i * 90, 504, 80);
            shapes.setColor(0.17f, 0.21f, 0.24f, 1f);
            shapes.rect(22, worldHeight - 236 - i * 90, 496, 72);
        }
        traitButton(150, worldHeight - 882, 240);
        shapes.end();
        batch.begin();
        font.draw(batch, "Trait Obtained", 18, worldHeight - 100);
        if (!obtained.isEmpty()) {
            int lastVisible = Math.min(obtained.size(), traitScroll + 6);
            font.draw(batch, (traitScroll + 1) + "-" + lastVisible + " of " + obtained.size(),
                    18, worldHeight - 130);
        }
        if (obtained.isEmpty()) {
            font.draw(batch, "No traits yet", 30, worldHeight - 190);
        }
        for (int i = 0; i < 6 && traitScroll + i < obtained.size(); i++) {
            ObtainedTrait trait = obtained.get(traitScroll + i);
            float y = worldHeight - 174 - i * 90;
            font.draw(batch, trait.offer().title(), 30, y, 390, Align.left, true);
            font.draw(batch, "x" + trait.count(), 455, y);
            font.draw(batch, trait.offer().description().replace(" (minimum 20% of base)", ""), 30, y - 39);
        }
        traitButtonLabel("Back", 150, worldHeight - 882, 240);
        batch.end();
    }

    private void drawExpansion() {
        float gridY = preparationLayout().gridY;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.09f, 0.12f, 0.15f, 1f);
        shapes.rect(8, preparationLayout().buttonY - 8, 524,
                preparationLayout().headerY - preparationLayout().buttonY + 36);
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                if (session.getExpansion().isSelected(row, column)) {
                    shapes.setColor(0.75f, 0.61f, 0.30f, 1f);
                } else if (session.getBackpack().itemAt(row, column) != null) {
                    setItemColor(session.getBackpack().itemAt(row, column));
                } else if (session.getBackpack().isOpen(row, column)) {
                    shapes.setColor(0.38f, 0.55f, 0.45f, 1f);
                } else {
                    shapes.setColor(0.22f, 0.25f, 0.27f, 1f);
                }
                shapes.rect(GRID_X + column * CELL_SIZE + 2,
                        gridY + (Backpack.SIZE - 1 - row) * CELL_SIZE + 2,
                        CELL_SIZE - 4, CELL_SIZE - 4);
            }
        }
        shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
        shapes.rect(preparationLayout().leftButtonX, preparationLayout().buttonY,
                preparationLayout().buttonWidth, preparationLayout().buttonHeight);
        if (session.getExpansion().getRemaining() != 0) {
            shapes.setColor(0.13f, 0.15f, 0.16f, 1f);
        }
        shapes.rect(preparationLayout().rightButtonX, preparationLayout().buttonY,
                preparationLayout().buttonWidth, preparationLayout().buttonHeight);
        shapes.end();

        batch.begin();
        drawPanel(8, preparationLayout().buttonY - 8, 524,
                preparationLayout().headerY - preparationLayout().buttonY + 36);
        drawGridSlots(gridY, true);
        drawPreparationButtons(true);
        drawBackpackIcons(gridY);
        font.getData().setScale(1.8f);
        font.draw(batch, "Expand Inventory - Wave " + session.getExpansionWave(), GRID_X, preparationLayout().headerY);
        font.draw(batch, "Expansion points: " + session.getExpansion().getRemaining(),
                GRID_X, preparationLayout().detailY);
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                if (sprites.get("ui-slot") == null && !session.getBackpack().isOpen(row, column)
                        && !session.getExpansion().isSelected(row, column)) {
                    font.draw(batch, "+", GRID_X + column * CELL_SIZE + 20,
                            gridY + (Backpack.SIZE - 1 - row) * CELL_SIZE + 39);
                }
            }
        }
        drawPreparationButtonText("Reset", preparationLayout().leftButtonX);
        drawPreparationButtonText("Confirm", preparationLayout().rightButtonX);
        font.getData().setScale(1.5f);
        batch.end();
    }

    private void drawBackpack() {
        float gridY = preparationLayout().gridY;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.09f, 0.12f, 0.15f, 1f);
        shapes.rect(8, 16, 524, worldHeight - 94);
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                if (session.getBackpack().isOpen(row, column)) {
                    shapes.setColor(0.38f, 0.55f, 0.45f, 1f);
                } else {
                    shapes.setColor(0.22f, 0.25f, 0.27f, 1f);
                }
                ItemInstance item = session.getBackpack().itemAt(row, column);
                if (item != null) {
                    setItemColor(item);
                }
                if (selectedItem != null && backpackPreview) {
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
        shapes.setColor(0.13f, 0.17f, 0.19f, 1f);
        shapes.rect(GRID_X, preparationLayout().findsY, preparationLayout().findsWidth,
                preparationLayout().findsHeight);
        List<FindLayout.Position> positions = FindLayout.arrange(
                session.getInventory().getFinds(), GRID_X, preparationLayout().findsY,
                preparationLayout().findsWidth, preparationLayout().findsHeight);
        for (int i = 0; i < positions.size(); i++) {
            ItemInstance item = session.getInventory().getFinds().get(i);
            FindLayout.Position position = positions.get(i);
            if (item == previewFind) {
                if (invalidMove) {
                    shapes.setColor(0.75f, 0.25f, 0.25f, 1f);
                } else {
                    shapes.setColor(0.25f, 0.75f, 0.45f, 1f);
                }
            } else if (item == selectedItem) {
                shapes.setColor(0.75f, 0.61f, 0.30f, 1f);
            } else {
                setItemColor(item);
            }
            for (Cell cell : item.getDefinition().getCells()) {
                float x = position.x() + (cell.column() - position.minColumn()) * position.cellSize();
                float y = position.y() + position.height()
                        - (cell.row() - position.minRow() + 1) * position.cellSize();
                shapes.rect(x, y, position.cellSize() - 1, position.cellSize() - 1);
            }
        }
        shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
        if (session.getRefreshesRemaining() == 0) {
            shapes.setColor(0.13f, 0.15f, 0.16f, 1f);
        }
        shapes.rect(preparationLayout().leftButtonX, preparationLayout().buttonY,
                preparationLayout().buttonWidth, preparationLayout().buttonHeight);
        shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
        shapes.rect(preparationLayout().rightButtonX, preparationLayout().buttonY,
                preparationLayout().buttonWidth, preparationLayout().buttonHeight);
        shapes.end();

        batch.begin();
        drawPanel(8, 16, 524, worldHeight - 94);
        drawGridSlots(gridY, false);
        drawFindSlots(positions);
        drawPreparationButtons(false);
        drawBackpackIcons(gridY);
        for (int i = 0; i < positions.size(); i++) {
            ItemInstance item = session.getInventory().getFinds().get(i);
            FindLayout.Position position = positions.get(i);
            drawItemIcon(item, position.x(), position.y(), position.width(), position.height());
        }
        font.getData().setScale(1.8f);
        font.draw(batch, "Shop", GRID_X, preparationLayout().headerY);
        String label = inventoryMessage;
        if (selectedItem != null) {
            ItemDefinition definition = selectedItem.getDefinition();
            label = definition.getName() + "  Quality: " + selectedItem.getQuality();
            if (definition.isWeapon()) {
                AttackCategory category = definition.getAttack().getCategory();
                if (category == AttackCategory.AREA) {
                    label += "  AoE";
                } else if (category == AttackCategory.PIERCE) {
                    label += "  Pierce";
                } else {
                    label += "  Normal";
                }
            }
        }
        if (noWeapon && !session.getBackpack().hasWeapon()) {
            label = "Put a weapon in backpack";
        }
        font.draw(batch, label, GRID_X, preparationLayout().detailY);
        drawPreparationButtonText("Refresh " + session.getRefreshesRemaining(), preparationLayout().leftButtonX);
        drawPreparationButtonText("Start battle", preparationLayout().rightButtonX);
        font.getData().setScale(1.5f);
        batch.end();
        drawMergeShimmer(gridY);
        if (selectedItem != null && backpackPreview) {
            shapes.begin(ShapeRenderer.ShapeType.Line);
            if (invalidMove) {
                shapes.setColor(0.9f, 0.2f, 0.2f, 1f);
            } else {
                shapes.setColor(0.25f, 0.85f, 0.45f, 1f);
            }
            for (Cell cell : selectedItem.getDefinition().getCells()) {
                int row = previewRow + cell.row();
                int column = previewColumn + cell.column();
                if (row >= 0 && row < Backpack.SIZE && column >= 0 && column < Backpack.SIZE) {
                    shapes.rect(GRID_X + column * CELL_SIZE + 2,
                            gridY + (Backpack.SIZE - 1 - row) * CELL_SIZE + 2, CELL_SIZE - 4, CELL_SIZE - 4);
                }
            }
            shapes.end();
        }
    }

    private boolean isHoldingFind() {
        return session.getState() == GameSession.State.PREPARING && gesturePointer >= 0
                && gestureFromFinds && selectedItem != null;
    }

    private void drawMergeShimmer(float gridY) {
        if (!isHoldingFind()) {
            return;
        }
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (Placement placement : session.getBackpack().getPlacements()) {
            ItemInstance target = placement.item();
            if (!session.getInventory().canMerge(selectedItem, target)) {
                continue;
            }
            int minColumn = Integer.MAX_VALUE;
            int maxColumn = Integer.MIN_VALUE;
            for (Cell cell : target.getDefinition().getCells()) {
                minColumn = Math.min(minColumn, cell.column());
                maxColumn = Math.max(maxColumn, cell.column());
            }
            float left = GRID_X + (placement.column() + minColumn) * CELL_SIZE;
            float width = (maxColumn - minColumn + 1) * CELL_SIZE;
            float center = left - 12 + (shimmerTime % 1.5f) / 1.5f * (width + 24);
            for (Cell cell : target.getDefinition().getCells()) {
                float cellLeft = GRID_X + (placement.column() + cell.column()) * CELL_SIZE + 2;
                float cellRight = cellLeft + CELL_SIZE - 4;
                float cellY = gridY + (Backpack.SIZE - 1 - placement.row() - cell.row()) * CELL_SIZE + 2;
                drawShimmerBand(center - 12, center + 12, cellLeft, cellRight, cellY, 0.06f);
                drawShimmerBand(center - 7, center + 7, cellLeft, cellRight, cellY, 0.12f);
                drawShimmerBand(center - 3, center + 3, cellLeft, cellRight, cellY, 0.18f);
            }
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawShimmerBand(float left, float right, float cellLeft, float cellRight, float y, float alpha) {
        float clippedLeft = Math.max(left, cellLeft);
        float clippedRight = Math.min(right, cellRight);
        if (clippedRight > clippedLeft) {
            shapes.setColor(1, 1, 1, alpha);
            shapes.rect(clippedLeft, y, clippedRight - clippedLeft, CELL_SIZE - 4);
        }
    }

    private void drawPanel(float x, float y, float width, float height) {
        SpriteSheet sheet = sprites.get("ui-panel");
        if (sheet == null) {
            return;
        }
        batch.setColor(1, 1, 1, 1);
        TextureRegion region = sheet.frameAt("idle", 0);
        new NinePatch(region, 16, 16, 16, 16).draw(batch, x, y, width, height);
    }

    private void drawUiSlot(String tag, float x, float y, float size) {
        SpriteSheet sheet = sprites.get("ui-slot");
        if (sheet == null) {
            return;
        }
        batch.setColor(1, 1, 1, 1);
        batch.draw(sheet.frameAt(tag, 0), x, y, size, size);
    }

    private String qualityTag(ItemInstance item) {
        switch (item.getQuality()) {
            case 2:
                return "blue";
            case 3:
                return "purple";
            case 4:
                return "gold";
            default:
                return "gray";
        }
    }

    private void drawBattleSlots(Battle battle) {
        SpriteSheet sheet = sprites.get("ui-slot");
        if (sheet == null) {
            return;
        }
        for (int i = 0; i < Inventory.MAX_WEAPONS; i++) {
            WeaponCardLayout.Position position = WeaponCardLayout.position(i);
            String tag = i < battle.getActiveWeapons().size()
                    ? qualityTag(battle.getActiveWeapons().get(i))
                    : (sheet.hasTag("empty") ? "empty" : "open");
            drawUiSlot(tag, position.x(), position.y(), WeaponCardLayout.SIZE);
        }
    }

    private void drawGridSlots(float gridY, boolean expanding) {
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                ItemInstance item = session.getBackpack().itemAt(row, column);
                String tag;
                boolean preview = false;
                if (!expanding && selectedItem != null && backpackPreview) {
                    for (Cell cell : selectedItem.getDefinition().getCells()) {
                        if (row == previewRow + cell.row() && column == previewColumn + cell.column()) {
                            preview = true;
                        }
                    }
                }
                if (preview || (expanding && session.getExpansion().isSelected(row, column))) {
                    tag = "selected";
                } else if (!expanding && row == selectedRow && column == selectedColumn) {
                    tag = "selected";
                } else if (item != null) {
                    tag = qualityTag(item);
                } else {
                    if (session.getBackpack().isOpen(row, column)) {
                        tag = "open";
                    } else {
                        SpriteSheet slots = sprites.get("ui-slot");
                        tag = expanding ? "closed" : (slots != null && slots.hasTag("empty") ? "empty" : "open");
                    }
                }
                drawUiSlot(tag, GRID_X + column * CELL_SIZE + 2,
                        gridY + (Backpack.SIZE - 1 - row) * CELL_SIZE + 2, CELL_SIZE - 4);
            }
        }
    }

    private void drawReadOnlyGridSlots(float gridY) {
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                ItemInstance item = session.getBackpack().itemAt(row, column);
                String tag;
                if (item != null) {
                    tag = item == inspectedItem ? "selected" : qualityTag(item);
                } else {
                    tag = session.getBackpack().isOpen(row, column) ? "open" : "empty";
                }
                drawUiSlot(tag, GRID_X + column * CELL_SIZE + 2,
                        gridY + (Backpack.SIZE - 1 - row) * CELL_SIZE + 2, CELL_SIZE - 4);
            }
        }
    }

    private void drawFindSlots(List<FindLayout.Position> positions) {
        List<ItemInstance> finds = session.getInventory().getFinds();
        for (int i = 0; i < finds.size(); i++) {
            ItemInstance item = finds.get(i);
            FindLayout.Position position = positions.get(i);
            String tag = item == selectedItem || item == previewFind ? "selected" : qualityTag(item);
            for (Cell cell : item.getDefinition().getCells()) {
                float x = position.x() + (cell.column() - position.minColumn()) * position.cellSize();
                float y = position.y() + position.height()
                        - (cell.row() - position.minRow() + 1) * position.cellSize();
                drawUiSlot(tag, x, y, position.cellSize() - 1);
            }
        }
    }

    private boolean buttonPressed(float x, float y, float width, float height) {
        if (!Gdx.input.isTouched()) {
            return false;
        }
        uiPointer.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(uiPointer);
        return uiPointer.x >= x && uiPointer.x <= x + width && uiPointer.y >= y && uiPointer.y <= y + height;
    }

    private void drawUiButton(boolean primary, boolean disabled, float x, float y, float width, float height) {
        SpriteSheet sheet = sprites.get(primary ? "ui-button-primary" : "ui-button");
        if (sheet == null) {
            return;
        }
        String tag = disabled ? "disabled" : buttonPressed(x, y, width, height) ? "pressed" : "normal";
        batch.setColor(1, 1, 1, 1);
        new NinePatch(sheet.frameAt(tag, 0), 12, 12, 8, 8).draw(batch, x, y, width, height);
    }

    private void drawPreparationButtons(boolean expanding) {
        PreparationLayout layout = preparationLayout();
        drawUiButton(false, !expanding && session.getRefreshesRemaining() == 0,
                layout.leftButtonX, layout.buttonY, layout.buttonWidth, layout.buttonHeight);
        drawUiButton(true, expanding && session.getExpansion().getRemaining() != 0,
                layout.rightButtonX, layout.buttonY, layout.buttonWidth, layout.buttonHeight);
    }

    private void drawPreparationButtonText(String label, float x) {
        labelLayout.setText(font, label);
        font.draw(batch, labelLayout, x + (preparationLayout().buttonWidth - labelLayout.width) / 2,
                preparationLayout().buttonY + (preparationLayout().buttonHeight + labelLayout.height) / 2);
    }

    private void drawBackpackIcons(float gridY) {
        for (Placement placement : session.getBackpack().getPlacements()) {
            ItemInstance item = placement.item();
            int minRow = Integer.MAX_VALUE;
            int maxRow = Integer.MIN_VALUE;
            int minColumn = Integer.MAX_VALUE;
            int maxColumn = Integer.MIN_VALUE;
            for (Cell cell : item.getDefinition().getCells()) {
                minRow = Math.min(minRow, cell.row());
                maxRow = Math.max(maxRow, cell.row());
                minColumn = Math.min(minColumn, cell.column());
                maxColumn = Math.max(maxColumn, cell.column());
            }
            float x = GRID_X + (placement.column() + minColumn) * CELL_SIZE;
            float y = gridY + (Backpack.SIZE - 1 - placement.row() - maxRow) * CELL_SIZE;
            drawItemIcon(item, x, y, (maxColumn - minColumn + 1) * CELL_SIZE,
                    (maxRow - minRow + 1) * CELL_SIZE);
        }
    }

    private void drawItemIcon(ItemInstance item, float x, float y, float width, float height) {
        SpriteSheet sheet = sprites.get("weapon-" + item.getDefinition().getId());
        if (sheet == null) {
            return;
        }
        TextureRegion frame = sheet.frameAt((long) elapsedMillis);
        int minRow = Integer.MAX_VALUE;
        int maxRow = Integer.MIN_VALUE;
        int minColumn = Integer.MAX_VALUE;
        int maxColumn = Integer.MIN_VALUE;
        for (Cell cell : item.getDefinition().getCells()) {
            minRow = Math.min(minRow, cell.row());
            maxRow = Math.max(maxRow, cell.row());
            minColumn = Math.min(minColumn, cell.column());
            maxColumn = Math.max(maxColumn, cell.column());
        }
        float cellWidth = width / (maxColumn - minColumn + 1);
        float cellHeight = height / (maxRow - minRow + 1);
        float scale = Math.min(width / frame.getRegionWidth(), height / frame.getRegionHeight()) * 0.9f;
        float imageWidth = frame.getRegionWidth() * scale;
        float imageHeight = frame.getRegionHeight() * scale;
        float imageX = x + (width - imageWidth) / 2;
        float imageY = y + (height - imageHeight) / 2;
        for (Cell cell : item.getDefinition().getCells()) {
            float left = Math.max(imageX, x + (cell.column() - minColumn) * cellWidth);
            float right = Math.min(imageX + imageWidth, x + (cell.column() - minColumn + 1) * cellWidth);
            float bottom = Math.max(imageY, y + (maxRow - cell.row()) * cellHeight);
            float top = Math.min(imageY + imageHeight, y + (maxRow - cell.row() + 1) * cellHeight);
            if (right <= left || top <= bottom) {
                continue;
            }
            float u = frame.getU() + (frame.getU2() - frame.getU()) * (left - imageX) / imageWidth;
            float u2 = frame.getU() + (frame.getU2() - frame.getU()) * (right - imageX) / imageWidth;
            float v = frame.getV() + (frame.getV2() - frame.getV()) * (imageY + imageHeight - top) / imageHeight;
            float v2 = frame.getV() + (frame.getV2() - frame.getV()) * (imageY + imageHeight - bottom) / imageHeight;
            batch.draw(frame.getTexture(), left, bottom, right - left, top - bottom, u, v2, u2, v);
        }
    }

    private void drawBarricade() {
        TextureRegion frame = sprites.get("barricade").frameAt((long) elapsedMillis);
        float tileWidth = BARRICADE_HEIGHT * frame.getRegionWidth() / (float) frame.getRegionHeight();
        for (float x = BARRICADE_X; x < BARRICADE_X + BARRICADE_WIDTH; x += tileWidth) {
            float width = Math.min(tileWidth, BARRICADE_X + BARRICADE_WIDTH - x);
            float u2 = frame.getU() + (frame.getU2() - frame.getU()) * width / tileWidth;
            batch.draw(frame.getTexture(), x, BARRICADE_Y, width, BARRICADE_HEIGHT,
                    frame.getU(), frame.getV2(), u2, frame.getV());
        }
    }

    private void drawFitted(TextureRegion frame, float x, float y, float width, float height) {
        float scale = Math.min(width / frame.getRegionWidth(), height / frame.getRegionHeight());
        float drawWidth = frame.getRegionWidth() * scale;
        float drawHeight = frame.getRegionHeight() * scale;
        batch.draw(frame, x + (width - drawWidth) / 2, y + (height - drawHeight) / 2,
                drawWidth, drawHeight);
    }

    private void setItemColor(ItemInstance item) {
        if (item.getQuality() == 1) {
            shapes.setColor(0.58f, 0.61f, 0.62f, 1f);
        } else if (item.getQuality() == 2) {
            shapes.setColor(0.30f, 0.55f, 0.85f, 1f);
        } else if (item.getQuality() == 3) {
            shapes.setColor(0.65f, 0.32f, 0.78f, 1f);
        } else {
            shapes.setColor(0.95f, 0.72f, 0.18f, 1f);
        }
    }

    private void drawControls() {
        GameSession.State state = session.getState();
        float middle = worldHeight / 2f;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.20f, 0.26f, 0.30f, 1f);
        if (state == GameSession.State.GAME_OVER || state == GameSession.State.VICTORY) {
            shapes.rect(36, middle - 260, 468, 520);
            shapes.setColor(0.30f, 0.36f, 0.39f, 1f);
            shapes.rect(54, middle - 230, 196, 60);
            shapes.rect(290, middle - 230, 196, 60);
        } else if (state == GameSession.State.PLAYING) {
            shapes.rect(340, 220, 184, 64);
        } else {
            shapes.rect(150, middle, 240, 64);
            if (state != GameSession.State.MENU) {
                shapes.rect(150, middle - 84, 240, 64);
            }

        }
        shapes.end();

        batch.begin();
        if (state == GameSession.State.GAME_OVER || state == GameSession.State.VICTORY) {
            drawPanel(36, middle - 260, 468, 520);
            drawUiButton(false, false, 54, middle - 230, 196, 60);
            drawUiButton(true, false, 290, middle - 230, 196, 60);
            RunResult result = session.getResult();
            font.draw(batch, result.victory() ? "VICTORY" : "RESULT", 215, middle + 225);
            font.draw(batch, "Wave: " + result.reachedWave(), 70, middle + 175);
            font.draw(batch, "Completed waves: " + result.completedWaves(), 70, middle + 135);
            font.draw(batch, "Enemies killed: " + result.kills(), 70, middle + 95);
            font.draw(batch, "Gold earned: " + result.gold(), 70, middle + 55);
            font.draw(batch, "Score: " + result.score(), 70, middle + 15);
            font.draw(batch, "Best score: " + records.getBestScore(), 70, middle - 25);
            if (newRecord) {
                font.draw(batch, "New record!", 70, middle - 65);
            }
            if (records.hasError()) {
                font.draw(batch, "Record not saved", 70, middle - 105);
            }
            font.draw(batch, "Return", 85, middle - 192);
            font.draw(batch, "Restart", 320, middle - 192);
        } else if (state == GameSession.State.PLAYING) {
            drawUiButton(true, session.getAbilityCooldown() > 0, 340, 220, 184, 64);
            String ability = "Pulse ready";
            if (session.getAbilityCooldown() > 0) {
                ability = "Pulse: " + (int) Math.ceil(session.getAbilityCooldown()) + "s";
            }
            font.draw(batch, ability, 354, 262);
        } else {
            drawUiButton(true, false, 150, middle, 240, 64);
            if (state != GameSession.State.MENU) {
                drawUiButton(false, false, 150, middle - 84, 240, 64);
            }
            String title = "Shelter Prototype";
            String action = "Play";
            if (state == GameSession.State.PAUSED) {
                title = "Paused";
                action = "Continue";
            }
            font.draw(batch, title, 160, state == GameSession.State.MENU ? middle + 160 : middle + 125);
            if (state == GameSession.State.PAUSED && noWeapon) {
                font.draw(batch, "Put a weapon in backpack", 95, middle + 90);
            }
            font.draw(batch, action, 195, middle + 43);
            if (state == GameSession.State.MENU) {
                font.draw(batch, "Tap finds to take or merge", 65, middle - 30);
                font.draw(batch, "Drag items to move them", 65, middle - 60);
                font.draw(batch, "Weapons fire automatically", 65, middle - 90);
                font.draw(batch, "Pulse: button or Space", 65, middle - 120);
                font.draw(batch, "Best score: " + records.getBestScore(), 65, middle + 125);
                if (records.hasError()) {
                    font.draw(batch, "Record not saved", 65, middle + 90);
                }
            }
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

    protected void replaceSprite(String name, FileHandle png, FileHandle json) {
        if (name.equals("hero") || name.equals("placeholder")) {
            replaceSprite(png, json);
            return;
        }
        SpriteSheet previous = sprites.get(name);
        if (previous == null && !name.startsWith("ui-")) {
            throw new IllegalArgumentException("Unknown sprite: " + name);
        }
        SpriteSheet replacement = new SpriteSheet(png, json);
        sprites.put(name, replacement);
        if (previous != null) {
            previous.dispose();
        }
    }

    @Override
    public void resize(int width, int height) {
        traitScrollPointer = -1;
        endExpansionStroke();
        cancelSelection();
        worldHeight = WORLD_HEIGHT;

        if (adaptivePortrait && width > 0 && height > 0) {
            worldHeight = Math.max(WORLD_HEIGHT, WORLD_WIDTH * (float) height / width);
        }

        shopLayout = PreparationLayout.shop(worldHeight);
        expansionLayout = PreparationLayout.expansion(worldHeight);
        viewport.setWorldSize(WORLD_WIDTH, worldHeight);
        viewport.update(width, height, true);
    }

    @Override
    public void pause() {
        traitScrollPointer = -1;
        endExpansionStroke();
        paused = true;
        cancelSelection();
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
        for (SpriteSheet sheet : sprites.values()) {
            sheet.dispose();
        }

        Gdx.app.log(TAG, "dispose");
    }
}
