package com.ruse.world.content.armory;

import com.ruse.model.Item;

public final class ArmoryForgeRegression {
    private static final int TOKEN = 12855, INPUT = 31000, OUTPUT = 31006;
    private static Item item(int id, int amount) { return new Item(id, amount); }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        Item[] full = {item(TOKEN, 700), item(INPUT, 1), item(995, 13)};
        Item[] upgrade = ArmoryForgePlan.plan(full, TOKEN, 500, INPUT, OUTPUT);
        require(upgrade != null && upgrade[0].getAmount() == 200
                && upgrade[1].getId() == OUTPUT && upgrade[2] == full[2], "upgrade in full inventory");
        require(full[0].getAmount() == 700 && full[1].getId() == INPUT, "source untouched");
        require(ArmoryForgePlan.plan(upgrade, TOKEN, 500, INPUT, OUTPUT) == null, "no replay");
        require(ArmoryForgePlan.plan(full, TOKEN, 500, 0, OUTPUT) == null, "full inventory no purchase");
        Item[] exact = {item(TOKEN, 500), item(995, 8)};
        Item[] purchase = ArmoryForgePlan.plan(exact, TOKEN, 500, 0, OUTPUT);
        require(purchase != null && purchase[0].getId() == OUTPUT, "payment releases slot");
        Item[] insufficient = {item(TOKEN, 249), item(TOKEN, 250), item(INPUT, 1)};
        require(ArmoryForgePlan.plan(insufficient, TOKEN, 500, INPUT, OUTPUT) == null, "insufficient tokens");
        require(insufficient[0].getAmount() == 249 && insufficient[1].getAmount() == 250
                && insufficient[2].getId() == INPUT, "failed plan untouched");
        Item[] split = {item(TOKEN, 250), item(TOKEN, 250), item(INPUT, 1)};
        Item[] result = ArmoryForgePlan.plan(split, TOKEN, 500, INPUT, OUTPUT);
        require(result != null && result[0].getId() == OUTPUT
                && result[1].getId() == -1 && result[2].getId() == -1, "split payment");
        require(ArmoryForgePlan.plan(exact, TOKEN, 500, INPUT, OUTPUT) == null, "missing base gear");
        require(ArmoryForgePlan.plan(exact, TOKEN, -1, 0, OUTPUT) == null, "negative price");
        require(ArmoryForgePlan.plan(exact, TOKEN, 500, TOKEN, OUTPUT) == null, "overlapping IDs");
        System.out.println("PASS: Armory forge atomic transaction regression");
    }
}
