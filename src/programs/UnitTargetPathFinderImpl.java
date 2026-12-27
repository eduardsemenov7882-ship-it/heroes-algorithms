package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Queue;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DY = {0, 0, 1, -1, 1, -1, 1, -1};

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int sx = attackUnit.getxCoordinate(), sy = attackUnit.getyCoordinate();
        int tx = targetUnit.getxCoordinate(), ty = targetUnit.getyCoordinate();
        if (!inside(sx, sy) || !inside(tx, ty)) return new ArrayList<>();

        boolean[] blocked = new boolean[WIDTH * HEIGHT];
        for (Unit unit : existingUnitList) {
            if (unit == null || !unit.isAlive() || unit == attackUnit || unit == targetUnit) continue;
            int x = unit.getxCoordinate(), y = unit.getyCoordinate();
            if (inside(x, y)) blocked[id(x, y)] = true;
        }

        int start = id(sx, sy), target = id(tx, ty);
        // Старт и цель входят в путь; остальные живые юниты — препятствия.
        blocked[start] = false;
        blocked[target] = false;

        int[] parent = new int[WIDTH * HEIGHT];
        Arrays.fill(parent, -1);
        parent[start] = start;
        Queue<Integer> queue = new ArrayDeque<>();
        queue.add(start);

        // BFS: каждое ребро имеет единичную стоимость, включая диагональ.
        while (!queue.isEmpty() && parent[target] == -1) {
            int current = queue.remove();
            int x = current % WIDTH, y = current / WIDTH;
            for (int i = 0; i < DX.length; i++) {
                int nx = x + DX[i], ny = y + DY[i];
                if (!inside(nx, ny)) continue;
                int next = id(nx, ny);
                if (blocked[next] || parent[next] != -1) continue;
                parent[next] = current;
                queue.add(next);
            }
        }

        List<Edge> path = new ArrayList<>();
        if (parent[target] == -1) return path;
        for (int current = target; ; current = parent[current]) {
            path.add(new Edge(current % WIDTH, current / WIDTH));
            if (current == start) break;
        }
        Collections.reverse(path);
        return path;
    }

    private static boolean inside(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    private static int id(int x, int y) {
        return y * WIDTH + x;
    }
}
