package com.ruse.world.content.raids.shadows;

import com.ruse.engine.task.Task;
import com.ruse.engine.task.TaskManager;
import com.ruse.model.Locations;
import com.ruse.model.PlayerRights;
import com.ruse.model.Position;
import com.ruse.util.Misc;
import com.ruse.world.World;
import com.ruse.world.content.Cases;
import com.ruse.world.content.KillsTracker;
import com.ruse.world.content.achievements.AchievementData;
import com.ruse.world.content.casketopening.Box;
import com.ruse.world.content.combat.prayer.CurseHandler;
import com.ruse.world.content.combat.prayer.PrayerHandler;
import com.ruse.world.content.raids.system.RaidDifficulty;
import com.ruse.world.content.serverperks.ServerPerks;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;

import java.util.ArrayList;

public class NecromancerRaid {



    public static boolean canEnter(Player player, NecromancerRaidParty party) {

        if (!hasRequirements(party))
            return false;

        if (party.hasTradeOpen())
            return false;

        if (player.getLocation() != Locations.Location.DARKNESS_LOBBY) {
            player.sendMessage("You are not in the Necromancer lobby.");
            return false;
        }

        return true;
    }

    public static boolean hasRequirements(NecromancerRaidParty party) {
        for (Player player : party.getPlayers()) {

            if (((party.getDifficulty().equals(RaidDifficulty.INTERMEDIATE)
                    && player.getEasyIsleGodKC() < party.getDifficulty().getGodsRequirement().getPreviousDifficultyAmount())

                    || (party.getDifficulty().equals(RaidDifficulty.ADVANCED)
                    && player.getMedIsleGodKC() < party.getDifficulty().getGodsRequirement().getPreviousDifficultyAmount()))

                    && !player.getRights().isDeveloperOnly() && player.getRights() != PlayerRights.YOUTUBER) {
                party.sendMessage(player.getUsername() + " does not have the correct kill requirements to do this.");
                party.sendMessage("Every party member must have at least " + party.getDifficulty().getGodsRequirement().getPreviousDifficultyAmount() + " completions of the previous difficulty.");
                return false;
            }

            int total = KillsTracker.getTotalKillsForNpc(9813, player);

            if (total < 10000 && !player.getRights().isDeveloperOnly() && player.getRights() != PlayerRights.YOUTUBER) {
                party.sendMessage(player.getUsername() + " does not have the Blood Demon kill requirement to do this.");
                player.sendMessage("@red@You need 10,000 Blood Demon kills to fight the Necromancer!");
                return false;
            }

            if (player.getInventory().getAmount(12855) < party.getDifficulty().getGodsRequirement().getCost()) {
                party.sendMessage(player.getUsername() + " does not have " + Misc.insertCommasToNumber(party.getDifficulty().getGodsRequirement().getCost()) + " Levincia tokens.");
                player.sendMessage("@red@You need " + Misc.insertCommasToNumber(party.getDifficulty().getGodsRequirement().getCost()) + " Levincia tokens to fight the Necromancer!");
                return false;
            }

        }
        return true;
    }

    public static void removeTokens(NecromancerRaidParty party) {
        for (Player player : party.getPlayers()) {
            player.getInventory().delete(12855, party.getDifficulty().getGodsRequirement().getCost());
        }
    }
    public static void start(Player requester, NecromancerRaidParty party) {
        if (requester == null) return;
        if (party == null || party.getOwner() != requester || party.getPlayers().isEmpty()) {
            requester.sendMessage("You must be the raid party leader to start.");
            return;
        }
        Player p = requester;
        p.getPacketSender().sendInterfaceRemoval();
        if (party.hasEnteredRaids() || p.getShadowRaidsParty() != party) {
            p.sendMessage("Your raid party is already in a raid or no longer exists.");
            return;
        }
        // Validate the complete roster before any token payment or teleport.
        for (Player member : party.getPlayers()) {
            if (member == null || !member.isRegistered() || member.isTeleporting()
                    || member.getConstitution() <= 0 || member.getLocation() != Locations.Location.DARKNESS_LOBBY
                    || member.getShadowRaidsParty() != party) {
                p.sendMessage("Every party member must be online and ready in the raid lobby.");
                return;
            }
            if (member.getTrading().inTrade() || member.getSummoning().getFamiliar() != null) {
                p.sendMessage(member.getUsername() + " must finish trading and dismiss their familiar first.");
                return;
            }
        }
        if (party.getDifficulty() != RaidDifficulty.EASY && party.getDifficulty() != RaidDifficulty.INTERMEDIATE
                && party.getDifficulty() != RaidDifficulty.ADVANCED) party.setDifficulty(RaidDifficulty.EASY);
        if (!canEnter(p, party)) return;
        removeTokens(party);
        party.getTimer().reset();
        party.enteredDungeon(true);
        final int height = p.getIndex() * 4;
        World.getNpcs().forEach(n -> n.removeInstancedNpcs(Locations.Location.SHADOWS_OF_DARKNESS, height, null));

        for (Player member : party.getPlayers()) {
            member.setLastDifficulty(party.getDifficulty());
            member.getPacketSender().sendInterfaceRemoval();
            member.setRegionInstance(null);
            member.getMovementQueue().reset();
            member.getClickDelay().reset();
            member.moveTo(new Position(1820, 4247, height));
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
            member.setEnteredShadowRaids(false);
            member.setShadowRaidsParty(party);
        }
        party.setDeathCount(0);
        party.setKills(0);
        party.sendMessage("You arrive on a cold island of darkness.");
        party.setCurrentPhase(1);
        party.setHeight(height);
        party.startShadowRaid();

    }
    public static void firstWave(NecromancerRaidParty party) {
        ArrayList<NPC> npcs = new ArrayList<NPC>();

            NPC npc = new NPC(9894, new Position(1821, 4255, party.getHeight()));
            npc.setDefaultConstitution((int) ((double) (npc.getConstitution()  * (party.getDifficulty().ordinal() + 1))));
            npc.setConstitution((int) ((double) (npc.getConstitution()  * (party.getDifficulty().ordinal() + 1))));
            npcs.add(npc);
        TaskManager.submit(new Task(5, false) {

            @Override
            public void execute() {
                startTask(party, npcs, 1);
                stop();
            }
        });
    }

    public static void startTask(NecromancerRaidParty party, ArrayList<NPC> npcs, int wave) {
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
                                || party.getOwner().getLocation() != Locations.Location.SHADOWS_OF_DARKNESS
                                || party.getOwner().getPosition().getZ() != party.getHeight()) {
                            party.sendMessage("@red@Your party has failed to complete Necromancer.");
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
                                finishRaid(party);
                            stop();
                            return;
                        }

                        if (tick == 3) {
                            if (wave == 1)
                                party.sendMessage("@red@Necromancer has appeared!");
                            if (wave == 2)
                                party.sendMessage("@red@You defeated Necromancer!");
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

    public static void spawnNpc(NecromancerRaidParty party, NPC npc) {
        if (!party.hasEnteredRaids()) return;
        Player player = randomPlayer(party);
        if (player == null) return;
        party.getNpcs().addIfAbsent(npc);
        World.register(npc);
        npc.getMovementQueue().setFollowCharacter(player);
        npc.getCombatBuilder().attack(player);
    }

    private static boolean activeMember(NecromancerRaidParty party, Player player) {
        return player != null && player.isRegistered() && player.getConstitution() > 0
                && !player.isTeleporting() && player.getShadowRaidsParty() == party
                && player.getLocation() == Locations.Location.SHADOWS_OF_DARKNESS
                && player.getPosition().getZ() == party.getHeight();
    }

    public static void handleDeath(NecromancerRaidParty party, Player player) {
        player.getPacketSender().sendWalkableInterface(144900, false);
        party.getPlayers().remove(player);
        player.moveTo(ShadowData.lobbyPosition);
        party.remove(player, true);

        player.sendMessage("@red@Your Necromancer Drop rate has been halved because you died.");
        player.setIsleDropRate( player.getIsleDropRate() / 2);

        if (party.hasEnteredRaids() && party.getPlayers ().size () <= 0) {
            destroyInstance(party);
        }
    }

    public static Player randomPlayer(NecromancerRaidParty party) {
        ArrayList<Player> eligible = new ArrayList<>();
        for (Player member : party.getPlayers()) {
            if (activeMember(party, member)) eligible.add(member);
        }
        return eligible.isEmpty() ? null : eligible.get(Misc.SECURE_RANDOM.nextInt(eligible.size()));
    }

    public static void finishRaid(NecromancerRaidParty party) {
        if (party == null || !party.claimCompletion()) return;
        party.sendMessage("@gre@Your party has completed Necromancer!");
        try {
            // Unique eligible survivors each receive one completion and their own bonuses.
            for (Player member : new java.util.LinkedHashSet<>(party.getPlayers())) {
                if (!activeMember(party, member)) continue;
                try {
                    rewardMember(party, member);
                } catch (RuntimeException error) {
                    com.ruse.GameServer.getLogger().log(java.util.logging.Level.WARNING,
                            "Failed to finish Necromancer reward for " + member.getUsername(), error);
                    member.sendMessage("A raid reward could not be completed. Please contact staff.");
                }
            }
        } finally {
            destroyInstance(party);
        }
    }

    private static void rewardMember(NecromancerRaidParty party, Player member) {
        long elapsed = party.getTimer().elapsed();
        if (party.getDifficulty() == RaidDifficulty.EASY) {
            member.setIsleDropRate(Math.min(100D, member.getIsleDropRate() + 0.25D));
            if (member.getIsleEasyTimer() <= 0 || elapsed < member.getIsleEasyTimer())
                member.setIsleEasyTimer(elapsed);
            member.setEasyIsleGodKC(member.getEasyIsleGodKC() + 1);
            member.sendMessage("@blu@Necromancer (Easy) KC: " + member.getEasyIsleGodKC());
        }
        else if (party.getDifficulty() == RaidDifficulty.INTERMEDIATE) {
            member.setIsleDropRate(Math.min(100D, member.getIsleDropRate() + 0.5D));
            if (member.getIsleMedTimer() <= 0 || elapsed < member.getIsleMedTimer())
                member.setIsleMedTimer(elapsed);
            member.setMedIsleGodKC(member.getMedIsleGodKC() + 1);
            member.sendMessage("@blu@Necromancer (Medium) KC: " + member.getMedIsleGodKC());
        }
        else if (party.getDifficulty() == RaidDifficulty.ADVANCED) {
            member.setIsleDropRate(Math.min(100D, member.getIsleDropRate() + 1.0D));
            if (member.getIsleHardTimer() <= 0 || elapsed < member.getIsleHardTimer())
                member.setIsleHardTimer(elapsed);
            member.setHardIsleGodKC(member.getHardIsleGodKC() + 1);
            member.sendMessage("@blu@Necromancer (Hard) KC: " + member.getHardIsleGodKC());
        }
        member.getAchievementTracker().progress(AchievementData.NECROTIC, 1);
        NecromancerLoot.handleLoot(member, party.getDifficulty());
        member.getSeasonPass().addExperience(2);
        Cases.grantCasket(member, 10);
        if (ServerPerks.getInstance().getActivePerk() == ServerPerks.Perk.RAIDS_LOOT) {
            NecromancerLoot.handleLoot(member, party.getDifficulty());
        }
        int bonusChance = member.getAmountDonated() > 20000 ? 5
                : member.getAmountDonated() >= 10000 ? 3
                : member.getAmountDonated() >= 5000 ? 2
                : member.getAmountDonated() >= 1000 ? 1 : 0;
        if (Misc.SECURE_RANDOM.nextInt(100) < bonusChance) {
            NecromancerLoot.handleLoot(member, party.getDifficulty());
            member.sendMessage("Your donator rank granted a second drop.");
        }
        if (member.getEquipment().contains(23550) && Misc.SECURE_RANDOM.nextInt(100) == 75) {
            NecromancerLoot.handleLoot(member, party.getDifficulty());
            member.sendMessage("Your Necromancer charm granted an extra drop.");
        }
        member.getDailyTaskManager().submitProgressToIdentifier(35, 1);
        member.getAchievementTracker().progress(AchievementData.RAIDER, 1);
        member.getPointsHandler().incrementNecromancerKC(1);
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

    public static void destroyInstance(NecromancerRaidParty party) {
        if (party == null) return;
        party.enteredDungeon(false);
        for (Player member : party.getPlayers()) {
            if (member == null || member.getShadowRaidsParty() != party) continue;
            member.setEnteredShadowRaids(false);
            member.setShadowRaidsParty(null);
            if (member.isRegistered()) {
                member.getPacketSender().sendInterfaceRemoval();
                if (member.getLocation() == Locations.Location.SHADOWS_OF_DARKNESS
                        && member.getPosition().getZ() == party.getHeight()) {
                    member.moveTo(ShadowData.lobbyPosition);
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
