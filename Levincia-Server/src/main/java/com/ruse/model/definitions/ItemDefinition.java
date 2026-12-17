package com.ruse.model.definitions;

import com.ruse.GameServer;
import com.ruse.model.container.impl.Equipment;
import lombok.Getter;

import java.io.*;

/**
 * This file manages every item definition, which includes their name,
 * description, value, skill requirements, etc.
 *
 * @author relex lawl
 */

public class ItemDefinition {


    public static final int COIN_ID = 995;
    public static final int TOKEN_ID = 10835;
    public static final int MILL_ID = 10835;
    public static final int UPGRADE_TOKEN_ID = 12855;
    public static final int PVM_TICKETS = 5022;
    //  public static final int MILL_ID = 23151;

    /**
     * The directory in which item definitions are found.
     */
    private static final String FILE_DIRECTORY = "./data/def/txt/items.txt";
    private static final String NAME_DIRECTORY = "./data/def/txt/items.txt";
    private static final String DROPCHANCE_DIRECTORY = "./data/def/txt/dropchance.txt";

    /**
     * The max amount of items that will be loaded.-+
     */
    private static final int MAX_AMOUNT_OF_ITEMS = 32000;

    /**
     * ItemDefinition array containing all items' definition values.
     */
    private static ItemDefinition[] definitions = new ItemDefinition[MAX_AMOUNT_OF_ITEMS];
    /**
     * The id of the item.
     */
    private int id = 0;
    /**
     * The name of the item.
     */
    private String name = "None";
    /**
     * The item's description.
     */
    private String description = "Null";
    /**
     * Flag to check if item is stackable.
     */
    private boolean stackable;
    /**
     * The item's shop value.
     */
    private int value;
    /**
     * Flag that checks if item is noted.
     */
    private boolean noted;
    private boolean isTwoHanded;
    private boolean weapon;
    private EquipmentType equipmentType = EquipmentType.WEAPON;
    private double[] bonus = new double[18];
    private int[] requirement = new int[25];
    private int dropratechance;

    /**
     * Loading all item definitions
     */
    public static void init() {
        ItemDefinition definition = definitions[0];
        try {
            File file = new File(FILE_DIRECTORY);
            BufferedReader reader = new BufferedReader(new FileReader(file));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("finish")) {
                    definitions[definition.id] = definition;
                    continue;
                }
                String[] args = line.split(": ");
                if (args.length <= 1)
                    continue;
                String token = args[0], value = args[1];
                if (line.contains("Bonus[")) {
                    String[] other = line.split("]");
                    int index = Integer.valueOf(line.substring(6, other[0].length()));
                    double bonus = Double.valueOf(value);
                    definition.bonus[index] = bonus;
                    continue;
                }
                if (line.contains("Requirement[")) {
                    String[] other = line.split("]");
                    int index = Integer.valueOf(line.substring(12, other[0].length()));
                    int requirement = Integer.valueOf(value);
                    definition.requirement[index] = requirement;
                    continue;
                }
                if (line.contains("dropchance")) {
//                    String[] other = line.split("]");
//                    int index = Integer.valueOf(line.substring(12, other[0].length()));
                    int dropratechance = Integer.valueOf(value);
                    definition.dropratechance = dropratechance;
                    continue;
                }
                switch (token.toLowerCase()) {
                    case "item id":
                        int id = Integer.valueOf(value);
                        if (id < 0 || id >= definitions.length)
                            throw new IllegalArgumentException("Item ID out of range: " + id);
                        definition = new ItemDefinition();
                        definition.id = id;
                        break;
                    case "name":
                        if (value == null)
                            continue;
                        definition.name = value;
                        break;
                    case "examine":
                        definition.description = value;
                        break;
                    case "value":
                        int price = Integer.valueOf(value);
                        definition.value = price;
                        break;
                    case "stackable":
                        definition.stackable = Boolean.valueOf(value);
                        break;
                    case "noted":
                        definition.noted = Boolean.valueOf(value);
                        break;
                    case "double-handed":
                        definition.isTwoHanded = Boolean.valueOf(value);
                        break;
                    case "equipment type":
                        definition.equipmentType = EquipmentType.valueOf(value);
                        break;
                    case "is weapon":
                        definition.weapon = Boolean.valueOf(value);
                        break;
                }
            }
            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }


        try {
            File file = new File(NAME_DIRECTORY);
            BufferedReader reader = new BufferedReader(new FileReader(file));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("finish")) {
                    definitions[definition.id] = definition;
                    continue;
                }

                String[] args = line.split(": ");
                if (args.length <= 1)
                    continue;
                String token = args[0], value = args[1];

                switch (token.toLowerCase()) {
                    case "item id":
                        int id = Integer.valueOf(value);
                        if (id < 0 || id >= definitions.length || definitions[id] == null)
                            throw new IllegalArgumentException("Item ID missing or out of range: " + id);
                        definition = definitions[id];
                        break;
                    case "name":
                        if (definition != null)
                            definition.name = value;
                        break;
                }
                definition.isEquitable = definition.equipmentType != EquipmentType.WEAPON || definition.isWeapon();
            }
            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
//        try {
//            File file = new File(DROPCHANCE_DIRECTORY);
//            BufferedReader reader = new BufferedReader(new FileReader(file));
//            String line;
//            while ((line = reader.readLine()) != null) {
//                if (line.contains("inish")) {
//                    definitions[definition.id] = definition;
//                    continue;
//                }
//
//                String[] args = line.split(": ");
//                if (args.length <= 1)
//                    continue;
//                String token = args[0], value = args[1];
//
//                switch (token.toLowerCase()) {
//                    case "item id":
//                        int id = Integer.valueOf(value);
//                        if (id < definitions.length)
//                            definition = ItemDefinition.forId(id);
//                        break;
//                    case "dropchance":
//                        if (definition != null) {
//                            int dropchance = Integer.valueOf(value);
//                            definition.dropratechance = dropchance;
//                        }
//                        break;
//                }
//                definition.isEquitable = definition.equipmentType != EquipmentType.WEAPON || definition.isWeapon();
//            }
//            reader.close();
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
        if (Boolean.getBoolean("levincia.armory.enabled")) registerForgeItems();
        else for (int id=31000;id<=31011;id++)
            if (definitions[id]!=null && definitions[id].forgeItem) definitions[id]=null;
        dumpItems();
    }


    // Optional staged original models: client and server must be upgraded together.
    private boolean forgeItem;
    private static void registerForgeItems() {
        for (int id = 31000; id <= 31011; id++)
            if (definitions[id] != null && !definitions[id].forgeItem)
                throw new IllegalStateException("Armory ID occupied: " + id);
        ItemDefinition[] next = new ItemDefinition[12];
        next[0] = forge(31000, "Astral Vanguard helm", EquipmentType.FULL_HELMET, false, false, com.ruse.model.Skill.DEFENCE.ordinal(), 75, new double[]{0,0,0,0,0,35,35,35,35,35,0,0,0,0,4,0,0,0});
        next[1] = forge(31001, "Astral Vanguard platebody", EquipmentType.PLATEBODY, false, false, com.ruse.model.Skill.DEFENCE.ordinal(), 75, new double[]{0,0,0,0,0,85,85,85,85,85,0,0,0,0,10,0,0,0});
        next[2] = forge(31002, "Astral Vanguard platelegs", EquipmentType.LEGS, false, false, com.ruse.model.Skill.DEFENCE.ordinal(), 75, new double[]{0,0,0,0,0,65,65,65,65,65,0,0,0,0,8,0,0,0});
        next[3] = forge(31003, "Astral Vanguard gauntlets", EquipmentType.GLOVES, false, false, com.ruse.model.Skill.DEFENCE.ordinal(), 75, new double[]{0,0,0,0,0,20,20,20,20,20,0,0,0,0,5,0,0,0});
        next[4] = forge(31004, "Astral Vanguard boots", EquipmentType.BOOTS, false, false, com.ruse.model.Skill.DEFENCE.ordinal(), 75, new double[]{0,0,0,0,0,20,20,20,20,20,0,0,0,0,4,0,0,0});
        next[5] = forge(31005, "Astral Vanguard cape", EquipmentType.CAPE, false, false, com.ruse.model.Skill.DEFENCE.ordinal(), 75, new double[]{0,0,0,0,0,25,25,25,25,25,0,0,0,0,3,0,0,0});
        next[6] = forge(31006, "Obsidian Warden helm", EquipmentType.FULL_HELMET, false, false, com.ruse.model.Skill.DEFENCE.ordinal(), 85, new double[]{0,0,0,0,0,48,48,48,48,48,0,0,0,0,7,0,0,0});
        next[7] = forge(31007, "Obsidian Warden platebody", EquipmentType.PLATEBODY, false, false, com.ruse.model.Skill.DEFENCE.ordinal(), 85, new double[]{0,0,0,0,0,110,110,110,110,110,0,0,0,0,14,0,0,0});
        next[8] = forge(31008, "Obsidian Warden platelegs", EquipmentType.LEGS, false, false, com.ruse.model.Skill.DEFENCE.ordinal(), 85, new double[]{0,0,0,0,0,85,85,85,85,85,0,0,0,0,11,0,0,0});
        next[9] = forge(31009, "Astral longsword", EquipmentType.WEAPON, true, false, com.ruse.model.Skill.ATTACK.ordinal(), 75, new double[]{85,125,40,0,0,0,0,0,0,0,0,0,0,0,120,0,0,0});
        next[10] = forge(31010, "Rift warhammer", EquipmentType.WEAPON, true, true, com.ruse.model.Skill.ATTACK.ordinal(), 85, new double[]{15,30,160,0,0,0,0,0,0,0,0,0,0,0,150,0,0,0});
        next[11] = forge(31011, "Stormglass staff", EquipmentType.WEAPON, true, true, com.ruse.model.Skill.MAGIC.ordinal(), 85, new double[]{0,0,0,145,0,20,0,0,35,0,0,0,0,0,0,0,0,16});
        for (ItemDefinition d : next) definitions[d.id] = d;
        System.out.println("Levincia: 12 staged Armory definitions registered.");
    }

    private static ItemDefinition forge(int id, String name, EquipmentType slot,
                                      boolean weapon, boolean twoHanded, int skill, int level,
                                      double[] bonus) {
        ItemDefinition d = new ItemDefinition();
        d.id=id; d.name=name; d.description="Original Levincia armory equipment.";
        d.equipmentType=slot; d.weapon=weapon; d.isTwoHanded=twoHanded;
        d.isEquitable=true; d.forgeItem=true; d.value=0; d.requirement[skill]=level;
        d.bonus=bonus; return d;
    }

    public boolean isEquitable;

    public static void dumpItems() {

        File file = new File("./data/def/itemstats.dat");
        if (file.exists())
            file.delete();

        GameServer.getLoader().getEngine().submit(() -> {
            try {
                FileWriter fw = new FileWriter("./data/def/itemstats.dat", true);
                if (fw != null) {
                    fw.write("[STATS]");
                    fw.write(System.lineSeparator());
                    fw.close();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        for (ItemDefinition def : definitions) {
            if (def == null || def.getBonus() == null)
                continue;

            boolean dump = false;
            for (double b : def.getBonus()) {
                if (b > 0) {
                    dump = true;
                    break;
                }
            }

            if (dump) {
                GameServer.getLoader().getEngine().submit(() -> {
                    try {
                        FileWriter fw = new FileWriter("./data/def/itemstats.dat", true);
                        String write = def.id + " ";
                        for (int i = 0; i < 10; i++) {
                            write += (int) def.getBonus()[i] + " ";
                        }
                        write += (int) def.getBonus()[14] + " ";
                        write += (int) def.getBonus()[15] + " ";
                        write += (int) def.getBonus()[16] + " ";
                        write += (int) def.getBonus()[17];

                        if (fw != null) {
                            fw.write(write);
                            fw.write(System.lineSeparator());
                            fw.close();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            }
        }
    }


    public static ItemDefinition[] getDefinitions() {
        return definitions;
    }

    /**
     * Gets the item definition correspondent to the id.
     *
     * @param id The id of the item to fetch definition for.
     * @return definitions[id].
     */
    public static ItemDefinition forId(int id) {
        return (id < 0 || id >= definitions.length || definitions[id] == null) ? new ItemDefinition() : definitions[id];
    }

    /**
     * Gets the max amount of items that will be loaded in Niobe.
     *
     * @return The maximum amount of item definitions loaded.
     */
    public static int getMaxAmountOfItems() {
        return MAX_AMOUNT_OF_ITEMS;
    }

    public static int getItemId(String itemName) {
        for (int i = 0; i < MAX_AMOUNT_OF_ITEMS; i++) {
            if (definitions[i] != null) {
                if (definitions[i].getName().equalsIgnoreCase(itemName)) {
                    return definitions[i].getId();
                }
            }
        }
        return -1;
    }

    /**
     * Gets the item's id.
     *
     * @return id.
     */
    public int getId() {
        return id;
    }

    /**
     * Gets the item's name.
     *
     * @return name.
     */
    public String getName() {
        return name;
    }

    /**
     * Gets the item's description.
     *
     * @return description.
     */
    public String getDescription() {
        return description;
    }

    /**
     * Checks if the item is stackable.
     *
     * @return stackable.
     */
    public boolean isStackable() {
        if (noted)
            return true;
        return stackable;
    }

    /**
     * Gets the item's shop value.
     *
     * @return value.
     */
    public int getValue() {
        return isNoted() ? ItemDefinition.forId(getId() - 1).value : value;
    }

    /**
     * Gets the item's equipment slot index.
     *
     * @return equipmentSlot.
     */
    public int getEquipmentSlot() {
        return equipmentType.slot;
    }

    /**
     * Checks if item is noted.
     *
     * @return noted.
     */
    public boolean isNoted() {
        return noted;
    }

    /**
     * Checks if item is two-handed
     */
    public boolean isTwoHanded() {
        return isTwoHanded;
    }

    public boolean isWeapon() {
        return weapon;
    }

    public EquipmentType getEquipmentType() {
        return equipmentType;
    }

    /**
     * Checks if item is full body.
     */
    public boolean isFullBody() {
        return equipmentType.equals(EquipmentType.PLATEBODY);
    }

    /**
     * Checks if item is full helm.
     */
    public boolean isFullHelm() {
        return equipmentType.equals(EquipmentType.FULL_HELMET);
    }
    public boolean isFullHelm1() {
        return equipmentType.equals(EquipmentType.FULL_HELMET1);
    }

    public double[] getBonus() {
        return bonus;
    }
    public int getDropratechance(){
        return dropratechance;
    }
    public int[] getRequirement() {
        return requirement;
    }

    @Override
    public String toString() {
        return "[ItemDefinition(" + id + ")] - Name: " + name + "; equipment slot: " + getEquipmentSlot() + "; value: "
                + value + "; stackable ? " + Boolean.toString(stackable) + "; noted ? " + Boolean.toString(noted)
                + "; 2h ? " + isTwoHanded;
    }

    public enum EquipmentType {
        HAT(Equipment.HEAD_SLOT), CAPE(Equipment.CAPE_SLOT), SHIELD(Equipment.SHIELD_SLOT),
        GLOVES(Equipment.HANDS_SLOT), BOOTS(Equipment.FEET_SLOT), AMULET(Equipment.AMULET_SLOT),
        RING(Equipment.RING_SLOT), ARROWS(Equipment.AMMUNITION_SLOT), FULL_MASK(Equipment.HEAD_SLOT),
        FULL_HELMET(Equipment.HEAD_SLOT), BODY(Equipment.BODY_SLOT), PLATEBODY(Equipment.BODY_SLOT),
        FULL_HELMET1(Equipment.HEAD_SLOT), LEGS(Equipment.LEG_SLOT), WEAPON(Equipment.WEAPON_SLOT),
        AURA(Equipment.AURA_SLOT), PET(Equipment.PET_SLOT), CHARM(Equipment.CHARM_SLOT)

        ;
        public static EquipmentType forSlot(int slot) {
            for (EquipmentType type : values()) {
                if (type.slot == slot)
                    return type;
            }
            return null;
        }

        @Getter
        private int slot;

        private EquipmentType(int slot) {
            this.slot = slot;
        }
    }
}