package org.narutoshinobinations.mod.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.GeneticData;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.PlayerNinjaProgressData;
import org.narutoshinobinations.mod.SageBeastEntity;
import org.narutoshinobinations.mod.SageRealm;
import org.narutoshinobinations.mod.SageTraining;
import org.narutoshinobinations.mod.Senjutsu;
import org.narutoshinobinations.mod.ShinobiVillage;

import static org.narutoshinobinations.mod.client.SageRealTestClient.answer;
import static org.narutoshinobinations.mod.client.SageRealTestClient.click;
import static org.narutoshinobinations.mod.client.SageRealTestClient.nearest;
import static org.narutoshinobinations.mod.client.SageRealTestClient.screen;
import static org.narutoshinobinations.mod.client.SageRealTestClient.sp;

/**
 * Self-test modes "snakereal" and "slugreal": the Snake and Slug Paths through real inputs (right-clicks, dialogue
 * buttons, real blows, using the contract, the sage key, turning to face the blind trial's flash). Shortcuts, each
 * logged: the Master Alchemist title is granted (a long alchemy grind of its own), a water bottle is handed over, and
 * one game day is skipped where the bond needs tomorrow's talk (a player sleeps or waits). "BLOCKED" marks a failure.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SnakeSlugRealTestClient {
    private static int npcId = -1, tries;
    private static long lastPing;
    private static String mode = "";

    private SnakeSlugRealTestClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("snakereal", (stage, mc, server) -> { mode = "snakereal"; return snake(stage, mc, server); });
        DevSelfTestClient.ADDON_MODES.put("slugreal", (stage, mc, server) -> { mode = "slugreal"; return slug(stage, mc, server); });
    }

    private static void say(String line) {
        DevSelfTest.say(mode + ": " + line);
    }

    /** One from a spawn egg next to the player (the world's own may be dead in this copy). */
    private static void spawn(MinecraftServer server, NarutoNpcVariant variant) {
        server.execute(() -> {
            ServerPlayer p = sp(server);
            NarutoNpcEntity n = ModEntities.NARUTO_NPC.get().create(p.serverLevel());
            n.moveTo(p.getX() + 2.5, p.getY(), p.getZ(), 90, 0);
            n.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.SPAWN_EGG, null, null);
            n.setVariant(variant);
            n.markManualSpawn();
            p.serverLevel().addFreshEntity(n);
        });
    }

    private static int find(MinecraftServer server, NarutoNpcVariant variant) {
        ServerPlayer p = sp(server);
        NarutoNpcEntity n = p.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, p.getBoundingBox().inflate(48), e -> e.getVariant() == variant)
                .stream().findFirst().orElse(null);
        if (n == null) return -1;
        say(variant.key() + " near at " + n.blockPosition() + ", hostile " + n.isHostileTo(p));
        int gx = (int) Math.floor(n.getX() + 2.5), gz = (int) Math.floor(n.getZ());
        p.teleportTo(gx + 0.5, p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz), gz + 0.5);
        return n.getId();
    }

    /** The player puts the item in hand (swaps it into the selected slot); false when it is not in the bag. */
    private static boolean toHand(ServerPlayer p, Item item) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            if (!inv.items.get(i).is(item)) continue;
            ItemStack c = inv.items.get(i);
            inv.items.set(i, inv.getSelected());
            inv.items.set(inv.selected, c);
            return true;
        }
        return false;
    }

    /** An empty hand: the held stack goes to a free slot of the bag. */
    private static void emptyHand(ServerPlayer p) {
        var inv = p.getInventory();
        ItemStack held = inv.getSelected();
        if (held.isEmpty()) return;
        for (int i = 0; i < inv.items.size(); i++) {   // any free slot but the held one (add() would put it straight back)
            if (i != inv.selected && inv.items.get(i).isEmpty()) {
                inv.items.set(i, held);
                inv.items.set(inv.selected, ItemStack.EMPTY);
                return;
            }
        }
        inv.items.set(inv.selected, ItemStack.EMPTY);
        p.drop(held, false);
    }

    private static int beastOrWait(MinecraftServer server, SageBeastEntity.Kind kind, Minecraft mc, int again) {
        npcId = nearest(server, kind);
        if ((npcId < 0 || mc.level.getEntity(npcId) == null) && ++tries < 15) {
            DevSelfTestClient.waitTicks(20);
            return again;
        }
        say(kind + " at the shrine after " + tries + " s: " + (npcId >= 0) + (npcId >= 0 ? "" : "  BLOCKED"));
        return npcId < 0 ? 140 : -1;
    }

    // ------------------------------------------------------------------ the Snake Path

    private static int snake(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> {   // a ninja of no village: Orochimaru talks only to the ones he spares
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.serverLevel().setDayTime(1000);
                    PlayerNinjaProgressData.clearVillage(p);
                    p.setHealth(p.getMaxHealth());
                    say("start: village " + PlayerNinjaProgressData.village(p) + ", former " + PlayerNinjaProgressData.formerVillage(p) + ", path " + Senjutsu.path(p));
                });
                spawn(server, NarutoNpcVariant.OROCHIMARU);
                DevSelfTestClient.waitTicks(100);
                return 1001;
            }
            case 1001 -> {
                npcId = find(server, NarutoNpcVariant.OROCHIMARU);
                if (npcId < 0) { say("BLOCKED: Orochimaru not found"); return 140; }
                DevSelfTestClient.waitTicks(20);
                return 1002;
            }
            case 1002 -> { click(mc, npcId); DevSelfTestClient.waitTicks(20); return 1003; }
            case 1003 -> {
                say("right-click Orochimaru -> screen " + screen(mc) + (mc.screen instanceof MentorDialogueScreen ? "" : "  BLOCKED"));
                DevSelfTestClient.shot("snakereal_orochimaru");
                say("answer oro_what: " + answer(mc, "oro_what"));
                DevSelfTestClient.waitTicks(20);
                return 1004;
            }
            case 1004 -> {
                say("answer oro_accept: " + answer(mc, "oro_accept"));
                DevSelfTestClient.waitTicks(20);
                return 1005;
            }
            case 1005 -> {
                mc.setScreen(null);
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    boolean has = toHand(p, SageRealm.SNAKE_CONTRACT.get());
                    say("contract in bag: " + has + (has ? "" : "  BLOCKED") + ", accepted " + SageTraining.data(p).getBoolean("OroAccepted"));
                });
                DevSelfTestClient.waitTicks(10);
                return 1006;
            }
            case 1006 -> { mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND); DevSelfTestClient.waitTicks(30); return 1007; }
            case 1007 -> {
                ServerPlayer p = sp(server);
                say("signed: path " + Senjutsu.path(p) + ", step " + SageTraining.step(p) + ", bond " + SageTraining.bond(p) + ", hp " + p.getHealth()
                        + (Senjutsu.path(p) == Senjutsu.Path.SNAKE ? "" : "  BLOCKED"));
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);   // again: Ryuchi
                DevSelfTestClient.waitTicks(80);
                return 1008;
            }
            case 1008 -> {
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    BlockPos shrine = SageRealm.shrineOf(server, SageRealm.Land.SNAKE);
                    say("in Ryuchi: " + (p.level().dimension() == SageRealm.REALM) + ", at " + p.blockPosition() + ", shrine " + shrine
                            + (p.level().dimension() == SageRealm.REALM ? "" : "  BLOCKED"));
                    if (shrine != null) p.teleportTo(shrine.getX() + 3.5, shrine.getY(), shrine.getZ() + 3.5);   // on the court, crystals on the pillars
                });
                tries = 0;
                DevSelfTestClient.waitTicks(60);
                return 1009;
            }
            case 1009 -> {
                int r = beastOrWait(server, SageBeastEntity.Kind.WHITE_SNAKE_SAGE, mc, 1009);
                if (r >= 0) return r;
                click(mc, npcId);
                DevSelfTestClient.waitTicks(20);
                return 1010;
            }
            case 1010 -> {
                say("White Snake Sage -> screen " + screen(mc) + ", bond " + SageTraining.bond(sp(server)));
                mc.setScreen(null);
                server.execute(() -> {
                    BlockPos shrine = SageRealm.shrineOf(server, SageRealm.Land.SNAKE);
                    sp(server).teleportTo(shrine.getX() + 3.5, shrine.getY(), shrine.getZ() + 3.5);
                });
                DevSelfTestClient.waitTicks(30);
                return 1011;
            }
            case 1011 -> {
                KeyMapping.set(SkillKeyMappings.SAGE.getKey(), true);   // hold Y, standing still, a crystal in sight
                tries = 0;
                DevSelfTestClient.waitTicks(20);
                return 1012;
            }
            case 1012 -> {
                ServerPlayer p = sp(server);
                if (SageTraining.step(p) == SageTraining.FEEL && ++tries <= 30) {
                    DevSelfTestClient.waitTicks(20);
                    return 1012;
                }
                KeyMapping.set(SkillKeyMappings.SAGE.getKey(), false);
                say("held Y " + tries + " s: step " + SageTraining.step(p) + " (2 = blind), energy " + Senjutsu.energy(p) + ", bond " + SageTraining.bond(p)
                        + (SageTraining.step(p) == SageTraining.FEEL ? "  BLOCKED" : ""));
                if (SageTraining.step(p) == SageTraining.FEEL) return 140;
                click(mc, npcId);
                DevSelfTestClient.waitTicks(20);
                return 1013;
            }
            case 1013 -> {
                say("blind talk -> screen " + screen(mc) + ", answer blind_start: " + answer(mc, "blind_start"));
                mc.setScreen(null);
                tries = 0;
                lastPing = System.currentTimeMillis();
                return 1014;
            }
            case 1014 -> {   // blinded: the edge flashes toward the attack, the player turns that way
                ServerPlayer p = sp(server);
                long[] ping = Senjutsu.PINGS.get(-1);
                if (ping != null && ping[0] > lastPing) {
                    lastPing = ping[0];
                    mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(Double.longBitsToDouble(ping[1]), mc.player.getEyeY(), Double.longBitsToDouble(ping[2])));
                }
                tries++;
                if (tries % 200 == 0) say("blind: dodged " + SageTraining.data(p).getInt("BlindOk") + ", missed " + SageTraining.data(p).getInt("BlindMiss"));
                if (SageTraining.step(p) == SageTraining.BALANCE && SageTraining.data(p).contains("BlindUntil") && tries < 1800) {
                    DevSelfTestClient.waitTicks(1);
                    return 1014;
                }
                say("blind over after " + tries + " ticks: step " + SageTraining.step(p) + " (4 = approve), bond " + SageTraining.bond(p)
                        + (SageTraining.step(p) == SageTraining.APPROVE ? "" : "  BLOCKED"));
                DevSelfTestClient.shot("snakereal_blind");
                if (SageTraining.step(p) != SageTraining.APPROVE) return 140;
                tries = 0;
                return 1015;
            }
            case 1015 -> {   // the approval wants 5 hearts: one more daily talk (a game day later)
                click(mc, npcId);
                DevSelfTestClient.waitTicks(20);
                return 1016;
            }
            case 1016 -> {
                ServerPlayer p = sp(server);
                say("same-day talk -> screen " + screen(mc) + ", step " + SageTraining.step(p) + ", bond " + SageTraining.bond(p));
                mc.setScreen(null);
                if (SageTraining.step(p) == SageTraining.APPROVE) {
                    if (++tries > 3) { say("BLOCKED: no approval after 3 days"); return 140; }
                    server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time add 24000"));
                    say("SHORTCUT: one game day passes (the player sleeps or waits)");
                    DevSelfTestClient.waitTicks(20);
                    return 1015;
                }
                return 1020;
            }
            default -> {
                return tap(stage, mc, server, "snakereal");
            }
        }
    }

    // ------------------------------------------------------------------ the Slug Path

    private static int tsunadeWaits;

    private static int slug(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> {
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.serverLevel().setDayTime(1000);
                    PlayerNinjaProgressData.setVillage(p, ShinobiVillage.LEAF);
                    GeneticData.setTitle(p, 3);
                    p.setHealth(p.getMaxHealth());
                    say("SHORTCUT: Master Alchemist title granted (title now " + GeneticData.title(p) + "); village " + PlayerNinjaProgressData.village(p));
                    // the one Tsunade lives in Konoha, in the shinobi world (a second one may not be born)
                    net.minecraft.server.level.ServerLevel shinobi = server.getLevel(org.narutoshinobinations.mod.ShinobiDimensions.SHINOBI_WORLD);
                    var world = org.narutoshinobinations.mod.NarutoWorldData.get(shinobi);
                    BlockPos at = world.position(NarutoNpcVariant.TSUNADE);
                    say("the world's Tsunade: alive " + world.isAlive(NarutoNpcVariant.TSUNADE) + " at " + at);
                    if (at != null && world.isAlive(NarutoNpcVariant.TSUNADE)) p.teleportTo(shinobi, at.getX() + 3, at.getY() + 1, at.getZ(), p.getYRot(), p.getXRot());   // in Konoha, as a player walks there
                });
                DevSelfTestClient.waitTicks(100);
                return 1030;
            }
            case 1030 -> {
                ServerPlayer p = sp(server);
                java.util.UUID id = org.narutoshinobinations.mod.NarutoWorldData.get(p.serverLevel()).uuid(NarutoNpcVariant.TSUNADE);
                if (id != null && p.serverLevel().getEntity(id) instanceof NarutoNpcEntity her) {   // she walks about Konoha: go where she is now
                    say("Tsunade is at " + her.blockPosition());
                    p.teleportTo(her.getX() + 3, her.getY() + 1, her.getZ());
                }
                boolean near = !p.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, p.getBoundingBox().inflate(48), e -> e.getVariant() == NarutoNpcVariant.TSUNADE).isEmpty();
                if (!near && ++tsunadeWaits < 15) {   // Konoha's entities load a while after the teleport
                    DevSelfTestClient.waitTicks(40);
                    return 1030;
                }
                say("Tsunade near after " + tsunadeWaits + " waits: " + near);
                if (!near) spawn(server, NarutoNpcVariant.TSUNADE);   // none left in this world copy: from a spawn egg
                DevSelfTestClient.waitTicks(100);
                return 1001;
            }
            case 1001 -> {
                npcId = find(server, NarutoNpcVariant.TSUNADE);
                if (npcId < 0) {
                    ServerPlayer p = sp(server);
                    java.util.UUID tid = org.narutoshinobinations.mod.NarutoWorldData.get(p.serverLevel()).uuid(NarutoNpcVariant.TSUNADE);
                    var her = tid == null ? null : p.serverLevel().getEntity(tid);
                    if (tsunadeWaits < 100) {   // the Hokage went home to her office (maybe an unloaded chunk): follow her there once
                        tsunadeWaits = 100;
                        BlockPos to;
                        if (her != null) to = her.blockPosition();
                        else {
                            BlockPos c = org.narutoshinobinations.mod.ShinobiMapZones.forFaction(NarutoNpcVariant.TSUNADE.faction()).horizontalCenter();
                            p.serverLevel().getChunk(c.getX() >> 4, c.getZ() >> 4);
                            to = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c);
                        }
                        say("Tsunade went to " + to + "; following");
                        p.teleportTo(to.getX() + 3, to.getY() + 1, to.getZ());
                        DevSelfTestClient.waitTicks(100);
                        return 1001;
                    }
                    say("  her entity: " + (her == null ? "none" : her.blockPosition() + " removed " + her.getRemovalReason() + " dist " + (int) her.distanceTo(p)) + ", player " + p.blockPosition() + " in " + p.serverLevel().dimension().location());
                    say("BLOCKED: Tsunade not found; near: " + p.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, p.getBoundingBox().inflate(48), e -> true)
                            .stream().map(e -> e.getVariant().key()).toList());
                    return 140;
                }
                DevSelfTestClient.waitTicks(20);
                return 1002;
            }
            case 1002 -> { click(mc, npcId); DevSelfTestClient.waitTicks(20); return 1003; }
            case 1003 -> {
                say("right-click Tsunade -> screen " + screen(mc) + (mc.screen instanceof MentorDialogueScreen ? "" : "  BLOCKED"));
                DevSelfTestClient.shot("slugreal_tsunade");
                say("answer slug_accept: " + answer(mc, "slug_accept"));
                DevSelfTestClient.waitTicks(20);
                return 1004;
            }
            case 1004 -> {
                mc.setScreen(null);
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    boolean has = toHand(p, SageRealm.SLUG_CONTRACT.get());
                    say("contract in bag: " + has + (has ? "" : "  BLOCKED"));
                });
                DevSelfTestClient.waitTicks(10);
                return 1005;
            }
            case 1005 -> { mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND); DevSelfTestClient.waitTicks(30); return 1006; }
            case 1006 -> {
                ServerPlayer p = sp(server);
                say("signed: path " + Senjutsu.path(p) + ", step " + SageTraining.step(p) + ", bond " + SageTraining.bond(p)
                        + (Senjutsu.path(p) == Senjutsu.Path.SLUG ? "" : "  BLOCKED"));
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);   // again: Shikkotsu
                DevSelfTestClient.waitTicks(80);
                return 1007;
            }
            case 1007 -> {
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    BlockPos shrine = SageRealm.shrineOf(server, SageRealm.Land.SLUG);
                    say("in Shikkotsu: " + (p.level().dimension() == SageRealm.REALM) + ", at " + p.blockPosition() + ", shrine " + shrine
                            + (p.level().dimension() == SageRealm.REALM ? "" : "  BLOCKED"));
                    if (shrine == null) return;
                    BlockPos spring = shrine.offset(4, -1, 2);
                    say("healing spring at the shrine: " + p.level().getBlockState(spring).is(SageRealm.block(SageRealm.Kind.HEALING_SPRING)));
                });
                tries = 0;
                DevSelfTestClient.waitTicks(60);
                return 1008;
            }
            case 1008 -> {
                int r = beastOrWait(server, SageBeastEntity.Kind.KATSUYU, mc, 1008);
                if (r >= 0) return r;
                click(mc, npcId);
                DevSelfTestClient.waitTicks(20);
                return 1009;
            }
            case 1009 -> {
                say("Katsuyu -> screen " + screen(mc) + ", bond " + SageTraining.bond(sp(server)));
                mc.setScreen(null);
                server.execute(() -> {   // walks into the spring
                    BlockPos s = SageRealm.shrineOf(server, SageRealm.Land.SLUG).offset(4, -1, 2);
                    sp(server).teleportTo(s.getX() + 0.5, s.getY() + 1, s.getZ() + 0.5);
                });
                DevSelfTestClient.waitTicks(30);
                return 1010;
            }
            case 1010 -> {
                KeyMapping.set(SkillKeyMappings.SAGE.getKey(), true);
                tries = 0;
                DevSelfTestClient.waitTicks(20);
                return 1011;
            }
            case 1011 -> {
                ServerPlayer p = sp(server);
                if (SageTraining.step(p) == SageTraining.FEEL && ++tries <= 30) {
                    DevSelfTestClient.waitTicks(20);
                    return 1011;
                }
                KeyMapping.set(SkillKeyMappings.SAGE.getKey(), false);
                say("held Y " + tries + " s in the spring: step " + SageTraining.step(p) + " (2 = heal), energy " + Senjutsu.energy(p) + ", bond " + SageTraining.bond(p)
                        + (SageTraining.step(p) == SageTraining.FEEL ? "  BLOCKED" : ""));
                if (SageTraining.step(p) == SageTraining.FEEL) return 140;
                tries = 0;
                DevSelfTestClient.waitTicks(10);
                return 1012;
            }
            case 1012 -> {   // someone hurt: a cow the player strikes once
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    emptyHand(p);
                    var cow = EntityType.COW.create(p.serverLevel());
                    cow.moveTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0);
                    p.serverLevel().addFreshEntity(cow);
                    npcId = cow.getId();
                });
                DevSelfTestClient.waitTicks(20);
                return 1013;
            }
            case 1013 -> {
                Entity cow = mc.level.getEntity(npcId);
                if (cow == null) { say("BLOCKED: no cow on the client"); return 140; }
                mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, cow.getEyePosition());
                mc.gameMode.attack(mc.player, cow);
                mc.player.swing(InteractionHand.MAIN_HAND);
                DevSelfTestClient.waitTicks(20);
                return 1014;
            }
            case 1014 -> { click(mc, npcId); DevSelfTestClient.waitTicks(20); return 1015; }
            case 1015 -> {
                ServerPlayer p = sp(server);
                tries++;
                var cowS = p.serverLevel().getEntity(npcId) instanceof net.minecraft.world.entity.LivingEntity l ? l : null;
                say("  cow: " + (cowS == null ? "none on server" : (int) cowS.getHealth() + "/" + (int) cowS.getMaxHealth() + " at " + (int) cowS.distanceTo(p) + " m") + ", hand " + p.getMainHandItem());
                say("heal touch " + tries + ": heals " + SageTraining.data(p).getInt("Heals") + ", step " + SageTraining.step(p) + ", energy " + Senjutsu.energy(p));
                if (SageTraining.step(p) == SlugHeal.HEAL && tries < 8) return 1013;
                say("healing over: step " + SageTraining.step(p) + " (4 = approve), bond " + SageTraining.bond(p) + (SageTraining.step(p) == SageTraining.APPROVE ? "" : "  BLOCKED"));
                if (SageTraining.step(p) != SageTraining.APPROVE) return 140;
                server.execute(() -> {   // a bottle of clean water, Katsuyu's favourite gift (filled at any water)
                    ServerPlayer sp = sp(server);
                    sp.getInventory().add(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER));
                    toHand(sp, Items.POTION);
                });
                DevSelfTestClient.waitTicks(10);
                return 1016;
            }
            case 1016 -> {
                int id = nearest(server, SageBeastEntity.Kind.KATSUYU);
                if (id >= 0) click(mc, id);
                npcId = id;
                DevSelfTestClient.waitTicks(20);
                return 1017;
            }
            case 1017 -> {
                say("gave water -> screen " + screen(mc) + ", bond " + SageTraining.bond(sp(server)));
                mc.setScreen(null);
                click(mc, npcId);
                DevSelfTestClient.waitTicks(20);
                return 1018;
            }
            case 1018 -> {
                ServerPlayer p = sp(server);
                say("approval talk -> screen " + screen(mc) + ", step " + SageTraining.step(p) + ", bond " + SageTraining.bond(p));
                mc.setScreen(null);
                return 1020;
            }
            default -> {
                return tap(stage, mc, server, "slugreal");
            }
        }
    }

    /** The slugs' healing step number (SlugPath.HEAL is the shared second step). */
    private static final class SlugHeal {
        static final int HEAL = SageTraining.BALANCE;
    }

    /** Last: a tap of Y opens the mode. */
    private static int tap(int stage, Minecraft mc, MinecraftServer server, String name) {
        switch (stage) {
            case 1020 -> {
                ServerPlayer p = sp(server);
                say("before the tap: sage stage " + Senjutsu.stage(p) + ", energy " + Senjutsu.energy(p) + ", step " + SageTraining.step(p));
                mc.setScreen(null);
                DevSelfTestClient.waitTicks(20);
                return 1021;
            }
            case 1021 -> {
                KeyMapping.set(SkillKeyMappings.SAGE.getKey(), true);
                tries = 0;
                return 1022;
            }
            case 1022 -> {
                if (++tries < 3) return 1022;
                KeyMapping.set(SkillKeyMappings.SAGE.getKey(), false);
                DevSelfTestClient.waitTicks(30);
                return 1023;
            }
            case 1023 -> {
                ServerPlayer p = sp(server);
                say("tapped Y: sage mode on " + Senjutsu.active(p) + (Senjutsu.active(p) ? "" : "  BLOCKED"));
                DevSelfTestClient.shot(name + "_sage_mode");
                return 140;
            }
            default -> {
                say("BLOCKED: unknown stage " + stage);
                return 140;
            }
        }
    }
}
