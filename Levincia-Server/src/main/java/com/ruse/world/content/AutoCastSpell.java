package com.ruse.world.content;

import com.ruse.model.container.impl.Equipment;
import com.ruse.world.content.combat.magic.CombatSpells;
import com.ruse.world.entity.impl.player.Player;

public enum AutoCastSpell {
    SELENE(22930, CombatSpells.LUNAR_CRESCENT),

    BLASTER(17017, CombatSpells.BATTLESTAFF),
    EVIL_STAFF(5096, CombatSpells.DARKSTAFF),
    STARTER1(13641, CombatSpells.AVERNICBLAST),
    CHILLING(14377, CombatSpells.SORCEBLAST),
    FESTIVE_STAFF(14924, CombatSpells.ICEYBLAST),
    SHETANI(5095, CombatSpells.SHETANISTAFF),
    VIXIE(6936, CombatSpells.VIXIESTAFF),
    PURP(8809, CombatSpells.PURPSTAFF),
    GIANT(17600, CombatSpells.GIANTSTAFF),
    MOON(7640, CombatSpells.MOONSTAFF),
    LMOONSTAFF(18629, CombatSpells.LMOONSTAFF),
    MAX(8089, CombatSpells.MAXSTAFF),
    GMSTAFF(8412, CombatSpells.GMSTAFF),
    SANGUINE(23786, CombatSpells.GMSTAFFsang),
    BUU(16249, CombatSpells.BUUSTAFF),
    ARR0(22092, CombatSpells.ARROWSTAFF),
    ARR01(3739, CombatSpells.ARROWSTAFF),
    FLAME(17712, CombatSpells.FLAMETHROWER),
    ASTRO(17704, CombatSpells.ASTROGUN),
    FIREG(13640, CombatSpells.FIREG),
    FROZEN(19331, CombatSpells.FROZEN),
    batt(18356, CombatSpells.BATTLESTAFF),
    STARTER(16995, CombatSpells.BEGINNER),
    FESTIVE(14924, CombatSpells.BEGINNER),
    ARTS(22092, CombatSpells.BEGINNER),
    GANO(8809, CombatSpells.BEGINNER),
    MOONLIGHT(18629, CombatSpells.MEDIUM),
    VINDICTA(17600, CombatSpells.MEDIUM),
    RUTHLESS(23145, CombatSpells.MEDIUM),
    LEGENDS(17011, CombatSpells.SANGSTAFF2),
    LIGHT(17013, CombatSpells.SANGGSTAFF),
    DARK(22114, CombatSpells.SANGGSTAFF),
    BLOOD(23227, CombatSpells.SANGGSTAFF),
    DIYOS(15874, CombatSpells.DIYOS),
    NEPHILIM(23062, CombatSpells.NEPHILIM),
    NEPHILIMU(23364, CombatSpells.NEPHILIMU),
    TUMEKENS_SHADOW(18485, CombatSpells.TUMEKEN),
    TUMEKENS_SHADOWU(18487, CombatSpells.TUMEKEN),
    NECROMANCER(23302, CombatSpells.NECROMANCER),
    PUMPKIN(22375, CombatSpells.PUMPKIN),
    MAGICIAN_STAFF(3745, CombatSpells.MEDIUM),
    MAGIC(23026,CombatSpells.MEDIUM)
    ;

    private int itemId;
    private CombatSpells spell;

    AutoCastSpell(int itemId, CombatSpells spell) {
        this.itemId = itemId;
        this.spell = spell;
    }

    public static CombatSpells getAutoCastSpell(Player player) {
        var weapon=player.getEquipment().get(Equipment.WEAPON_SLOT);
        if (weapon==null || weapon.getId()<=0) return null;
        if (weapon.getId() == 18629) {
            return CombatSpells.MEDIUM;
        }
        for (AutoCastSpell d : AutoCastSpell.values()) {
            if (weapon.getId() == d.getItemId()) {
                return d.getSpell();
            }
        }
        var def=weapon.getDefinition();
        if (def==null || !def.isWeapon() || def.getName()==null) return null;
        String name=def.getName().toLowerCase(java.util.Locale.ROOT);
        if (!name.contains("staff")) return null;
        if (name.contains("lava") || name.contains("steam")) return CombatSpells.MAGMA_PULSE;
        if (name.contains("mud") || name.contains("ice")) return CombatSpells.GLACIAL_PULSE;
        if (name.contains("fire") || name.contains("zamorak")) return CombatSpells.CINDER_DART;
        if (name.contains("water") || name.contains("saradomin")) return CombatSpells.TIDAL_DART;
        if (name.contains("earth") || name.contains("guthix")) return CombatSpells.STONE_DART;
        if (name.contains("air") || name.contains("armadyl")) return CombatSpells.GALE_DART;
        if (name.contains("ancient") || name.contains("ahrim") || name.contains("zuriel")
                || name.contains("lunar") || name.contains("light")) return CombatSpells.ECLIPSE_PULSE;
        return CombatSpells.ARCANE_PULSE;
    }


    public static AutoCastSpell getAutoCast(Player player) {
        for (AutoCastSpell d : AutoCastSpell.values()) {
            if (player.getEquipment().get(Equipment.WEAPON_SLOT).getId() == d.getItemId()) {
                return d;
            }
        }
        return null;
    }

    public int getItemId() {
        return itemId;
    }

    public CombatSpells getSpell() {
        return spell;
    }

}
