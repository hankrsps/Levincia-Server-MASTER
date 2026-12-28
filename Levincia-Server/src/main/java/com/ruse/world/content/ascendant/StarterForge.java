package com.ruse.world.content.ascendant;

import com.ruse.model.GameMode;
import com.ruse.model.Locations;
import com.ruse.model.definitions.ItemDefinition;
import com.ruse.world.entity.impl.player.Player;

/** A capped, opt-in recovery/upgrade path using earned progression milestones. */
public final class StarterForge {
    public enum Recipe {
        HELM(1153,"Starter helm",22573,"Frostborn Helm",1,2_500_000),
        BODY(1115,"Starter platebody",22574,"Frostborn Platebody",2,5_000_000),
        LEGS(1067,"Starter platelegs",22575,"Frostborn Platelegs",2,2_500_000),
        SWORD(18365,"Starter sword",22577,"Frostborn Frostblade",1,5_000_000),
        BOW(16879,"Starter bow",22578,"Frostborn Bow",2,5_000_000),
        STAFF(16995,"Starter staff",22579,"Frostborn Staff",2,5_000_000);
        final int base, output, phase, fee;
        final String baseName, outputName;
        Recipe(int base,String baseName,int output,String outputName,int phase,int fee) {
            this.base=base;this.baseName=baseName;this.output=output;this.outputName=outputName;this.phase=phase;this.fee=fee;
        }
        int bit() { return 1 << ordinal(); }
        boolean matches() {
            ItemDefinition a = ItemDefinition.forId(base), b = ItemDefinition.forId(output);
            return a != null && b != null && a.getId() == base && b.getId() == output
                && baseName.equals(a.getName()) && outputName.equals(b.getName())
                && a.isEquitable && b.isEquitable && !a.isStackable() && !b.isStackable()
                && !a.isNoted() && !b.isNoted() && a.getEquipmentType().getSlot() == b.getEquipmentType().getSlot();
        }
    }
    private StarterForge() {}
    public static void handle(Player p, String[] command) {
        if (!Boolean.getBoolean("levincia.starterForge")) {
            p.sendMessage("The Ascendant Forge is not enabled on this server yet."); return;
        }
        if (command.length == 1 || (command.length == 2 && "list".equals(command[1]))) {
            p.sendMessage("Ascendant Forge: ::forge <helm|body|legs|sword|bow|staff> confirm");
            for (Recipe r : Recipe.values()) p.sendMessage(r.name().toLowerCase() + ": " + r.fee + " coins, phase " + r.phase
                    + ((p.getAscendantForgeMask() & r.bit()) != 0 ? " (used)" : ""));
            p.sendMessage("Each upgrade is once per character. Bring the original item and coins to home bank."); return;
        }
        if (command.length != 3 || !"confirm".equals(command[2])) { p.sendMessage("Use ::forge list to review costs."); return; }
        Recipe r;
        try { r = Recipe.valueOf(command[1].toUpperCase(java.util.Locale.ROOT)); }
        catch (IllegalArgumentException e) { p.sendMessage("Unknown forge recipe. Use ::forge list."); return; }
        synchronized (p) {
            if (!p.isRegistered() || p.newPlayer() || !p.didReceiveStarter() || p.isDying()
                    || p.isPlayerLocked() || p.busy() || p.getConstitution() <= 0
                    || p.getCombatBuilder().isAttacking() || p.getCombatBuilder().isBeingAttacked()
                    || p.getLocation() != Locations.Location.HOME_BANK
                    || p.getRegionInstance() != null
                    || (p.getGameMode() != GameMode.NORMAL && p.getGameMode() != GameMode.VETERAN_MODE)) {
                p.sendMessage("The forge is available to normal/veteran characters at home bank, outside combat and interfaces."); return;
            }
            if ((p.getAscendantForgeMask() & r.bit()) != 0) { p.sendMessage("You have already used this recipe."); return; }
            boolean[] done = p.getZonesComplete();
            if (done == null || done.length < r.phase) { p.sendMessage("Complete the required progression phase first."); return; }
            for (int i = 0; i < r.phase; i++) if (!done[i]) { p.sendMessage("Complete the required progression phase first."); return; }
            ItemDefinition coin = ItemDefinition.forId(995);
            if (!r.matches() || coin == null || coin.getId() != 995 || !"Coin".equals(coin.getName()) || !coin.isStackable()) {
                p.sendMessage("Forge unavailable: item definitions no longer match."); return;
            }
            InventoryPlan plan = InventoryChanges.snapshot(p);
            if (!plan.remove(r.base,1) || !plan.remove(995,r.fee) || !InventoryChanges.add(plan,r.output,1)) {
                p.sendMessage("Bring the original item and required coins in your inventory."); return;
            }
            InventoryChanges.commit(p, plan);
            p.setAscendantForgeMask(p.getAscendantForgeMask() | r.bit());
            p.getInventory().refreshItems();
            p.sendMessage("You forged " + r.outputName + "! This recipe has been used.");
        }
    }
}
