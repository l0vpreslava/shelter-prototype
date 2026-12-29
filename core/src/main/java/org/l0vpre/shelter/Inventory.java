package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Inventory {
    public static final int MAX_WEAPONS = 16;
    private final Backpack backpack = new Backpack();
    private final ArrayList<ItemInstance> finds = new ArrayList<>();
    private GameEventSink eventSink = GameEventSink.NONE;

    public void setEventSink(GameEventSink sink) {
        eventSink = GameEventSink.safe(sink);
    }

    private void emitPlace(ItemInstance item) {
        eventSink.emit(GameEvent.of(GameEvent.Type.ITEM_PLACE,
                item.getDefinition().getId(), item.getQuality()));
    }

    private Placement placementOf(ItemInstance item) {
        for (Placement placement : backpack.getPlacements()) {
            if (placement.item() == item) {
                return placement;
            }
        }
        return null;
    }

    public Backpack getBackpack() {
        return backpack;
    }

    public List<ItemInstance> getFinds() {
        return Collections.unmodifiableList(finds);
    }

    public boolean addFind(ItemInstance item) {
        if (item == null || finds.size() >= 10 || finds.contains(item) || containsInBackpack(item)) {
            return false;
        }
        finds.add(item);
        return true;
    }

    public boolean leaveHere(ItemInstance item) {
        if (finds.size() >= 10 || !containsInBackpack(item)) {
            return false;
        }
        backpack.remove(item);
        finds.add(item);
        emitPlace(item);
        return true;
    }

    public boolean toBackpack(ItemInstance item, int row, int column) {
        if (containsInBackpack(item)) {
            Placement current = placementOf(item);
            boolean moved = backpack.move(item, row, column);
            if (moved && (current == null || current.row() != row || current.column() != column)) {
                emitPlace(item);
            }
            return moved;
        }
        if (!finds.contains(item) || !canAdd(item) || !backpack.canPlace(item, row, column)) {
            return false;
        }
        if (!backpack.place(item, row, column)) {
            return false;
        }
        finds.remove(item);
        emitPlace(item);
        return true;
    }

    public boolean canMerge(ItemInstance source, ItemInstance target) {
        if (source == null || target == null || source == target
                || (!containsInBackpack(source) && !finds.contains(source))
                || (!containsInBackpack(target) && !finds.contains(target))
                || !source.getDefinition().getId().equals(target.getDefinition().getId())
                || !source.getDefinition().getCells().equals(target.getDefinition().getCells())
                || source.getQuality() != target.getQuality() || target.getQuality() >= ItemInstance.MAX_QUALITY) {
            return false;
        }

        Placement targetPlacement = null;
        for (Placement placement : backpack.getPlacements()) {
            if (placement.item() == target) {
                targetPlacement = placement;
                break;
            }
        }
        if (targetPlacement != null) {
            for (Cell cell : target.getDefinition().getCells()) {
                int row = targetPlacement.row() + cell.row();
                int column = targetPlacement.column() + cell.column();
                ItemInstance occupant = backpack.itemAt(row, column);
                if (!backpack.isOpen(row, column)
                        || (occupant != null && occupant != source && occupant != target)) {
                    return false;
                }
            }
        }

        return true;
    }

    public boolean merge(ItemInstance source, ItemInstance target) {
        if (!canMerge(source, target)) {
            return false;
        }
        Placement targetPlacement = null;
        for (Placement placement : backpack.getPlacements()) {
            if (placement.item() == target) {
                targetPlacement = placement;
                break;
            }
        }
        ItemInstance improved = new ItemInstance(target.getDefinition(), target.getQuality() + 1);
        int targetIndex = finds.indexOf(target);
        if (targetPlacement != null) {
            backpack.remove(source);
            finds.remove(source);
            backpack.remove(target);
            backpack.place(improved, targetPlacement.row(), targetPlacement.column());
        } else {
            finds.set(targetIndex, improved);
            finds.remove(source);
            backpack.remove(source);
        }
        eventSink.emit(GameEvent.of(GameEvent.Type.ITEM_MERGE,
                improved.getDefinition().getId(), improved.getQuality()));
        return true;
    }

    private List<ItemInstance> targetsAt(ItemInstance source, int row, int column) {
        List<ItemInstance> targets = new ArrayList<>();
        for (Cell cell : source.getDefinition().getCells()) {
            ItemInstance occupant = backpack.itemAt(row + cell.row(), column + cell.column());
            if (occupant != null && occupant != source && !targets.contains(occupant)) {
                targets.add(occupant);
            }
        }
        return targets;
    }

    public boolean canDrop(ItemInstance source, int row, int column) {
        if (source == null || (!containsInBackpack(source) && !finds.contains(source))) {
            return false;
        }
        for (Cell cell : source.getDefinition().getCells()) {
            if (!backpack.isOpen(row + cell.row(), column + cell.column())) {
                return false;
            }
        }

        List<ItemInstance> targets = targetsAt(source, row, column);
        if (targets.size() == 1 && canMerge(source, targets.get(0))) {
            return true;
        }

        int findsAfterDrop = finds.size() - (finds.contains(source) ? 1 : 0) + targets.size();
        int weaponsAfterDrop = backpack.getWeaponCount();
        if (finds.contains(source) && source.getDefinition().isWeapon()) {
            weaponsAfterDrop++;
        }
        for (ItemInstance target : targets) {
            if (target.getDefinition().isWeapon()) {
                weaponsAfterDrop--;
            }
        }
        return findsAfterDrop <= 10 && weaponsAfterDrop <= MAX_WEAPONS;
    }

    private boolean canAdd(ItemInstance item) {
        return !item.getDefinition().isWeapon() || backpack.getWeaponCount() < MAX_WEAPONS;
    }

    public boolean drop(ItemInstance source, int row, int column) {
        if (!canDrop(source, row, column)) {
            return false;
        }
        List<ItemInstance> targets = targetsAt(source, row, column);
        if (targets.size() == 1 && canMerge(source, targets.get(0))) {
            return merge(source, targets.get(0));
        }
        for (ItemInstance target : targets) {
            backpack.remove(target);
            finds.add(target);
        }
        if (finds.remove(source)) {
            boolean placed = backpack.place(source, row, column);
            if (placed) {
                emitPlace(source);
            }
            return placed;
        }
        Placement current = placementOf(source);
        boolean moved = backpack.move(source, row, column);
        if (moved && (current == null || current.row() != row || current.column() != column)) {
            emitPlace(source);
        }
        return moved;
    }

    public boolean takeFind(ItemInstance item) {
        if (!finds.contains(item)) {
            return false;
        }
        for (Placement placement : backpack.getPlacements()) {
            if (canMerge(item, placement.item())) {
                return merge(item, placement.item());
            }
        }
        return autoPlace(item);
    }

    public boolean autoPlace(ItemInstance item) {
        if (!finds.contains(item) || !canAdd(item)) {
            return false;
        }
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                if (backpack.canPlace(item, row, column)) {
                    return toBackpack(item, row, column);
                }
            }
        }
        return false;
    }

    public void discardFinds() {
        finds.clear();
    }

    private boolean containsInBackpack(ItemInstance item) {
        for (Placement placement : backpack.getPlacements()) {
            if (placement.item() == item) {
                return true;
            }
        }
        return false;
    }
}
