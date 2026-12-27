package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        // В одной горизонтальной линии (одинаковый y) доступен только передний юнит.
        // Для левой армии он имеет максимальный x, для правой — минимальный x.
        Map<Integer, Unit> front = new LinkedHashMap<>();
        for (List<Unit> row : unitsByRow) {
            if (row == null) continue;
            for (Unit unit : row) {
                if (unit == null || !unit.isAlive()) continue;
                int y = unit.getyCoordinate();
                Unit current = front.get(y);
                if (current == null || (isLeftArmyTarget
                        ? unit.getxCoordinate() > current.getxCoordinate()
                        : unit.getxCoordinate() < current.getxCoordinate())) {
                    front.put(y, unit);
                }
            }
        }
        // Игра перемешивает список целей, поэтому возвращаем изменяемый список.
        return new ArrayList<>(front.values());
    }
}
