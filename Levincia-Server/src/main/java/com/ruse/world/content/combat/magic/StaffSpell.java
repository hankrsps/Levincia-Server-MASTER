package com.ruse.world.content.combat.magic;

import com.ruse.model.*;
import com.ruse.world.content.AutoCastSpell;
import com.ruse.world.entity.impl.Character;
import com.ruse.world.entity.impl.player.Player;
import java.util.Optional;

/** Equipment-bound attacks have no spellbook button or inventory cost. */
final class StaffSpell extends CombatNormalSpell {
    private final int id, projectile, impact, hit;

    StaffSpell(int id, int projectile, int impact, int hit) {
        this.id=id;
        this.projectile=projectile;
        this.impact=impact;
        this.hit=hit;
    }

    @Override public boolean canCast(Player player, boolean delete) {
        var equipped=AutoCastSpell.getAutoCastSpell(player);
        return equipped!=null && equipped.getSpell()==this && super.canCast(player,delete);
    }
    @Override public int spellId(){return id;}
    @Override public int maximumHit(){return hit;}
    @Override public int levelRequired(){return 1;}
    @Override public int baseExperience(){return 0;}
    @Override public Optional<Item[]> itemsRequired(Player player){return Optional.empty();}
    @Override public Optional<Item[]> equipmentRequired(Player player){return Optional.empty();}
    @Override public Optional<Animation> castAnimation(){return Optional.of(new Animation(1979));}
    @Override public Optional<Graphic> startGraphic(){return Optional.empty();}
    @Override public Optional<Graphic> endGraphic(){return Optional.of(new Graphic(impact,GraphicHeight.MIDDLE));}
    @Override public Optional<Projectile> castProjectile(Character caster,Character target){
        return Optional.of(new Projectile(caster,target,projectile,44,3,43,31,0));
    }
}
