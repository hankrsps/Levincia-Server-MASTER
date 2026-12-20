package com.ruse.world.content.raids.elders;

import com.ruse.engine.task.Task;
import com.ruse.engine.task.TaskManager;
import com.ruse.model.Locations;
import com.ruse.model.PlayerRights;
import com.ruse.model.Position;
import com.ruse.util.Misc;
import com.ruse.world.World;
import com.ruse.world.content.Cases;
import com.ruse.world.content.achievements.AchievementData;
import com.ruse.world.content.casketopening.Box;
import com.ruse.world.content.combat.prayer.CurseHandler;
import com.ruse.world.content.combat.prayer.PrayerHandler;
import com.ruse.world.content.combat.strategy.impl.Dragonkin;
import com.ruse.world.content.raids.system.RaidDifficulty;
import com.ruse.world.content.serverperks.ServerPerks;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;

import java.util.ArrayList;

public class TelosRaid {



    public static boolean canEnter(Player player, TelosRaidParty party) {
        if (!hasRequirements(party))
            return false;
        if (party.hasTradeOpen())
            return false;
        if (player.getLocation() != Locations.Location.TELOS_LOBBY) {
            player.sendMessage("You are not in the Elder Gods lobby.");
            return false;
        }
        return true;
    }

    public static boolean hasRequirements(TelosRaidParty party) {
        for (Player player : party.getPlayers()) {
            if (player.getRights() == PlayerRights.OWNER || player.getRights() == PlayerRights.YOUTUBER)
                continue;

            if ((party.getDifficulty().equals(RaidDifficulty.INTERMEDIATE1)
                    && player.getEasyElderGodKC() < party.getDifficulty().getGodsRequirement().getPreviousDifficultyAmount())
                    || (party.getDifficulty().equals(RaidDifficulty.ADVANCED1)
                    && player.getMedElderGodKC() < party.getDifficulty().getGodsRequirement().getPreviousDifficultyAmount())) {
                party.sendMessage(player.getUsername() + " does not have the correct kill requirements to partake in the Elder Gods Raids!");
                party.sendMessage("Every party member must have at least " + party.getDifficulty().getGodsRequirement().getPreviousDifficultyAmount() + " completions of the previous difficulty.");
                return false;
            }

            if (player.getPointsHandler().getNecromancerKC() < party.getDifficulty().getGodsRequirement().getCost()) {
                party.sendMessage(player.getUsername() + " does not have the required Necromancer completions!");
                player.sendMessage("@red@You need at least " + party.getDifficulty().getGodsRequirement().getCost() + " Necromancer completions!");
                return false;
            }

            if ((!player.getMagicianMaster() || !player.getWarriorMaster () || !player.getArcherMaster ())) {
                party.sendMessage(player.getUsername() + " does not have all of the guilds completed to partake in the Elder Gods Raids!");
                player.sendMessage("@red@You need to have completed all of the guilds to partake in the Elder Gods Raids!");
                return false;
            }

        }
        return true;
    }

    public static void start(Player requester, TelosRaidParty party) {
        if (requester == null) return;
        if (party == null || party.getOwner() != requester || party.getPlayers().isEmpty()) {
            requester.sendMessage("You must be the raid party leader to start.");
            return;
        }
        Player p = requester;
        p.getPacketSender().sendInterfaceRemoval();
        if (party.hasEnteredRaids() || p.getTelosRaidsParty() != party) {
            p.sendMessage("Your raid party is already in a raid or no longer exists.");
            return;
        }
        // Validate the complete roster before any token payment or teleport.
        for (Player member : party.getPlayers()) {
            if (member == null || !member.isRegistered() || member.isTeleporting()
                    || member.getConstitution() <= 0 || member.getLocation() != Locations.Location.TELOS_LOBBY
                    || member.getTelosRaidsParty() != party) {
                p.sendMessage("Every party member must be online and ready in the raid lobby.");
                return;
            }
            if (member.getTrading().inTrade() || member.getSummoning().getFamiliar() != null) {
                p.sendMessage(member.getUsername() + " must finish trading and dismiss their familiar first.");
                return;
            }
        }
        if (party.getDifficulty() != RaidDifficulty.EASY1 && party.getDifficulty() != RaidDifficulty.INTERMEDIATE1
                && party.getDifficulty() != RaidDifficulty.ADVANCED1) party.setDifficulty(RaidDifficulty.EASY1);
        if (!canEnter(p, party)) return;
        party.getTimer().reset();
        party.enteredDungeon(true);
        final int height = p.getIndex() * 4;
        World.getNpcs().forEach(n -> n.removeInstancedNpcs(Locations.Location.TELOS, height, null));

        for (Player member : party.getPlayers()) {
            member.setLastDifficulty(party.getDifficulty());
            member.getPacketSender().sendInterfaceRemoval();
            member.setRegionInstance(null);
            member.getMovementQueue().reset();
            member.getClickDelay().reset();
            member.moveTo(new Position(2922, 2944, height));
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
            member.setEnteredTelosRaids(false);
            member.setTelosRaidParty(party);
        }
        party.setDeathCount(0);
        party.setKills(0);
        party.sendMessage("@mag@Welcome to the Elder Gods Raids, The first wave will begin shortly");
        party.setCurrentPhase(1);
        party.setHeight(height);
        party.startElderGods();

    }
    public static void firstWave(TelosRaidParty party) {
        ArrayList<NPC> npcs = new ArrayList<NPC>();

        NPC npc = new NPC(9899, new Position(2922, 2927, party.getHeight()));

        double hp = (npc.getConstitution() + ((party.getPlayers().size() - 1) * npc.getConstitution()));
        if (party.getDifficulty() == RaidDifficulty.ADVANCED1)
            hp *= 2.5D;
        /*
        boss.setConstitution((long) hp);
        boss.setDefaultConstitution((long) hp);
        */
            npc.setDefaultConstitution((int) hp);
            npc.setConstitution((int) hp);
            npcs.add(npc);
        TaskManager.submit(new Task(5, false) {

            @Override
            public void execute() {
                startTask(party, npcs, 1);
                stop();
            }
        });
    }

    public static void secondWave(TelosRaidParty party) {
        // Minions belong to Dragonkin's encounter; never leak into the next wave.
        for (NPC minion : party.getNpcs()) {
            if (minion.getId() == Dragonkin.MINION_NPCID) {
                if (minion.isRegistered() && minion.getConstitution() > 0) World.deregister(minion);
                party.getNpcs().remove(minion);
            }
        }
        ArrayList<NPC> npcs = new ArrayList<NPC>();
        NPC npc = new NPC(9993, new Position(2961, 2927, party.getHeight()));
        npc.setDefaultConstitution((int) ((double) (npc.getConstitution()  * (party.getDifficulty().ordinal() + 1))));
        npc.setConstitution((int) ((double) (npc.getConstitution()  * (party.getDifficulty().ordinal() + 1))));
        npcs.add(npc);
        TaskManager.submit(new Task(3, false) {

            @Override
            public void execute() {
                startTask(party, npcs, 2);
                stop();
            }
        });
    }

    public static void thirdWave(TelosRaidParty party) {
        ArrayList<NPC> npcs = new ArrayList<NPC>();

        NPC npc = new NPC(9884, new Position(2943, 2968, party.getHeight()));
        npc.setDefaultConstitution((int) ((double) (npc.getConstitution()  * (party.getDifficulty().ordinal() + 1))));
        npc.setConstitution((int) ((double) (npc.getConstitution()  * (party.getDifficulty().ordinal() + 1))));
        npcs.add(npc);
        TaskManager.submit(new Task(3, false) {

            @Override
            public void execute() {
                startTask(party, npcs, 3);
                stop();
            }
        });
    }

    public static void startTask(TelosRaidParty party, ArrayList<NPC> npcs, int wave) {
        TaskManager.submit(new Task(1, false) {

            @Override
            public void execute() {

                TaskManager.submit(new Task(1, false) {
                    int tick = 0;

                    @Override
                    protected void execute() {
                        if (!party.hasEnteredRaids()) {
                            stop();
                            return;
                        }
                        if (party.getOwner() == null || party.getPlayers().isEmpty()
                                || !party.getOwner().isRegistered()
                                || party.getOwner().getLocation() != Locations.Location.TELOS
                                || party.getOwner().getPosition().getZ() != party.getHeight()) {
                            party.sendMessage("@red@Your party has failed to complete Elder Gods.");
                            destroyInstance(party);
                            stop();
                            return;
                        }

                        int count = 0;
                        for (NPC npc : npcs) {
                            if (npc.getConstitution() <= 0)
                                count++;
                        }
                        if (count >= npcs.size()) {
                            if (npcs.isEmpty()) {
                                destroyInstance(party);
                                stop();
                                return;
                            }
                            if (wave == 1)
                                secondWave(party);
                            else if (wave == 2)
                                thirdWave(party);
                            else if (wave == 3)
                                finishRaid(party);
                            stop();
                            return;
                        }

                        if (tick == 3) {
                            if (wave == 1)
                                party.sendMessage("@red@The Elder Gods Raids has started!");
                            else if (wave == 2) {
                                party.sendMessage ("@red@The second wave has started!");
                            } else if (wave == 3)
                                party.sendMessage("@red@The third wave has started!");
                            else if (wave == 4)
                                party.sendMessage("@red@Final boss Telos has appeared!");
                            if (randomPlayer(party) == null) {
                                destroyInstance(party);
                                stop();
                                return;
                            }
                            for (NPC npc : npcs) {
                                spawnNpc(party, npc);
                            }
                        }

                        tick++;
                    }

                });

                stop();
            }
        });

    }

    public static void spawnNpc(TelosRaidParty party, NPC npc) {
        if (!party.hasEnteredRaids()) return;
        Player player = randomPlayer(party);
        if (player == null) return;
        party.getNpcs().addIfAbsent(npc);
        World.register(npc);
        npc.getMovementQueue().setFollowCharacter(player);
        npc.getCombatBuilder().attack(player);
    }

    private static boolean activeMember(TelosRaidParty party, Player player) {
        return player != null && player.isRegistered() && player.getConstitution() > 0
                && !player.isTeleporting() && player.getTelosRaidsParty() == party
                && player.getLocation() == Locations.Location.TELOS
                && player.getPosition().getZ() == party.getHeight();
    }

    public static void handleDeath(TelosRaidParty party, Player player) {
        player.getPacketSender().sendWalkableInterface(144900, false);
        party.getPlayers().remove(player);
        player.moveTo(ElderGodsData.LOBBY);
        party.remove(player, true);

        player.sendMessage("@red@Your Elder Gods Drop rate has been halved because you died.");
        player.setElderDropRate( player.getElderDropRate() / 2);

        if (party.hasEnteredRaids() && party.getPlayers ().size () <= 0) {
            destroyInstance(party);
        }
    }

    public static Player randomPlayer(TelosRaidParty party) {
        ArrayList<Player> eligible = new ArrayList<>();
        for (Player member : party.getPlayers()) {
            if (activeMember(party, member)) eligible.add(member);
        }
        return eligible.isEmpty() ? null : eligible.get(Misc.SECURE_RANDOM.nextInt(eligible.size()));
    }

    public static void finishRaid(TelosRaidParty party) {
        if (party == null || !party.claimCompletion()) return;
        party.sendMessage("@gre@Your party has completed Elder Gods!");
        try {
            // Unique eligible survivors each receive one completion and their own bonuses.
            for (Player member : new java.util.LinkedHashSet<>(party.getPlayers())) {
                if (!activeMember(party, member)) continue;
                try {
                    rewardMember(party, member);
                } catch (RuntimeException error) {
                    com.ruse.GameServer.getLogger().log(java.util.logging.Level.WARNING,
                            "Failed to finish Elder Gods reward for " + member.getUsername(), error);
                    member.sendMessage("A raid reward could not be completed. Please contact staff.");
                }
            }
        } finally {
            destroyInstance(party);
        }
    }

    private static void rewardMember(TelosRaidParty party, Player member) {
        long elapsed = party.getTimer().elapsed();
        if (party.getDifficulty() == RaidDifficulty.EASY1) {
            member.setElderDropRate(Math.min(100D, member.getElderDropRate() + 0.25D));
            if (member.getElderEasyTimer() <= 0 || elapsed < member.getElderEasyTimer())
                member.setElderEasyTimer(elapsed);
            member.setEasyElderGodKC(member.getEasyElderGodKC() + 1);
            member.sendMessage("@blu@Elder Gods (Easy) KC: " + member.getEasyElderGodKC());
        }
        else if (party.getDifficulty() == RaidDifficulty.INTERMEDIATE1) {
            member.setElderDropRate(Math.min(100D, member.getElderDropRate() + 0.5D));
            if (member.getElderMedTimer() <= 0 || elapsed < member.getElderMedTimer())
                member.setElderMedTimer(elapsed);
            member.setMedElderGodKC(member.getMedElderGodKC() + 1);
            member.sendMessage("@blu@Elder Gods (Medium) KC: " + member.getMedElderGodKC());
        }
        else if (party.getDifficulty() == RaidDifficulty.ADVANCED1) {
            member.setElderDropRate(Math.min(100D, member.getElderDropRate() + 1.0D));
            if (member.getElderHardTimer() <= 0 || elapsed < member.getElderHardTimer())
                member.setElderHardTimer(elapsed);
            member.setHardElderGodKC(member.getHardElderGodKC() + 1);
            member.sendMessage("@blu@Elder Gods (Hard) KC: " + member.getHardElderGodKC());
        }
        member.getAchievementTracker().progress(AchievementData.NECROTIC, 1);
        TelosLoot.handleLoot(member, party.getDifficulty());
        member.getSeasonPass().addExperience(2);
        Cases.grantCasket(member, 10);
        if (ServerPerks.getInstance().getActivePerk() == ServerPerks.Perk.RAIDS_LOOT) {
            TelosLoot.handleLoot(member, party.getDifficulty());
        }
        int bonusChance = member.getAmountDonated() > 20000 ? 5
                : member.getAmountDonated() >= 10000 ? 3
                : member.getAmountDonated() >= 5000 ? 2
                : member.getAmountDonated() >= 1000 ? 1 : 0;
        if (Misc.SECURE_RANDOM.nextInt(100) < bonusChance) {
            TelosLoot.handleLoot(member, party.getDifficulty());
            member.sendMessage("Your donator rank granted a second drop.");
        }
        member.getDailyTaskManager().submitProgressToIdentifier(35, 1);
        member.getAchievementTracker().progress(AchievementData.RAIDER, 1);
        member.getPointsHandler().incrementTelosKC(1);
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
            return loot[Misc.getRandom((possibleDropsCount - 1))];
        }
    }

    public static void destroyInstance(TelosRaidParty party) {
        if (party == null) return;
        party.enteredDungeon(false);
        for (Player member : party.getPlayers()) {
            if (member == null || member.getTelosRaidsParty() != party) continue;
            member.setEnteredTelosRaids(false);
            member.setTelosRaidParty(null);
            if (member.isRegistered()) {
                member.getPacketSender().sendInterfaceRemoval();
                if (member.getLocation() == Locations.Location.TELOS
                        && member.getPosition().getZ() == party.getHeight()) {
                    member.moveTo(ElderGodsData.LOBBY);
                }
            }
        }
        party.getPlayers().clear();
        for (NPC npc : party.getNpcs()) {
            if (npc != null && npc.isRegistered() && npc.getConstitution() > 0
                    && npc.getPosition().getZ() == party.getHeight()) {
                World.deregister(npc);
            }
        }
        party.getNpcs().clear();
        party.setOwner(null);
        party.setDeathCount(0);
        party.setKills(0);
        party.setCurrentPhase(1);
    }
}
