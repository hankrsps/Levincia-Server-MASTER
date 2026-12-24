"""Compile and exercise the production StartScreen and StarterKitProfile with disposable test doubles.
No game connections, accounts, saves, or cache. Real definitions checked separately in CI.
"""
import subprocess,sys,tempfile,shutil,textwrap
from pathlib import Path
root=Path(sys.argv[1]) if len(sys.argv)>1 else Path(__file__).resolve().parents[2]
src=root/"Levincia-Server/src/main/java/com/ruse/world/entity/impl/player"
files={
"com/ruse/model/Item.java":'''package com.ruse.model; public class Item {
 private final int id,amount;
 public Item(int id,int amount){this.id=id;this.amount=amount;}
 public int getId(){return id;} public int getAmount(){return amount;}
}''',
"com/ruse/model/definitions/ItemDefinition.java":'''package com.ruse.model.definitions; import java.util.*;
public class ItemDefinition {
 public static final Map<Integer,ItemDefinition> defs=new HashMap<>();
 final int id,slot; final String name; final boolean stack,noted; public final boolean isEquitable;
 public ItemDefinition(int id,String name,int slot,boolean equip,boolean stack,boolean noted){this.id=id;this.name=name;this.slot=slot;this.isEquitable=equip;this.stack=stack;this.noted=noted;}
 public static ItemDefinition forId(int i){return defs.getOrDefault(i,new ItemDefinition(0,"None",3,false,false,false));}
 public static int getMaxAmountOfItems(){return 24000;}
 public int getId(){return id;} public String getName(){return name;} public boolean isStackable(){return stack;}
 public boolean isNoted(){return noted;} public EquipmentType getEquipmentType(){return new EquipmentType(slot);}
 public static class EquipmentType {final int slot;EquipmentType(int n){slot=n;}public int getSlot(){return slot;}}
}''',
"com/ruse/model/container/impl/Equipment.java":'''package com.ruse.model.container.impl;
public class Equipment {public static final int HEAD_SLOT=0,CAPE_SLOT=1,WEAPON_SLOT=3,BODY_SLOT=4,SHIELD_SLOT=5,LEG_SLOT=7,HANDS_SLOT=9,FEET_SLOT=10;}''',
"com/ruse/GameSettings.java":'''package com.ruse; public class GameSettings {public static final int HOME_CORDS=1,STARTER=2;}''',
"com/ruse/model/GameMode.java":'''package com.ruse.model; import com.ruse.world.entity.impl.player.Player;
public enum GameMode {NORMAL,ULTIMATE_IRONMAN,IRONMAN,VETERAN_MODE,GROUP_IRONMAN;
 public static void set(Player p,GameMode m,boolean d){if(!p.rejectMode)p.mode=m;}
}''',
"com/ruse/world/World.java":'''package com.ruse.world; public class World{public static void sendMessage(String s){}}''',
"com/ruse/world/content/PlayerPanel.java":'''package com.ruse.world.content;import com.ruse.world.entity.impl.player.Player;public class PlayerPanel{public static void refreshPanel(Player p){}}''',
"com/ruse/world/content/clan/ClanChatManager.java":'''package com.ruse.world.content.clan;import com.ruse.world.entity.impl.player.Player;public class ClanChatManager{public static void join(Player p,String s){}}''',
"com/ruse/world/entity/impl/player/Player.java":'''package com.ruse.world.entity.impl.player;
import java.util.*;import com.ruse.model.GameMode;
public class Player {
 public boolean fresh=true,claimed=false,rejectMode=false,locked=true,group=false;
 public GameMode mode=GameMode.NORMAL;
 public StartScreen.GameModes selectedGameMode;public final Inv inv=new Inv();public final Packets packets=new Packets();public int moved;
 public boolean newPlayer(){return fresh;}public boolean didReceiveStarter(){return claimed;}
 public void setReceivedStarter(boolean b){claimed=b;}public void setNewPlayer(boolean b){fresh=b;}
 public void setPlayerLocked(boolean b){locked=b;}public GameMode getGameMode(){return mode;}
 public String getUsername(){return "TestOnly";}public void moveTo(int pos){moved=pos;}
 public void setGroupIronmanLocked(boolean b){group=b;}public void sendMessage(String s){}
 public Inv getInventory(){return inv;}public Packets getPacketSender(){return packets;}
 public Appearance getAppearance(){return new Appearance();}public static class Appearance{void setCanChangeAppearance(boolean b){}}
 public static class Inv {
  public int free=28,grants;public final Map<Integer,Integer> amounts=new HashMap<>();
  public int getAmount(int id){return amounts.getOrDefault(id,0);}
  public int getFreeSlots(){return free;}public void add(int id,int n){amounts.merge(id,n,Integer::sum);grants++;}
 }
 public static class Packets {
  public final Map<Integer,Integer> preview=new HashMap<>();
  public void sendInterface(int i){}public void sendConfig(int a,int b){}public void sendString(int a,String b){}
  public void sendItemOnInterface(int slot,int id,int n){if(id>0)preview.merge(id,n,Integer::sum);}
  public void sendRights(){}public void sendNpcOnInterface(int a,int b,int c){}public void sendMessage(String s){}
 }
}''',
"com/ruse/world/entity/impl/player/StarterSmoke.java":'''package com.ruse.world.entity.impl.player;
import com.ruse.model.*;import com.ruse.model.definitions.ItemDefinition;import java.nio.file.*;import java.util.*;
public class StarterSmoke {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static void def(int id,String name,int slot,boolean equip,boolean stack,boolean noted){ItemDefinition.defs.put(id,new ItemDefinition(id,name,slot,equip,stack,noted));}
 public static void main(String[] args)throws Exception{
  for(int id:new int[]{1153,16691,4977,13700})def(id,"Old helm",0,true,false,false);
  def(23900,"Aurora Helm",0,true,false,false);def(23901,"Aurora Body",4,true,false,false);
  def(23902,"Aurora Helm",0,true,true,false);def(7995,"Aurora Protected",0,true,false,false);
  def(995,"Coins",3,false,true,false);def(17817,"Ammo",3,false,true,false);def(6199,"Box",3,false,true,false);def(290,"Reward",3,false,true,false);
  String scenario=args[0];Path p=Path.of("data/def/starter-kit.properties");Files.createDirectories(p.getParent());
  String base="enabled=true\\napproval=client-and-server-tested\\n";
  switch(scenario){
   case "valid": Files.writeString(p,base+"replace.1153=23900|Aurora Helm\\nreplace.16691=23900|Aurora Helm\\nreplace.4977=23900|Aurora Helm\\nreplace.13700=23900|Aurora Helm\\n");break;
   case "disabled": Files.writeString(p,"enabled=false\\nreplace.1153=23900|Aurora Helm");break;
   case "unapproved": Files.writeString(p,"enabled=true\\nreplace.1153=23900|Aurora Helm");break;
   case "wrongslot": Files.writeString(p,base+"replace.1153=23901|Aurora Body");break;
   case "stackable": Files.writeString(p,base+"replace.1153=23902|Aurora Helm");break;
   case "wrongname": Files.writeString(p,base+"replace.1153=23900|Aurora Wrong");break;
   case "undefined": Files.writeString(p,base+"replace.1153=23909|Aurora Missing");break;
   case "protected": Files.writeString(p,base+"replace.1153=7995|Aurora Protected");break;
   case "malformed": Files.writeString(p,base+"replace.1153=nope");break;
  }
  int expect=scenario.equals("valid")?23900:1153;
  Item[] a=StarterKitProfile.resolve(new Item[]{new Item(1153,1),new Item(995,50000000)});
  check(a[0].getId()==expect&&a[1].getAmount()==50000000,"profile fallback or currency preservation");
  Player capacity=new Player();capacity.inv.free=1;
  check(!StarterKitProfile.canFit(capacity,new Item[]{new Item(1153,2)}),"nonstackable overflow");
  check(StarterKitProfile.canFit(capacity,new Item[]{new Item(995,1),new Item(995,2)}),"stack merging");
  capacity.inv.amounts.put(995,Integer.MAX_VALUE-1);
  check(!StarterKitProfile.canFit(capacity,new Item[]{new Item(995,1)}),"stack overflow");
  if(scenario.equals("valid")){
   int modes=0;
   for(StartScreen.GameModes mode:StartScreen.GameModes.values()){
    Player player=new Player();player.selectedGameMode=mode;StartScreen.sendStartPackItems(player,mode);
    check(player.packets.preview.getOrDefault(23900,0)==1,"missing new helmet "+mode);
    check(StartScreen.handleButton(player,-12767),"confirm failed");
    check(player.claimed&&!player.fresh&&player.inv.amounts.equals(player.packets.preview),"grant or preview mismatch "+mode);
    check(player.inv.getAmount(995)==50000000,"currency changed");
    int grants=player.inv.grants;StartScreen.handleButton(player,-12767);
    check(player.inv.grants==grants,"duplicate starter claim");modes++;
   }
   check(modes==5,"missing game mode");
   Player full=new Player();full.selectedGameMode=StartScreen.GameModes.NORMAL;full.inv.free=0;
   StartScreen.handleButton(full,-12767);check(full.inv.grants==0&&!full.claimed&&full.fresh,"full inventory claim");
   Player rejected=new Player();rejected.selectedGameMode=StartScreen.GameModes.IRONMAN;rejected.rejectMode=true;
   StartScreen.handleButton(rejected,-12767);check(rejected.inv.grants==0&&!rejected.claimed,"rejected mode claim");
   Player returning=new Player();returning.fresh=false;returning.selectedGameMode=StartScreen.GameModes.NORMAL;
   StartScreen.handleButton(returning,-12767);check(returning.inv.grants==0,"returning player claim");
  }
  System.out.println("PASS starter profile "+scenario);
 }
}'''
}
with tempfile.TemporaryDirectory(prefix="levincia-starter-test-") as name:
 t=Path(name)
 for filename,content in files.items():
  f=t/filename;f.parent.mkdir(parents=True,exist_ok=True);f.write_text(content)
 for suffix in ("StarterKitProfile.java","StartScreen.java"):
  shutil.copy(src/suffix,t/"com/ruse/world/entity/impl/player"/suffix)
 cmd=["javac","--release","11"] if shutil.which("javac") else ["java","-m","jdk.compiler/com.sun.tools.javac.Main"]
 subprocess.run(cmd+["-d",str(t/"classes")]+[str(f) for f in t.rglob("*.java")],check=True)
 for scenario in ("absent","disabled","unapproved","wrongslot","wrongname","stackable","undefined","protected","malformed","valid"):
  wd=t/scenario;wd.mkdir()
  subprocess.run(["java","-cp",str(t/"classes"),"com.ruse.world.entity.impl.player.StarterSmoke",scenario],cwd=wd,check=True)
