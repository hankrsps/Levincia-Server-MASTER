package com.ruse.world.content.armory;

import com.ruse.model.Item;
import com.ruse.model.Locations.Location;
import com.ruse.model.Skill;
import com.ruse.model.container.impl.Inventory;
import com.ruse.model.definitions.ItemDefinition;
import com.ruse.world.entity.impl.player.Player;

/** Optional staging forge; recipes are deterministic and spend inventory tokens only. */
public final class ArmoryForge {
    private static final int CURRENCY = ItemDefinition.UPGRADE_TOKEN_ID;
    private static final int FIRST_ITEM = 31000;

    // Suggested staging costs, based on the existing Upgrade Token currency.
    private static final Recipe[] RECIPES = {
        new Recipe(31000, 0, 250, Skill.DEFENCE, 75),
        new Recipe(31001, 0, 500, Skill.DEFENCE, 75),
        new Recipe(31002, 0, 375, Skill.DEFENCE, 75),
        new Recipe(31003, 0, 125, Skill.DEFENCE, 75),
        new Recipe(31004, 0, 125, Skill.DEFENCE, 75),
        new Recipe(31005, 0, 250, Skill.DEFENCE, 75),
        new Recipe(31006, 31000, 500, Skill.DEFENCE, 85),
        new Recipe(31007, 31001, 1000, Skill.DEFENCE, 85),
        new Recipe(31008, 31002, 750, Skill.DEFENCE, 85),
        new Recipe(31009, 0, 500, Skill.ATTACK, 75),
        new Recipe(31010, 0, 1000, Skill.ATTACK, 85),
        new Recipe(31011, 0, 1000, Skill.MAGIC, 85)
    };

    private ArmoryForge() {}

    public static boolean handleCommand(Player player, String[] parts) {
        if (parts.length == 0 || (!parts[0].equals("armory") && !parts[0].equals("forge"))) {
            return false;
        }
        if (!ItemDefinition.isArmoryEnabled()) {
            player.sendMessage("The Armory is not enabled on this server.");
            return true;
        }
        if (parts[0].equals("armory")) {
            player.sendMessage("@or2@Levincia Armory - 100% success, Upgrade Tokens from inventory.");
            for (Recipe recipe : RECIPES) {
                player.sendMessage(recipe.description());
            }
            player.sendMessage("At the home bank: ::forge <item id> to preview, then ::forge <item id> confirm.");
            return true;
        }
        if (parts.length < 2 || parts.length > 3
                || (parts.length == 3 && !parts[2].equals("confirm"))) {
            player.sendMessage("Use ::armory or ::forge <item id> [confirm].");
            return true;
        }
        final int id;
        try {
            id = Integer.parseInt(parts[1]);
        } catch (NumberFormatException ex) {
            player.sendMessage("Use a numeric Armory item ID from ::armory.");
            return true;
        }
        if (id < FIRST_ITEM || id >= FIRST_ITEM + RECIPES.length) {
            player.sendMessage("Unknown Armory recipe. Use ::armory.");
            return true;
        }
        Recipe recipe = RECIPES[id - FIRST_ITEM];
        player.sendMessage(recipe.description());
        if (parts.length == 2) {
            player.sendMessage("To craft at the home bank, type ::forge " + id + " confirm.");
            return true;
        }
        craft(player, recipe);
        return true;
    }

    private static void craft(Player player, Recipe recipe) {
        if (player.getLocation() != Location.HOME_BANK || player.busy() || player.isDying()
                || player.getConstitution() <= 0 || player.getCombatBuilder().isBeingAttacked()) {
            player.sendMessage("Forge at the home bank while out of combat and with interfaces closed.");
            return;
        }
        ItemDefinition product = ItemDefinition.forId(recipe.output);
        ItemDefinition currency = ItemDefinition.forId(CURRENCY);
        if (!product.isForgeItem() || product.isStackable() || product.isNoted()
                || currency.getId() != CURRENCY || !currency.isStackable()
                || (recipe.input != 0 && !ItemDefinition.forId(recipe.input).isForgeItem())) {
            player.sendMessage("Armory recipe unavailable. Report this to staff.");
            return;
        }
        if (player.getSkillManager().getMaxLevel(recipe.skill) < recipe.level) {
            player.sendMessage("You need level " + recipe.level + " " + recipe.skill + " to forge this.");
            return;
        }
        Inventory inventory = player.getInventory();
        Item[] next = ArmoryForgePlan.plan(inventory.getItems(), CURRENCY, recipe.cost,
                recipe.input, recipe.output);
        if (next == null) {
            player.sendMessage("You need the listed tokens, any required item, and room for the result. Nothing was spent.");
            return;
        }
        // Commands run on the game thread. Commit only after every input and output
        // slot has been checked, without calling add() / delete() separately.
        inventory.setItems(next);
        inventory.refreshItems();
        player.sendMessage("You forged " + product.getName() + "! (" + recipe.cost + " Upgrade Tokens)");
    }

    private static final class Recipe {
        private final int output, input, cost, level;
        private final Skill skill;

        private Recipe(int output, int input, int cost, Skill skill, int level) {
            this.output = output;
            this.input = input;
            this.cost = cost;
            this.skill = skill;
            this.level = level;
        }

        private String description() {
            String required = input == 0 ? "" : " + " + ItemDefinition.forId(input).getName();
            return output + ": " + ItemDefinition.forId(output).getName() + " - "
                    + cost + " tokens" + required + " (" + level + " " + skill + ")";
        }
    }
}
