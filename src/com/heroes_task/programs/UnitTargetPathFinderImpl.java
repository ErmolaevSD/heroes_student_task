package com.heroes_task.programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Сначала отмечает препятствия за O(U), затем выполняет поиск в ширину по G
 * клеткам: каждая клетка добавляется в очередь не более одного раза и проверяет
 * не более восьми соседей. Восстановление пути занимает O(G). Итого O(G + U)
 * по времени и O(G) по памяти; поиск в ширину гарантирует кратчайший путь.
 */
public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {

    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int CELL_COUNT = WIDTH * HEIGHT;

    private static final int[][] DIRECTIONS = {
            {-1, -1}, {-1, 0}, {-1, 1},
            { 0, -1},          { 0, 1},
            { 1, -1}, { 1, 0}, { 1, 1}
    };

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        if (attackUnit == null || targetUnit == null) {
            return Collections.emptyList();
        }

        int sx = attackUnit.getxCoordinate();
        int sy = attackUnit.getyCoordinate();
        int gx = targetUnit.getxCoordinate();
        int gy = targetUnit.getyCoordinate();

        if (!isInside(sx, sy) || !isInside(gx, gy)) {
            return Collections.emptyList();
        }

        if (sx == gx && sy == gy) {
            List<Edge> single = new ArrayList<>();
            single.add(new Edge(sx, sy));
            return single;
        }

        boolean[][] blocked = new boolean[WIDTH][HEIGHT];
        if (existingUnitList != null) {
            for (Unit u : existingUnitList) {
                if (u == null || u == attackUnit || u == targetUnit) continue;
                if (!u.isAlive()) continue;
                int x = u.getxCoordinate();
                int y = u.getyCoordinate();
                if (isInside(x, y)) {
                    blocked[x][y] = true;
                }
            }
        }

        int[] parent = new int[CELL_COUNT];
        Arrays.fill(parent, -2);
        int start = toIndex(sx, sy);
        int target = toIndex(gx, gy);
        parent[start] = -1;
        int[] queue = new int[CELL_COUNT];
        int head = 0;
        int tail = 0;
        queue[tail++] = start;
        boolean found = false;

        while (head < tail) {
            int current = queue[head++];
            if (current == target) {
                found = true;
                break;
            }
            int cx = current / HEIGHT;
            int cy = current % HEIGHT;

            for (int[] d : DIRECTIONS) {
                int nx = cx + d[0];
                int ny = cy + d[1];

                if (nx < 0 || nx >= WIDTH || ny < 0 || ny >= HEIGHT) continue;
                if (blocked[nx][ny]) continue;

                int next = toIndex(nx, ny);
                if (parent[next] != -2) continue;
                parent[next] = current;
                queue[tail++] = next;
            }
        }

        if (!found) return Collections.emptyList();

        List<Edge> path = new ArrayList<>();
        for (int current = target; current != -1; current = parent[current]) {
            path.add(new Edge(current / HEIGHT, current % HEIGHT));
        }
        Collections.reverse(path);
        return path;
    }

    private int toIndex(int x, int y) {
        return x * HEIGHT + y;
    }

    private boolean isInside(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }
}