package com.ruse.world.content.loot;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class DropRollsRegression {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void close(double actual, double expected, double tolerance) {
        require(Math.abs(actual - expected) <= tolerance, actual + " != " + expected);
    }

    public static void main(String[] args) {
        int[] chances = {1, 2, 2, 4, -1};
        double[] probabilities = DropRolls.probabilities(chances, true, 0, 1);
        close(probabilities[0], 1, 1e-12);
        // Group of two items qualifies 1/2; survives the other group's
        // competition with probability (3/4 + 1/4 * 1/2); then pick one of two.
        close(probabilities[1], 7.0 / 32.0, 1e-12);
        close(probabilities[2], 7.0 / 32.0, 1e-12);
        close(probabilities[3], 3.0 / 16.0, 1e-12);
        close(probabilities[4], 0, 1e-12);
        close(Arrays.stream(probabilities, 1, 4).sum(), 0.625, 1e-12);

        double[] boosted = DropRolls.probabilities(chances, true, 70, 1);
        close(boosted[1], 0.375, 1e-12);
        close(boosted[3], 0.25, 1e-12);
        require(DropRolls.roll(chances, false, 10000, 100, new Random(1)).equals(List.of(0)),
                "Vault of War should only grant guaranteed rows");
        double[] zero = DropRolls.probabilities(new int[]{0, 2}, true, 0, 1);
        close(zero[0], 0.75, 1e-12);
        close(zero[1], 0.25, 1e-12);

        Random random = new Random(20261220);
        int[] totals = new int[chances.length];
        int trials = 200_000;
        for (int i = 0; i < trials; i++) {
            List<Integer> result = DropRolls.roll(chances, true, 0, 1, random);
            require(result.size() >= 1 && result.size() <= 2 && result.get(0) == 0, "guarantees + at most one rare");
            for (int row : result) totals[row]++;
        }
        for (int i = 0; i < totals.length; i++) close(totals[i] / (double) trials, probabilities[i], 0.004);

        require(DropRolls.amount(new int[]{500, 500}, random) == 500, "fixed range must not become 1");
        require(DropRolls.amount(new int[]{7}, random) == 7, "fixed amount");
        boolean sawHigh = false;
        boolean sawLow = false;
        for (int i = 0; i < 200; i++) {
            int amount = DropRolls.amount(new int[]{10000, 11000, 20000}, random);
            require(amount == 10000 || amount == 11000 || amount == 20000, "configured list choices");
            sawHigh |= amount == 20000;
            int range = DropRolls.amount(new int[]{5, 2}, random);
            require(range >= 2 && range <= 5, "descending range normalized");
            sawLow |= range == 2;
        }
        require(sawHigh && sawLow, "all configured values should be reachable");
        require(DropRolls.minAmount(new int[]{8, 3, 5}) == 3, "minimum");
        require(DropRolls.maxAmount(new int[]{8, 3, 5}) == 8, "maximum");
        require(!DropRolls.validAmounts(new int[]{1, 0}), "invalid quantity");
        require(!DropRolls.validAmounts(null), "null quantity");
        System.out.println("DropRollsRegression PASS");
    }
}
