package com.ruse.world.content.loot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Shared selection and probability calculation for the existing Levincia drop engine.
 * All chance-1 rows drop; each other chance group independently qualifies, then
 * one qualifying group and one of its rows are selected uniformly.
 */
public final class DropRolls {
    private DropRolls() {}

    private static Map<Integer, List<Integer>> groups(int[] chances, boolean allowRare) {
        Map<Integer, List<Integer>> result = new LinkedHashMap<>();
        if (allowRare) {
            for (int i = 0; i < chances.length; i++) {
                if (chances[i] >= 0 && chances[i] != 1) {
                    result.computeIfAbsent(chances[i], ignored -> new ArrayList<>()).add(i);
                }
            }
        }
        return result;
    }

    private static double qualifies(int chance, int bonus, double multiplier) {
        // Preserve the legacy chance-0 row: its group always qualifies but still
        // competes with any other qualifying rare groups.
        if (chance == 0) return 1.0;
        if (!Double.isFinite(multiplier) || multiplier <= 0) return 0.0;
        return Math.min(1.0, multiplier * (1.0 + Math.max(0, bonus) / 70.0) / chance);
    }

    public static List<Integer> roll(int[] chances, boolean allowRare, int bonus, double multiplier, Random random) {
        List<Integer> result = new ArrayList<>();
        List<List<Integer>> qualified = new ArrayList<>();
        for (int i = 0; i < chances.length; i++) {
            if (chances[i] == 1) result.add(i);
        }
        for (Map.Entry<Integer, List<Integer>> group : groups(chances, allowRare).entrySet()) {
            if (random.nextDouble() < qualifies(group.getKey(), bonus, multiplier)) {
                qualified.add(group.getValue());
            }
        }
        if (!qualified.isEmpty()) {
            List<Integer> group = qualified.get(random.nextInt(qualified.size()));
            result.add(group.get(random.nextInt(group.size())));
        }
        return result;
    }

    /** Per-row probability, before quantity multipliers. Negative chance marks an invalid row. */
    public static double[] probabilities(int[] chances, boolean allowRare, int bonus, double multiplier) {
        double[] result = new double[chances.length];
        for (int i = 0; i < chances.length; i++) {
            if (chances[i] == 1) result[i] = 1.0;
        }
        Map<Integer, List<Integer>> groups = groups(chances, allowRare);
        for (Map.Entry<Integer, List<Integer>> group : groups.entrySet()) {
            // Distribution of the number of OTHER qualifying groups. If k other
            // groups pass, this group is selected with probability 1/(k+1).
            double[] distribution = new double[groups.size()];
            distribution[0] = 1.0;
            int processed = 0;
            for (int other : groups.keySet()) {
                if (other == group.getKey()) continue;
                double p = qualifies(other, bonus, multiplier);
                for (int n = ++processed; n >= 0; n--) {
                    distribution[n] = distribution[n] * (1.0 - p)
                            + (n == 0 ? 0.0 : distribution[n - 1] * p);
                }
            }
            double selected = 0.0;
            for (int n = 0; n <= processed; n++) {
                selected += distribution[n] / (n + 1);
            }
            double perRow = qualifies(group.getKey(), bonus, multiplier) * selected / group.getValue().size();
            for (int row : group.getValue()) result[row] = perRow;
        }
        return result;
    }

    public static boolean validAmounts(int[] counts) {
        if (counts == null || counts.length == 0) return false;
        for (int count : counts) if (count <= 0) return false;
        return true;
    }

    public static int amount(int[] counts, Random random) {
        if (!validAmounts(counts)) throw new IllegalArgumentException("Invalid loot quantities");
        if (counts.length == 1) return counts[0];
        if (counts.length == 2) {
            int low = Math.min(counts[0], counts[1]);
            int high = Math.max(counts[0], counts[1]);
            return low + random.nextInt(high - low + 1);
        }
        // Three or more entries are explicit configured quantity options.
        return counts[random.nextInt(counts.length)];
    }

    public static int minAmount(int[] counts) {
        int min = Integer.MAX_VALUE;
        for (int count : counts) min = Math.min(min, count);
        return min;
    }

    public static int maxAmount(int[] counts) {
        int max = 0;
        for (int count : counts) max = Math.max(max, count);
        return max;
    }
}
