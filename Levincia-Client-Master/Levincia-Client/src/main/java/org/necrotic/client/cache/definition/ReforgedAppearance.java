package org.necrotic.client.cache.definition;

/** Exact, stable item identities; no renumbering or equipment/stat changes. */
final class ReforgedAppearance {
    private ReforgedAppearance() {}
    static String expectedName(int id) {
        switch (id) {
            case 1067: return "Starter legs";
            case 1115: return "Starter body";
            case 1153: return "Starter helm";
            case 4977: return "Ult. Ironman full helm";
            case 4989: return "Ult. Ironman platebody";
            case 4995: return "Ult. Ironman platelegs";
            case 16669: return "Ironman platelegs";
            case 16691: return "Ironman full helm";
            case 16879: return "Starter bow";
            case 16995: return "Starter staff";
            case 17239: return "Ironman platebody";
            case 18365: return "Starter sword";
            case 22573: return "Frostborn Helm";
            case 22574: return "Frostborn Platebody";
            case 22575: return "Frostborn Platelegs";
            case 22576: return "Frostborn Cape";
            case 22577: return "Frostborn Frostblade";
            case 22578: return "Frostborn Frost Bow";
            case 22579: return "Frostborn Frost Staff";
            case 22580: return "Frostborn Frost Shield";
            case 22581: return "Bloodforged Helm";
            case 22582: return "Bloodforged Platebody";
            case 22583: return "Bloodforged Platelegs";
            case 22584: return "Bloodforged Cape";
            case 22585: return "Bloodforged Bloodblade";
            case 22586: return "Bloodforged Blood Bow";
            case 22587: return "Bloodforged Blood Staff";
            case 22588: return "Bloodforged Blood Shield";
            case 22589: return "Toxic Helm";
            case 22590: return "Toxic Platebody";
            case 22591: return "Toxic Platelegs";
            case 22592: return "Toxic Cape";
            case 22593: return "Toxic Spear";
            case 22594: return "Toxic Venom Bow";
            case 22595: return "Toxic Staff";
            case 22596: return "Toxic Shield";
            case 22597: return "Storm Helm";
            case 22598: return "Storm Platebody";
            case 22599: return "Storm Platelegs";
            case 22600: return "Storm Cape";
            case 22601: return "Stormblade";
            case 22602: return "Storm Bow";
            case 22603: return "Storm Staff";
            case 22604: return "Storm Shield";
            case 22605: return "Levincia Void Scythe";
            case 22610: return "Infernal Helm";
            case 22611: return "Infernal Platebody";
            case 22612: return "Infernal Platelegs";
            case 22613: return "Infernal Cape";
            case 22614: return "Infernal Greatsword";
            case 22615: return "Infernal Bow";
            case 22616: return "Infernal Staff";
            case 22617: return "Infernal Shield";
            case 22618: return "Shadow Hood";
            case 22619: return "Shadow Robe Top";
            case 22620: return "Shadow Robe Bottom";
            case 22621: return "Shadow Cape";
            case 22622: return "Shadow Scythe";
            case 22623: return "Shadow Bow";
            case 22624: return "Shadow Staff";
            case 22625: return "Shadow Shield";
            case 22626: return "Dragon Helm";
            case 22627: return "Dragon Platebody";
            case 22628: return "Dragon Platelegs";
            case 22629: return "Dragon Cape";
            case 22630: return "Dragon Cleaver";
            case 22631: return "Dragon Bow";
            case 22632: return "Dragon Staff";
            case 22633: return "Dragon Shield";
            case 23377: return "Ironman boots";
            case 23378: return "Ultimate boots";
            case 23379: return "Ironman cape";
            case 23380: return "Ultimate cape";
            default: return null;
        }
    }
    static boolean allows(int id, String name) {
        if (id <= 0 || id == 7995 || id == 995 || name == null) return false;
        String expected = expectedName(id);
        return expected != null ? expected.equalsIgnoreCase(name) :
                name.startsWith("Aurora ") && id != 13700 && id != 13701 && id != 13702
                && !(id >= 23139 && id <= 23143);
    }
}
