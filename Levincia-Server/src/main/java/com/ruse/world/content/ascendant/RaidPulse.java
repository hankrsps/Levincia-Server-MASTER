package com.ruse.world.content.ascendant;

import com.ruse.model.CombatIcon;
import com.ruse.model.Hit;
import com.ruse.model.Hitmask;
import com.ruse.model.Locations.Location;
import com.ruse.model.Position;
import com.ruse.model.Skill;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Instance-local telegraphed hazards, no new NPC/graphic IDs or reward changes. */
public final class RaidPulse {
    private final RaidPulseState state = new RaidPulseState();
    private final Map<Player,Position> marks = new IdentityHashMap<>();
    public void tick(NPC boss, List<Player> party, Location location, int height) {
        if (!Boolean.getBoolean("levincia.raidHazards") || boss == null || !boss.isRegistered()
                || boss.isDying() || boss.getConstitution() <= 0 || boss.getPosition().getZ() != height) {
            marks.clear(); return;
        }
        switch (state.tick(boss.getConstitution(),boss.getDefaultConstitution())) {
            case WARN:
                marks.clear();
                for (Player p : party) if (eligible(p,location,height) && p.getPosition().isWithinDistance(boss.getPosition(),22)) {
                    marks.put(p,p.getPosition().copy());
                    p.sendMessage("@red@Phase " + state.phase() + ": energy builds beneath you! Move at least "
                            + (state.radius()+1) + " tiles away within four ticks.");
                }
                break;
            case RESOLVE:
                for (Map.Entry<Player,Position> entry : marks.entrySet()) {
                    Player p=entry.getKey();
                    if (!party.contains(p) || !eligible(p,location,height)) continue;
                    if (p.getPosition().isWithinDistance(entry.getValue(),state.radius())) {
                        int hit=state.damage(p.getConstitution(),p.getSkillManager().getMaxLevel(Skill.CONSTITUTION));
                        if (hit>0) p.dealDamage(new Hit(hit,Hitmask.RED,CombatIcon.MAGIC));
                        p.sendMessage("@red@The marked ground erupted.");
                    } else p.sendMessage("@gre@You evaded the energy eruption.");
                }
                marks.clear(); break;
            default: break;
        }
    }
    private static boolean eligible(Player p,Location loc,int height) {
        return p!=null && p.isRegistered() && !p.isDying() && p.getConstitution()>0
                && p.getLocation()==loc && p.getPosition().getZ()==height;
    }
}
