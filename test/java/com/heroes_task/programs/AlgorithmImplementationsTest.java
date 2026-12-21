package com.heroes_task.programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.util.GameSpeedUtil;
import org.junit.jupiter.api.Test;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlgorithmImplementationsTest {

    @Test
    void generateRespectsBudgetTypeCapAndEfficiencyOrder() {
        Unit archer = unit("Archer", 10, 5, 10, 0, 0);
        Unit knight = unit("Knight", 20, 20, 20, 0, 0);

        Army army = new GeneratePresetImpl().generate(List.of(archer, knight), 230);

        assertEquals(230, army.getPoints());
        assertEquals(12, army.getUnits().size());
        assertEquals(11, countType(army.getUnits(), "Knight"));
        assertEquals(1, countType(army.getUnits(), "Archer"));
        assertEquals("Knight 1", army.getUnits().getFirst().getName());
        assertNotSame(knight, army.getUnits().getFirst());
        Set<String> coordinates = new HashSet<>();
        for (Unit unit : army.getUnits()) {
            assertTrue(unit.getxCoordinate() >= 0 && unit.getxCoordinate() < 3);
            assertTrue(unit.getyCoordinate() >= 0 && unit.getyCoordinate() < 21);
            coordinates.add(unit.getxCoordinate() + "," + unit.getyCoordinate());
        }
        assertEquals(army.getUnits().size(), coordinates.size());
    }

    @Test
    void generateAppliesTypeCapAcrossDuplicatePrototypesWithoutSortingInput() {
        Unit firstArcher = unit("Archer", 10, 5, 10, 0, 0);
        Unit betterArcher = unit("Archer", 10, 10, 10, 0, 0);
        List<Unit> prototypes = new ArrayList<>(List.of(firstArcher, betterArcher));

        Army army = new GeneratePresetImpl().generate(prototypes, 500);

        assertEquals(11, army.getUnits().size());
        assertEquals(110, army.getPoints());
        assertEquals(11, countType(army.getUnits(), "Archer"));
        assertEquals("Archer 1", army.getUnits().getFirst().getName());
        assertSame(firstArcher, prototypes.getFirst());
        assertSame(betterArcher, prototypes.getLast());
    }

    @Test
    void generateReturnsEmptyArmyForInvalidBudgetOrInput() {
        GeneratePresetImpl generator = new GeneratePresetImpl();

        assertTrue(generator.generate(null, 100).getUnits().isEmpty());
        assertTrue(generator.generate(List.of(unit("Archer", 10, 5, 1, 0, 0)), 0)
                .getUnits().isEmpty());
        assertTrue(generator.generate(List.of(unit("Archer", 10, 5, 10, 0, 0)), 9)
                .getUnits().isEmpty());
    }

    @Test
    void generateUsesHealthToCostAsSecondaryEfficiency() {
        Unit durable = unit("Durable", 20, 10, 10, 0, 0);
        Unit fragile = unit("Fragile", 10, 10, 10, 0, 0);

        Army army = new GeneratePresetImpl().generate(List.of(fragile, durable), 10);

        assertEquals(1, army.getUnits().size());
        assertEquals("Durable 1", army.getUnits().getFirst().getName());
        assertEquals(10, army.getPoints());
    }

    @Test
    void suitableUnitsUseAdjacentRowsAndIgnoreDeadBlockers() {
        Unit row0SameRow1 = unit("row0-same-row1", 10, 1, 1, 24, 0);
        Unit row0Unblocked = unit("row0-unblocked", 10, 1, 1, 26, 1);
        Unit row0DeadBlocker = unit("row0-dead-blocker", 10, 1, 1, 27, 2);
        row0DeadBlocker.setAlive(false);
        Unit row1Blocker = unit("row1-blocker", 10, 1, 1, 25, 0);
        Unit row1Unblocked = unit("row1-unblocked", 10, 1, 1, 26, 3);
        Unit row2Boundary = unit("row2-boundary", 10, 1, 1, 27, 0);

        List<List<Unit>> rows = List.of(
                List.of(row0SameRow1, row0Unblocked, row0DeadBlocker),
                List.of(row1Blocker, row1Unblocked),
                List.of(row2Boundary)
        );
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();

        assertEquals(List.of(row0Unblocked, row1Unblocked, row2Boundary),
                finder.getSuitableUnits(rows, true));
        assertEquals(List.of(row0SameRow1, row0Unblocked, row1Unblocked),
                finder.getSuitableUnits(rows, false));
        assertTrue(finder.getSuitableUnits(null, true).isEmpty());
    }

    @Test
    void suitableUnitsOnTargetEdgeAreNotBlockedByAdjacentRows() {
        Unit row0 = unit("row0", 10, 1, 1, 24, 0);
        Unit row1 = unit("row1", 10, 1, 1, 25, 0);
        Unit row2a = unit("row2a", 10, 1, 1, 26, 0);
        Unit row2b = unit("row2b", 10, 1, 1, 27, 1);
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
        List<List<Unit>> rows = List.of(
                List.of(row0),
                List.of(row1),
                List.of(row2a, row2b)
        );

        assertEquals(List.of(row2a, row2b), finder.getSuitableUnits(rows, true));
        assertEquals(List.of(row0, row2b), finder.getSuitableUnits(rows, false));
    }

    @Test
    void suitableUnitsReturnEmptyWhenRowsAreEmptyOrContainOnlyDeadUnits() {
        Unit dead = unit("dead", 10, 1, 1, 0, 3);
        dead.setAlive(false);
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();

        assertTrue(finder.getSuitableUnits(
                java.util.Arrays.asList(null, List.of(), List.of(dead)), true).isEmpty());
    }

    @Test
    void targetPathIsShortestAndAvoidsOccupiedCells() {
        Unit attacker = unit("attacker", 10, 1, 1, 0, 0);
        Unit target = unit("target", 10, 1, 1, 2, 2);
        Unit blocker = unit("blocker", 10, 1, 1, 1, 1);

        List<Edge> path = new UnitTargetPathFinderImpl()
                .getTargetPath(attacker, target, List.of(attacker, target, blocker));

        assertEquals(4, path.size());
        assertCoordinate(path.getFirst(), 0, 0);
        assertCoordinate(path.getLast(), 2, 2);
        for (int i = 1; i < path.size(); i++) {
            int dx = Math.abs(path.get(i).getX() - path.get(i - 1).getX());
            int dy = Math.abs(path.get(i).getY() - path.get(i - 1).getY());
            assertTrue(dx <= 1 && dy <= 1 && dx + dy > 0);
            assertFalse(path.get(i).getX() == 1 && path.get(i).getY() == 1);
        }
    }

    @Test
    void targetPathReturnsEmptyWhenAFullColumnBlocksTheRoute() {
        Unit attacker = unit("attacker", 10, 1, 1, 0, 10);
        Unit target = unit("target", 10, 1, 1, 2, 10);
        List<Unit> blockers = new ArrayList<>();
        for (int y = 0; y < 21; y++) {
            blockers.add(unit("blocker-" + y, 10, 1, 1, 1, y));
        }

        assertTrue(new UnitTargetPathFinderImpl()
                .getTargetPath(attacker, target, blockers).isEmpty());
        assertTrue(new UnitTargetPathFinderImpl().getTargetPath(null, target, blockers).isEmpty());
    }

    @Test
    void targetPathIncludesBothEndpointsAndAllowsDiagonalMovement() {
        Unit attacker = unit("attacker", 10, 1, 1, 26, 20);
        Unit target = unit("target", 10, 1, 1, 24, 18);

        List<Edge> path = new UnitTargetPathFinderImpl()
                .getTargetPath(attacker, target, List.of(attacker, target));

        assertEquals(3, path.size());
        assertCoordinate(path.get(0), 26, 20);
        assertCoordinate(path.get(1), 25, 19);
        assertCoordinate(path.get(2), 24, 18);
    }

    @Test
    void targetPathHandlesSameCellDeadBlockersAndOutOfBoundsCoordinates() {
        Unit attacker = unit("attacker", 10, 1, 1, 3, 4);
        Unit sameCellTarget = unit("target", 10, 1, 1, 3, 4);
        Unit deadBlocker = unit("dead", 10, 1, 1, 4, 4);
        deadBlocker.setAlive(false);
        Unit outside = unit("outside", 10, 1, 1, 27, 4);
        Unit validTarget = unit("valid-target", 10, 1, 1, 5, 4);
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();

        assertEquals(1, finder.getTargetPath(attacker, sameCellTarget, List.of()).size());
        assertEquals(3, finder.getTargetPath(
                attacker, validTarget, List.of(deadBlocker, outside)).size());

        validTarget.setxCoordinate(-1);
        assertTrue(finder.getTargetPath(attacker, validTarget, List.of()).isEmpty());
    }

    @Test
    void simulationAlternatesTurnsSkipsDeadUnitsAndContinuesNextRound() throws InterruptedException {
        Unit playerFast = unit("player-fast", 10, 10, 1, 0, 0);
        Unit playerSlow = unit("player-slow", 10, 2, 1, 0, 1);
        Unit computerFast = unit("computer-fast", 10, 8, 1, 26, 0);
        Unit computerSlow = unit("computer-slow", 10, 1, 1, 26, 1);
        Army player = army(playerFast, playerSlow);
        Army computer = army(computerFast, computerSlow);
        List<String> turns = new ArrayList<>();
        List<String> invocations = new ArrayList<>();

        playerFast.setProgram(new TestProgram(
                playerFast, player, computer, turns, computerSlow, computerFast)
                .recordInvocations(invocations));
        playerSlow.setProgram(new TestProgram(
                playerSlow, player, computer, turns).recordInvocations(invocations));
        computerFast.setProgram(new TestProgram(
                computerFast, computer, player, turns, playerSlow)
                .recordInvocations(invocations));

        new SimulateBattleImpl((attacker, target) ->
                turns.add("log:" + attacker.getName() + ">" + target.getName()))
                .simulate(player, computer);

        assertEquals(List.of(
                "attack:player-fast>computer-slow",
                "log:player-fast>computer-slow",
                "attack:computer-fast>player-slow",
                "log:computer-fast>player-slow",
                "attack:player-fast>computer-fast",
                "log:player-fast>computer-fast"
        ), turns);
        assertEquals(List.of(
                "player-fast",
                "computer-fast",
                "player-fast"
        ), invocations);
        assertFalse(computerFast.isAlive());
        assertFalse(playerSlow.isAlive());
    }

    @Test
    void suitableUnitsHandleLargeRowsWithLinearListTraversal() {
        int unitsPerRow = 5_000;
        List<Unit> firstUnits = new ArrayList<>(unitsPerRow);
        List<Unit> secondUnits = new ArrayList<>(unitsPerRow);
        for (int i = 0; i < unitsPerRow; i++) {
            firstUnits.add(unit("first-" + i, 10, 1, 1, 0, i));
            secondUnits.add(unit("second-" + i, 10, 1, 1, 1, i + unitsPerRow));
        }
        CountingUnitList firstRow = new CountingUnitList(firstUnits);
        CountingUnitList secondRow = new CountingUnitList(secondUnits);

        List<Unit> result = new SuitableForAttackUnitsFinderImpl()
                .getSuitableUnits(List.of(firstRow, secondRow), true);

        assertEquals(unitsPerRow * 2, result.size());
        assertTrue(firstRow.getCount() + secondRow.getCount() <= unitsPerRow * 4);
    }

    @Test
    void simulationDoesNotChangeArmyWhenTheOpponentHasNoUnits() throws InterruptedException {
        Army player = new Army();
        List<Unit> units = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            units.add(unit("Archer " + i, 10, 1, 5, 0, i));
        }
        player.setUnits(units);
        player.setPoints(60);
        Army computer = army();

        new SimulateBattleImpl((attacker, target) -> {}).simulate(player, computer);

        assertEquals(12, player.getUnits().size());
        assertEquals(60, player.getPoints());
    }

    @Test
    void simulationDoesNotLogWhenAnAttackHasNoTarget() throws InterruptedException {
        Unit playerUnit = unit("player", 10, 2, 1, 0, 0);
        Unit computerUnit = unit("computer", 10, 1, 1, 26, 0);
        Army player = army(playerUnit);
        Army computer = army(computerUnit);
        List<String> logs = new ArrayList<>();

        playerUnit.setProgram(new TestProgram(playerUnit, player, computer, new ArrayList<>()));
        computerUnit.setProgram(new TestProgram(
                computerUnit, computer, player, new ArrayList<>(), playerUnit));

        new SimulateBattleImpl((attacker, target) ->
                logs.add(attacker.getName() + ">" + target.getName()))
                .simulate(player, computer);

        assertEquals(List.of("computer>player"), logs);
        assertFalse(playerUnit.isAlive());
    }

    @Test
    void simulationStopsWhenNeitherArmyCanFindAnAttackTarget() throws InterruptedException {
        Unit playerUnit = unit("player", 10, 2, 1, 0, 0);
        Unit computerUnit = unit("computer", 10, 1, 1, 26, 0);
        Army player = army(playerUnit);
        Army computer = army(computerUnit);
        playerUnit.setProgram(new TestProgram(
                playerUnit, player, computer, new ArrayList<>()));
        computerUnit.setProgram(new TestProgram(
                computerUnit, computer, player, new ArrayList<>()));

        new SimulateBattleImpl((attacker, target) -> {})
                .simulate(player, computer);

        assertTrue(playerUnit.isAlive());
        assertTrue(computerUnit.isAlive());
    }

    @Test
    void simulationAlternatesTurnsForLargeArmies() throws InterruptedException {
        int unitCount = 1_000;
        List<Unit> playerUnits = new ArrayList<>(unitCount);
        List<Unit> computerUnits = new ArrayList<>(unitCount);
        for (int i = 0; i < unitCount; i++) {
            playerUnits.add(unit("player-" + i, 10, 1, 1, 0, i));
            computerUnits.add(unit("computer-" + i, 10, 1, 1, 26, i));
        }
        Army player = army(playerUnits.toArray(Unit[]::new));
        Army computer = army(computerUnits.toArray(Unit[]::new));
        List<String> invocations = new ArrayList<>();
        for (Unit unit : playerUnits) {
            unit.setProgram(new TestProgram(unit, player, computer, new ArrayList<>())
                    .recordInvocations(invocations));
        }
        for (Unit unit : computerUnits) {
            unit.setProgram(new TestProgram(unit, computer, player, new ArrayList<>())
                    .recordInvocations(invocations));
        }

        new SimulateBattleImpl((attacker, target) -> {}).simulate(player, computer);

        assertEquals(unitCount * 2, invocations.size());
        for (int i = 0; i < invocations.size(); i += 2) {
            assertTrue(invocations.get(i).startsWith("player-"));
            assertTrue(invocations.get(i + 1).startsWith("computer-"));
        }
    }

    @Test
    void simulationTreatsAttackerReturnedAsTargetAsNoAttack() throws InterruptedException {
        Unit playerUnit = unit("player", 10, 2, 1, 0, 0);
        Unit computerUnit = unit("computer", 10, 1, 1, 26, 0);
        Army player = army(playerUnit);
        Army computer = army(computerUnit);
        List<String> logs = new ArrayList<>();

        playerUnit.setProgram(new Program(playerUnit, player, computer, new GameSpeedUtil(0)) {
            @Override
            public Unit attack() {
                return playerUnit;
            }
        });
        computerUnit.setProgram(new Program(computerUnit, computer, player, new GameSpeedUtil(0)) {
            @Override
            public Unit attack() {
                return computerUnit;
            }
        });

        new SimulateBattleImpl((attacker, target) ->
                logs.add(attacker.getName() + ">" + target.getName()))
                .simulate(player, computer);

        assertTrue(logs.isEmpty());
        assertTrue(playerUnit.isAlive());
        assertTrue(computerUnit.isAlive());
    }

    @Test
    void simulationFinishesRemainingTurnsAfterAnArmyIsDefeated() throws InterruptedException {
        Unit playerKiller = unit("player-killer", 10, 10, 1, 0, 0);
        Unit playerRemaining = unit("player-remaining", 10, 3, 1, 0, 1);
        Unit computerUnit = unit("computer", 10, 5, 1, 26, 0);
        Army player = army(playerKiller, playerRemaining);
        Army computer = army(computerUnit);
        List<String> actions = new ArrayList<>();

        playerKiller.setProgram(new TestProgram(
                playerKiller, player, computer, new ArrayList<>(), computerUnit)
                .recordInvocations(actions));
        playerRemaining.setProgram(new TestProgram(
                playerRemaining, player, computer, new ArrayList<>())
                .recordInvocations(actions));
        computerUnit.setProgram(new TestProgram(
                computerUnit, computer, player, new ArrayList<>(), playerRemaining));

        new SimulateBattleImpl((attacker, target) -> {})
                .simulate(player, computer);

        assertEquals(List.of("player-killer", "player-remaining"), actions);
        assertFalse(computerUnit.isAlive());
    }

    @Test
    void simulationRejectsNullArmies() {
        assertThrows(NullPointerException.class,
                () -> new SimulateBattleImpl((attacker, target) -> {}).simulate(null, army()));
    }

    private static Unit unit(String name, int health, int attack, int cost, int x, int y) {
        return new Unit(name, name.split(" ")[0], health, attack, cost, "Melee",
                Map.of(), Map.of(), x, y);
    }

    private static Army army(Unit... units) {
        Army army = new Army();
        army.setUnits(new ArrayList<>(List.of(units)));
        army.setPoints(0);
        return army;
    }

    private static long countType(List<Unit> units, String type) {
        return units.stream().filter(unit -> type.equals(unit.getUnitType())).count();
    }

    private static void assertCoordinate(Edge edge, int x, int y) {
        assertEquals(x, edge.getX());
        assertEquals(y, edge.getY());
    }

    private static final class TestProgram extends Program {
        private final List<String> turns;
        private final List<Unit> targetPriority;
        private List<String> invocationLog;

        private TestProgram(Unit unit, Army allies, Army enemies, List<String> turns,
                            Unit... targetPriority) {
            super(unit, allies, enemies, new GameSpeedUtil(0));
            this.turns = turns;
            this.targetPriority = List.of(targetPriority);
        }

        @Override
        public Unit attack() {
            if (invocationLog != null) invocationLog.add(unit.getName());
            for (Unit target : targetPriority) {
                if (!target.isAlive()) continue;
                turns.add("attack:" + unit.getName() + ">" + target.getName());
                target.setAlive(false);
                return target;
            }
            return null;
        }

        private TestProgram recordInvocations(List<String> invocationLog) {
            this.invocationLog = invocationLog;
            return this;
        }
    }

    private static final class CountingUnitList extends AbstractList<Unit> {
        private final List<Unit> units;
        private int getCount;

        private CountingUnitList(List<Unit> units) {
            this.units = units;
        }

        @Override
        public Unit get(int index) {
            getCount++;
            return units.get(index);
        }

        @Override
        public int size() {
            return units.size();
        }

        private int getCount() {
            return getCount;
        }
    }
}
