package com.benjaamonti.ripperdoc.netrun;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.RandomSource;

/**
 * The breach protocol: a 5x5 grid of codes. The hacker picks codes into a buffer, starting in the
 * top row and then alternating between the column and the row of the last pick. A daemon runs when
 * its sequence shows up in the buffer in order. The generator is adapted from Create: Cybernetics
 * by Perigrine3 (MIT).
 */
public record BreachPuzzle(List<String> grid, List<List<String>> daemons, List<List<Integer>> solutions) {
    public static final int SIZE = 5;
    public static final int BUFFER = 6;
    private static final List<String> CODES = List.of("1C", "55", "7A", "BD", "E9", "FF");
    private static final int[] DAEMON_LENGTHS = {2, 3, 4};

    /** The daemons, in order: take down ICE, expose the system, crash it. */
    public static final int ICE_DOWN = 0, EXPOSE = 1, CRASH = 2;

    public BreachPuzzle {
        grid = List.copyOf(grid);
        daemons = daemons.stream().map(List::copyOf).toList();
        solutions = solutions.stream().map(List::copyOf).toList();
    }

    public static BreachPuzzle generate(RandomSource random) {
        for (int attempt = 0; attempt < 200; attempt++) {
            List<String> grid = new ArrayList<>(SIZE * SIZE);
            for (int i = 0; i < SIZE * SIZE; i++) grid.add(CODES.get(random.nextInt(CODES.size())));

            List<List<String>> daemons = new ArrayList<>();
            List<List<Integer>> solutions = new ArrayList<>();
            for (int length : DAEMON_LENGTHS) {
                List<Integer> path = randomPath(length, random);
                if (path == null) break;
                daemons.add(path.stream().map(grid::get).toList());
                solutions.add(path);
            }
            if (daemons.size() == DAEMON_LENGTHS.length && !hasPrefixConflict(daemons)) {
                return new BreachPuzzle(grid, daemons, solutions);
            }
        }
        throw new IllegalStateException("Couldn't generate a breach protocol puzzle");
    }

    /** A legal path of picks, starting in the top row. */
    private static List<Integer> randomPath(int length, RandomSource random) {
        for (int attempt = 0; attempt < 100; attempt++) {
            Set<Integer> used = new HashSet<>();
            List<Integer> path = new ArrayList<>();
            boolean pickInRow = true;
            int line = 0;
            for (int step = 0; step < length; step++) {
                List<Integer> candidates = new ArrayList<>();
                for (int i = 0; i < SIZE; i++) {
                    int index = pickInRow ? line * SIZE + i : i * SIZE + line;
                    if (!used.contains(index)) candidates.add(index);
                }
                if (candidates.isEmpty()) break;
                int pick = candidates.get(random.nextInt(candidates.size()));
                used.add(pick);
                path.add(pick);
                line = pickInRow ? pick % SIZE : pick / SIZE;
                pickInRow = !pickInRow;
            }
            if (path.size() == length) return path;
        }
        return null;
    }

    /** A shorter daemon that starts a longer one would always run with it, so those puzzles are skipped. */
    private static boolean hasPrefixConflict(List<List<String>> daemons) {
        for (List<String> a : daemons) {
            for (List<String> b : daemons) {
                if (a != b && a.size() < b.size() && b.subList(0, a.size()).equals(a)) return true;
            }
        }
        return false;
    }

    /** True if the picks follow the rules: top row first, then alternating column and row, no cell twice. */
    public static boolean isLegal(List<Integer> path, int buffer) {
        if (path.isEmpty() || path.size() > buffer) return false;
        Set<Integer> used = new HashSet<>();
        boolean pickInRow = true;
        int line = 0;
        for (int index : path) {
            if (index < 0 || index >= SIZE * SIZE || !used.add(index)) return false;
            int row = index / SIZE, column = index % SIZE;
            if (pickInRow ? row != line : column != line) return false;
            line = pickInRow ? column : row;
            pickInRow = !pickInRow;
        }
        return true;
    }

    /** The cells the next pick may come from, given the picks so far. */
    public static boolean canPick(List<Integer> path, int index) {
        List<Integer> next = new ArrayList<>(path);
        next.add(index);
        return isLegal(next, Integer.MAX_VALUE);
    }

    /** Which daemons a legal path runs. */
    public boolean[] solved(List<Integer> path) {
        List<String> buffer = path.stream().map(grid::get).toList();
        boolean[] result = new boolean[daemons.size()];
        for (int d = 0; d < daemons.size(); d++) {
            result[d] = contains(buffer, daemons.get(d));
        }
        return result;
    }

    public static boolean contains(List<String> buffer, List<String> sequence) {
        for (int start = 0; start + sequence.size() <= buffer.size(); start++) {
            if (buffer.subList(start, start + sequence.size()).equals(sequence)) return true;
        }
        return false;
    }
}
