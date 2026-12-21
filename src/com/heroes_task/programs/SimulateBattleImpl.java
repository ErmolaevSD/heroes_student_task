package com.heroes_task.programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * В каждом раунде формирование и сортировка очередей занимают O(N log N).
 * Для R раундов сложность — O(R * N log N), память — O(N).
 */
public class SimulateBattleImpl implements SimulateBattle {

    private final PrintBattleLog printBattleLog;

    public SimulateBattleImpl() {
        this((attackingUnit, target) -> System.out.printf(
                "%s attacks %s%n",
                attackingUnit.getName(),
                target.getName()));
    }

    public SimulateBattleImpl(PrintBattleLog printBattleLog) {
        this.printBattleLog = Objects.requireNonNull(printBattleLog, "printBattleLog must not be null");
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        Objects.requireNonNull(playerArmy, "playerArmy must not be null");
        Objects.requireNonNull(computerArmy, "computerArmy must not be null");

        Set<Unit> playerUnits = identitySet();
        Set<Unit> computerUnits = identitySet();
        addArmyUnits(playerUnits, playerArmy);
        addArmyUnits(computerUnits, computerArmy);

        int round = 0;
        while (hasAliveUnits(playerArmy) && hasAliveUnits(computerArmy)) {
            List<Unit> playerQueue = sortedAliveUnits(playerArmy);
            List<Unit> computerQueue = sortedAliveUnits(computerArmy);

            boolean attackResolved = false;
            int turnCount = Math.max(playerQueue.size(), computerQueue.size());
            for (int i = 0; i < turnCount; i++) {
                if (i < playerQueue.size()) {
                    attackResolved |= takeTurn(playerQueue.get(i), playerUnits, computerUnits);
                }
                if (i < computerQueue.size()) {
                    attackResolved |= takeTurn(computerQueue.get(i), computerUnits, playerUnits);
                }
            }
            if (!attackResolved) break;

            round++;
            System.out.println();
            System.out.println("Round " + round + " is over!");
            System.out.println("Player army has " + countAliveUnits(playerArmy) + " units");
            System.out.println("Computer army has " + countAliveUnits(computerArmy) + " units");
            System.out.println();
        }
        if (!hasAliveUnits(playerArmy) || !hasAliveUnits(computerArmy)) {
            System.out.println("Battle is over!");
        }
    }

    private boolean takeTurn(Unit unit, Set<Unit> ownUnits, Set<Unit> enemyUnits)
            throws InterruptedException {
        if (!unit.isAlive()) return false;
        if (unit.getProgram() == null) {
            throw new IllegalStateException(
                    "Alive unit has no battle program: " + unit.getName());
        }

        Unit target = unit.getProgram().attack();
        if (target == null || target == unit
                || !ownUnits.contains(unit) || !enemyUnits.contains(target)) {
            return false;
        }
        printBattleLog.printBattleLog(unit, target);
        return true;
    }

    private List<Unit> sortedAliveUnits(Army army) {
        List<Unit> queue = new ArrayList<>();
        List<Unit> armyUnits = army.getUnits();
        if (armyUnits != null) {
            for (Unit unit : armyUnits) {
                if (unit != null && unit.isAlive()) queue.add(unit);
            }
        }
        queue.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
        return queue;
    }

    private void addArmyUnits(Set<Unit> destination, Army army) {
        List<Unit> units = army.getUnits();
        if (units == null) return;
        for (Unit unit : units) {
            if (unit != null) destination.add(unit);
        }
    }

    private boolean hasAliveUnits(Army army) {
        return countAliveUnits(army) > 0;
    }

    private int countAliveUnits(Army army) {
        int count = 0;
        List<Unit> units = army.getUnits();
        if (units != null) {
            for (Unit unit : units) {
                if (unit != null && unit.isAlive()) count++;
            }
        }
        return count;
    }

    private Set<Unit> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

}