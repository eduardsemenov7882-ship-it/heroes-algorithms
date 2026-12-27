package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public class SimulateBattleImpl implements SimulateBattle {
    // Игра подставляет свой экземпляр логгера через reflection, поэтому имя поля сохраняем.
    private PrintBattleLog printBattleLog = (attacker, target) ->
            System.out.println(attacker.getName() + " -> " +
                    (target == null ? "пропуск" : target.getName()));

    private static final Comparator<Unit> BY_ATTACK =
            Comparator.comparingInt(Unit::getBaseAttack).reversed();

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        Set<Unit> playerAlive = livingUnits(playerArmy);
        Set<Unit> computerAlive = livingUnits(computerArmy);

        while (!playerAlive.isEmpty() && !computerAlive.isEmpty()) {
            Queue<Unit> playerTurns = roundQueue(playerAlive);
            Queue<Unit> computerTurns = roundQueue(computerAlive);
            long healthBefore = totalHealth(playerAlive) + totalHealth(computerAlive);

            // Первым ходит сильнейший юнит; при равной атаке — игрок.
            boolean playerTurn = playerTurns.element().getBaseAttack()
                    >= computerTurns.element().getBaseAttack();

            while (!playerAlive.isEmpty() && !computerAlive.isEmpty()) {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedException();

                // Умершие до своего хода больше не могут атаковать.
                discardDead(playerTurns, playerAlive);
                discardDead(computerTurns, computerAlive);
                if (playerAlive.isEmpty() || computerAlive.isEmpty()
                        || (playerTurns.isEmpty() && computerTurns.isEmpty())) break;
                if (playerTurns.isEmpty()) playerTurn = false;
                else if (computerTurns.isEmpty()) playerTurn = true;

                Queue<Unit> queue = playerTurn ? playerTurns : computerTurns;
                Unit attacker = queue.remove();
                Unit target = attacker.getProgram().attack();
                if (target != null && target.getHealth() <= 0) target.setAlive(false);
                printBattleLog.printBattleLog(attacker, target);

                if (target != null && !target.isAlive()) {
                    playerAlive.remove(target);
                    computerAlive.remove(target);
                }
                if (!attacker.isAlive()) {
                    playerAlive.remove(attacker);
                    computerAlive.remove(attacker);
                }
                playerTurn = !playerTurn;
            }

            // Защита от бесконечного боя, если ни одна атака не нанесла урона.
            // Для штатных юнитов все успешные атаки уменьшают здоровье.
            if (totalHealth(playerAlive) + totalHealth(computerAlive) == healthBefore) break;
        }
    }

    private static Set<Unit> livingUnits(Army army) {
        Set<Unit> result = new LinkedHashSet<>();
        for (Unit unit : army.getUnits()) {
            if (unit.isAlive()) result.add(unit);
        }
        return result;
    }

    private static Queue<Unit> roundQueue(Set<Unit> units) {
        List<Unit> sorted = new ArrayList<>(units);
        sorted.sort(BY_ATTACK);
        return new ArrayDeque<>(sorted);
    }

    private static void discardDead(Queue<Unit> queue, Set<Unit> alive) {
        while (!queue.isEmpty() && !queue.peek().isAlive()) {
            alive.remove(queue.remove());
        }
    }

    private static long totalHealth(Set<Unit> units) {
        long total = 0;
        for (Unit unit : units) total += Math.max(0, unit.getHealth());
        return total;
    }
}
