import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.*;
import com.battle.heroes.army.programs.computer.*;
import com.battle.heroes.army.programs.user.*;
import com.battle.heroes.loader.ClassLoader;
import com.battle.heroes.util.GameSpeedUtil;

import java.lang.reflect.Field;
import java.util.*;

public class GameIntegrationTest {
    public static void main(String[] args) throws Exception {
        GeneratePreset generator = ClassLoader.getGeneratePreset();
        SuitableForAttackUnitsFinder targets = ClassLoader.getSuitableForAttackUnitsFinder();
        UnitTargetPathFinder paths = ClassLoader.getUnitTargetPathFinder();
        SimulateBattle simulation = ClassLoader.getSimulateBattle();
        if (generator == null || targets == null || paths == null || simulation == null)
            throw new AssertionError("Game loader could not find four implementations");
        for (Object algorithm : List.of(generator, targets, paths, simulation)) {
            System.out.println("LOADED: " + algorithm.getClass().getName());
            if (!algorithm.getClass().getName().startsWith("programs."))
                throw new AssertionError("Unexpected class (old JAR?)");
        }
        List<Unit> types = List.of(type("Knight",30,5,50), type("Swordsman",20,4,40),
                type("Pikeman",15,3,30), type("Archer",10,2,20));
        int[] budgets = {1500, 1500, 1500, 350, 50};
        for (int i = 0; i < budgets.length; i++) {
            Army computer = generator.generate(types, budgets[i]);
            Army player = generator.generate(types, budgets[i]);
            for (Unit u : player.getUnits()) {
                u.setName("Player_" + u.getName());
                u.setxCoordinate(26 - u.getxCoordinate());
                // Ручное создание армии игрока задаёт эти базовые атаки.
                if (u.getUnitType().equals("Pikeman")) u.setBaseAttack(4);
                if (u.getUnitType().equals("Swordsman")) u.setBaseAttack(3);
                u.setProgram(program(u, player, computer, false, targets, paths));
            }
            for (Unit u : computer.getUnits())
                u.setProgram(program(u, computer, player, true, targets, paths));
            int[] log = {0, 0};
            Field field = simulation.getClass().getDeclaredField("printBattleLog");
            field.setAccessible(true);
            field.set(simulation, (PrintBattleLog) (attacker, target) -> {
                if (!attacker.isAlive()) throw new AssertionError("Dead unit attempted a turn");
                log[0]++;
                if (target != null) log[1]++;
            });

            simulation.simulate(player, computer);
            long p = player.getUnits().stream().filter(Unit::isAlive).count();
            long c = computer.getUnits().stream().filter(Unit::isAlive).count();
            if ((p == 0) == (c == 0)) throw new AssertionError("Battle did not produce exactly one surviving side");
            if (log[1] == 0) throw new AssertionError("No successful attacks");
            System.out.printf("PASS: battle %d, budget=%d, initial=%d vs %d, attacks=%d/%d, survivors=%d vs %d%n",
                    i+1, budgets[i], player.getUnits().size(), computer.getUnits().size(), log[1], log[0], p, c);
        }
        System.out.println("PASSED 5 / 5 real-library battles (game loader, real programs, no GUI)");
    }

    private static Unit type(String type, int hp, int attack, int cost) {
        return new Unit(type,type,hp,attack,cost,type.equals("Archer") ? "Ranged combat" : "Close combat",
                new HashMap<>(),new HashMap<>(),0,0);
    }

    private static Program program(Unit u, Army allies, Army enemies, boolean computer,
                                   SuitableForAttackUnitsFinder targets, UnitTargetPathFinder paths) {
        GameSpeedUtil speed = new GameSpeedUtil(0);
        if (computer) {
            switch (u.getUnitType()) {
                case "Archer": return new ComputerArcherProgram(u,allies,enemies,speed);
                case "Knight": return new ComputerKnightProgram(u,allies,enemies,speed,targets,paths);
                case "Pikeman": return new ComputerPikemanProgram(u,allies,enemies,speed,targets,paths);
                default: return new ComputerSwordsmanProgram(u,allies,enemies,speed,targets,paths);
            }
        }
        switch (u.getUnitType()) {
            case "Archer": return new UserArcherProgram(u,allies,enemies,speed);
            case "Knight": return new UserKnightProgram(u,allies,enemies,speed,targets,paths);
            case "Pikeman": return new UserPikemanProgram(u,allies,enemies,speed,targets,paths);
            default: return new UserSwordsmanProgram(u,allies,enemies,speed,targets,paths);
        }
    }
}
