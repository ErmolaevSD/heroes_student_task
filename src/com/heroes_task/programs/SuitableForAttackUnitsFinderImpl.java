package com.heroes_task.programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

/**
 * Выбирает живых юнитов, у которых нет живого блокирующего юнита в соседнем
 * ряду на той же координате y. Крайний ряд со стороны цели не блокируется.
 */
public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    private static final int LAST_ROW = 2;

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        List<Unit> result = new ArrayList<>();
        if (unitsByRow == null) return result;

        int targetEdgeRow = isLeftArmyTarget ? LAST_ROW : 0;
        int blockingRowOffset = isLeftArmyTarget ? 1 : -1;

        for (int rowIndex = 0; rowIndex < unitsByRow.size(); rowIndex++) {
            List<Unit> row = unitsByRow.get(rowIndex);
            if (row == null || row.isEmpty()) continue;

            int blockingRowIndex = rowIndex + blockingRowOffset;
            boolean hasBlockingRow = rowIndex != targetEdgeRow
                    && blockingRowIndex >= 0
                    && blockingRowIndex < unitsByRow.size();
            List<Unit> blockingRow = hasBlockingRow ? unitsByRow.get(blockingRowIndex) : null;

            for (Unit unit : row) {
                if (unit == null || !unit.isAlive()) continue;
                if (!hasBlockingRow || blockingRow == null
                        || blockingRow.stream().noneMatch(blocker ->
                        blocker != null && blocker.isAlive()
                                && blocker.getyCoordinate() == unit.getyCoordinate())) {
                    result.add(unit);
                }
            }
        }
        return result;
    }
}