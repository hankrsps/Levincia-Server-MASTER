package com.ruse.world.content;

import com.ruse.model.definitions.ItemDefinition;
import com.ruse.model.definitions.NPCDrops;
import com.ruse.model.definitions.NPCDrops.NpcDropItem;
import com.ruse.model.definitions.NpcDefinition;
import com.ruse.model.input.impl.EnterSyntaxToSearchDropsFor;
import com.ruse.world.entity.impl.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The loot viewer uses the same roll rules as NPCDrops. */
public class DropsInterface {
    public static int INTERFACE_ID = 93000;
    private static final int SEARCHED_STRING = 135010, HEADER = 133005, SEARCHED_BUTTON = 135009,
            CLOSE_BUTTON = 133002, ITEM_MODEL = 34010, ITEM_NAME = 34100, ITEM_AMOUNT = 34200,
            ITEM_CHANCE = 34300, ITEM_VALUE = 34400, STRING_AMOUNT = 34003,
            OVERALL_CHANCE = 34500, STRING_CHANCE = 34004, STRING_VALUE = 34005,
            NPC_BUTTON_START = 33008 - 65536, RESULT_LIMIT = 30, ROW_LIMIT = 80,
            NPC_BUTTON_END = NPC_BUTTON_START + (RESULT_LIMIT - 1) * 3 + 1;

    public static boolean SearchedNpcString(int i) {
        return i >= 33108 && i < 33108 + RESULT_LIMIT;
    }

    public static boolean SearchedNpcButton(int i) {
        return i >= NPC_BUTTON_START && i <= NPC_BUTTON_END && (i - NPC_BUTTON_START) % 3 < 2;
    }

    public static boolean handleButton(int id) {
        return SearchedNpcButton(id) || id == CLOSE_BUTTON || id == -32534
                || id == SEARCHED_BUTTON || id == 135008;
    }

    public static void buildRightSide(Player player, int npcId) {
        NPCDrops table = NPCDrops.forId(npcId);
        NpcDefinition definition = NpcDefinition.forId(npcId);
        if (table == null || table.getDropList() == null || definition == null) {
            resetRight(player);
            player.sendMessage("No loot table is available for this monster.");
            return;
        }
        player.setDropInterfaceNPC(npcId);
        player.getPacketSender().sendString(SEARCHED_STRING, definition.getName());
        player.getPacketSender().sendConfig(2451, player.isIncludeDR() ? 1 : 0);
        int bonus = CustomDropUtils.drBonus(player, npcId);
        player.getPacketSender().sendString(33250, "Include DR Bonus @or1@(@whi@" + bonus + "%@or1@)");

        NpcDropItem[] drops = table.getDropList();
        double[] probabilities = table.probabilities(npcId, player.isIncludeDR() ? bonus : 0);
        int row = 0;
        for (int i = 0; i < drops.length && row < ROW_LIMIT; i++) {
            NpcDropItem drop = drops[i];
            if (drop == null || !drop.isValid()) continue;
            player.getPacketSender().sendItemOnInterface(ITEM_MODEL + row, drop.getId(), 0, drop.getMaxAmount().getAmount());
            player.getPacketSender().sendString(ITEM_NAME + row, ItemDefinition.forId(drop.getId()).getName());
            player.getPacketSender().sendString(ITEM_AMOUNT + row, drop.amountText());
            player.getPacketSender().sendString(ITEM_CHANCE + row, NPCDrops.formatProbability(probabilities[i]));
            player.getPacketSender().sendString(ITEM_VALUE + row, "Amount:");
            player.getPacketSender().sendString(OVERALL_CHANCE + row, "Chance:");
            row++;
        }
        int visibleRows = row;
        while (row < ROW_LIMIT) clearRow(player, row++);
        player.getPacketSender().setScrollMax(34000, Math.max(283, 32 * visibleRows));
    }

    private static void clearRow(Player player, int row) {
        player.getPacketSender().sendItemOnInterface(ITEM_MODEL + row, -1, 0, 1);
        player.getPacketSender().sendString(ITEM_NAME + row, "");
        player.getPacketSender().sendString(ITEM_AMOUNT + row, "");
        player.getPacketSender().sendString(ITEM_CHANCE + row, "");
        player.getPacketSender().sendString(ITEM_VALUE + row, "");
        player.getPacketSender().sendString(OVERALL_CHANCE + row, "");
    }

    public static void handleButtonClick(Player player, int id) {
        if (id == CLOSE_BUTTON || id == -32534) {
            player.getPacketSender().sendInterfaceRemoval();
        } else if (SearchedNpcButton(id)) {
            int index = (id - NPC_BUTTON_START) / 3;
            List<Integer> list = player.getLootList();
            if (list != null && index < Math.min(RESULT_LIMIT, list.size()) && list.get(index) != null) {
                buildRightSide(player, list.get(index));
            }
        } else if (id == SEARCHED_BUTTON || id == 135008) {
            player.setInputHandling(new EnterSyntaxToSearchDropsFor());
            player.getPacketSender().sendEnterInputPrompt("Which monster are you searching for?");
        }
    }

    public static void resetSearchInterface(Player player) {
        player.getPacketSender().setScrollMax(33007, 261);
        player.getPacketSender().hideDropWidgets(0);
    }

    public static void resetRight(Player player) {
        player.setDropInterfaceNPC(-1);
        player.getPacketSender().sendString(HEADER, "Levincia Loot Viewer");
        player.getPacketSender().sendString(SEARCHED_STRING, "Search for an NPC");
        player.getPacketSender().sendString(STRING_AMOUNT, "");
        player.getPacketSender().sendString(STRING_CHANCE, "");
        player.getPacketSender().sendString(STRING_VALUE, "");
        player.getPacketSender().sendString(33250, "Include DR Bonus");
        player.getPacketSender().sendConfig(2451, player.isIncludeDR() ? 1 : 0);
        for (int i = 0; i < ROW_LIMIT; i++) clearRow(player, i);
        player.getPacketSender().setScrollMax(34000, 283);
    }

    public static void resetLeft(Player player) {
        for (int i = 0; i < RESULT_LIMIT; i++) {
            player.getPacketSender().sendString(33108 + i, "");
        }
        resetSearchInterface(player);
    }

    public static void populateNpcOptions(Player player) {
        resetLeft(player);
        List<Integer> list = player.getLootList();
        if (list == null) return;
        int count = Math.min(RESULT_LIMIT, list.size());
        for (int i = 0; i < count; i++) {
            NpcDefinition definition = NpcDefinition.forId(list.get(i));
            if (definition != null) player.getPacketSender().sendString(33108 + i, definition.getName());
        }
        player.getPacketSender().setScrollMax(33007, Math.max(261, 15 * count));
        player.getPacketSender().hideDropWidgets(count);
    }

    public static void handleSearchInput(Player player, String syntax) {
        player.getPacketSender().sendClientRightClickRemoval();
        List<Integer> list = getList(syntax);
        player.setLootList(list);
        resetRight(player);
        populateNpcOptions(player);
        if (list.isEmpty()) {
            player.sendMessage("No results found, please refine your NPC search.");
        } else if (list.size() > RESULT_LIMIT) {
            player.sendMessage("Showing the first " + RESULT_LIMIT + " of " + list.size() + " results. Refine your search for more.");
        }
    }

    public static void open(Player player) {
        resetRight(player);
        populateNpcOptions(player);
        player.getPacketSender().sendInterface(INTERFACE_ID);
    }

    public static List<Integer> getList(String search) {
        List<Integer> list = new ArrayList<>();
        if (search == null || search.trim().isEmpty()) return list;
        String query = search.trim().toLowerCase(Locale.ROOT);
        Set<String> names = new HashSet<>();
        // Iterate the actual loaded definition range, and deduplicate per name.
        for (int i = 0; i < NpcDefinition.getDefinitions().length; i++) {
            NpcDefinition definition = NpcDefinition.forId(i);
            NPCDrops table = NPCDrops.forId(i);
            if (definition == null || definition.getName() == null || table == null
                    || table.getDropList() == null || table.getDropList().length == 0) continue;
            String name = definition.getName().toLowerCase(Locale.ROOT);
            if (!name.isEmpty() && !name.equals("null") && name.contains(query) && names.add(name)) {
                list.add(i);
            }
        }
        list.sort(Comparator.comparing(id -> NpcDefinition.forId(id).getName(), String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public static void printList(List<Integer> list) {
        for (int i = 0; i < list.size(); i++) {
            System.out.println("List(" + i + "): " + list.get(i) + ", " + NpcDefinition.forId(list.get(i)).getName());
        }
    }
}
