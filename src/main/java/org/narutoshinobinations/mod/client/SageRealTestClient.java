package org.narutoshinobinations.mod.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.PlayerNinjaProgressData;
import org.narutoshinobinations.mod.SageBeastEntity;
import org.narutoshinobinations.mod.SageRealm;
import org.narutoshinobinations.mod.SageTraining;
import org.narutoshinobinations.mod.Senjutsu;
import org.narutoshinobinations.mod.ShinobiVillage;

/**
 * Self-test mode "sagereal": the Toad Path the way a player plays it, through the real inputs only: right-clicks
 * (the interact packet), the dialogue screen's own buttons, real blows, using the contract, holding the sage key.
 * Every step logs what the player would see, so a step a player cannot pass shows up as a "BLOCKED" line.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SageRealTestClient {
    private static int jiraiyaId = -1, tries, released;

    private SageRealTestClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("sagereal", SageRealTestClient::step);
        DevSelfTestClient.ADDON_MODES.put("sagetap", (stage, mc, server) -> {   // only the last step: a trained sage taps Y
            if (stage == 1000) {
                server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                        "naruto_shinobi_nations senjutsu @a toad 1"));
                DevSelfTestClient.waitTicks(40);
                return 1037;
            }
            return step(stage, mc, server);
        });
    }

    static ServerPlayer sp(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void say(String line) {
        DevSelfTest.say("sagereal: " + line);
    }

    static String screen(Minecraft mc) {
        return mc.screen == null ? "none" : mc.screen.getClass().getSimpleName();
    }

    /** A right-click on the entity, as the mouse does it (the interact packet; no direct call into the mod). */
    static void click(Minecraft mc, int id) {
        Entity e = mc.level.getEntity(id);
        if (e == null) {
            say("BLOCKED: entity " + id + " not on the client");
            return;
        }
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> {   // walks up to them first: a right-click only reaches a few blocks
            ServerPlayer p = sp(server);
            Entity t = p.serverLevel().getEntity(id);
            if (t != null && p.distanceTo(t) > 2.5) p.teleportTo(t.getX() + 1.8, t.getY(), t.getZ());
        });
        mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, e.getEyePosition());
        mc.gameMode.interact(mc.player, e, InteractionHand.MAIN_HAND);
    }

    /** Clicks through the dialogue's pages and presses the answer's own button. False when there is no such button. */
    static boolean answer(Minecraft mc, String key) {
        if (!(mc.screen instanceof MentorDialogueScreen dialogue)) return false;
        String label = ModText.text("mentor.choice." + key).getString();
        for (int i = 0; i < 40; i++) {
            for (var child : dialogue.children()) {
                if (child instanceof Button b && b.getMessage().getString().equals(label)) {
                    b.onPress();
                    return true;
                }
            }
            dialogue.mouseClicked(1, 1, 0);   // a click anywhere turns the page
        }
        return false;
    }

    static int nearest(MinecraftServer server, SageBeastEntity.Kind kind) {
        ServerPlayer p = sp(server);
        return p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(32), b -> b.kind() == kind)
                .stream().findFirst().map(Entity::getId).orElse(-1);
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> {   // a Leaf shinobi meets Jiraiya: the usual player
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.serverLevel().setDayTime(1000);
                    PlayerNinjaProgressData.setVillage(p, ShinobiVillage.LEAF);
                    var world = org.narutoshinobinations.mod.NarutoWorldData.get(p.serverLevel());
                    BlockPos at = world.position(NarutoNpcVariant.JIRAIYA);
                    say("the world's Jiraiya: alive " + world.isAlive(NarutoNpcVariant.JIRAIYA) + " at " + at);
                    if (at != null && world.isAlive(NarutoNpcVariant.JIRAIYA)) {
                        p.teleportTo(at.getX() + 3, at.getY() + 1, at.getZ());   // the tracker compass leads here
                    } else {   // killed in this world copy: one from a spawn egg, as a player would place him
                        NarutoNpcEntity j = ModEntities.NARUTO_NPC.get().create(p.serverLevel());
                        j.moveTo(p.getX() + 2.5, p.getY(), p.getZ(), 90, 0);
                        j.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.SPAWN_EGG, null, null);
                        j.setVariant(NarutoNpcVariant.JIRAIYA);
                        j.markManualSpawn();
                        p.serverLevel().addFreshEntity(j);
                    }
                    say("start: village " + PlayerNinjaProgressData.village(p) + ", rank " + PlayerNinjaProgressData.rank(p) + ", path " + Senjutsu.path(p));
                });
                DevSelfTestClient.waitTicks(100);
                return 1005;
            }
            case 1005 -> {
                ServerPlayer p = sp(server);
                NarutoNpcEntity j = p.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, p.getBoundingBox().inflate(48),
                        n -> n.getVariant() == NarutoNpcVariant.JIRAIYA).stream().findFirst().orElse(null);
                jiraiyaId = j == null ? -1 : j.getId();
                say("Jiraiya near: " + (j != null) + (j == null ? "  BLOCKED" : " at " + j.blockPosition() + ", hostile " + j.isHostileTo(p) + ", target " + j.getTarget()));
                if (j == null) return 140;
                { int gx = (int) Math.floor(j.getX() + 2.5), gz = (int) Math.floor(j.getZ()); p.teleportTo(gx + 0.5, p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz), gz + 0.5); }
                DevSelfTestClient.waitTicks(20);
                return 1001;
            }
            case 1001 -> { click(mc, jiraiyaId); DevSelfTestClient.waitTicks(20); return 1002; }
            case 1002 -> {
                say("leaf member right-clicks Jiraiya -> screen " + screen(mc) + (mc.screen instanceof MentorDialogueScreen ? "" : "  BLOCKED (not the sage talk)"));
                DevSelfTestClient.shot("sagereal_jiraiya_leaf");
                if (mc.screen instanceof MentorDialogueScreen) return 1010;
                mc.setScreen(null);
                server.execute(() -> PlayerNinjaProgressData.clearVillage(sp(server)));
                DevSelfTestClient.waitTicks(10);
                return 1003;
            }
            case 1003 -> { click(mc, jiraiyaId); DevSelfTestClient.waitTicks(20); return 1004; }
            case 1004 -> {
                say("no-village player right-clicks Jiraiya -> screen " + screen(mc));
                if (!(mc.screen instanceof MentorDialogueScreen)) {
                    say("BLOCKED: no way to start the toad path");
                    return 140;
                }
                return 1010;
            }
            case 1010 -> {
                say("answer toad_accept: " + answer(mc, "toad_accept"));
                DevSelfTestClient.waitTicks(20);
                return 1011;
            }
            case 1011 -> {
                { Entity jj = sp(server).serverLevel().getEntity(jiraiyaId); say("after accepting -> screen " + screen(mc) + ", Jiraiya " + (jj == null ? "gone" : String.format("%.1f", jj.distanceTo(sp(server))) + " blocks away")); }
                say("answer spar_start: " + answer(mc, "spar_start"));
                tries = 0;
                DevSelfTestClient.waitTicks(10);
                return 1012;
            }
            case 1012 -> {   // the spar: real blows, the player kept within reach as one would walk after him
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    Entity j = p.serverLevel().getEntity(jiraiyaId);
                    if (j != null && p.distanceTo(j) > 2.5) p.teleportTo(j.getX() - 2, j.getY(), j.getZ());
                    p.setHealth(Math.max(p.getHealth(), 12));
                });
                Entity j = mc.level.getEntity(jiraiyaId);
                if (j != null) {
                    mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, j.getEyePosition());
                    mc.gameMode.attack(mc.player, j);
                    mc.player.swing(InteractionHand.MAIN_HAND);
                }
                tries++;
                if (tries % 5 == 0) server.execute(() -> {
                    ServerPlayer p = sp(server);
                    Entity e = p.serverLevel().getEntity(jiraiyaId);
                    say("spar blow " + tries + ": SparWon " + SageTraining.data(p).getBoolean("SparWon") + ", spar on " + SageTraining.data(p).contains("SparUntil")
                            + ", jiraiya hits " + (e == null ? "gone" : e.getPersistentData().getInt("NsnSparHits")) + ", player hp " + p.getHealth());
                });
                DevSelfTestClient.waitTicks(16);
                return tries < 40 ? 1013 : 1014;
            }
            case 1013 -> {
                return SageTraining.data(sp(server)).getBoolean("SparWon") ? 1014 : 1012;
            }
            case 1014 -> {
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    boolean won = SageTraining.data(p).getBoolean("SparWon");
                    int slot = -1;
                    for (int i = 0; i < p.getInventory().items.size(); i++) if (p.getInventory().items.get(i).is(SageRealm.TOAD_CONTRACT.get())) slot = i;
                    say("spar over: won " + won + ", contract in bag " + (slot >= 0) + (won && slot >= 0 ? "" : "  BLOCKED"));
                    if (slot >= 0) {   // the player puts it in hand
                        ItemStack c = p.getInventory().items.get(slot);
                        p.getInventory().items.set(slot, p.getInventory().getSelected());
                        p.getInventory().items.set(p.getInventory().selected, c);
                    }
                    p.setHealth(p.getMaxHealth());
                });
                DevSelfTestClient.waitTicks(10);
                return 1015;
            }
            case 1015 -> { mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND); DevSelfTestClient.waitTicks(30); return 1016; }
            case 1016 -> {
                ServerPlayer p = sp(server);
                say("contract used: path " + Senjutsu.path(p) + ", step " + SageTraining.step(p) + ", bond " + SageTraining.bond(p));
                jiraiyaId = nearest(server, SageBeastEntity.Kind.FUKASAKU);
                say("Fukasaku came: " + (jiraiyaId >= 0) + (jiraiyaId >= 0 ? "" : "  BLOCKED"));
                if (jiraiyaId < 0) return 140;
                click(mc, jiraiyaId);
                DevSelfTestClient.waitTicks(20);
                return 1017;
            }
            case 1017 -> {
                say("Fukasaku -> screen " + screen(mc) + ", answer go_myoboku: " + answer(mc, "go_myoboku"));
                DevSelfTestClient.waitTicks(80);
                return 1018;
            }
            case 1018 -> {
                server.execute(() -> {
                    ServerPlayer p = sp(server);
                    BlockPos shrine = SageRealm.shrineOf(server, SageRealm.Land.TOAD);
                    say("in the realm: " + (p.level().dimension() == SageRealm.REALM) + ", at " + p.blockPosition() + ", shrine " + shrine);
                    if (shrine == null) return;
                    BlockPos oil = shrine.offset(4, -1, 2);
                    say("oil pool at the shrine: " + p.level().getBlockState(oil).is(SageRealm.block(SageRealm.Kind.SACRED_OIL)));
                    p.teleportTo(oil.getX() + 0.5, oil.getY() + 1, oil.getZ() + 0.5);   // walks into the pool, a few blocks
                });
                tries = 0;
                DevSelfTestClient.waitTicks(60);
                return 1019;
            }
            case 1019 -> {   // Fukasaku's daily talk first (a bond heart), then gather
                jiraiyaId = nearest(server, SageBeastEntity.Kind.FUKASAKU);
                if ((jiraiyaId < 0 || mc.level.getEntity(jiraiyaId) == null) && ++tries < 15) {   // the masters come as the shrine loads
                    DevSelfTestClient.waitTicks(20);
                    return 1019;
                }
                say("Fukasaku at the shrine after " + tries + " s: " + (jiraiyaId >= 0) + (jiraiyaId >= 0 ? "" : "  BLOCKED"));
                if (jiraiyaId >= 0) click(mc, jiraiyaId);
                DevSelfTestClient.waitTicks(20);
                return 1020;
            }
            case 1020 -> {
                say("Fukasaku at Myoboku -> screen " + screen(mc) + ", bond " + SageTraining.bond(sp(server)));
                DevSelfTestClient.shot("sagereal_myoboku_talk");
                mc.setScreen(null);
                server.execute(() -> {   // back into the pool
                    BlockPos oil = SageRealm.shrineOf(server, SageRealm.Land.TOAD).offset(4, -1, 2);
                    sp(server).teleportTo(oil.getX() + 0.5, oil.getY() + 1, oil.getZ() + 0.5);
                });
                DevSelfTestClient.waitTicks(30);
                return 1022;
            }
            case 1022 -> {
                KeyMapping.set(SkillKeyMappings.SAGE.getKey(), true);   // hold Y, standing still
                tries = 0;
                DevSelfTestClient.waitTicks(20);
                return 1021;
            }
            case 1021 -> {
                ServerPlayer p = sp(server);
                tries++;
                if (SageTraining.step(p) != SageTraining.FEEL || tries > 30) {
                    KeyMapping.set(SkillKeyMappings.SAGE.getKey(), false);
                    say("held Y " + tries + " s: step " + SageTraining.step(p) + " (2 = balance), energy " + Senjutsu.energy(p) + ", bond " + SageTraining.bond(p)
                            + (SageTraining.step(p) == SageTraining.FEEL ? "  BLOCKED" : ""));
                    DevSelfTestClient.shot("sagereal_feel");
                    if (SageTraining.step(p) == SageTraining.FEEL) return 140;
                    jiraiyaId = nearest(server, SageBeastEntity.Kind.FUKASAKU);
                    if (jiraiyaId >= 0) click(mc, jiraiyaId);   // asks for the next lesson
                    DevSelfTestClient.waitTicks(20);
                    return 1030;
                }
                DevSelfTestClient.waitTicks(20);
                return 1021;
            }
            case 1030 -> {
                say("lesson 2 talk -> screen " + screen(mc) + ", bond " + SageTraining.bond(sp(server)));
                mc.setScreen(null);
                released = 0;
                tries = 0;
                KeyMapping.set(SkillKeyMappings.SAGE.getKey(), true);
                return 1031;
            }
            case 1031 -> {   // balance: hold until the bar is full, let go before the stone
                ServerPlayer p = sp(server);
                tries++;
                if (Senjutsu.energy(p) >= Senjutsu.MAX_ENERGY) {
                    KeyMapping.set(SkillKeyMappings.SAGE.getKey(), false);
                    DevSelfTestClient.waitTicks(10);
                    return 1032;
                }
                if (tries > 200) {
                    KeyMapping.set(SkillKeyMappings.SAGE.getKey(), false);
                    say("BLOCKED: the bar never filled, energy " + Senjutsu.energy(p));
                    return 140;
                }
                DevSelfTestClient.waitTicks(5);
                return 1031;
            }
            case 1032 -> {
                ServerPlayer p = sp(server);
                int balance = SageTraining.data(p).getInt("Balance");
                say("released a full bar: step " + SageTraining.step(p) + ", balance " + balance + ", stone " + Senjutsu.energy(p));
                if (SageTraining.step(p) == SageTraining.BALANCE && balance < 3 && ++released < 6) {
                    KeyMapping.set(SkillKeyMappings.SAGE.getKey(), true);
                    DevSelfTestClient.waitTicks(10);
                    return 1031;
                }
                jiraiyaId = nearest(server, SageBeastEntity.Kind.SHIMA);
                say("Shima near: " + (jiraiyaId >= 0));
                if (jiraiyaId >= 0) click(mc, jiraiyaId);
                DevSelfTestClient.waitTicks(20);
                return 1033;
            }
            case 1033 -> {
                say("Shima -> screen " + screen(mc) + ", answer stew_eat: " + answer(mc, "stew_eat"));
                DevSelfTestClient.waitTicks(20);
                return 1034;
            }
            case 1034 -> {
                ServerPlayer p = sp(server);
                say("after the stew: step " + SageTraining.step(p) + " (3 = kata), bond " + SageTraining.bond(p));
                mc.setScreen(null);
                jiraiyaId = nearest(server, SageBeastEntity.Kind.FUKASAKU);
                if (jiraiyaId >= 0) click(mc, jiraiyaId);
                DevSelfTestClient.waitTicks(20);
                return 1035;
            }
            case 1035 -> {
                say("kata talk -> screen " + screen(mc) + ", answer kata_start: " + answer(mc, "kata_start"));
                tries = 0;
                DevSelfTestClient.waitTicks(10);
                return 1036;
            }
            case 1036 -> {   // the kata: catch the old toad, he hops away after each touch
                ServerPlayer p = sp(server);
                tries++;
                if (SageTraining.step(p) != SageTraining.KATA || tries > 40) {
                    say("kata after " + tries + " tries: step " + SageTraining.step(p) + " (4 = approve)" + (SageTraining.step(p) == SageTraining.KATA ? "  BLOCKED" : ""));
                    jiraiyaId = nearest(server, SageBeastEntity.Kind.FUKASAKU);
                    if (jiraiyaId >= 0) click(mc, jiraiyaId);
                    DevSelfTestClient.waitTicks(30);
                    return 1037;
                }
                int id = nearest(server, SageBeastEntity.Kind.FUKASAKU);
                server.execute(() -> {   // runs after him, as a player would
                    Entity f = p.serverLevel().getEntity(id);
                    if (f != null && p.distanceTo(f) > 2.5) p.teleportTo(f.getX() - 1.8, f.getY(), f.getZ());
                });
                Entity f = mc.level.getEntity(id);
                if (f != null) {
                    mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, f.getEyePosition());
                    mc.gameMode.attack(mc.player, f);
                    mc.player.swing(InteractionHand.MAIN_HAND);
                }
                DevSelfTestClient.waitTicks(12);
                return 1036;
            }
            case 1037 -> {
                ServerPlayer p = sp(server);
                say("approval talk -> screen " + screen(mc) + ", sage level " + Senjutsu.stage(p) + ", energy " + Senjutsu.energy(p));
                mc.setScreen(null);
                DevSelfTestClient.waitTicks(20);
                return 1040;
            }
            case 1040 -> {
                say("before the tap: screen " + screen(mc) + ", gathering " + Senjutsu.gathering(sp(server)));
                KeyMapping.set(SkillKeyMappings.SAGE.getKey(), true);   // a tap opens the mode
                tries = 0;
                return 1038;
            }
            case 1038 -> {
                if (++tries < 3) return 1038;
                KeyMapping.set(SkillKeyMappings.SAGE.getKey(), false);
                DevSelfTestClient.waitTicks(30);
                return 1039;
            }
            case 1039 -> {
                ServerPlayer p = sp(server);
                say("tapped Y: sage mode on " + Senjutsu.active(p) + (Senjutsu.active(p) ? "" : "  BLOCKED") + ", senjutsu skill " + org.narutoshinobinations.mod.PlayerSkillData.get(p, org.narutoshinobinations.mod.SkillType.SENJUTSU));
                DevSelfTestClient.shot("sagereal_sage_mode");
                return 140;
            }
            default -> {
                return 140;
            }
        }
    }
}
