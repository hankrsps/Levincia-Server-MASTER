package com.ruse.world.content.upgrading;

import com.ruse.model.Item;
import com.ruse.model.PlayerRights;
import com.ruse.model.Skill;
import com.ruse.model.definitions.ItemDefinition;
import com.ruse.util.Misc;
import com.ruse.world.World;
import com.ruse.world.content.PlayerLogs;
import com.ruse.world.content.economy.EconomyInventory;
import com.ruse.world.content.economy.EconomyRules;
import com.ruse.world.content.achievements.AchievementData;
import com.ruse.world.content.startertasks.StarterTasks;
import com.ruse.world.entity.impl.player.Player;
import mysql.impl.Store;

import java.util.ArrayList;

public class UpgradeInterface {

    private Player player;
    private Upgradeables selectedUpgrade;
    private ArrayList<Upgradeables> upgradeablesArrayList;

    public UpgradeInterface(Player player) {
        this.player = player;
    }

    public boolean handleButton(int buttonId) {

        switch (buttonId) {
            case -3284:
                handleUpgrade(true);
                return true;
            case -3334:
                handleUpgrade(false);
                return true;
            case -3295:
            case 30867:
                openInterface(Upgradeables.UpgradeType.TIER_1);
                return true;
            case -3301:
            case 30868:
                if (player.getSkillManager().getMaxLevel(Skill.INVENTION) < 15) {
                player.getPacketSender()
                        .sendMessage("You need a Invention Level of at-least @blu@15 Invention@bla@ to view this Tier.");
                return false;
            }
                openInterface(Upgradeables.UpgradeType.TIER_2);
                return true;
            case -3300:
            case 30869:
                if (player.getSkillManager().getMaxLevel(Skill.INVENTION) < 35) {
                    player.getPacketSender()
                            .sendMessage("You need a Invention Level of at-least @blu@35 Invention@bla@ to view this Tier.");
                    return false;
                }
                openInterface(Upgradeables.UpgradeType.TIER_3);
                return true;
            case -3296:
            case 30870:
                if (player.getSkillManager().getMaxLevel(Skill.INVENTION) < 55) {
                player.getPacketSender()
                        .sendMessage("You need a Invention Level of at-least @blu@55 Invention@bla@ to view this Tier.");
                return false;
            }
                openInterface(Upgradeables.UpgradeType.TIER_4);
                return true;
            case -3293:
            case 30871:
                if (player.getSkillManager().getMaxLevel(Skill.INVENTION) < 80) {
                player.getPacketSender()
                        .sendMessage("You need a Invention Level of at-least @blu@80 Invention@bla@ to view this Tier.");
                return false;
            }
                openInterface(Upgradeables.UpgradeType.TIER_5);
                return true;
            case -3292:
            case 30872:
                if (player.getSkillManager().getMaxLevel(Skill.INVENTION) < 90) {
                player.getPacketSender()
                        .sendMessage("You need a Invention Level of at-least @blu@90 Invention@bla@ to view this Tier.");
                return false;
            }
                openInterface(Upgradeables.UpgradeType.TIER_6);
                return true;
            case -3285:
            case 30873:
                if (player.getSkillManager().getMaxLevel(Skill.INVENTION) < 119) {
                    player.getPacketSender()
                            .sendMessage("You need a Invention Level of at-least @blu@120 Invention@bla@ to view this Tier.");
                    return false;
                }
                player.getCustomCombiner().open();
                return true;
        }

        return false;
    }


    public void handleUpgrade(boolean all) {
        Upgradeables recipe = selectedUpgrade;
        if (recipe == null) {
            player.sendMessage("Choose an item to upgrade.");
            return;
        }
        if (player.getSkillManager().getMaxLevel(Skill.INVENTION)
                < EconomyRules.minimumLevel(recipe.getType().ordinal() + 1)) {
            player.sendMessage("Your Invention level is too low for this upgrade.");
            return;
        }
        if (!player.getClickDelay().elapsed(1200)) {
            player.sendMessage("Please wait a few seconds before trying to upgrade again.");
            return;
        }
        player.getClickDelay().reset();

        int attempts = all ? EconomyRules.MAX_BATCH : 1;
        int succeeded = 0, failed = 0;
        String stopped = null;
        for (int i = 0; i < attempts; i++) {
            Item[] inputs = inputsFor(recipe);
            if (inputs == null) {
                stopped = "You do not have the required items.";
                break;
            }
            Item[] failure = EconomyInventory.plan(player.getInventory(), inputs, null);
            if (failure == null) {
                stopped = "You do not have the required items or tokens.";
                break;
            }
            // Prove the reward fits before rolling: no charge if a success cannot be delivered.
            Item[] success = EconomyInventory.plan(player.getInventory(), inputs, recipe.getReward());
            if (success == null) {
                stopped = "Make room in your inventory for the upgrade reward.";
                break;
            }
            boolean won = EconomyRules.succeeds(getBoost(recipe.getSuccessRate()));
            EconomyInventory.commit(player.getInventory(), won ? success : failure);
            player.getAchievementTracker().progress(AchievementData.UPGRADE_A_ITEM, 1);
            if (won) {
                succeeded++;
                StarterTasks.doProgress(player, StarterTasks.StarterTask.UPGRADE_ITEMS, 1);
                player.getAchievementTracker().progress(AchievementData.UPGRADE_2_TIMES, 1);
                player.getSkillManager().addExperience(Skill.INVENTION, 1000);
                if (recipe.isRare()) {
                    World.sendMessage("@blu@<img=5>[UPGRADE]<img=5>@red@ " + player.getUsername()
                            + " has successfully upgraded " + recipe.getRequired().getDefinition().getName()
                            + " to " + recipe.getReward().getDefinition().getName());
                }
                PlayerLogs.logUpgrades(player.getUsername(), "UPGRADED : "
                        + recipe.getRequired().getDefinition().getName() + ", id: " + recipe.getRequired().getId()
                        + ", amount: " + recipe.getRequired().getAmount() + " --into-- "
                        + recipe.getReward().getDefinition().getName() + ", id: " + recipe.getReward().getId()
                        + ", amount: " + recipe.getReward().getAmount());
            } else {
                failed++;
            }
        }
        if (succeeded + failed > 0) {
            player.sendMessage("Upgrades: " + succeeded + " successful, " + failed + " failed.");
        }
        if (stopped != null) {
            player.sendMessage(stopped);
        } else if (all) {
            player.sendMessage("Batch limit reached (100 attempts). You can upgrade again.");
        }
    }

    private Item[] inputsFor(Upgradeables recipe) {
        Item required = recipe.getRequired();
        int id = required.getId(), amount = required.getAmount();
        int plain = Math.min(amount, player.getInventory().getAmount(id));
        int remaining = amount - plain;
        ItemDefinition base = ItemDefinition.forId(id);
        ItemDefinition note = ItemDefinition.forId(id + 1);
        if (remaining > 0 && (base.isNoted() || !note.isNoted()
                || !note.getName().equals(base.getName())
                || player.getInventory().getAmount(id + 1) < remaining)) {
            return null;
        }
        ArrayList<Item> inputs = new ArrayList<>();
        if (plain > 0) inputs.add(new Item(id, plain));
        if (remaining > 0) inputs.add(new Item(id + 1, remaining));
        if (recipe.getCost() > 0) inputs.add(new Item(ItemDefinition.UPGRADE_TOKEN_ID, recipe.getCost()));
        return inputs.toArray(new Item[0]);
    }

    public double getBoost(double chance){
        double percentBoost = 0D;
        if (player.getAmountDonated() >= Store.ZENYTE_DONATION_AMOUNT ||
                player.getAmountDonated() >= Store.TANZANITE_DONATION_AMOUNT ||
                player.getRights().equals(PlayerRights.YOUTUBER)) {
            percentBoost += 15;
        } else
            if (player.getAmountDonated() >= Store.ONYX_DONATION_AMOUNT) {
            percentBoost += 10;
        } else
            if (player.getAmountDonated() >= Store.DIAMOND_DONATION_AMOUNT) {
            percentBoost += 7;
        } else
            if (player.getAmountDonated() >= Store.RUBY_DONATION_AMOUNT) {
            percentBoost += 5;
        }

        // creator set:
        if (player.getEquipment().contains(23127))
            percentBoost += 2;
        if (player.getEquipment().contains(23128))
            percentBoost += 2;
        if (player.getEquipment().contains(23129))
            percentBoost += 2;
        if (player.getEquipment().contains(23130))
            percentBoost += 1;
        if (player.getEquipment().contains(23131))
            percentBoost += 1;
        if (player.getEquipment().contains(23132))
            percentBoost += 1;
        if (player.getEquipment().contains(23133))
            percentBoost += 1;
        //
/*
        if(!player.isInsideRaids()) {
            if (player.getSummoning() != null && player.getSummoning().getFamiliar() != null
                    && player.getSummoning().getFamiliar().getSummonNpc().getId() == BossPets.BossPet.RAMMUS_PET.npcId) {
                percentBoost += 20;
            }
        }
        if (player.getSummoning() != null && player.getSummoning().getFamiliar() != null
                && player.getSummoning().getFamiliar().getSummonNpc().getId() == BossPets.BossPet.BLOOD_DEMON.npcId) {
            percentBoost += 25;
        }
*/

        double multiplier = 1 + (percentBoost / 100D);

        chance *= multiplier;

        return chance;
    }

    public void handleItemAction(int slot) {
        if (upgradeablesArrayList != null && slot >= 0 && slot < upgradeablesArrayList.size()) {
            showUpgrade(upgradeablesArrayList.get(slot));
        }
    }


    public void showUpgrade(Upgradeables upgrade) {

        selectedUpgrade = upgrade;

        player.getPacketSender().sendItemOnInterface(62210, upgrade.getReward());
        player.getPacketSender().sendString(62231, "Tokens req: @whi@" + Misc.formatNumber(upgrade.getCost()));
        player.getPacketSender().sendString(62234, "Success rate: @whi@" + String.format(java.util.Locale.ROOT, "%.2f", EconomyRules.chance(getBoost(upgrade.getSuccessRate()))) + "%");

    }

        public void openInterface(Upgradeables.UpgradeType type) {
            player.getPacketSender().sendConfig(5334, type.ordinal());


            player.getPacketSender().sendItemOnInterface(62210, -1, 1);
            player.getPacketSender().sendString(62231, "Tokens req: @whi@---");
            player.getPacketSender().sendString(62234, "Success rate: @whi@---");

            upgradeablesArrayList = Upgradeables.getForType(type);
            for (int i = 0; i < 50; i++) {
                if (upgradeablesArrayList.size() > i) {
                    player.getPacketSender().sendItemOnInterface(62209,
                            upgradeablesArrayList.get(i).getRequired().getId(), i, upgradeablesArrayList.get(i).getRequired().getAmount());
                } else {
                    player.getPacketSender().sendItemOnInterface(62209, -1, i, 1);
                }
            }

            selectedUpgrade = null;

            player.getPacketSender().sendInterface(62200);

        }
    }
