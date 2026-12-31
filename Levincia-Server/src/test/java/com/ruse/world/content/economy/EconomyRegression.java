package com.ruse.world.content.economy;

import com.ruse.model.Item;
import java.util.Arrays;
import java.util.function.IntPredicate;

/** Runnable with java -cp target/test-classes:target/classes ...EconomyRegression. */
public final class EconomyRegression {
    private static final IntPredicate STACKABLE = id -> id == 995 || id == 5021 || id == 12855 || id == 101;
    private static Item item(int id, int amount) { return new Item(id, amount); }
    private static Item[] spend(Item... input) { return input; }
    private static Item[] plan(Item[] source, Item[] input, Item reward) {
        return EconomyTransaction.plan(source, input, reward, STACKABLE);
    }
    private static void check(boolean result, String reason) {
        if (!result) throw new AssertionError(reason);
    }
    private static int qty(Item[] items, int id) {
        return Arrays.stream(items).filter(i -> i != null && i.getId() == id).mapToInt(Item::getAmount).sum();
    }

    public static void main(String[] args) {
        Item[] original = { item(5021, 1), item(995, Integer.MAX_VALUE - 1_000_000) };
        Item[] converted = plan(original, spend(item(5021, 1)), item(995, 1_000_000));
        check(converted != null && qty(converted, 995) == Integer.MAX_VALUE && qty(converted, 5021) == 0,
                "exact maximum coin conversion");
        check(qty(original, 5021) == 1 && qty(original, 995) == Integer.MAX_VALUE - 1_000_000,
                "plan must not mutate inventory");
        check(plan(new Item[]{item(995, 100)}, spend(item(5021, 1)), item(995, 1_000_000)) == null, "missing ticket");
        check(plan(new Item[]{item(5021, 2)}, spend(item(5021, 1)), item(995, 1_000_000)) == null, "full inventory");
        check(plan(new Item[]{item(5021, 1), item(995, Integer.MAX_VALUE - 999_999)},
                spend(item(5021, 1)), item(995, 1_000_000)) == null, "coin overflow");

        Item[] upgrade = {item(100, 1), item(12855, 125)};
        check(plan(upgrade, spend(item(100, 2)), item(200, 1)) == null, "two-item recipe cannot spend one");
        check(plan(upgrade, spend(item(100, 1), item(12855, 126)), item(200, 1)) == null, "insufficient tokens");
        check(plan(upgrade, spend(item(100, 1), item(100, 1)), item(200, 1)) == null, "aggregate duplicate ingredients");
        Item[] won = plan(upgrade, spend(item(100, 1), item(12855, 125)), item(200, 1));
        check(qty(won, 200) == 1 && qty(won, 100) == 0 && qty(won, 12855) == 0, "success charges exact ingredients");
        Item[] lost = plan(upgrade, spend(item(100, 1), item(12855, 125)), null);
        check(qty(lost, 200) == 0 && qty(lost, 100) == 0 && qty(lost, 12855) == 0, "failure charges exact ingredients");
        Item[] notes = {item(100, 1), item(101, 5), item(12855, 1000)};
        Item[] mixed = plan(notes, spend(item(100, 1), item(101, 1)), item(200, 1));
        check(qty(mixed, 101) == 4 && qty(mixed, 200) == 1, "mixed noted and unnoted recipe");
        check(plan(new Item[]{item(101, 5),item(12855, 1000)}, spend(item(101, 2),item(12855, 125)),
                item(200, 1)) == null, "no output space after consuming partial stacks");
        check(plan(upgrade, spend(item(100, 0)), item(200, 1)) == null, "zero ingredient blocked");
        check(plan(upgrade, spend(item(100, -1)), item(200, 1)) == null, "negative ingredient blocked");
        check(plan(upgrade, spend(item(100, 1)), item(200, Integer.MAX_VALUE)) == null, "huge nonstackable reward");
        check(EconomyRules.balancedUpgradeCost(1, 125) == 500, "gear sink");
        check(EconomyRules.balancedUpgradeCost(1, 100_000) == 100_000, "aura price unchanged");
        check(EconomyRules.balancedUpgradeCost(6, 0) == 0, "free two-input recipe stays free");
        check(EconomyRules.balancedDropCount(new int[]{9318}, 12855, 1, new int[]{50000})[0] == 35000, "target drop");
        check(EconomyRules.balancedDropCount(new int[]{9319}, 5022, 1, new int[]{25000})[0] == 20000, "target PvM drop");
        int[] originalCount = {50_000};
        check(EconomyRules.balancedDropCount(new int[]{9318, 123},12855,1,originalCount) == originalCount, "preserve shared groups");
        check(EconomyRules.balancedDropCount(new int[]{9318},12855,2,originalCount) == originalCount, "preserve non-guaranteed drops");
        check(EconomyRules.balancedDropCount(new int[]{9318},5022,1,originalCount) == originalCount, "preserve non-matching amounts");
        check(EconomyRules.affordableQuantity(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE,
                Long.MAX_VALUE) == 0, "cannot overflow long unit price");
        check(EconomyRules.affordableQuantity(100, 100, 19, 10) == 1, "fractional tokens never round up");
        check(EconomyRules.affordableQuantity(100, 3, 100, 2) == 3, "stock cap");
        check(EconomyRules.affordableQuantity(-2, 3, 100, 2) == 0, "negative purchase");
        check(EconomyRules.affordableQuantity(2, 3, 100, 0) == 0, "zero price");
        for (int i=0; i<1000; i++) {
            check(EconomyRules.succeeds(100), "100% always succeeds");
            check(!EconomyRules.succeeds(0), "0% never succeeds");
        }
        boolean enabled = Boolean.getBoolean("levincia.economy.balanced");
        check(EconomyRules.upgradeCost(1, 125) == (enabled ? 500 : 125), "profile toggle: prices");
        check(EconomyRules.dropCount(new int[]{9318},12855,1,new int[]{50000})[0] == (enabled ? 35000 : 50000), "profile toggle: drops");
        System.out.println("Economy regressions passed (balanced=" + enabled + ")");
    }
}
