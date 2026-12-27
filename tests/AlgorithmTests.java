import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.util.GameSpeedUtil;
import programs.GeneratePresetImpl;
import programs.SimulateBattleImpl;
import programs.SuitableForAttackUnitsFinderImpl;
import programs.UnitTargetPathFinderImpl;

import java.lang.reflect.Field;
import java.util.*;

public class AlgorithmTests {
    private static int passed;

    public static void main(String[] args) throws Exception {
        run("generation: game budget and type limit", AlgorithmTests::generation);
        run("generation: attack ratio, HP tie-break, unique copies", AlgorithmTests::ratios);
        run("generation: insufficient or zero budget", AlgorithmTests::smallBudget);
        run("targets: left and right, gaps, dead units", AlgorithmTests::targets);
        run("targets: empty and entirely dead", AlgorithmTests::emptyTargets);
        run("path: shortest diagonal path, including endpoints", AlgorithmTests::diagonal);
        run("path: detour, dead unit not an obstacle", AlgorithmTests::detour);
        run("path: unreachable target, same tile, invalid coords", AlgorithmTests::unreachable);
        run("path: randomized shortest-distance comparison", AlgorithmTests::randomPaths);
        run("battle: stronger computer begins, killed unit skips turn", AlgorithmTests::killBeforeTurn);
        run("battle: alternating turns, remainder and next round", AlgorithmTests::alternating);
        run("battle: empty army, skip and no-damage guard", AlgorithmTests::emptyAndStalled);
        run("battle: interruption is propagated", AlgorithmTests::interrupt);
        run("battle: simultaneous defeat", AlgorithmTests::simultaneousDeath);
        run("battle: full deployment, 126 units", AlgorithmTests::largeBattle);
        System.out.println("PASSED " + passed + " / " + passed + " test groups");
    }

    private static void run(String name, Checked test) throws Exception {
        test.run();
        passed++;
        System.out.println("PASS: " + name);
    }
    private interface Checked { void run() throws Exception; }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static Unit unit(String name, String type, int hp, int attack, int cost, int x, int y) {
        return new Unit(name, type, hp, attack, cost, "Close combat",
                new HashMap<>(), new HashMap<>(), x, y);
    }

    private static Unit unit(String name, int hp, int attack, int x, int y) {
        return unit(name, name, hp, attack, 10, x, y);
    }

    private static Army army(Unit... units) {
        return new Army(new ArrayList<>(Arrays.asList(units)));
    }

    private static void generation() {
        List<Unit> types = List.of(unit("A", "Archer", 10, 2, 20, 0, 0),
                unit("K", "Knight", 30, 5, 50, 0, 0),
                unit("P", "Pikeman", 15, 3, 30, 0, 0),
                unit("S", "Swordsman", 20, 4, 40, 0, 0));
        Army a = new GeneratePresetImpl().generate(types, 1500);
        Map<String, Integer> counts = new HashMap<>();
        Set<String> names = new HashSet<>(), cells = new HashSet<>();
        int sum = 0;
        for (Unit u : a.getUnits()) {
            counts.merge(u.getUnitType(), 1, Integer::sum);
            check(names.add(u.getName()), "duplicate name");
            check(cells.add(u.getxCoordinate() + ":" + u.getyCoordinate()), "occupied twice");
            check(u.getxCoordinate() >= 0 && u.getxCoordinate() <= 2
                    && u.getyCoordinate() >= 0 && u.getyCoordinate() < 21, "outside spawn zone");
            check(u.isAlive(), "not alive");
            sum += u.getCost();
        }
        check(sum == a.getPoints() && sum == 1500, "points");
        check(counts.values().stream().allMatch(n -> n <= 11), "type cap");
        check(a.getUnits().size() == 42, "expected 42 units");
        check(counts.get("Knight") == 11, "health ratio tie-break");
    }

    private static void ratios() {
        Unit better = unit("A", "A", 10, 6, 10, 0, 0);
        Unit weaker = unit("B", "B", 100, 5, 10, 0, 0);
        better.getAttackBonuses().put("B", 2.0);
        List<Unit> prototypes = new ArrayList<>(List.of(weaker, better));
        Army a = new GeneratePresetImpl().generate(prototypes, 20);
        check(a.getUnits().size() == 2, "count");
        check(a.getUnits().stream().allMatch(u -> u.getUnitType().equals("A")), "attack first");
        check(a.getUnits().get(0) != better && a.getUnits().get(0) != a.getUnits().get(1), "clone");
        a.getUnits().get(0).getAttackBonuses().clear();
        check(better.getAttackBonuses().size() == 1
                && a.getUnits().get(1).getAttackBonuses().size() == 1, "shared maps");
        check(prototypes.get(0) == weaker, "input changed");
        Unit h1 = unit("H1", "H1", 10, 4, 20, 0, 0);
        Unit h2 = unit("H2", "H2", 12, 2, 10, 0, 0);
        check(new GeneratePresetImpl().generate(List.of(h1, h2), 20)
                .getUnits().get(0).getUnitType().equals("H2"), "health / cost tie-break");
    }

    private static void smallBudget() {
        Unit u = unit("A", "A", 10, 2, 20, 0, 0);
        GeneratePresetImpl g = new GeneratePresetImpl();
        check(g.generate(List.of(u), 19).getUnits().isEmpty(), "unaffordable");
        check(g.generate(List.of(u), 0).getPoints() == 0, "zero");
        check(g.generate(List.of(), 100).getUnits().isEmpty(), "no prototypes");
        check(g.generate(List.of(u), 10000).getUnits().size() == 11, "cap");
    }

    private static void targets() {
        Unit leftBack = unit("L0", 10, 2, 0, 1);
        Unit leftFront = unit("L2", 10, 2, 2, 1);
        Unit gap = unit("G", 10, 2, 1, 3);
        Unit dead = unit("D", 10, 2, 2, 3);
        dead.setAlive(false);
        SuitableForAttackUnitsFinderImpl f = new SuitableForAttackUnitsFinderImpl();
        List<Unit> l = f.getSuitableUnits(List.of(List.of(leftFront, dead), List.of(leftBack), List.of(gap)), true);
        check(new HashSet<>(l).equals(Set.of(leftFront, gap)), "left front");
        Unit r24 = unit("R24", 10, 2, 24, 4);
        Unit r26 = unit("R26", 10, 2, 26, 4);
        Unit r25 = unit("R25", 10, 2, 25, 5);
        List<Unit> r = f.getSuitableUnits(List.of(List.of(r26), List.of(r25), List.of(r24)), false);
        check(new HashSet<>(r).equals(Set.of(r24, r25)), "right front");
        r.clear(); // Game needs a mutable list.
    }

    private static void emptyTargets() {
        Unit dead = unit("D", 10, 2, 0, 0);
        dead.setAlive(false);
        SuitableForAttackUnitsFinderImpl f = new SuitableForAttackUnitsFinderImpl();
        check(f.getSuitableUnits(List.of(), true).isEmpty(), "empty list");
        check(f.getSuitableUnits(List.of(List.of(), List.of(dead)), false).isEmpty(), "dead only");
    }

    private static void diagonal() {
        Unit a = unit("A", 10, 2, 1, 2), b = unit("B", 10, 2, 0, 0);
        List<Edge> path = new UnitTargetPathFinderImpl().getTargetPath(a, b, List.of(a, b));
        validatePath(path, a, b, List.of(a, b));
        check(path.size() == 3, "two diagonal/straight steps");
    }

    private static void detour() {
        Unit a = unit("A", 10, 2, 0, 0), b = unit("B", 10, 2, 2, 0);
        Unit block1 = unit("C", 10, 2, 1, 0), block2 = unit("D", 10, 2, 1, 1);
        List<Unit> all = List.of(a, b, block1, block2);
        UnitTargetPathFinderImpl f = new UnitTargetPathFinderImpl();
        List<Edge> path = f.getTargetPath(a, b, all);
        validatePath(path, a, b, all);
        check(path.size() == 5, "detour length " + path.size());
        block2.setAlive(false);
        path = f.getTargetPath(a, b, all);
        validatePath(path, a, b, all);
        check(path.size() == 3, "dead not blocking");
    }

    private static void unreachable() {
        Unit a = unit("A", 10, 2, 0, 0), b = unit("B", 10, 2, 2, 2);
        UnitTargetPathFinderImpl f = new UnitTargetPathFinderImpl();
        check(f.getTargetPath(a, b, List.of(a, b, unit("C",10,2,1,0),
                unit("D",10,2,0,1), unit("E",10,2,1,1))).isEmpty(), "sealed start");
        check(f.getTargetPath(a, a, List.of(a)).size() == 1, "same tile");
        check(f.getTargetPath(unit("O", 10, 2, -1, 0), b, List.of()).isEmpty(), "out of board");
    }

    private static void validatePath(List<Edge> path, Unit a, Unit b, List<Unit> all) {
        check(!path.isEmpty(), "path empty");
        check(path.get(0).getX() == a.getxCoordinate() && path.get(0).getY() == a.getyCoordinate(), "start");
        Edge last = path.get(path.size() - 1);
        check(last.getX() == b.getxCoordinate() && last.getY() == b.getyCoordinate(), "end");
        for (int i = 0; i < path.size(); i++) {
            Edge p = path.get(i);
            check(p.getX() >= 0 && p.getX() < 27 && p.getY() >= 0 && p.getY() < 21, "bounds");
            if (i > 0) {
                Edge prev = path.get(i - 1);
                int distance = Math.max(Math.abs(prev.getX() - p.getX()), Math.abs(prev.getY() - p.getY()));
                check(distance == 1, "non-adjacent");
            }
            for (Unit u : all) if (u != a && u != b && u.isAlive()) {
                check(u.getxCoordinate() != p.getX() || u.getyCoordinate() != p.getY(), "path crosses living unit");
            }
        }
    }

    private static void randomPaths() {
        Random random = new Random(2026);
        UnitTargetPathFinderImpl f = new UnitTargetPathFinderImpl();
        for (int trial = 0; trial < 100; trial++) {
            Unit a = unit("A", 10, 2, 0, 0), b = unit("B", 10, 2, 26, 20);
            List<Unit> all = new ArrayList<>(List.of(a, b));
            boolean[][] blocked = new boolean[27][21];
            for (int x = 0; x < 27; x++) for (int y = 0; y < 21; y++) {
                if ((x == 0 && y == 0) || (x == 26 && y == 20)) continue;
                if (random.nextDouble() < 0.27) {
                    blocked[x][y] = true;
                    all.add(unit("O" + x + ":" + y, 10, 2, x, y));
                }
            }
            // Независимое динамическое распространение минимальных расстояний.
            int[][] d = new int[27][21];
            for (int[] row : d) Arrays.fill(row, 10000);
            d[0][0] = 0;
            boolean changed;
            do {
                changed = false;
                for (int x = 0; x < 27; x++) for (int y = 0; y < 21; y++) {
                    if (blocked[x][y]) continue;
                    for (int nx = Math.max(0,x-1); nx <= Math.min(26,x+1); nx++)
                        for (int ny = Math.max(0,y-1); ny <= Math.min(20,y+1); ny++)
                            if (!blocked[nx][ny] && d[nx][ny] + 1 < d[x][y]) {
                                d[x][y] = d[nx][ny] + 1; changed = true;
                            }
                }
            } while (changed);
            List<Edge> path = f.getTargetPath(a, b, all);
            if (d[26][20] == 10000) check(path.isEmpty(), "random blocked");
            else {
                validatePath(path, a, b, all);
                check(path.size() == d[26][20] + 1, "random shortest length");
            }
        }
    }

    private static SimulateBattleImpl simulation(List<String> log) throws Exception {
        SimulateBattleImpl sim = new SimulateBattleImpl();
        Field field = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        field.setAccessible(true);
        field.set(sim, (PrintBattleLog) (attacker, target) -> log.add(attacker.getName()));
        return sim;
    }

    private static void assign(Unit u, Army allies, Army enemies) {
        u.setProgram(new Program(u, allies, enemies, new GameSpeedUtil(0)) {
            @Override
            public Unit attack() {
                for (Unit target : enemies.getUnits()) {
                    if (!target.isAlive()) continue;
                    target.setHealth(target.getHealth() - u.getBaseAttack());
                    if (target.getHealth() <= 0) target.setAlive(false);
                    return target;
                }
                return null;
            }
        });
    }

    private static void killBeforeTurn() throws Exception {
        Unit p1 = unit("p1", 4, 4, 24, 0), p2 = unit("p2", 4, 3, 24, 1);
        Unit c1 = unit("c1", 10, 5, 2, 0);
        Army p = army(p1, p2), c = army(c1);
        assign(p1, p, c); assign(p2, p, c); assign(c1, c, p);
        List<String> log = new ArrayList<>();
        simulation(log).simulate(p, c);
        check(log.equals(List.of("c1", "p2", "c1")), "turn order " + log);
        check(!p1.isAlive() && !p2.isAlive() && c1.isAlive(), "winner");
        check(p.getUnits().size() == 2, "corpses remain on board");
    }

    private static void alternating() throws Exception {
        Unit p1 = unit("p1", 10, 5, 24, 0), p2 = unit("p2", 10, 3, 24, 1);
        Unit p3 = unit("p3", 10, 1, 24, 2), c1 = unit("c1", 14, 4, 2, 0);
        Army p = army(p3, p2, p1), c = army(c1);
        // Computer attacks p3 (first in original army); sorted order is independent.
        assign(p1, p, c); assign(p2, p, c); assign(p3, p, c); assign(c1, c, p);
        List<String> log = new ArrayList<>();
        simulation(log).simulate(p, c);
        check(log.equals(List.of("p1", "c1", "p2", "p3", "p1")), "rounds " + log);
        check(!c1.isAlive(), "computer lost");
    }

    private static void emptyAndStalled() throws Exception {
        Unit p1 = unit("p1", 10, 5, 24, 0), c1 = unit("c1", 10, 5, 2, 0);
        Army p = army(p1), c = army(c1);
        List<String> log = new ArrayList<>();
        SimulateBattleImpl sim = simulation(log);
        sim.simulate(army(), c);
        check(log.isEmpty(), "empty initial army");
        for (Unit u : List.of(p1, c1)) {
            u.setProgram(new Program(u, p, c, new GameSpeedUtil(0)) {
                @Override public Unit attack() { return null; }
            });
        }
        sim.simulate(p, c);
        check(log.equals(List.of("p1", "c1")), "skip logs + stalemate guard");
    }

    private static void simultaneousDeath() throws Exception {
        Unit p1 = unit("p1", 10, 5, 24, 0), c1 = unit("c1", 10, 4, 2, 0);
        Army p = army(p1), c = army(c1);
        p1.setProgram(new Program(p1, p, c, new GameSpeedUtil(0)) {
            @Override
            public Unit attack() {
                p1.setHealth(0); p1.setAlive(false);
                c1.setHealth(0); c1.setAlive(false);
                return c1;
            }
        });
        assign(c1, c, p);
        List<String> log = new ArrayList<>();
        simulation(log).simulate(p, c);
        check(log.equals(List.of("p1")), "no turn after simultaneous death");
        check(!p1.isAlive() && !c1.isAlive(), "both armies eliminated");
    }

    private static void largeBattle() throws Exception {
        List<Unit> ps = new ArrayList<>(), cs = new ArrayList<>();
        for (int i = 0; i < 63; i++) {
            ps.add(unit("p" + i, 20, 7, 24 + i / 21, i % 21));
            cs.add(unit("c" + i, 20, 6, i / 21, i % 21));
        }
        Army p = new Army(ps), c = new Army(cs);
        for (Unit u : ps) assign(u, p, c);
        for (Unit u : cs) assign(u, c, p);
        List<String> log = new ArrayList<>();
        simulation(log).simulate(p, c);
        check(ps.stream().anyMatch(Unit::isAlive) != cs.stream().anyMatch(Unit::isAlive),
                "one winner expected");
        check(log.size() > 63 && log.size() <= 2 * 63 * 4,
                "unexpected number of turns: " + log.size());
    }

    private static void interrupt() throws Exception {
        Unit p1 = unit("p1", 10, 5, 24, 0), c1 = unit("c1", 10, 5, 2, 0);
        Army p = army(p1), c = army(c1);
        assign(p1, p, c); assign(c1, c, p);
        Thread.currentThread().interrupt();
        try {
            simulation(new ArrayList<>()).simulate(p, c);
            throw new AssertionError("interruption ignored");
        } catch (InterruptedException expected) {
            // Expected.
        } finally {
            Thread.interrupted();
        }
    }
}
