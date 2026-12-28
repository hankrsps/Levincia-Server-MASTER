package org.necrotic.client.cache.definition;
public class ReforgedAppearanceSmokeTest {
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Reforged identity mismatch");
    }
    public static void main(String[] args) {
        check(ReforgedAppearance.allows(1153, "Starter helm"));
        check(ReforgedAppearance.allows(22626, "Dragon Helm"));
        check(ReforgedAppearance.allows(22605, "Levincia Void Scythe"));
        check(!ReforgedAppearance.allows(1153, "Aurora Other"));
        check(!ReforgedAppearance.allows(22626, "Unrelated"));
        check(!ReforgedAppearance.allows(7995, "Aurora Owner Cape"));
        check(!ReforgedAppearance.allows(995, "Aurora Coins"));
        check(!ReforgedAppearance.allows(13700, "Aurora Group"));
        check(!ReforgedAppearance.allows(23139, "Aurora Ruthless"));
        check(!ReforgedAppearance.allows(1, null));
        check(!ReforgedAppearance.allows(123, "Unrelated"));
        check(ReforgedAppearance.allows(23900, "Aurora Helm"));
        System.out.println("Reforged identity gate passed.");
    }
}
