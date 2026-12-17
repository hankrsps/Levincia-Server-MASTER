"""Compile the real service with minimal stand-ins for the existing server APIs.
This is not a replacement for a full server build or a live integration test."""
from pathlib import Path
import tempfile,subprocess
root=Path(__file__).resolve().parents[1]
stubs={
'com/ruse/model/Position.java': '''package com.ruse.model; public class Position { public int z; public Position(int z){this.z=z;} public int getZ(){return z;} }''',
'com/ruse/model/definitions/NpcDefinition.java': '''package com.ruse.model.definitions; public class NpcDefinition { public static NpcDefinition forId(int id){return new NpcDefinition();} public boolean isAttackable(){return true;} public int getHitpoints(){return 100;} public int getRespawnTime(){return 10;} public int getCombatLevel(){return 10;} public int getMaxHit(){return 3;} public String getName(){return "Test target";} }''',
'com/ruse/world/entity/impl/player/Player.java': '''package com.ruse.world.entity.impl.player; import com.ruse.world.content.expeditions.ExpeditionState; import java.util.*; public class Player { public int aonBoxItem,saved; public boolean bot,registered=true; private final ExpeditionState state=new ExpeditionState(); private final Points points=new Points(); private final List<String> messages=new ArrayList<>(); public boolean isBot(){return bot;} public boolean isRegistered(){return registered;} public void sendMessage(String s){messages.add(s);} public boolean contains(String s){return messages.stream().anyMatch(m->m.contains(s));} public ExpeditionState getExpedition(){return state;} public void save(){saved++;} public Points getPointsHandler(){return points;} public boolean[] getZonesComplete(){return new boolean[]{false};} public int[] getProgressionZones(){return new int[]{4};} public static class Points{int p; public int getBossPoints(){return p;} public void incrementBossPoints(int n){p+=n;}} }''',
'com/ruse/world/entity/impl/mini/MiniPlayer.java': '''package com.ruse.world.entity.impl.mini; public class MiniPlayer extends com.ruse.world.entity.impl.player.Player{}''',
'com/ruse/world/entity/impl/npc/NPCSpawn.java': '''package com.ruse.world.entity.impl.npc; import com.ruse.model.Position; public class NPCSpawn { public int npcId; public Position position; public NPCSpawn(int i,int z){npcId=i;position=new Position(z);} }''',
'com/ruse/world/entity/impl/npc/NPC.java': '''package com.ruse.world.entity.impl.npc; import com.ruse.model.Position; import java.util.*; public class NPC { public static List<NPCSpawn> spawns=new ArrayList<>(); public boolean world=true,summon,event; public Object owner; public Position position=new Position(0); public int id; public NPC(int id){this.id=id;} public boolean isExpeditionWorldSpawn(){return world;} public boolean isSummoningNpc(){return summon;} public boolean isEventBoss(){return event;} public Object getSpawnedFor(){return owner;} public Position getDefaultPosition(){return position;} public int getId(){return id;} }''',
'com/ruse/world/content/KillsTracker.java': '''package com.ruse.world.content; import com.ruse.world.entity.impl.player.Player; public class KillsTracker{public static int getTotalKillsForNpc(int id,Player p){return 0;}}''',
'com/ruse/world/content/progressionzone/ZoneData.java': '''package com.ruse.world.content.progressionzone; public class ZoneData{public enum Monsters{START;public String getName(){return "Starter";} public int getAmountToKill(){return 10;}}}''',
}
with tempfile.TemporaryDirectory() as d:
    tmp=Path(d); paths=[]
    for name,source in stubs.items():
        p=tmp/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(source);paths.append(str(p))
    paths += [str(p) for p in (root/'src/main/java/com/ruse/world/content/expeditions').glob('*.java')]
    paths += [str(root/'tests/ExpeditionServiceTest.java'),str(root/'tests/ExpeditionStateTest.java')]
    subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-source','11','-target','11','-d',d,*paths], check=True)
    subprocess.run(['java','-cp',d,'ExpeditionStateTest'],check=True)
    subprocess.run(['java','-cp',d,'ExpeditionServiceTest'],check=True)
    subprocess.run(['java','-Dlevincia.expeditions.enabled=false','-cp',d,'ExpeditionServiceTest','disabled'],check=True)
