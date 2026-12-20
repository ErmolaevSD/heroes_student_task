package com.heroes_task.programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * При T типах фильтрация и сортировка занимают O(T log T), а создание N юнитов
 * и размещение их в отдельных клетках — O(N), где N не превосходит 11T.
 * Итоговая сложность — O(T log T + N) по времени и O(T + N) по памяти.
 */
public class GeneratePresetImpl implements GeneratePreset {

    private static final int MAX_UNITS_PER_TYPE = 11;
    private static final int FIELD_WIDTH = 3;
    private static final int FIELD_HEIGHT = 21;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> result = new ArrayList<>();
        int points = 0;

        if (unitList == null || unitList.isEmpty() || maxPoints <= 0) {
            Army empty = new Army();
            empty.setUnits(result);
            empty.setPoints(0);
            return empty;
        }

        List<Unit> sorted = new ArrayList<>();
        for (Unit unit : unitList) {
            if (unit != null && unit.getCost() > 0) {
                sorted.add(unit);
            }
        }
        sorted.sort(GeneratePresetImpl::compareEfficiency);

        Random random = new Random();
        List<int[]> availableCoordinates = new ArrayList<>(FIELD_WIDTH * FIELD_HEIGHT);
        for (int x = 0; x < FIELD_WIDTH; x++) {
            for (int y = 0; y < FIELD_HEIGHT; y++) {
                availableCoordinates.add(new int[]{x, y});
            }
        }
        Collections.shuffle(availableCoordinates, random);

        Map<String, Integer> unitsPerType = new HashMap<>();
        int nextCoordinate = 0;
        for (Unit prototype : sorted) {
            String unitType = prototype.getUnitType();
            if (unitType == null) continue;

            int count = unitsPerType.getOrDefault(unitType, 0);
            while (count < MAX_UNITS_PER_TYPE
                    && nextCoordinate < availableCoordinates.size()
                    && (long) points + prototype.getCost() <= maxPoints) {

                int[] coordinate = availableCoordinates.get(nextCoordinate++);
                Unit copy = copyUnit(prototype, count + 1, coordinate[0], coordinate[1]);
                result.add(copy);
                points += prototype.getCost();
                count++;
                unitsPerType.put(unitType, count);
            }
            if (nextCoordinate == availableCoordinates.size()) break;
        }

        Army army = new Army();
        army.setUnits(result);
        army.setPoints(points);
        return army;
    }

    private static int compareEfficiency(Unit first, Unit second) {
        int attackComparison = Long.compare(
                (long) second.getBaseAttack() * first.getCost(),
                (long) first.getBaseAttack() * second.getCost());
        if (attackComparison != 0) return attackComparison;

        return Long.compare(
                (long) second.getHealth() * first.getCost(),
                (long) first.getHealth() * second.getCost());
    }

    private static Unit copyUnit(Unit src, int index, int x, int y) {
        return new Unit(
                src.getUnitType() + " " + index,
                src.getUnitType(),
                src.getHealth(),
                src.getBaseAttack(),
                src.getCost(),
                src.getAttackType(),
                src.getAttackBonuses(),
                src.getDefenceBonuses(),
                x,
                y
        );
    }
}