package com.ruse.world.content.raids.meridian;

import com.ruse.GameSettings;
import com.ruse.engine.task.Task;
import com.ruse.engine.task.TaskManager;
import com.ruse.model.Position;
import com.ruse.model.Skill;
import com.ruse.world.World;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;
import com.ruse.world.instance.DestroyMode;
import com.ruse.world.instance.MapInstance;
import com.ruse.world.region.RegionManager;
import com.ruse.world.region.dynamic.DynamicMap;
import java.util.List;
import com.ruse.model.Graphic;
import com.ruse.world.content.progressionzone.ProgressionZone;
import com.ruse.world.content.progressionzone.ZoneData;

/** Solo contracts, compass relay and alternating safe sides. */
public final class RiftTrials extends MapInstance {
    private static final int SIGIL = 22634;
    private static final List<String> MODES = List.of("ash", "briar", "hollow", "relay", "tides");
    private static final String[] NAMES = {"Cinder Court", "Thorn Maze", "Hollow Keep", "Compass Run", "Split Tide",
        "Dew Orchard","Lantern Row","Slate Quarry","Reed Crossing","Glass Garden","First Light",
        "Salt Flats","Coal Steps","Night Library","Prism Hunt","Sunken Cathedral",
        "Mosslight Fen","Copper Fault","Amber Expanse","Brine Grotto","Roost of Echoes","Starless Rift","Astral Vault","Veil Gate"};
    private static final int RELIC = 22639;
    private static final int[][] SPAWNS = {{0,3},{-3,0},{3,0}};
    private static final int[][] STEPS = {{0,1},{1,0},{0,-1},{-1,0},{1,0},{0,1}};
    private static final String[] DIRECTIONS = {"north","east","south","west","east","north"};
    private final int mode;
    private DynamicMap map;
    private int x, y, ticks, score, target;
    private final java.util.List<NPC> guardians = new java.util.ArrayList<>();
    private int remaining;
    private int wave, intermission, lastFruit = -20;

    static void grant(Player p, int id, int count) {
        if (p.getInventory().getFreeSlots() > 0 || (p.getInventory().contains(id) && com.ruse.model.definitions.ItemDefinition.forId(id).isStackable()))
            p.getInventory().add(id,count);
        else p.depositItemBank(new com.ruse.model.Item(id,count));
    }

    private static final List<String> PARTS = List.of("helm","cuirass","greaves","mantle");
    private static final String[] SETS = {"Dewcap","Lamplight","Slateback","Reedveil","Glasswing","Dawnwatch","Saltbound","Emberhorn","Nightfall","Prismatic","Ashbound","Briar","Hollow","Belltower","Undertow","Eclipsed","Wayfinder","Whitecap"};
    private static final int[] SOURCES = {5,6,7,8,9,10,11,12,13,14,0,1,2,15,15,15,3,4};

    private static void gearDrop(Player p, int set) {
        java.util.concurrent.ThreadLocalRandom random = java.util.concurrent.ThreadLocalRandom.current();
        if (set < 13 && random.nextInt(8) != 0) return;
        int part = random.nextInt(4);
        grant(p,22700 + set*4 + part,1);
        p.sendMessage("Gear drop: " + SETS[set] + " " + PARTS.get(part) + ". Set " + (set+1) + " at ::forge.");
    }

    private static void forge(Player p, String[] args) {
        if (args.length < 2 || !args[1].matches("([1-9]|1[0-8])")) {
            p.sendMessage("::forge <set> <helm|cuirass|greaves|mantle>  Example: ::forge 1 helm");
            for (int i=0; i<SETS.length; i+=3)
                p.sendMessage((i+1)+" "+SETS[i]+" | "+(i+2)+" "+SETS[i+1]+" | "+(i+3)+" "+SETS[i+2]);
            return;
        }
        int set = Integer.parseInt(args[1])-1;
        boolean starter = set < 6;
        if (starter && !p.getZonesComplete()[set]) {
            p.sendMessage("Complete this starter phase before forging its equipment.");
            return;
        }
        int currency = starter ? SIGIL : RELIC + SOURCES[set];
        int cost = starter ? 3 : set >= 13 && set <= 15 ? 9 : 4;
        int part = args.length > 2 ? PARTS.indexOf(args[2]) : -1;
        if (part < 0 || p.getInventory().getAmount(currency) < cost) {
            p.sendMessage(SETS[set]+" costs "+cost+(starter ? " Rift sigils" : " relics from "+NAMES[SOURCES[set]])+" per piece.");
            p.sendMessage("Choose helm, cuirass, greaves or mantle. Example: ::forge "+(set+1)+" helm");
            return;
        }
        if (p.getInventory().getFreeSlots() == 0) {
            p.sendMessage("Free one inventory slot for the equipment.");
            return;
        }
        p.getInventory().delete(currency,cost);
        grant(p,22700 + set*4 + part,1);
        p.sendMessage("Forged "+SETS[set]+" "+PARTS.get(part)+".");
    }
    private static boolean active(Player p, int item) {
        return p.getTrialAura() == item && p.getInventory().contains(item);
    }

    private static int journey(Player p, String command) {
        switch (command) {
            case "starterzone": case "starter": case "train": case "training": case "start":
                if (!p.getZonesComplete()[5]) return 5 + ProgressionZone.getCurrentZone(p).ordinal();
                return 11 + Math.min(2,p.getRoadStage());
            case "road":
                return p.getZonesComplete()[5] ? 11 + Math.min(2,p.getRoadStage()) : -2;
            case "prism": return 14;
            case "cathedral": return p.getRoadStage() == 3 ? 15 : -2;
            default: return -1;
        }
    }

    private RiftTrials(int mode) {
        super(DestroyMode.AUTO_ON_EMPTY);
        this.mode = mode;
    }

    public static boolean command(Player p, String[] args) {
        if (args.length == 0) return false;
        if (EclipseRewards.command(p,args) || EclipseBoss.command(p,args)) return true;
        String cmd = args[0];
        if (MoonCourt.command(p,args)) return true;
        if ("armory".equals(cmd)) {
            p.sendMessage("Nightveil armor and scythe: ::cathedral (1 in 4) or ::wilds 6 (1 in 3).");
            p.sendMessage("Selene robes & staff: ::prism | Briarwind & shortbow: ::rift relay or tides");
            p.sendMessage("Ironwake & sword: ::cathedral | All styles: ::wilds, Eclipse bosses and Meridian.");
            p.sendMessage("Bows generate arrows. Staff attacks cost no runes. Selene casts Lunar Crescent.");
            return true;
        }
        String action = args.length > 1 ? args[1] : "";
        if (Starbinding.command(p,cmd,action)) return true;
        if ("fruit".equals(cmd)) {
            if (p.getMapInstance() instanceof RiftTrials && !p.isDying() && p.getConstitution()>0) {
                RiftTrials trial = (RiftTrials)p.getMapInstance();
                if (trial.ticks - trial.lastFruit >= 10 && p.getInventory().contains(22635)
                        && p.getConstitution() < p.getSkillManager().getMaxLevel(Skill.CONSTITUTION)) {
                    trial.lastFruit = trial.ticks;
                    p.getInventory().delete(22635,1);
                    p.heal(50);
                    return true;
                }
            }
            p.sendMessage("Use Dawn fruit when hurt in a trial, once per six seconds.");
            return true;
        }
        if ("veildrops".equals(cmd) || "trialdrops".equals(cmd)) {
            p.sendMessage("Starter, road, Slayer and Prism: matching gear 1/8 per kill. Cathedral keepers: guaranteed.");
            p.sendMessage("Vault guards and Wilds creatures: 1/10 sigil. Vault and Wilds clears: guaranteed rotating gear.");
            p.sendMessage("Eclipse: qualifying kills earn gear and a box. Platinum: bonus Starfall piece 1/20.");
            p.sendMessage("Veil bosses guarantee 1, 2 and 3 sigils plus 12 for the final clear.");
            p.sendMessage("Veil Gate: 1/5 Chainbound, 1/4 Red Vow, 1/3 Sable. One random piece per success.");
            p.sendMessage("Prysm: 1/12 Dayglass. Dark Prysm: 1/8 Nightglass. Each set has four pieces.");
            return true;
        }
        int route = List.of("veil","shadowgate","sololeveling").contains(cmd) ? 23 : List.of("vault","pest","pc","pestcontrol").contains(cmd) ? 22 : journey(p,cmd);
        if ("wilds".equals(cmd)) {
            if (!action.matches("[1-6]")) {
                p.sendMessage("::wilds 1 to ::wilds 6. Complete First Light to enter, then clear each hunt in order.");
                for (int i=0;i<6;i++) p.sendMessage((i+1)+" "+NAMES[16+i]+" - clears: "+p.getWildClears()[i]);
                return true;
            }
            int tier=Integer.parseInt(action)-1;
            if (!p.getZonesComplete()[5] || (tier>0 && p.getWildClears()[tier-1]==0)) {
                p.sendMessage(tier==0 || !p.getZonesComplete()[5] ? "Finish ::starterzone first." : "Clear ::wilds "+tier+" first.");
                return true;
            }
            route=16+tier;
        }
        if (route == -1 && !List.of("rift","aura","crown","relics","forge").contains(cmd)) return false;
        if (route == -2) {
            p.sendMessage("Finish ::starterzone, then all three ::road zones to unlock ::cathedral.");
            return true;
        }
        if (p.getMapInstance() instanceof RiftTrials) {
            if ("rift".equals(cmd) && "leave".equals(action)) p.getMapInstance().remove(p, true);
            else p.sendMessage("Use ::rift leave to forfeit.");
            return true;
        }
        if (!(route==22 ? MeridianRaid.vaultEntry(p) : MeridianRaid.atHome(p))) {
            p.sendMessage("Start at home, out of combat, without companions.");
            return true;
        }
        if (route >= 5 && route <= 10) {
            int phase = route-5;
            int goal = ZoneData.Monsters.values()[phase].getAmountToKill();
            if (!p.getZonesComplete()[phase] && p.getProgressionZones()[phase] >= goal) {
                ProgressionZone.handleReward(p);
                p.getZonesComplete()[phase] = true;
                p.sendMessage("Pending reward claimed. Continue with " + (phase==5 ? "::road." : "::starterzone."));
                return true;
            }
        }
        if ("forge".equals(cmd)) { forge(p,args); return true; }
        if ("relics".equals(cmd)) {
            int points = 0;
            for (int id=RELIC; id<RELIC+16; id++) {
                int sets = p.getInventory().getAmount(id)/5;
                if (sets == 0) continue;
                p.getInventory().delete(id,sets*5);
                points += sets * (id == RELIC+15 ? 5 : 1);
            }
            if (points > 0) p.getPointsHandler().setSlayerPoints(points,true);
            p.sendMessage("Five matching relics per set. Slayer points earned: " + points);
            return true;
        }
        if ("aura".equals(cmd)) {
            int item = "spring".equals(action) ? 22636 : "scholar".equals(action) ? 22637 : 0;
            if ("off".equals(action) || (item != 0 && p.getInventory().contains(item))) {
                p.setTrialAura(item);
                p.sendMessage("Trial aura: " + action + ". Keep the aura in your inventory.");
            } else p.sendMessage("Win ::prism, then use ::aura spring (healing), scholar (+25% XP) or off.");
            return true;
        }
        if ("crown".equals(cmd)) {
            if (p.getInventory().getAmount(22638) >= 3) {
                p.getInventory().delete(22638,3);
                p.getPointsHandler().setSlayerPoints(25,true);
                p.sendMessage("Crown shards exchanged for 25 Slayer points.");
            } else p.sendMessage("Bring three Sunken crown shards from ::cathedral.");
            return true;
        }
        if ("rift".equals(cmd) && "redeem".equals(action)) {
            if (p.getInventory().getAmount(SIGIL) >= 10) {
                p.getInventory().delete(SIGIL, 10);
                p.getPointsHandler().setSlayerPoints(5, true);
                p.sendMessage("Ten Rift sigils exchanged for 5 Slayer points.");
            } else p.sendMessage("Bring ten Rift sigils.");
            return true;
        }
        int mode = route >= 0 ? route : MODES.indexOf(action);
        if (mode < 0) {
            p.sendMessage("Journey: ::starterzone > ::road > ::cathedral | Aura hunt: ::prism");
            p.sendMessage("Slayer contracts: ::rift ash | ::rift briar | ::rift hollow");
            p.sendMessage("Games: ::rift relay | ::rift tides | Trade: ::rift redeem");
            return true;
        }
        if (p.getInventory().getFreeSlots() == 0 && !p.getInventory().contains(SIGIL)) {
            p.sendMessage("Free a slot for Rift sigils.");
            return true;
        }
        RiftTrials trial = new RiftTrials(mode);
        try {
            if (mode >= 5 && mode <= 10) {
                int phase = mode-5;
                trial.remaining = Math.max(1, ZoneData.Monsters.values()[phase].getAmountToKill()
                        - p.getProgressionZones()[phase]);
            }
            if (mode >= 11 && mode <= 13)
                trial.remaining = roadGoal(mode) - Math.min(roadGoal(mode)-1,p.getRoadKills());
            trial.initialise();
            p.getCombatBuilder().reset(true);
            p.getSkillManager().stopSkilling();
            p.getPacketSender().sendInterfaceRemoval();
            trial.add(p);
            p.sendMessage("Use ::relics at home to exchange sets of five matching drops.");
            p.sendMessage(NAMES[mode] + " - ::rift leave to forfeit.");
            trial.begin(p);
        } catch (RuntimeException e) {
            e.printStackTrace();
            if (trial.getPlayers().contains(p)) trial.remove(p, true);
            else if (trial.map != null) trial.destroy();
            p.sendMessage("Unable to open the Rift.");
        }
        return true;
    }

    @Override public DynamicMap getMap() { return map; }
    @Override public boolean canTeleport(Player p, Position pos) { return mode>=5 && mode<=13 || pos.sameAs(GameSettings.DEFAULT_POSITION); }
    @Override public Position getTeleportPosition(Player p) { return toPosition(x,y); }

    @Override public void createMap() {
        map = DynamicMap.find(1,1);
        if (map == null || map.getRegion(0) == null) {
            map = null;
            throw new IllegalStateException("No available region");
        }
        int region = mode==23 ? 28036 : mode==22 ? 28035 : 28010+mode+(mode>=16?4:0);
        int cx = (region >> 8)*8, cy = (region & 255)*8;
        if (RegionManager.getRegion(region) == null || !RegionManager.isBlocked(0,cx*8+1,cy*8+1))
            throw new IllegalStateException("Missing trial region " + region);
        for (int i=0; i<8; i++) for (int j=0; j<8; j++)
            map.copy(0,cx+i,cy+j,0,i,j,0);
        map.apply();
        x = y = 32;
        if (!clear()) throw new IllegalStateException("Blocked trial field");
    }

    private boolean clear() {
        for (int i=-3; i<=3; i++) for (int j=-3; j<=3; j++)
            if (!RegionManager.isTileEmpty(toPosition(x+i,y+j))) return false;
        return true;
    }

    @Override public boolean isMultiArea(com.ruse.world.entity.impl.Character character) { return true; }

    static int roadGoal(int mode) { return 175+(mode-11)*25; }

    // Pick a spread of reachable tiles near the arena centre. No stacked spawns.
    public boolean validWalk(Position from, Position to) {
        if (!isWithin(from) || !isWithin(to) || from.getZ()!=to.getZ()) return false;
        int px=from.getX(), py=from.getY();
        while (px!=to.getX() || py!=to.getY()) {
            int dx=Integer.compare(to.getX(),px), dy=Integer.compare(to.getY(),py);
            if (!RegionManager.canWalk(from.getZ(),px,py,dx,dy,1)) return false;
            px+=dx;
            py+=dy;
        }
        return true;
    }

    private List<int[]> formation(int count) {
        List<int[]> cells = new java.util.ArrayList<>();
        for (int i=-6;i<=6;i+=2) for (int j=-6;j<=6;j+=2) {
            if (Math.max(Math.abs(i),Math.abs(j))<=2 || (Math.abs(i)==6 && Math.abs(j)==6)) continue;
            cells.add(new int[]{i,j});
        }
        if (mode>=5 && mode<=10) {
            for (int i=-16;i<=16;i+=2) for (int j=-16;j<=16;j+=2) {
                if (Math.max(Math.abs(i),Math.abs(j))<=6 || i==0 || j==0) continue;
                if (validWalk(toPosition(x,y),toPosition(x+i,y+j))) cells.add(new int[]{i,j});
            }
        }
        java.util.Collections.shuffle(cells);
        return cells.subList(0,count);
    }

    @Override public void createNpcs() {
        if (mode == 3 || mode == 4) return;
        int count = mode < 3 ? 25 : mode < 14 ? Math.min(25,remaining) : mode == 14 ? 2 : 3;
        if (mode==23) count=1; else if (mode==22) count=6+wave*4; else if (mode>=16) count = wave==0 ? 25 : 1;
        List<int[]> cells = (mode==14 || mode==15 || count==1) ? java.util.Arrays.asList(SPAWNS) : formation(count);
        for (int slot=0; slot<count; slot++) {
            int id = mode < 3 ? 14490+mode : mode == 15 ? (slot == 0 ? 14493+wave : 14480+wave) : 14480+mode-5;
            if(mode==23) id=14452+wave;
            else if (mode==22) id=14490+wave;
            else if (mode>=16) id=14440+mode-16+(wave==0?0:6);
            NPC npc = new NPC(id,toPosition(x+cells.get(slot)[0],y+cells.get(slot)[1]),false) {
                @Override public void appendDeath() {
                    if (isDying()) return;
                    setDying(true);
                    getCombatBuilder().reset(true);
                    getMovementQueue().setLockMovement(true).reset();
                }
            };
            if (mode==15 && slot==0) {
                int hp=(int)Math.min(Integer.MAX_VALUE, (long)npc.getDefaultConstitution()*(2+wave));
                npc.setDefaultConstitution(hp);
                npc.setConstitution(hp);
            }
            npc.setAggressive(mode==22 || mode==23);
            guardians.add(npc);
            addNpc(npc);
        }
    }

    private void begin(Player p) {
        if(mode==23) p.sendMessage("Veil Gate: defeat each guardian. Move three tiles when marked. Use ::veildrops.");
        else if(mode==22) p.sendMessage("Astral Vault: survive three assaults. Move away from marked tiles!");
        else if (mode>=16) p.sendMessage("Defeat 25 creatures, then evade the boss pulse. Four wins earn the entire set.");
        else if (mode < 3) p.sendMessage("Slay all 25 guardians to earn Slayer XP and sigils.");
        else if (mode >= 5 && mode <= 10) p.sendMessage("Clear each group. Use ::fruit to heal. Progress saves after every kill.");
        else if (mode == 15) p.sendMessage("Clear each chamber to open the next. Evade the fractures.");
        else if (mode == 14) p.sendMessage("Defeat the Prism Eater twice. Dodge each pulse by moving at least two tiles.");
        else if (mode >= 11) p.sendMessage(remaining+" kills left. Each wave has up to 25 guardians.");
        else if (mode == 3) p.sendMessage("Cross six lines in 30 seconds. Move four tiles north first.");
        else p.sendMessage("Survive eight tides. Move 2+ tiles EAST in 4.8 seconds.");
        TaskManager.submit(new Task(1, false) {
            @Override public void execute() {
                if (getPlayers().isEmpty()) { stop(); return; }
                if (!p.isRegistered() || p.isDying() || p.getConstitution() <= 0 || !isWithin(p.getPosition())) {
                    remove(p, !p.isDying() && isWithin(p.getPosition()));
                    stop();
                    return;
                }
                if (++ticks > (mode == 3 ? 50 : mode == 15 ? 2200 : 6000)) {
                    p.sendMessage("Time expired.");
                    remove(p,true);
                    stop();
                } else if (won(p)) {
                    stop();
                    remove(p,true);
                    reward(p);
                }
            }
        });
    }

    static void armory(Player p, int style, int odds) {
        var random=java.util.concurrent.ThreadLocalRandom.current();
        if (random.nextInt(odds)!=0) return;
        int id=(style==3 ? 22956 : 22924+8*style)+random.nextInt(8);
        grant(p,id,1);
        p.sendMessage("Armory treasure: "+com.ruse.model.definitions.ItemDefinition.forId(id).getName()+"!");
    }

    private void reward(Player p) {
        if(mode==23){
            Starbinding.earn(p,p.getStarPrayer()==3?16000:8000);
            grant(p,SIGIL,12);
            p.sendMessage("Veil Gate cleared! Twelve Rift sigils earned.");
            return;
        }
        Starbinding.earn(p,(mode==15?6000:mode==22?3500:750)*(p.getStarPrayer()==3?2:1));
        if(mode==22){
            int part=p.getVaultWins()%4;
            grant(p,22964+part,1);
            p.setVaultWins(p.getVaultWins()+1);
            grant(p,SIGIL,5);
            p.sendMessage("Vault secured! A Starfall armor piece and five sigils earned.");
            return;
        }
        if (mode==3 || mode==4) armory(p,1,6);
        if (mode==14) armory(p,0,2);
        if (mode==15) armory(p,2,1);
        if (mode==15 || mode==21) armory(p,3,mode==15?4:3);
        if (mode>=16) armory(p,(mode-16)%3,3);
        if (mode == 3 || mode == 4) {
            grant(p,RELIC+mode,1);
            gearDrop(p,mode+13);
        }
        if (mode>=16) {
            int tier=mode-16;
            int part=p.getWildClears()[tier]++ % 4;
            int item=22900+tier*4+part;
            grant(p,item,1);
            grant(p,SIGIL,3+tier);
            p.setEclipseMarks(p.getEclipseMarks()+2+tier);
            int xp=(tier+1)*1200;
            if (p.getEclipsePerk()==2) xp+=xp/5;
            p.getSkillManager().addExperience(Skill.SLAYER,active(p,22637)?xp*5/4:xp);
            p.sendMessage("Trophy: "+com.ruse.model.definitions.ItemDefinition.forId(item).getName()+
                ". Hunt clears: "+p.getWildClears()[tier]+".");
            if (p.getWildClears()[tier]==1 && tier<5) p.sendMessage("Unlocked ::wilds "+(tier+2)+"!");
            return;
        }
        EclipseRewards.clear(p,mode);
        int xp = mode < 3 ? 500*(mode+1) : mode == 15 ? 5000 : mode >= 11 ? 1000 : 0;
        if (p.getEclipsePerk()==2) xp += xp/5;
        if (xp > 0) p.getSkillManager().addExperience(Skill.SLAYER,active(p,22637) ? xp*5/4 : xp);
        if (mode >= 5 && mode <= 10) {
            p.sendMessage("Return with ::starterzone. Dawn fruit restores 50 health with ::fruit.");
            return;
        }
        if (mode >= 11 && mode <= 13 && p.getRoadStage() == mode-11) {
            p.setRoadStage(mode-10);
            p.sendMessage(mode == 13 ? "Sunken Cathedral unlocked! Use ::cathedral." : "Next zone unlocked! Use ::road.");
        }
        if (mode == 14) {
            int item = !p.getInventory().contains(22636) ? 22636 : 22637;
            grant(p,item,1);
            p.sendMessage(item == 22636 ? "Spring aura earned! ::aura spring" : "Scholar aura earned! ::aura scholar");
        }
        if (mode == 15) {
            grant(p,22638,1);
            p.sendMessage("Sunken crown shard earned. Redeem three with ::crown.");
        }
        int amount = mode < 3 ? mode+1 : mode == 15 ? 8 : mode >= 11 ? 3 : 1;
        grant(p,SIGIL,amount);
        p.sendMessage("Trial complete! Rift sigils earned: " + amount);
    }

    private Position marked;
    private static final int[] VEIL_ODDS={5,4,3,12,8};
    public static void platinumBonus(Player p) {
        var rng=java.util.concurrent.ThreadLocalRandom.current();
        if(rng.nextInt(20)==0){
            grant(p,22964+rng.nextInt(4),1);
            p.sendMessage("Platinum bonus! You earned a piece of Starfall armor.");
        }
    }
    public static void veilLoot(Player p,int set) {
        var rng=java.util.concurrent.ThreadLocalRandom.current();
        if(set<3)grant(p,SIGIL,1+set);
        if(rng.nextInt(VEIL_ODDS[set])!=0)return;
        int item=22970+4*set+rng.nextInt(4);
        grant(p,item,1);
        p.sendMessage("Rare drop: "+com.ruse.model.definitions.ItemDefinition.forId(item).getName()+"!");
    }

    private boolean encounter(Player p) {
        if (intermission != 0) {
            if (ticks < intermission) return false;
            if (mode == 15 || mode==23) {
                x=wave==1?12:52;
                p.moveTo(toPosition(x,y));
                p.sendMessage("Chamber "+(wave+1)+" of 3. Fractures accelerate.");
            }
            intermission = 0;
            createNpcs();
            p.sendMessage("Face " + guardians.get(0).getDefinition().getName() + "!");
            return false;
        }
        for (java.util.Iterator<NPC> it=guardians.iterator(); it.hasNext();) {
            NPC npc = it.next();
            if (!npc.isDying() || npc.getConstitution()>0) continue;
            it.remove();
            World.deregister(npc);
            MoonCourt.kill(p,npc.getId());
            if(mode==23) {
                veilLoot(p,wave);
                continue;
            }
            if((mode==22 || mode>=16 && wave==0) && java.util.concurrent.ThreadLocalRandom.current().nextInt(10)==0)
                grant(p,SIGIL,1);
            if(mode==22)continue;
            if (mode>=16) {
                if (p.getEclipsePerk()==1) p.heal(12);
                if (p.getEclipsePerk()==3 && java.util.concurrent.ThreadLocalRandom.current().nextInt(8)==0)
                    grant(p,SIGIL,1);
                if(wave==0 && guardians.size()%5==0) p.sendMessage(guardians.size()+" creatures left.");
                continue;
            }
            // Trial NPCs bypass global loot. Award each death once, including simultaneous kills.
            grant(p,RELIC+mode,1);
            gearDrop(p,npc.getId()-14480);
            if (p.getEclipsePerk()==1) p.heal(12);
            if (p.getEclipsePerk()==3 && java.util.concurrent.ThreadLocalRandom.current().nextInt(8)==0)
                grant(p,RELIC+mode,1);
            if (mode>=11 && mode<=13) {
                remaining--;
                p.setRoadKills(remaining==0?0:roadGoal(mode)-remaining);
                if (remaining%10==0) p.sendMessage(remaining+" kills left in "+NAMES[mode]+".");
            }
            if (mode>=5 && mode<=10) {
                int phase = mode-5;
                ZoneData.Monsters zone = ZoneData.Monsters.values()[phase];
                int kills = ++p.getProgressionZones()[phase];
                remaining--;
                p.sendMessage(zone.name() + ": " + kills + "/" + zone.getAmountToKill());
                if (remaining == 0 && !p.getZonesComplete()[phase]) {
                    ProgressionZone.handleReward(p);
                    p.getZonesComplete()[phase] = true;
                    if (phase == 5) p.sendMessage("The Sunken Road is open. Use ::road.");
                }
            }
        }
        if (guardians.isEmpty()) {
            if (mode >= 5 && mode <= 13) EclipseRewards.wave(p,mode);
            wave++;
            if (mode>=22 ? wave==3 : mode>=16 ? wave==2 : mode == 15 ? wave == 3 : remaining == 0) return true;
            p.getCombatBuilder().reset(true);
            marked = null;
            pulse=0;
            intermission = ticks + (mode == 15 || mode==23 ? 9 : 3);
            if (mode == 15 || mode==23) p.sendMessage("Chamber cleared! The next gate opens in 5.4 seconds.");
            return false;
        }
        if(mode==22 || mode>=16 && wave==1) wildPulse(p);
        if (mode==15 || mode==23) {
            // Reset the pulse at each bell so the next wave always has a full warning.
            int period=(mode==23?24:28)-wave*4;
            if (++pulse==period-7) {
                marked=p.getPosition().copy();
                p.performGraphic(new Graphic(342));
                p.sendMessage("Fracture! Move three tiles within 4.2 seconds.");
            } else if (pulse>=period) {
                pulse=0;
                if (marked!=null && Math.max(Math.abs(marked.getX()-p.getPosition().getX()),
                        Math.abs(marked.getY()-p.getPosition().getY()))<3) {
                    int hp=p.getConstitution()-Math.max(1,p.getSkillManager().getMaxLevel(Skill.CONSTITUTION)/(p.getStarPrayer()==2?5:3));
                    if(hp<=0){p.sendMessage("The chamber collapsed.");remove(p,true);}
                    else {p.setConstitution(hp);p.sendMessage("The fracture drained a third of your health.");}
                }
                marked=null;
            }
        }
        if (mode == 14) {
            if (ticks%16 == 9) {
                marked = p.getPosition().copy();
                p.performGraphic(new Graphic(342));
                p.sendMessage("Prism pulse! Move at least two tiles within 4.2 seconds.");
            } else if (ticks%16 == 0 && marked != null && Math.abs(marked.getX()-p.getPosition().getX())<2
                    && Math.abs(marked.getY()-p.getPosition().getY())<2) {
                p.sendMessage("The Prism Eater captured your aura. Try again.");
                remove(p,true);
            }
        }
        return false;
    }

    private int pulse;
    private void wildPulse(Player p) {
        if (++pulse < 22) return;
        int pattern=(mode-16)%3;
        if (pulse==22) {
            marked=p.getPosition().copy();
            p.performGraphic(new Graphic(342));
            p.sendMessage("@red@"+new String[]{"Spore burst! Move at least three tiles.",
                "Fault line! Move off BOTH centre axes.","Undertow! Stand within three tiles of the centre."}[pattern]);
        } else if (pulse>=32-(mode>=19 ? 3 : 0)) {
            pulse=0;
            Position here=p.getPosition(), centre=toPosition(x,y);
            int dx=Math.abs(here.getX()-centre.getX()),dy=Math.abs(here.getY()-centre.getY());
            boolean safe=pattern==0 ? Math.max(Math.abs(here.getX()-marked.getX()),Math.abs(here.getY()-marked.getY()))>=3 :
                pattern==1 ? dx>0 && dy>0 : Math.max(dx,dy)<=3;
            if (!safe) {
                int hp=p.getConstitution()-Math.max(1,p.getSkillManager().getMaxLevel(Skill.CONSTITUTION)/(p.getStarPrayer()==2?5:3));
                if(hp<=0){p.sendMessage("The pulse forced you out.");remove(p,true);}
                else {p.setConstitution(hp);p.sendMessage("The pulse drained your health.");}
            }
        }
    }

    static boolean relayReached(int target, int dx, int dy) {
        return dx*STEPS[target][0]+dy*STEPS[target][1] >= 4;
    }

    static boolean tideSafe(int score, int dx) {
        return (score%2==0 ? dx : -dx) >= 2;
    }

    private boolean won(Player p) {
        Starbinding.tick(p,ticks);
        if (ticks%20 == 0 && active(p,22636)) {
            p.heal(30);
            p.performGraphic(new Graphic(730));
        }
        if (mode != 3 && mode != 4) return encounter(p);
        int dx = p.getPosition().getX()-toPosition(x,y).getX();
        int dy = p.getPosition().getY()-toPosition(x,y).getY();
        if (mode == 3) {
            if (!relayReached(target,dx,dy)) return false;
            if (++target == STEPS.length) return true;
            p.sendMessage("Cross four tiles " + DIRECTIONS[target] + " of the start.");
        } else if (ticks%8 == 0) {
            if (!tideSafe(score,dx)) {
                p.sendMessage("Swept away! Try again.");
                remove(p,true);
                return false;
            }
            if (++score == 8) return true;
            p.sendMessage("Move 2+ tiles in 4.8 seconds: " + (score%2==0 ? "EAST" : "WEST"));
        }
        return false;
    }

    @Override public void onLeave(Player p) {
        p.getCombatBuilder().reset(true);
        for (NPC npc : guardians) if (npc.isRegistered()) World.deregister(npc);
        guardians.clear();
    }
}
