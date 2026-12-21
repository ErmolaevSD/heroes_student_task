package com.heroes_task.programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Выбирает живых юнитов, у которых нет живого блокирующего юнита в соседнем
 * ряду на той же координате y. Крайний ряд со стороны цели не блокируется.
 * Индексация и проверка юнитов занимают ожидаемое O(U) времени и O(U) памяти.
 */
public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    private static final int LAST_ROW = 2;

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        List<Unit> result = new ArrayList<>();
        if (unitsByRow == null) return result;

        int targetEdgeRow = isLeftArmyTarget ? LAST_ROW : 0;
        int blockingRowOffset = isLeftArmyTarget ? 1 : -1;
        List<Set<Integer>> aliveCoordinatesByRow = new ArrayList<>(unitsByRow.size());

        for (List<Unit> row : unitsByRow) {
            Set<Integer> aliveCoordinates = new HashSet<>();
            if (row != null) {
                for (Unit unit : row) {
                    if (unit != null && unit.isAlive()) {
                        aliveCoordinates.add(unit.getyCoordinate());
                    }
                }
            }
            aliveCoordinatesByRow.add(aliveCoordinates);
        }

        for (int rowIndex = 0; rowIndex < unitsByRow.size(); rowIndex++) {
            List<Unit> row = unitsByRow.get(rowIndex);
            if (row == null || row.isEmpty()) continue;

            int blockingRowIndex = rowIndex + blockingRowOffset;
            boolean hasBlockingRow = rowIndex != targetEdgeRow
                    && blockingRowIndex >= 0
                    && blockingRowIndex < unitsByRow.size();
            Set<Integer> blockingCoordinates = hasBlockingRow
                    ? aliveCoordinatesByRow.get(blockingRowIndex)
                    : null;

            for (Unit unit : row) {
                if (unit == null || !unit.isAlive()) continue;
                if (!hasBlockingRow || !blockingCoordinates.contains(unit.getyCoordinate())) {
                    result.add(unit);
                }
            }
        }
        return result;
    }
}