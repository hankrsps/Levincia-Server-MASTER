package com.ruse.world.content.raids.legends;

import com.ruse.engine.task.Task;
import com.ruse.engine.task.TaskManager;
import com.ruse.model.Locations;
import com.ruse.model.Position;
import com.ruse.util.Misc;
import com.ruse.world.World;
import com.ruse.world.content.Cases;
import com.ruse.world.content.achievements.AchievementData;
import com.ruse.world.content.casketopening.Box;
import com.ruse.world.content.combat.prayer.CurseHandler;
import com.ruse.world.content.combat.prayer.PrayerHandler;
import com.ruse.world.content.serverperks.ServerPerks;
import com.ruse.world.content.startertasks.StarterTasks;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;

import java.util.ArrayList;

public class Legends {

    public static void start(LegendsRaidParty party) {

        if (party == null || party.getOwner() == null || party.getPlayers().isEmpty()) return;
        Player p = party.getOwner();
        p.getPacketSender().sendInterfaceRemoval();

        if (party.hasEnteredRaids()) {
            p.getPacketSender().sendMessage("your party is already in a raids!");
            return;
        }

        if (party.getOwner() != p) {
            p.getPacketSender().sendMessage("Only the party leader can start the fight.");
            return;
        }

        for (Player member : party.getPlayers()) {
            if (member != null) {
                member.getPacketSender().sendInterfaceRemoval();
                if (member.getSummoning().getFamiliar() != null) {
                    member.getPacketSender()
                            .sendMessage("You must dismiss your familiar before being allowed to enter a dungeon.");
                    p.getPacketSender().sendMessage(
                            "" + p.getUsername() + " has to dismiss their familiar before you can enter the dungeon.");
                    return;
                }
            }
        }

        party.enteredDungeon(true);
        final int height = p.getIndex() * 4;
        World.getNpcs().forEach(n -> n.removeInstancedNpcs(Locations.Location.ZOMBIE, height, null));

        for (Player member : party.getPlayers()) {
            member.getPacketSender().sendInterfaceRemoval();
            member.setRegionInstance(null);
            member.getMovementQueue().reset();
            member.getClickDelay().reset();
            member.moveTo(new Position(2253, 4113 , height));
            PrayerHandler.deactivateAll(member);
            CurseHandler.deactivateAll(member);
            TaskManager.submit(new Task(2, false) {

                @Override
                public void execute() {
                    PrayerHandler.deactivateAll(member);
                    CurseHandler.deactivateAll(member);
                    stop();
                }

            });
            member.getSkillManager().stopSkilling();
            member.getPacketSender().sendClientRightClickRemoval();
            member.getPacketSender().sendCameraNeutrality();
            member.setInsideRaids(false);
            member.setEnteredZombieRaids(false);
            //member.getPacketSender().sendFade(25, 50, 50);
            member.setZombieRaidsParty(party);
        }
        party.setDeathCount(0);
        party.setKills(0);
        party.sendMessage("@red@Welcome to the League of Legends Raids");
        party.setCurrentPhase(1);
        party.setHeight(height);
        party.startLegendsRaid();

    }

    public static NPC addNpc(LegendsRaidParty party, int npcId, double mult) {
        NPC npc = (new NPC(npcId, new Position(2244 + Misc.getRandom(16), 4104 + Misc.getRandom(19), party.getHeight())));
        npc.setDefaultConstitution((int) (npc.getConstitution() + (party.getPlayers().size() * mult)));
        npc.setConstitution((int) (npc.getConstitution() + (party.getPlayers().size() * mult)));
        return npc;
    }

    public static void firstWave(LegendsRaidParty party) {
        ArrayList<NPC> npcs = new ArrayList<NPC>();
        double mult = 2500;

        for (int i = 0; i < 8; i++) {
            npcs.add(addNpc(party, LegendsData.firstWaveNpc, mult));
        }
        for (int i = 0; i < (party.getPlayers().size() - 1) * 2; i++) {
            npcs.add(addNpc(party, LegendsData.firstWaveNpc, mult));
        }
        TaskManager.submit(new Task(10, false) {

            @Override
            public void execute() {
                startLegendTask(party, npcs, 1);
                stop();
            }
        });
    }

    public static void secondWave(LegendsRaidParty party) {

        ArrayList<NPC> npcs = new ArrayList<NPC>();
        double mult = 5000;

        for (int i = 0; i < 6; i++) {
            npcs.add(addNpc(party, LegendsData.secondWaveNpc, mult));
        }
        for (int i = 0; i < (party.getPlayers().size() - 1) * 2; i++) {
            npcs.add(addNpc(party, LegendsData.secondWaveNpc, mult));
        }
        TaskManager.submit(new Task(10, false) {

            @Override
            public void execute() {
                startLegendTask(party, npcs, 2);
                stop();
            }
        });
    }

    public static void thirdWave(LegendsRaidParty party) {

        ArrayList<NPC> npcs = new ArrayList<NPC>();
        double mult = 10000;

        for (int i = 0; i < 5; i++) {
            npcs.add(addNpc(party, LegendsData.thirdWaveNpc, mult));
        }
        for (int i = 0; i < (party.getPlayers().size() - 1) * 1; i++) {
            npcs.add(addNpc(party, LegendsData.thirdWaveNpc, mult));
        }
        TaskManager.submit(new Task(10, false) {

            @Override
            public void execute() {
                startLegendTask(party, npcs, 3);
                stop();
            }
        });
    }

    public static void fourthWave(LegendsRaidParty party) {

        ArrayList<NPC> npcs = new ArrayList<NPC>();
        double mult = 20000;

        for (int i = 0; i < 4; i++) {
            npcs.add(addNpc(party, LegendsData.fourthWaveNpc, mult));
        }
        for (int i = 0; i < (party.getPlayers().size() - 1) * 1; i++) {
            npcs.add(addNpc(party, LegendsData.fourthWaveNpc, mult));
        }
        TaskManager.submit(new Task(10, false) {

            @Override
            public void execute() {
                startLegendTask(party, npcs, 4);
                stop();
            }
        });
    }

    public static void fifthWave(LegendsRaidParty party) {

        ArrayList<NPC> npcs = new ArrayList<NPC>();

        double mult = 100000;

        NPC npc = new NPC(LegendsData.fifthWaveNpc, new Position(2257, 4115, party.getHeight()));
        npc.setDefaultConstitution((int) (npc.getConstitution() + (party.getPlayers().size() * mult)));
        npc.setConstitution((int) (npc.getConstitution() + (party.getPlayers().size() * mult)));
        npcs.add(npc);

        TaskManager.submit(new Task(10, false) {

            @Override
            public void execute() {
                startLegendTask(party, npcs, 5);
                stop();
            }
        });
    }

    public static void startLegendTask(LegendsRaidParty party, ArrayList<NPC> npcs, int wave) {
        TaskManager.submit(new Task(1, false) {

            @Override
            public void execute() {

                TaskManager.submit(new Task(1, false) {
                    int tick = 0;
                    final com.ruse.world.content.ascendant.RaidPulse pulse =
                            new com.ruse.world.content.ascendant.RaidPulse();

                    @Override
                    protected void execute() {
                        if (!party.hasEnteredRaids()) {
                            stop();
                            return;
                        }
                        if (party.getOwner() == null || party.getPlayers().isEmpty()
                                || party.getOwner().getLocation() != Locations.Location.ZOMBIE) {
                            party.sendMessage("@red@Your party has failed to defeat the Raids [2]");
                            destroyInstance(party);
                            stop();
                            return;
                        }

                        int count = 0;
                        for (NPC npc : npcs) {
                            if (npc.getConstitution() <= 0)
                                count++;
                        }
                        if (tick > 4 && !npcs.isEmpty() && count >= npcs.size()) {
                            if (wave == 1)
                                secondWave(party);
                            else if (wave == 2)
                                thirdWave(party);
                            else if (wave == 3)
                                fourthWave(party);
                            else if (wave == 4)
                                fifthWave(party);
                            else
                                finishRaid(party);
                            stop();
                            return;
                        }

                        if (tick == 4) {
                            if (wave == 1)
                                party.sendMessage("@red@The League of Legends Raids have started!");
                            else if (wave == 2)
                                party.sendMessage("@red@The second wave has started!");
                            else if (wave == 3)
                                party.sendMessage("@red@The third wave has started!");
                            else if (wave == 4)
                                party.sendMessage("@red@The fourth wave has started!");
                            else if (wave == 5)
                                party.sendMessage("@red@Final boss Veigar has appeared! Defeat him to claim your reward!");
                            for (NPC npc : npcs) {
                                spawnNpc(party, npc);
                            }
                        }

                        if (wave == 5 && tick > 4 && npcs.size() == 1)
                            pulse.tick(npcs.get(0), party.getPlayers(), Locations.Location.ZOMBIE, party.getHeight());
                        tick++;
                    }

                });

                stop();
            }
        });

    }

    public static void spawnNpc(LegendsRaidParty party, NPC npc) {
        if (!party.hasEnteredRaids() || party.getPlayers().isEmpty()) return;
        World.register(npc);
        party.getNpcs().addIfAbsent(npc);
        Player player = randomPlayer(party);
        npc.getMovementQueue().setFollowCharacter(player);
        npc.getCombatBuilder().attack(player);
    }

    public static void handleDeath(LegendsRaidParty party, Player player) {
        party.getPlayers().remove(player);
        party.remove(player, true);
        player.sendMessage("@red@You died and were removed from the raid party.");
    }

    public static Player randomPlayer(LegendsRaidParty party) {
        return party.getPlayers().get(Misc.getRandom(party.getPlayers().size() - 1));
    }

    public static void finishRaid(LegendsRaidParty party) {
        if (!party.hasEnteredRaids()) return;
        // Finalize exactly once on the game thread before a new run can begin.
        party.enteredDungeon(false);
        party.sendMessage("@red@Your party has completed the League of Legends Raids!");
        try {
            for (Player member : new ArrayList<>(party.getPlayers())) {
                if (member == null || !member.isRegistered()
                        || member.getPosition().getZ() != party.getHeight()
                        || member.getLocation() != Locations.Location.ZOMBIE) continue;
                member.getPacketSender().sendInterfaceRemoval();
                member.getInventory().add(18404, 1);
                member.getSeasonPass().addExperience(2);
                member.getDailyTaskManager().submitProgressToIdentifier(14, 1);
                member.getAchievementTracker().progress(AchievementData.RAIDER, 1);
                StarterTasks.doProgress(member, StarterTasks.StarterTask.ISLAND_RAIDS);
                member.getPointsHandler().incrementZombieRaidKC(1);
                if (ServerPerks.getInstance().getActivePerk() == ServerPerks.Perk.RAIDS_LOOT) {
                    member.getInventory().add(18404, 1);
                }
                if (member.getEquipment().contains(23484) && Misc.getRandom (100) < 3) {
                    member.getInventory().add(18404, 1);
                    member.sendMessage("@red@Your Legends Costume increased your boxes earned!");
                }
                if (member.getAmountDonated () > 20000 && Misc.getRandom (100) < 5) {
                    member.getInventory().add(18404, 1);
                    member.sendMessage("@red@Your Donator rank increased your boxes earned!");
                }
                Cases.grantCasket(member, 10);
            }
        } finally {
            destroyInstance(party);
        }
    }

    public static Box getLoot(Box[] loot, int size) {

        Box[] possibleDrops = new Box[loot.length];
        int possibleDropsCount = 0;
        for (Box drop : loot) {
            if (Misc.getRandom(100 * size) <= drop.getRate()) {
                possibleDrops[possibleDropsCount++] = drop;
            }
        }

        if (possibleDropsCount > 0) {
            return possibleDrops[Misc.getRandom((possibleDropsCount - 1))];
        } else {
            return loot[Misc.getRandom(loot.length - 1)];
        }
    }

    public static void destroyInstance(LegendsRaidParty party) {
        if (party == null) return;
        party.enteredDungeon(false);
        for (Player member : new ArrayList<>(party.getPlayers())) {
            if (member == null) continue;
            member.setEnteredZombieRaids(false);
            member.setZombieRaidsParty(null);
            if (member.isRegistered()) {
                member.getPacketSender().sendInterfaceRemoval();
                if (member.getPosition().getZ() == party.getHeight()
                        && member.getLocation() == Locations.Location.ZOMBIE) member.moveTo(LegendsData.lobbyPosition);
            }
        }
        party.getPlayers().clear();
        party.setDeathCount(0);
        party.setKills(0);
        party.setCurrentPhase(1);
        for (NPC npc : party.getNpcs()) {
            if (npc != null && npc.isRegistered() && npc.getPosition().getZ() == party.getHeight())
                World.deregister(npc);
        }
        party.getNpcs().clear();
    }

}
