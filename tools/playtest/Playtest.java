package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Random;

public class Playtest {
    private static boolean minimal;
    private static void expand(GameSession session) {
        ExpansionController expansion = session.getExpansion();
        while (expansion.getRemaining() > 0) {
            int bestRow = -1;
            int bestColumn = -1;
            int bestDistance = Integer.MAX_VALUE;
            for (int row = 0; row < 9; row++) {
                for (int column = 0; column < 9; column++) {
                    if (!session.getBackpack().isOpen(row, column) && !expansion.isSelected(row, column)) {
                        int distance = Math.abs(row - 4) + Math.abs(column - 4);
                        if (distance < bestDistance) {
                            bestDistance = distance;
                            bestRow = row;
                            bestColumn = column;
                        }
                    }
                }
            }
            if (!expansion.toggle(bestRow, bestColumn)) {
                throw new IllegalStateException("expand stuck");
            }
        }
        if (!session.confirmExpansion()) {
            throw new IllegalStateException("expand confirm");
        }
    }

    private static void shop(GameSession session) {
        Inventory inventory = session.getInventory();
        for (int round = 0; round < 2; round++) {
            for (ItemInstance item : new ArrayList<>(inventory.getFinds())) {
                if (minimal) {
                    break;
                }
                if (!inventory.getFinds().contains(item)) {
                    continue;
                }
                boolean placed = false;
                for (int row = 0; row < 9 && !placed; row++) {
                    for (int column = 0; column < 9 && !placed; column++) {
                        placed = inventory.toBackpack(item, row, column);
                    }
                }
                if (!placed && !inventory.takeFind(item)) {
                    for (ItemInstance other : new ArrayList<>(inventory.getFinds())) {
                        if (other != item && inventory.canMerge(item, other)) {
                            int index = inventory.getFinds().indexOf(other);
                            int sourceIndex = inventory.getFinds().indexOf(item);
                            inventory.merge(item, other);
                            if (sourceIndex < index) {
                                index--;
                            }
                            inventory.takeFind(inventory.getFinds().get(index));
                            break;
                        }
                    }
                }
            }
            if (!minimal && round == 0 && (session.getRefreshCost() == 0
                    || session.getProgress().getGold() >= 2L * session.getRefreshCost())) {
                session.refreshFinds();
            } else {
                break;
            }
        }
        if (!session.startWave()) {
            throw new IllegalStateException("start wave stuck");
        }
    }

    private static void choose(GameSession session) {
        int best = 0;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < session.getTraitOffers().size(); i++) {
            TraitOffer offer = session.getTraitOffers().get(i);
            double weight;
            switch (offer.type()) {
                case RELOAD:
                    weight = 3;
                    break;
                case NORMAL_DAMAGE:
                    weight = 2;
                    break;
                case PIERCE_DAMAGE:
                case AREA_DAMAGE:
                    weight = 1.5;
                    break;
                case PIERCE_RELOAD:
                case AREA_RELOAD:
                    weight = 1.5;
                    break;
                default:
                    weight = 0.6;
            }
            double score = weight * offer.bonus();
            if (minimal) score = -score;
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        session.selectTrait(best);
        session.confirmTrait();
    }

    public static void main(String[] args) {
        long seed = Long.parseLong(args[0]);
        minimal = args.length > 1 && args[1].equals("minimal");
        GameSession session = new GameSession(new Random(seed), new Random(seed + 10000), new Random(seed + 20000));
        session.start();
        double virtualTime = 0;
        int loops = 0;
        int lastWave = 0;
        while (session.getState() != GameSession.State.GAME_OVER
                && session.getState() != GameSession.State.VICTORY && loops++ < 2000000) {
            switch (session.getState()) {
                case EXPANDING:
                    expand(session);
                    break;
                case CHOOSING_TRAIT:
                    choose(session);
                    break;
                case PREPARING:
                    shop(session);
                    break;
                case PLAYING:
                    if (session.getCurrentWave() != lastWave) {
                        lastWave = session.getCurrentWave();
                        StringBuilder loadout = new StringBuilder();
                        for (ItemInstance item : session.getBattle().getActiveWeapons()) {
                            loadout.append(item.getDefinition().getId()).append(item.getQuality()).append(' ');
                        }
                        System.out.printf("seed=%d wave=%d hp=%d level=%d weapons=%d loadout=%s%n", seed,
                                lastWave, session.getBarricade().getHp(), session.getProgress().getLevel(),
                                session.getBattle().getWeaponCount(), loadout);
                    }
                    if (!minimal && (args.length < 2 || !args[1].equals("no-pulse")) && session.getAbilityCooldown() <= 0 && session.getBattle().getEnemies().size() >= 3) {
                        session.useAbility();
                    }
                    session.update(0.1f, CombatLayout.spawnY(960));
                    virtualTime += session.getLastSimulatedDelta();
                    break;
                default:
                    throw new IllegalStateException("unexpected " + session.getState());
            }
        }
        System.out.printf("RESULT seed=%d state=%s time=%.2f wave=%d complete=%d hp=%d level=%d kills=%d freeRefresh=%d paidRefresh=%d gold=%d earned=%d spent=%d loops=%d%n", seed,
                session.getState(), virtualTime, session.getCurrentWave(), session.getCompletedWaves(), session.getBarricade().getHp(),
                session.getProgress().getLevel(), session.getBattle().getKills(), session.getRefreshesRemaining(),
                session.getPaidRefreshes(), session.getProgress().getGold(), session.getProgress().getGoldEarned(),
                session.getProgress().getGoldSpent(), loops);
    }
}
