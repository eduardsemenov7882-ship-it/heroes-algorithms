package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int MAX_PER_TYPE = 11;
    private static final int HEIGHT = 21;
    private static final int COLUMNS = 3;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> types = new ArrayList<>(unitList);
        types.removeIf(unit -> unit == null || unit.getCost() <= 0);
        // Сначала эффективность атаки, при равенстве — эффективность здоровья.
        // Сравнение дробей через умножение исключает ошибки округления.
        types.sort((a, b) -> {
            int byAttack = Long.compare(
                    (long) b.getBaseAttack() * a.getCost(),
                    (long) a.getBaseAttack() * b.getCost());
            if (byAttack != 0) return byAttack;
            int byHealth = Long.compare(
                    (long) b.getHealth() * a.getCost(),
                    (long) a.getHealth() * b.getCost());
            if (byHealth != 0) return byHealth;
            // При равной эффективности сильнейший юнит получает приоритет хода.
            return Integer.compare(b.getBaseAttack(), a.getBaseAttack());
        });

        List<Unit> units = new ArrayList<>();
        Map<String, Integer> counts = new HashMap<>();
        int remaining = Math.max(0, maxPoints);
        int spent = 0;
        for (Unit prototype : types) {
            String type = prototype.getUnitType();
            int count = counts.getOrDefault(type, 0);
            while (count < MAX_PER_TYPE && prototype.getCost() <= remaining
                    && units.size() < COLUMNS * HEIGHT) {
                int position = units.size();
                // Левая армия компьютера: заполняем от переднего ряда (x=2).
                int x = COLUMNS - 1 - position / HEIGHT;
                int y = position % HEIGHT;
                int centeredY = HEIGHT / 2 + (y % 2 == 0 ? y / 2 : -(y + 1) / 2);
                count++;
                Unit unit = new Unit(prototype.getName() + "_" + (position + 1),
                        type, prototype.getHealth(), prototype.getBaseAttack(),
                        prototype.getCost(), prototype.getAttackType(),
                        copyBonuses(prototype.getAttackBonuses()),
                        copyBonuses(prototype.getDefenceBonuses()), x, centeredY);
                units.add(unit);
                remaining -= unit.getCost();
                spent += unit.getCost();
            }
            counts.put(type, count);
        }
        Army army = new Army(units);
        army.setPoints(spent);
        return army;
    }

    private Map<String, Double> copyBonuses(Map<String, Double> bonuses) {
        return bonuses == null ? new HashMap<>() : new HashMap<>(bonuses);
    }
}
