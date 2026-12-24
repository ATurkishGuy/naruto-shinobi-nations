package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.KaguyaAshBones;
import org.narutoshinobinations.mod.KaguyaDimensionSeal;
import org.narutoshinobinations.mod.KaguyaTechnique;
import org.narutoshinobinations.mod.KinshikiForm;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.ModItems;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.OtsutsukiLineage;
import org.narutoshinobinations.mod.PlayerSkillData;

/** Self-test mode "kaguya" (second line of run/nsn_selftest.txt): the form, the Ash Bones on three zombies (bare,
 * armoured, then bound by her hair and struck through Yomotsu), and three dimensions with their undo, seen from above.
 * Pictures: run/screenshots/nsn_kag_*.png. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class KaguyaSelfTestClient {
    /** One step: what to do (on the server, with the player), the camera after it, how long to wait, a picture or not. */
    private record Step(Consumer<ServerPlayer> server, CameraType camera, float yaw, float pitch, int ticks, String shot) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<LivingEntity> ZOMBIES = new ArrayList<>();
    private static double px, py, pz;
    private static int index, oldFov = 70;

    private KaguyaSelfTestClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("kaguya", (st, mc, sv) -> { if (st == 1000) { swingOnly = false; test123 = false; } return step(st, mc, sv); });
        DevSelfTestClient.ADDON_MODES.put("kinshiki_swing", (st, mc, sv) -> { if (st == 1000) { swingOnly = true; test123 = false; } return step(st, mc, sv); });
        DevSelfTestClient.ADDON_MODES.put("otsutsuki_123", (st, mc, sv) -> { if (st == 1000) { swingOnly = false; test123 = true; test126 = false; } return step(st, mc, sv); });
        DevSelfTestClient.ADDON_MODES.put("kaguya_129", (st, mc, sv) -> { if (st == 1000) { swingOnly = false; test123 = false; test126 = false; test129 = true; } return step(st, mc, sv); });
        DevSelfTestClient.ADDON_MODES.put("otsutsuki_126", (st, mc, sv) -> { if (st == 1000) { swingOnly = false; test123 = false; test126 = true; } return step(st, mc, sv); });
        DevSelfTestClient.ADDON_MODES.put("otsutsuki_130", (st, mc, sv) -> { if (st == 1000) { swingOnly = test123 = test126 = test129 = false; test130 = true; } return step(st, mc, sv); });
    }

    private static void face(ServerPlayer p, LivingEntity at) {
        double dx = at.getX() - p.getX(), dz = at.getZ() - p.getZ(), dy = at.getY() + at.getBbHeight() * 0.55 - p.getEyeY();
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        p.connection.teleport(px, py, pz, yaw, pitch);
        p.setYRot(yaw);
        p.setXRot(pitch);
        p.setYHeadRot(yaw);
    }

    private static void fuel(ServerPlayer p) {
        PlayerSkillData.restoreChakra(p, 100000);
        PlayerSkillData.absorbChakra(p, 5000);
        p.getCooldowns().removeCooldown(ModItems.KAGUYA_DIMENSION_SEAL.get());
        p.getCooldowns().removeCooldown(ModItems.KAGUYA_HAIR_BIND.get());
        p.getCooldowns().removeCooldown(ModItems.OTSUTSUKI_PORTAL.get());
        // the arts' requirements (OtsutsukiArts, 19 Dec 2026): skills high enough, every art learned, chakra for the seal
        for (var t : new org.narutoshinobinations.mod.SkillType[] {org.narutoshinobinations.mod.SkillType.NINJUTSU, org.narutoshinobinations.mod.SkillType.TAIJUTSU,
                org.narutoshinobinations.mod.SkillType.DOJUTSU, org.narutoshinobinations.mod.SkillType.FUINJUTSU})
            if (PlayerSkillData.get(p, t) < 6000) PlayerSkillData.setLevel(p, t, 6000);
        if (!test126) org.narutoshinobinations.mod.OtsutsukiArts.testLearned(p, false);
        PlayerSkillData.restoreChakra(p, 1000000);
    }

    /** A shinobi NPC as the target: vanilla monsters are kept out of this world, so a zombie would never arrive. */
    private static LivingEntity zombie(ServerPlayer p, double dx, double dz, boolean armour) {
        if (armour) {   // a vanilla armour stand: it wears what it is given and nothing comes back
            var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(p.serverLevel());
            stand.moveTo(px + dx, py, pz + dz, 180, 0);
            stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            p.serverLevel().addFreshEntity(stand);
            ZOMBIES.add(stand);
            return stand;
        }
        NarutoNpcEntity z = ModEntities.NARUTO_NPC.get().create(p.serverLevel());
        z.setVariant(java.util.Arrays.stream(NarutoNpcVariant.values()).filter(v -> v.hostile() && !v.unique() && !v.heroine()).findFirst().orElseThrow());
        z.moveTo(px + dx, py, pz + dz, 180, 0);
        z.setNoAi(true);
        z.markManualSpawn();
        z.getPersistentData().putBoolean("NsnStoryFoe", true);   // never allied to the test player, whatever its village
        for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            z.setItemSlot(s, ItemStack.EMPTY);   // the "bare" one wears nothing at all
        if (armour) {
            z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            z.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            z.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        }
        boolean in = p.serverLevel().addFreshEntity(z);
        DevSelfTest.say("kaguya: target " + z.getVariant() + " added=" + in);
        ZOMBIES.add(z);
        return z;
    }

    private static void script() {
        STEPS.clear();
        ZOMBIES.clear();
        CameraType back = CameraType.THIRD_PERSON_BACK, front = CameraType.THIRD_PERSON_FRONT;
        STEPS.add(new Step(p -> {
            var level = p.serverLevel();
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            level.setDayTime(6000);
            // the 123 test moves on 600 blocks each run: its dimensions leave nothing in the way of the next pictures
            var base = net.minecraft.core.BlockPos.containing(p.getX() + (test123 ? 600 : 0), 200, p.getZ());
            for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) {
                level.setBlock(base.offset(x, -2, z), Blocks.DIRT.defaultBlockState(), 2);
                level.setBlock(base.offset(x, -1, z), Blocks.DIRT.defaultBlockState(), 2);
                level.setBlock(base.offset(x, 0, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int y = 1; y <= 8; y++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                if ((x * 7 + z * 13) % 11 == 0) level.setBlock(base.offset(x, 1, z), Blocks.GRASS.defaultBlockState(), 2);
            }
            px = base.getX() + 0.5;
            py = base.getY() + 1;
            pz = base.getZ() + 0.5;
            p.connection.teleport(px, py, pz, 0, 10);
            OtsutsukiLineage.force(p, OtsutsukiLineage.KAGUYA);
            KinshikiForm.setKind(p, KinshikiForm.KAGUYA);
            p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KAGUYA_ASH_BONES.get()));
            DevSelfTest.say("kaguya: set up at " + px + " " + py + " " + pz);
        }, front, 0, 10, 60, null));
        if (swingOnly) { swings(back); return; }
        if (test123) { test123(back, front); return; }
        if (test126) { test126(back, front); return; }
        if (test130) {
            test130(back, front);
            return;
        }
        if (test129) { test129(back, front); return; }
        STEPS.add(new Step(p -> { }, front, 0, 10, 5, "kag_form_front"));
        STEPS.add(new Step(p -> { }, back, 0, 15, 5, "kag_form_back"));
        STEPS.add(new Step(p -> {
            zombie(p, -3, 5, false);
            zombie(p, 0, 5, true);
            zombie(p, 3, 5, false);
        }, back, 0, 15, 30, "kag_targets"));
        STEPS.add(new Step(p -> {
            face(p, ZOMBIES.get(0));
            StringBuilder b = new StringBuilder("kaguya: me " + p.position() + " look " + p.getLookAngle() + " yaw " + p.getYRot() + " pitch " + p.getXRot());
            for (LivingEntity z : ZOMBIES) b.append(" | zombie ").append(z.position()).append(" alive ").append(z.isAlive()).append(" removed ").append(z.isRemoved());
            b.append(" | looked ").append(KaguyaTechnique.looked(p, 24));
            DevSelfTest.say(b.toString());
        }, back, 0, 15, 2, null));
        // one bone at the bare zombie
        STEPS.add(new Step(p -> { fuel(p); face(p, ZOMBIES.get(0)); KaguyaAshBones.fire(p, false); }, CameraType.FIRST_PERSON, 0, 15, 1, "kag_bone_fly"));
        STEPS.add(new Step(p -> { }, CameraType.FIRST_PERSON, 0, 15, 4, "kag_dust_start"));
        STEPS.add(new Step(p -> DevSelfTest.say("kaguya: bare zombie alive=" + ZOMBIES.get(0).isAlive() + " health=" + ZOMBIES.get(0).getHealth() + "/" + ZOMBIES.get(0).getMaxHealth() + " head=" + ZOMBIES.get(0).getItemBySlot(EquipmentSlot.HEAD) + " chest=" + ZOMBIES.get(0).getItemBySlot(EquipmentSlot.CHEST) + " invisible=" + ZOMBIES.get(0).isInvisible()), back, 0, 15, 8, "kag_dust_mid"));
        // the fan at the armoured one: pieces turn to dust
        STEPS.add(new Step(p -> { fuel(p); face(p, ZOMBIES.get(1)); KaguyaAshBones.fire(p, true); }, CameraType.FIRST_PERSON, 0, 15, 5, "kag_fan"));
        STEPS.add(new Step(p -> {
            LivingEntity z = ZOMBIES.get(1);
            DevSelfTest.say("kaguya: armoured zombie alive=" + z.isAlive() + " head=" + z.getItemBySlot(EquipmentSlot.HEAD).getItem()
                    + " chest=" + z.getItemBySlot(EquipmentSlot.CHEST).getItem() + " legs=" + z.getItemBySlot(EquipmentSlot.LEGS).getItem());
        }, CameraType.FIRST_PERSON, 0, 15, 10, "kag_armour_dust"));
        // hair bind on the third
        STEPS.add(new Step(p -> { fuel(p); face(p, ZOMBIES.get(2)); ((KaguyaTechnique) ModItems.KAGUYA_HAIR_BIND.get()).hairBind(p); }, CameraType.FIRST_PERSON, 0, 15, 4, "kag_hair_grow"));
        STEPS.add(new Step(p -> { }, CameraType.FIRST_PERSON, 0, 15, 12, "kag_hair_wrap"));
        STEPS.add(new Step(p -> { }, front, 0, 15, 10, "kag_hair_front"));
        STEPS.add(new Step(p -> { p.connection.teleport(px, py, pz, -60, 20); p.setYRot(-60); p.setXRot(20); }, back, 0, 15, 2, "kag_hair_side"));
        STEPS.add(new Step(p -> DevSelfTest.say("kaguya: bound slow=" + ZOMBIES.get(2).getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)
                + " jump=" + ZOMBIES.get(2).getEffect(net.minecraft.world.effect.MobEffects.JUMP) + " wrap=" + wraps(p)), back, 0, 15, 1, null));
        // the bound one gets 25 blocks away: the hair snaps
        STEPS.add(new Step(p -> { var z = ZOMBIES.get(2); z.teleportTo(px + 25, py, pz + 5); }, back, 0, 15, 12, null));
        STEPS.add(new Step(p -> { DevSelfTest.say("kaguya: after 25 blocks wrap=" + wraps(p)); ZOMBIES.get(2).teleportTo(px + 3, py, pz + 5); }, back, 0, 15, 2, null));
        // the forms on the jutsu bar
        STEPS.add(new Step(p -> {
            org.narutoshinobinations.mod.PlayerJutsuData.assignSelectedAction(p, org.narutoshinobinations.mod.KinshikiFormItem.KAGUYA_ACTION, net.minecraft.network.chat.Component.literal("kaguya"));
            DevSelfTest.say("kaguya: form slot action registered=" + org.narutoshinobinations.mod.ShinobiAddonRegistry.isSlotAction(org.narutoshinobinations.mod.KinshikiFormItem.KAGUYA_ACTION));
        }, back, 0, 15, 4, null));
        // a bone into a stone wall behind her: the block it touches turns to dust
        STEPS.add(new Step(p -> {
            var w = net.minecraft.core.BlockPos.containing(px, py, pz - 6);
            for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy <= 2; dy++) p.serverLevel().setBlock(w.offset(dx, dy, 0), Blocks.STONE.defaultBlockState(), 2);
            fuel(p);
            p.connection.teleport(px, py, pz, 180, 0);
            p.setYRot(180);
            p.setXRot(0);
            KaguyaAshBones.fire(p, false);
        }, back, 180, 0, 10, "kag_wall"));
        STEPS.add(new Step(p -> DevSelfTest.say("kaguya: wall block at eye height now " + p.serverLevel().getBlockState(net.minecraft.core.BlockPos.containing(px, py + 1, pz - 6)).getBlock()), back, 180, 0, 2, null));
        kinshiki(back, front);
        if (!DIMENSIONS) return;
        // dimensions: desert, ice, lava, each seen from above, then undone
        String[] names = {"desert", "ice", "lava"};
        int[] modes = {2, 1, 0};
        for (int i = 0; i < 3; i++) {
            final int mode = modes[i];
            STEPS.add(new Step(p -> { fuel(p); p.connection.teleport(px, py, pz, 0, 10); KaguyaDimensionSeal.cast(p, mode); }, back, 0, 10, 110, null));
            STEPS.add(new Step(p -> {
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.connection.teleport(px - 20, py + 28, pz - 45, -20, 28);
            }, CameraType.FIRST_PERSON, -20, 28, 80, "kag_dim_" + names[i]));
            STEPS.add(new Step(p -> { p.connection.teleport(px, py, pz, 0, 10); KaguyaDimensionSeal.cast(p, 5); }, back, 0, 10, 20, null));
        }
        STEPS.add(new Step(p -> p.connection.teleport(px - 20, py + 28, pz - 45, -20, 28), CameraType.FIRST_PERSON, -20, 28, 80, "kag_dim_undone"));
    }

    private static boolean swingOnly, test123, test126, test129, test130;

    /** 129 (user, 20 Dec 2026): the hair with the head up, down and turned, on the run; the ash rising from one struck. */
    private static void test129(CameraType back, CameraType front) {
        float[][] looks = {{90, 0, 0}, {90, -45, 0}, {90, -85, 0}, {90, 50, 0}, {90, 85, 0}, {0, 0, 0}, {0, -60, 0},
                {0, 60, 0}, {180, 0, 0}, {0, 0, 45}, {0, 50, -45}, {90, -50, 45}, {180, 0, 45}};
        for (float[] l : looks) STEPS.add(new Step(p -> {
            p.connection.teleport(px, py, pz, 0, 5);
            KinshikiFormRenderer.testTurn = l[0];
            KinshikiFormRenderer.testPitch = l[1];
            KinshikiFormRenderer.testHead = l[2];
        }, back, 0, 5, 25, "129_hair_" + (int) l[0] + "_" + (int) l[1] + "_" + (int) l[2]));
        STEPS.add(new Step(p -> {   // side on, thrown forward at a sprint's pace
            KinshikiFormRenderer.testTurn = 90;
            KinshikiFormRenderer.testPitch = 0;
            KinshikiFormRenderer.testHead = 0;
            p.setDeltaMovement(-0.45, 0.25, 0);
            p.hurtMarked = true;
        }, back, 0, 5, 7, "129_hair_run"));
        STEPS.add(new Step(p -> {
            KinshikiFormRenderer.testTurn = 0;
            KinshikiFormRenderer.testPitch = Float.NaN;
            zombie(p, 0, 4, false);
            p.connection.teleport(px, py, pz, 0, 5);
        }, CameraType.FIRST_PERSON, 0, 5, 30, "129_ash_before"));
        STEPS.add(new Step(p -> { fuel(p); face(p, ZOMBIES.get(0)); KaguyaAshBones.fire(p, false); }, CameraType.FIRST_PERSON, 0, 5, 5, "129_ash_1"));
        for (int i = 2; i <= 6; i++) STEPS.add(new Step(p -> { }, CameraType.FIRST_PERSON, 0, 5, 8, "129_ash_" + i));
        STEPS.add(new Step(p -> DevSelfTest.say("129: struck alive=" + ZOMBIES.get(0).isAlive()), back, 0, 5, 2, null));
    }

    private static String hp() {
        StringBuilder b = new StringBuilder();
        for (LivingEntity z : ZOMBIES) b.append(String.format(" %.0f/%.0f%s", z.getHealth(), z.getMaxHealth(), z.isAlive() ? "" : "x"));
        return b.toString();
    }

    private static void heal() {
        for (LivingEntity z : ZOMBIES) if (z.isAlive()) z.setHealth(z.getMaxHealth());
    }

    private static void clearTargets() {
        for (LivingEntity z : ZOMBIES) z.discard();
        ZOMBIES.clear();
    }

    private static String grav(ServerPlayer p) {
        var g = net.minecraftforge.common.ForgeMod.ENTITY_GRAVITY.get();
        var c = Minecraft.getInstance().player;
        return String.format("server g=%.4f speed=%.4f client g=%.4f y=%.2f", p.getAttributeValue(g),
                p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), c == null ? -1 : c.getAttributeValue(g), p.getY());
    }

    private static long shields(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(org.narutoshinobinations.mod.JutsuModelEntity.class, p.getBoundingBox().inflate(80),
                e -> e.kind().equals("kinshiki_shield_thrown")).size();
    }

    /** TASK 123: the Kaguya arts on the jutsu bar, her hair turning with her head, the gravity dimensions and the sea floor;
     * Kinshiki's shield, the odachi whirl, the kanabo slam from a height, the axe's cut through a row, first person. */
    private static void test123(CameraType back, CameraType front) {
        String ns = NarutoShinobiNationsMod.MOD_ID + ":";
        // the arts on the bar: assigned and cast from the slot
        STEPS.add(new Step(p -> {
            for (String k : new String[] {"kaguya_ash_bones", "otsutsuki_portal", "kaguya_hair_bind", "kaguya_dimension_seal"})
                DevSelfTest.say("t123: slot action " + k + " registered=" + org.narutoshinobinations.mod.ShinobiAddonRegistry.isSlotAction(ns + k));
            zombie(p, 0, 6, false);
        }, back, 0, 15, 20, null));
        STEPS.add(new Step(p -> {
            fuel(p);
            face(p, ZOMBIES.get(0));
            boolean ok = org.narutoshinobinations.mod.ShinobiAddonRegistry.castSlotAction(p, ns + "kaguya_hair_bind", false);
            DevSelfTest.say("t123: hair from slot ok=" + ok);
        }, back, 0, 15, 14, "t123_hair_slot"));
        STEPS.add(new Step(p -> DevSelfTest.say("t123: wraps after slot=" + wraps(p) + " slow=" + ZOMBIES.get(0).getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)), back, 0, 15, 2, null));
        STEPS.add(new Step(p -> {
            fuel(p);
            face(p, ZOMBIES.get(0));
            float before = ZOMBIES.get(0).getHealth();
            boolean ok = org.narutoshinobinations.mod.ShinobiAddonRegistry.castSlotAction(p, ns + "kaguya_ash_bones", false);
            DevSelfTest.say("t123: ash from slot ok=" + ok + " before=" + before);
        }, back, 0, 15, 20, null));
        STEPS.add(new Step(p -> DevSelfTest.say("t123: target after bone alive=" + ZOMBIES.get(0).isAlive()), back, 0, 15, 2, null));
        STEPS.add(new Step(p -> {
            org.narutoshinobinations.mod.ShinobiAddonRegistry.castSlotAction(p, ns + "kaguya_dimension_seal", true);
            DevSelfTest.say("t123: seal mode after Ctrl=" + p.getPersistentData().getInt("NsnKaguyaSealMode"));
            clearTargets();
        }, back, 0, 15, 10, null));
        // her hair turns with her head: the head turned 60 degrees, the body still behind
        STEPS.add(new Step(p -> { p.connection.teleport(px, py, pz, 0, 5); p.setYRot(0); p.setYHeadRot(0); }, front, 0, 5, 30, "t123_hair_straight"));
        // only the head turned and tipped down, the body left facing ahead (the earlier shot turned the body too and proved nothing)
        STEPS.add(new Step(p -> Minecraft.getInstance().execute(() -> { var c = Minecraft.getInstance().player; c.yBodyRot = 0; c.yBodyRotO = 0;
                    c.setYRot(45); c.yRotO = 45; c.setYHeadRot(45); c.yHeadRotO = 45; c.setXRot(30); c.xRotO = 30; }),
                front, 0, 5, 2, "t123_hair_turned"));
        // the sea floor: a pool, the Ice dimension over it, then undone
        STEPS.add(new Step(p -> {
            var base = net.minecraft.core.BlockPos.containing(px, py - 1, pz);
            for (int x = 8; x <= 12; x++) for (int z = 8; z <= 12; z++) {
                for (int y = -6; y <= -5; y++) p.serverLevel().setBlock(base.offset(x, y, z), Blocks.DIRT.defaultBlockState(), 2);
                for (int y = -4; y <= 0; y++) p.serverLevel().setBlock(base.offset(x, y, z), Blocks.WATER.defaultBlockState(), 2);
            }
            p.connection.teleport(px, py, pz, 0, 10);
            fuel(p);
            KaguyaDimensionSeal.cast(p, 1);
        }, back, 0, 10, 300, null));
        STEPS.add(new Step(p -> {
            var base = net.minecraft.core.BlockPos.containing(px, py - 1, pz).offset(10, 0, 10);
            StringBuilder b = new StringBuilder("t123: pool column after Ice:");
            for (int y = 0; y >= -6; y--) b.append(" ").append(y).append("=").append(p.serverLevel().getBlockState(base.offset(0, y, 0)).getBlock().getName().getString());
            DevSelfTest.say(b.toString());
            p.connection.teleport(px + 4, py + 6, pz + 4, 45, 50);
        }, CameraType.FIRST_PERSON, 45, 50, 20, "t123_ice_pool"));
        STEPS.add(new Step(p -> { p.connection.teleport(px, py, pz, 0, 10); KaguyaDimensionSeal.cast(p, 7); }, back, 0, 10, 20, null));
        // the gravity dimensions, each undone after
        String[] gn = {"heavy", "light", "zero"};
        for (int i = 0; i < 3; i++) {
            final int mode = 4 + i;
            final String name = gn[i];
            STEPS.add(new Step(p -> {
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.connection.teleport(px, py, pz, 0, 10);
                fuel(p);
                p.getCooldowns().removeCooldown(ModItems.KAGUYA_DIMENSION_SEAL.get());
                KaguyaDimensionSeal.cast(p, mode);
            }, back, 0, 10, 20, null));
            STEPS.add(new Step(p -> {
                DevSelfTest.say("t123: " + name + " gravity " + grav(p));
                p.setDeltaMovement(0, 0.6, 0);
                p.hurtMarked = true;
            }, back, 0, 10, 8, null));
            STEPS.add(new Step(p -> DevSelfTest.say("t123: " + name + " 8 ticks after a 0.6 push up " + grav(p)), back, 0, 10, 20, "t123_grav_" + name));
            STEPS.add(new Step(p -> DevSelfTest.say("t123: " + name + " 28 ticks after " + grav(p)), back, 0, 10, 2, null));
            STEPS.add(new Step(p -> { KaguyaDimensionSeal.cast(p, 7); }, back, 0, 10, 12, null));
            STEPS.add(new Step(p -> DevSelfTest.say("t123: " + name + " undone " + grav(p)), back, 0, 10, 30, null));
        }
        // Kinshiki: the shield with the spear, first and third person, thrown and called back
        STEPS.add(new Step(p -> { p.setDeltaMovement(0, 0, 0); p.hurtMarked = true; p.connection.teleport(px, py, pz, 0, 5);
            var c = Minecraft.getInstance().player; c.setDeltaMovement(0, 0, 0); DevSelfTest.say("t123: grounded " + grav(p)); }, back, 0, 5, 40, null));
        STEPS.add(new Step(p -> {
            p.connection.teleport(px, py, pz, 0, 5);
            OtsutsukiLineage.force(p, OtsutsukiLineage.KINSHIKI);
            KinshikiForm.setKind(p, KinshikiForm.KINSHIKI);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KINSHIKI_TRIDENT.get()));
        }, front, 0, 5, 30, "t123_shield_front"));
        STEPS.add(new Step(p -> { }, back, 0, 5, 3, "t123_shield_back"));
        STEPS.add(new Step(p -> Minecraft.getInstance().options.hideGui = false, CameraType.FIRST_PERSON, 0, 5, 5, "t123_shield_fp"));
        STEPS.add(new Step(p -> Minecraft.getInstance().options.hideGui = true, back, 0, 5, 2, null));
        STEPS.add(new Step(p -> { zombie(p, 0, 8, false); zombie(p, 0, 14, false); }, back, 0, 5, 20, null));
        STEPS.add(new Step(p -> { DevSelfTest.say("t123: targets before shield" + hp()); face(p, ZOMBIES.get(0)); org.narutoshinobinations.mod.KinshikiCombo.command(p, org.narutoshinobinations.mod.KinshikiCombo.TOSS); },
                back, 0, 5, 4, "t123_shield_fly"));
        STEPS.add(new Step(p -> DevSelfTest.say("t123: shield out=" + shields(p)), back, 0, 5, 25, "t123_shield_far"));
        STEPS.add(new Step(p -> { DevSelfTest.say("t123: after the throw" + hp() + " shields=" + shields(p)); heal();
            org.narutoshinobinations.mod.KinshikiCombo.command(p, org.narutoshinobinations.mod.KinshikiCombo.TOSS); }, back, 0, 5, 5, "t123_shield_back_fly"));
        STEPS.add(new Step(p -> { }, back, 0, 5, 30, null));
        STEPS.add(new Step(p -> { DevSelfTest.say("t123: after the return" + hp() + " shields=" + shields(p)); clearTargets(); }, back, 0, 5, 3, "t123_shield_caught"));
        // the real keys: Alt + right click and Ctrl + right click, through Minecraft's own use key (not the server shortcut)
        STEPS.add(new Step(p -> Minecraft.getInstance().execute(() -> {
            SkillKeyMappings.testHeld = SkillKeyMappings.COMBO_ART;
            net.minecraft.client.KeyMapping.click(Minecraft.getInstance().options.keyUse.getKey());
        }), back, 0, 5, 8, "t123_key_alt"));
        STEPS.add(new Step(p -> {
            DevSelfTest.say("t123: Alt+right click shields out=" + shields(p));
            Minecraft.getInstance().execute(() -> net.minecraft.client.KeyMapping.click(Minecraft.getInstance().options.keyUse.getKey()));
        }, back, 0, 5, 30, null));
        STEPS.add(new Step(p -> DevSelfTest.say("t123: Alt+right click again, shields after return=" + shields(p)), back, 0, 5, 2, null));
        STEPS.add(new Step(p -> Minecraft.getInstance().execute(() -> {
            SkillKeyMappings.testHeld = SkillKeyMappings.COMBO_DASH;
            net.minecraft.client.KeyMapping.click(Minecraft.getInstance().options.keyUse.getKey());
        }), back, 0, 5, 12, "t123_key_ctrl"));   // the spear leaves the hand at the pose's release, 8 ticks in
        STEPS.add(new Step(p -> {
            long spears = p.serverLevel().getEntitiesOfClass(org.narutoshinobinations.mod.JutsuModelEntity.class, p.getBoundingBox().inflate(80),
                    e -> e.kind().startsWith("kinshiki_trident")).size();
            DevSelfTest.say("t123: Ctrl+right click spear models=" + spears);
            Minecraft.getInstance().execute(() -> SkillKeyMappings.testHeld = null);
        }, back, 0, 5, 30, null));
        // the odachi whirl among three
        STEPS.add(new Step(p -> {
            p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KINSHIKI_ODACHI.get()));
            zombie(p, 3, 1, false); zombie(p, -3, 1, false); zombie(p, 0, -3, false);
            Minecraft.getInstance().options.hideGui = false;
        }, CameraType.FIRST_PERSON, 0, 5, 20, "t123_odachi_fp"));
        STEPS.add(new Step(p -> Minecraft.getInstance().options.hideGui = true, back, 0, 5, 2, null));
        // the trail against the blade, caught mid-cut: a level cut (0.12-0.2 s) and a chop (0.15-0.26 s)
        STEPS.add(new Step(p -> org.narutoshinobinations.mod.KinshikiCombo.testSwing(p, 0), back, 0, 65, 4, "t123_trail_level"));
        STEPS.add(new Step(p -> { }, back, 0, 25, 1, "t123_trail_level2"));
        STEPS.add(new Step(p -> { }, back, 0, 25, 20, null));
        STEPS.add(new Step(p -> org.narutoshinobinations.mod.KinshikiCombo.testSwing(p, 2), back, 0, 15, 4, "t123_trail_chop"));
        STEPS.add(new Step(p -> { }, back, 0, 25, 1, "t123_trail_chop2"));
        STEPS.add(new Step(p -> { }, back, 0, 25, 20, null));
        STEPS.add(new Step(p -> DevSelfTest.say("t123: before whirl" + hp()), back, 0, 5, 1, null));
        for (int i = 0; i < 6; i++) STEPS.add(new Step(p -> org.narutoshinobinations.mod.KinshikiCombo.command(p, org.narutoshinobinations.mod.KinshikiCombo.WHIRL), back, 0, 25, 4, "t123_whirl_" + i));
        STEPS.add(new Step(p -> { DevSelfTest.say("t123: after whirl" + hp()); clearTargets(); }, back, 0, 5, 3, null));
        // the axe through a row of four, left to right
        STEPS.add(new Step(p -> {
            p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KINSHIKI_AXE.get()));
            p.connection.teleport(px, py, pz, 0, 5);
            zombie(p, 3.5, 3.5, false); zombie(p, 1.2, 4.6, false); zombie(p, -1.2, 4.6, false); zombie(p, -3.5, 3.5, false);
        }, back, 0, 5, 20, null));
        STEPS.add(new Step(p -> { DevSelfTest.say("t123: row before axe" + hp()); org.narutoshinobinations.mod.KinshikiCombo.testSwing(p, 0); }, back, 0, 5, 10, "t123_axe"));
        STEPS.add(new Step(p -> { DevSelfTest.say("t123: row after axe" + hp()); clearTargets(); }, back, 0, 5, 3, null));
        // no slam with the axe; the kanabo from 20 blocks up
        STEPS.add(new Step(p -> {
            zombie(p, 0, 12, false);
            p.connection.teleport(px, py + 20, pz, 0, 30);
            p.setOnGround(false);
            org.narutoshinobinations.mod.KinshikiCombo.command(p, 7);
            DevSelfTest.say("t123: axe slam flagged=" + p.getPersistentData().contains("NsnKinSlam"));
        }, back, 0, 30, 40, null));
        STEPS.add(new Step(p -> {
            p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KINSHIKI_KANABO.get()));
            heal();
            p.connection.teleport(px, py + 20, pz, 0, 30);
            DevSelfTest.say("t123: before kanabo slam" + hp());
        }, back, 0, 30, 5, null));
        STEPS.add(new Step(p -> { p.setOnGround(false); org.narutoshinobinations.mod.KinshikiCombo.testSwing(p, 7); DevSelfTest.say("t123: kanabo slam flagged=" + p.getPersistentData().contains("NsnKinSlam")); },
                back, 0, 30, 55, "t123_slam_land"));
        STEPS.add(new Step(p -> { DevSelfTest.say("t123: target 12 blocks off after a 20-block slam" + hp()); clearTargets();
            KinshikiForm.setKind(p, KinshikiForm.NONE); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); }, back, 0, 10, 3, null));
    }

    /** Every blow of the odachi chain from behind, a picture each tick: the weapon must travel the way its slash does. */
    private static void swings(CameraType back) {
        STEPS.add(new Step(p -> {
            OtsutsukiLineage.force(p, OtsutsukiLineage.KINSHIKI);
            KinshikiForm.setKind(p, KinshikiForm.KINSHIKI);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KINSHIKI_ODACHI.get()));
            p.connection.teleport(px, py, pz, 0, 5);
        }, back, 0, 5, 30, null));
        CameraType front = CameraType.THIRD_PERSON_FRONT;
        String[] ids = {"odachi", "kanabo", "trident", "axe"};
        java.util.List<java.util.function.Supplier<net.minecraft.world.item.Item>> items = java.util.List.of(ModItems.KINSHIKI_ODACHI::get,
                ModItems.KINSHIKI_KANABO::get, ModItems.KINSHIKI_TRIDENT::get, ModItems.KINSHIKI_AXE::get);
        for (int i = 0; i < ids.length; i++) {   // how each is carried: the odachi pair, both hands on the others
            final int k = i;
            STEPS.add(new Step(p -> p.getInventory().setItem(p.getInventory().selected, new ItemStack(items.get(k).get())), front, 0, 5, 20, "kin_hold_" + ids[k] + "_front"));
            STEPS.add(new Step(p -> { }, back, 0, 5, 3, "kin_hold_" + ids[k] + "_back"));
        }
        STEPS.add(new Step(p -> p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KINSHIKI_TRIDENT.get())), back, 0, 5, 10, null));
        STEPS.add(new Step(p -> org.narutoshinobinations.mod.KinshikiCombo.command(p, org.narutoshinobinations.mod.KinshikiCombo.SPEAR), back, 0, 5, 1, "kin_throw_0"));
        for (int t = 1; t <= 8; t++) STEPS.add(new Step(p -> { }, back, 0, 5, 1, "kin_throw_" + t));
        STEPS.add(new Step(p -> p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KINSHIKI_ODACHI.get())), back, 0, 5, 30, null));
        // hit1 then hit2 (a chain: 10 slowed ticks apart), slowed five times, seen from behind and above
        STEPS.add(new Step(p -> { p.connection.teleport(px, py, pz, 0, 50); ShinobiComboPose.slow = 0.2F; }, back, 0, 50, 5, null));
        for (int move = 0; move < 2; move++) {
            final int m = move;
            STEPS.add(new Step(p -> org.narutoshinobinations.mod.KinshikiCombo.testSwing(p, m), back, 0, 50, 3, "kin_sw" + m + "_00"));
            for (int t = 1; t <= 13; t++) STEPS.add(new Step(p -> { }, back, 0, 50, 3, String.format("kin_sw%d_%02d", m, t)));
        }
        STEPS.add(new Step(p -> ShinobiComboPose.slow = 1.0F, back, 0, 5, 2, null));
    }

    private static final boolean DIMENSIONS = false;   // tested 19 Dec; true to picture them again

    private static long wraps(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(org.narutoshinobinations.mod.JutsuModelEntity.class, p.getBoundingBox().inflate(40),
                e -> e.kind().equals("kaguya_hair_wrap")).size();
    }

    /** Kinshiki with the odachi: the ring behind him, the blade's length, the hit1 sweep (left to right) and the walk. */
    private static void kinshiki(CameraType back, CameraType front) {
        STEPS.add(new Step(p -> {
            OtsutsukiLineage.force(p, OtsutsukiLineage.KINSHIKI);
            KinshikiForm.setKind(p, KinshikiForm.KINSHIKI);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KINSHIKI_ODACHI.get()));
            p.connection.teleport(px, py, pz, 0, 10);
        }, front, 0, 10, 30, "kin_form_front"));
        STEPS.add(new Step(p -> { }, back, 0, 10, 4, "kin_form_back"));
        STEPS.add(new Step(p -> p.connection.teleport(px, py, pz, 90, 10), back, 90, 10, 4, "kin_form_side"));
        STEPS.add(new Step(p -> { p.connection.teleport(px, py, pz, 0, 10); org.narutoshinobinations.mod.KinshikiCombo.testSwing(p, 0); }, front, 0, 10, 2, "kin_hit1_a"));
        STEPS.add(new Step(p -> { }, front, 0, 10, 2, "kin_hit1_b"));
        STEPS.add(new Step(p -> { }, front, 0, 10, 2, "kin_hit1_c"));
        STEPS.add(new Step(p -> { }, front, 0, 10, 20, null));
        STEPS.add(new Step(p -> { KinshikiForm.setKind(p, KinshikiForm.NONE); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); }, back, 0, 10, 2, null));
    }

    private static String ns(String k) {
        return NarutoShinobiNationsMod.MOD_ID + ":" + k;
    }

    /** TASK 126: JP / chakra / skills of the arts, Hair Bind's pull (real right click), the Dimension Gate in the same
     * dimension (a foe and a flying bone through it) and into the Nether and back, the seal's radius setting. */
    private static void test126(CameraType back, CameraType front) {
        STEPS.add(new Step(p -> {
            fuel(p);
            org.narutoshinobinations.mod.PlayerShinobiData.addClan(p, org.narutoshinobinations.mod.ShinobiClan.OUTSUSUKI);   // the scroll needs the clan
            OtsutsukiLineage.force(p, OtsutsukiLineage.KAGUYA);
            org.narutoshinobinations.mod.OtsutsukiArts.testLearned(p, true);
            org.narutoshinobinations.mod.PlayerShinobiData.setJutsuPoints(p, 100);
            p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.OTSUTSUKI_PORTAL.get()));
            boolean cast = org.narutoshinobinations.mod.ShinobiAddonRegistry.castSlotAction(p, ns("otsutsuki_portal"), false);
            org.narutoshinobinations.mod.PlayerNinjaProgressData.addMissionPoints(p, -org.narutoshinobinations.mod.PlayerNinjaProgressData.missionPoints(p));   // Academy: no rank needed
            DevSelfTest.say("t126: rank=" + org.narutoshinobinations.mod.PlayerNinjaProgressData.rank(p));
            var scroll = new ItemStack(ModItems.OTSUTSUKI_CLAN_SCROLL.get());
            p.getInventory().setItem(p.getInventory().selected, scroll);
            scroll.getItem().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);   // 100 JP: Kaguya form (50) unlocked
            scroll.getItem().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);   // Hair Bind 110: refused
            DevSelfTest.say("t126: not unlocked cast=" + cast + " after scroll x2 with 100 JP form=" + org.narutoshinobinations.mod.OtsutsukiArts.testUnlocked(p, ns("kaguya_form"))
                    + " hair=" + org.narutoshinobinations.mod.OtsutsukiArts.testUnlocked(p, ns("kaguya_hair_bind")) + " jp=" + org.narutoshinobinations.mod.PlayerShinobiData.getJutsuPoints(p) + " (expect true false 50)");
            org.narutoshinobinations.mod.PlayerShinobiData.setJutsuPoints(p, 5000);
            for (int i = 0; i < 6; i++) scroll.getItem().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
            DevSelfTest.say("t126: after scroll with 5000 JP portal=" + org.narutoshinobinations.mod.OtsutsukiArts.testUnlocked(p, ns("otsutsuki_portal"))
                    + " seal=" + org.narutoshinobinations.mod.OtsutsukiArts.testUnlocked(p, ns("kaguya_dimension_seal")) + " jp=" + org.narutoshinobinations.mod.PlayerShinobiData.getJutsuPoints(p)
                    + " (expect 5000-110-190-420-650=3630) portal items=" + p.getInventory().countItem(ModItems.OTSUTSUKI_PORTAL.get()));
            org.narutoshinobinations.mod.OtsutsukiArts.testLearned(p, false);
            DevSelfTest.say("t126: seal chakra=" + org.narutoshinobinations.mod.OtsutsukiArts.chakra(ns("kaguya_dimension_seal"))
                    + " radius=" + KaguyaDimensionSeal.testRadius(p.serverLevel()) + " maxChakra=" + PlayerSkillData.getMaxChakra(p));
            var perf = org.narutoshinobinations.mod.PerformanceSettings.get(p.server);
            perf.change("kaguya_dimension_radius", "999");
            int high = KaguyaDimensionSeal.testRadius(p.serverLevel());
            perf.change("kaguya_dimension_radius", "100");
            DevSelfTest.say("t126: radius set 999 -> " + high + ", set 100 -> " + KaguyaDimensionSeal.testRadius(p.serverLevel()));
            perf.change("kaguya_dimension_radius", "288");
            p.getInventory().setItem(p.getInventory().selected, ItemStack.EMPTY);
            ((net.minecraft.world.entity.Mob) zombie(p, 0, 12, false)).setNoAi(false);   // a frozen (no-AI) mob ignores any push
        }, back, 0, 15, 20, null));
        // Hair Bind, then the real right click held with an empty hand and an empty slot: they come in
        STEPS.add(new Step(p -> {
            fuel(p);
            face(p, ZOMBIES.get(0));
            ((KaguyaTechnique) ModItems.KAGUYA_HAIR_BIND.get()).hairBind(p);
            var slots = org.narutoshinobinations.mod.PlayerJutsuData.getSlots(p);   // an empty jutsu slot selected
            for (int i = 0; i < org.narutoshinobinations.mod.PlayerJutsuData.getUnlockedSlotCount(p); i++)
                if (i >= slots.size() || slots.get(i).isEmpty()) { org.narutoshinobinations.mod.PlayerJutsuData.selectSlot(p, i); break; }
        }, back, 0, 15, 12, null));
        STEPS.add(new Step(p -> {
            DevSelfTest.say("t126: bound, distance=" + String.format("%.1f", p.distanceTo(ZOMBIES.get(0))) + " slotUsable="
                    + org.narutoshinobinations.mod.ClientJutsuBarData.isSlotUsable(org.narutoshinobinations.mod.ClientJutsuBarData.getSelectedSlot()));
            Minecraft.getInstance().execute(() -> net.minecraft.client.KeyMapping.set(Minecraft.getInstance().options.keyUse.getKey(), true));
        }, back, 0, 15, 10, "t126_pull"));
        STEPS.add(new Step(p -> {
            Minecraft.getInstance().execute(() -> net.minecraft.client.KeyMapping.set(Minecraft.getInstance().options.keyUse.getKey(), false));
            DevSelfTest.say("t126: after 10 ticks of right click distance=" + String.format("%.1f", p.distanceTo(ZOMBIES.get(0))));
            clearTargets();
            zombie(p, 0, 10, false);
        }, back, 0, 15, 20, null));
        // the gate in this dimension: behind the foe; the foe put into the near gate comes out behind itself
        STEPS.add(new Step(p -> {
            fuel(p);
            face(p, ZOMBIES.get(0));
            boolean ok = org.narutoshinobinations.mod.ShinobiAddonRegistry.castSlotAction(p, ns("otsutsuki_portal"), false);
            DevSelfTest.say("t126: slot cast=" + ok + " gates before the pick=" + models(p, "kaguya_portal"));
        }, back, 0, 15, 10, "t126_picker"));
        STEPS.add(new Step(p -> pick(p.level().dimension().location().toString()), back, 0, 15, 10, null));
        STEPS.add(new Step(p -> {
            DevSelfTest.say("t126: gate opened, models=" + models(p, "kaguya_portal"));
            for (var m : p.serverLevel().getEntitiesOfClass(org.narutoshinobinations.mod.JutsuModelEntity.class, p.getBoundingBox().inflate(80), m -> m.kind().equals("kaguya_portal")))
                DevSelfTest.say("t126: server gate at " + m.position() + " yRot " + m.getYRot() + " alive " + m.isAlive());
            Minecraft.getInstance().execute(() -> {
                var mc = Minecraft.getInstance();
                for (var m : mc.level.entitiesForRendering())
                    if (m instanceof org.narutoshinobinations.mod.JutsuModelEntity j && j.kind().equals("kaguya_portal"))
                        DevSelfTest.say("t126: client gate at " + j.position() + " yRot " + j.getYRot());
            });
        }, back, 0, 15, 4, "t126_gates"));
        STEPS.add(new Step(p -> p.connection.teleport(px - 3, py, pz - 6, -20, 10), back, 0, 15, 6, "t126_gates_far"));
        STEPS.add(new Step(p -> p.connection.teleport(px, py, pz, 0, 10), back, 0, 15, 4, null));
        STEPS.add(new Step(p -> {
            LivingEntity z = ZOMBIES.get(0);
            Vec3dHolder.before = z.position();
            Vec3dHolder.player = p.position();
            var look = p.getLookAngle().multiply(1, 0, 1).normalize();
            var bone = org.narutoshinobinations.mod.JutsuModelEntity.flying(p.serverLevel(), "kaguya_bone", p.position().add(look.scale(1.2)).add(0, 1, 0), look.scale(0.4), 1.0F, 60);
            Vec3dHolder.bone = bone;
            z.teleportTo(px + look.x * 2.5, py, pz + look.z * 2.5);
        }, back, 0, 15, 6, "t126_through"));
        STEPS.add(new Step(p -> DevSelfTest.say("t126: foe from " + Vec3dHolder.before + " now " + ZOMBIES.get(0).position()
                + " bone now " + Vec3dHolder.bone.position() + " (gate B is ~2.2 past the foe)"), back, 0, 15, 2, null));
        // into the Nether and back through the same pair
        STEPS.add(new Step(p -> {
            org.narutoshinobinations.mod.ShinobiAddonRegistry.castSlotAction(p, ns("otsutsuki_portal"), false);   // shut
            DevSelfTest.say("t126: after shutting models=" + models(p, "kaguya_portal"));
            fuel(p);
            p.connection.teleport(px, py, pz, 0, 10);
            org.narutoshinobinations.mod.ShinobiAddonRegistry.castSlotAction(p, ns("otsutsuki_portal"), false);   // the list again
        }, back, 0, 15, 10, null));
        STEPS.add(new Step(p -> pick("minecraft:the_nether"), back, 0, 15, 10, null));
        STEPS.add(new Step(p -> DevSelfTest.say("t126: nether gate models here=" + models(p, "kaguya_portal")), back, 0, 15, 4, "t126_gate_nether_near"));
        STEPS.add(new Step(p -> p.connection.teleport(px, py, pz + 2.5, 0, 10), back, 0, 15, 40, "t126_in_nether"));
        STEPS.add(new Step(p -> DevSelfTest.say("t126: player now in " + p.level().dimension().location() + " at " + p.position()), back, 0, 15, 2, null));
        STEPS.add(new Step(p -> {
            var b = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(-0.2));
            p.connection.teleport(b.x, b.y, b.z - 0.7, 0, 10);   // step back into the gate behind
        }, back, 0, 15, 100, null));   // the Nether's first chunks can put the server seconds behind
        STEPS.add(new Step(p -> {
            DevSelfTest.say("t126: back in " + p.level().dimension().location() + " at " + p.position());
            if (p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD)
                p.teleportTo(p.server.overworld(), px, py, pz, 0, 10);
            org.narutoshinobinations.mod.ShinobiAddonRegistry.castSlotAction(p, ns("otsutsuki_portal"), false);
            clearTargets();
            // /naruto_shinobi_nations unlock all must unlock the arts too (user: "unlock all komutu çalışmıyor")
            org.narutoshinobinations.mod.OtsutsukiArts.testLearned(p, true);
            p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "naruto_shinobi_nations unlock all");
            DevSelfTest.say("t126: after unlock all portal=" + org.narutoshinobinations.mod.OtsutsukiArts.testUnlocked(p, ns("otsutsuki_portal"))
                    + " seal=" + org.narutoshinobinations.mod.OtsutsukiArts.testUnlocked(p, ns("kaguya_dimension_seal")));
        }, back, 0, 15, 30, null));
    }

    /** Press the button of that dimension on the open list, as a player would. */
    private static void pick(String dimension) {
        Minecraft.getInstance().execute(() -> {
            var screen = Minecraft.getInstance().screen;
            boolean pressed = false;
            if (screen != null) for (var w : screen.children())
                if (w instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals(dimension)) { b.onPress(); pressed = true; break; }
            DevSelfTest.say("t126: list " + (screen == null ? "not open" : screen.getClass().getSimpleName()) + ", picked " + dimension + "=" + pressed);
        });
    }

    private static final class Vec3dHolder {
        static net.minecraft.world.phys.Vec3 before, player;
        static net.minecraft.world.entity.Entity bone;
    }

    private static int models(ServerPlayer p, String kind) {
        return p.serverLevel().getEntitiesOfClass(org.narutoshinobinations.mod.JutsuModelEntity.class, p.getBoundingBox().inflate(80), m -> m.kind().equals(kind)).size();
    }

    /** 130 (22 Dec 2026): the eight later lines, their forms and every art at work; Kinshiki's redrawn weapons. */
    private static void test130(CameraType back, CameraType front) {
        var arts = org.narutoshinobinations.mod.OtsutsukiTechniques.Art.values();
        for (var w : List.of(ModItems.KINSHIKI_AXE, ModItems.KINSHIKI_KANABO, ModItems.KINSHIKI_TRIDENT, ModItems.KINSHIKI_ODACHI)) STEPS.add(new Step(p -> {
            OtsutsukiLineage.force(p, OtsutsukiLineage.KINSHIKI);
            if (KinshikiForm.kind(p) != KinshikiForm.KINSHIKI) KinshikiForm.setKind(p, KinshikiForm.KINSHIKI);
            p.getInventory().setItem(p.getInventory().selected, new ItemStack(w.get()));
            p.connection.teleport(px, py, pz, 0, 10);
        }, front, 0, 5, 30, "130_weapon_" + w.getId().getPath()));
        for (int kind = KinshikiForm.MOMOSHIKI; kind <= KinshikiForm.ASURA; kind++) {
            int form = kind;
            var line = KinshikiForm.line(kind);
            STEPS.add(new Step(p -> {
                clearTargets();
                Minecraft.getInstance().execute(() -> { view = null; Minecraft.getInstance().setCameraEntity(Minecraft.getInstance().player); });
                p.getInventory().setItem(p.getInventory().selected, ItemStack.EMPTY);
                p.connection.teleport(px, py, pz, 0, 5);
                org.narutoshinobinations.mod.PlayerShinobiData.setClan(p, org.narutoshinobinations.mod.ShinobiClan.OUTSUSUKI);
                OtsutsukiLineage.force(p, line);
                fuel(p);
                KinshikiForm.setKind(p, form);
            }, front, 0, 5, 25, "130_" + line.key() + "_form"));
            for (var art : arts) if (art.line == line) {
                art(back, art, false);
                switch (art) {
                    case MOMOSHIKI_BEASTS, ISSHIKI_RODS, ISSHIKI_DAIKOKUTEN, URASHIKI_GYOKKO, HAGOROMO_YANG, HAGOROMO_SHINRA, HAMURA_TELEPORT, ASURA_WIND, ASURA_BONDS -> art(back, art, true);
                    default -> { }
                }
            }
        }
    }

    /** A client-only stand to look from (null: the player), so the pictures show an art from the side. */
    private static net.minecraft.world.entity.Entity view;

    private static void view(double dx, double dy, double dz, float yaw, float pitch) {
        Minecraft.getInstance().execute(() -> {
            var stand = new net.minecraft.world.entity.decoration.ArmorStand(Minecraft.getInstance().level, px + dx, py + dy, pz + dz);
            stand.moveTo(px + dx, py + dy, pz + dz, yaw, pitch);
            stand.setYHeadRot(yaw);
            stand.yHeadRotO = yaw;
            view = stand;
            Minecraft.getInstance().setCameraEntity(stand);
            Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
        });
    }

    /** The art on a fresh ground with three foes ahead, two pictures of it, and what it did. */
    private static void art(CameraType back, org.narutoshinobinations.mod.OtsutsukiTechniques.Art art, boolean ctrl) {
        String name = "130_" + art.id() + (ctrl ? "_ctrl" : "");
        int first = switch (art) {
            case MOMOSHIKI_BEASTS -> ctrl ? 4 : 7;
            case MOMOSHIKI_CAGE -> 50;
            case MOMOSHIKI_SPIRAL -> 26;
            case ISSHIKI_DAIKOKUTEN -> 20;
            case ISSHIKI_DAIHAKOTEN -> 50;
            case URASHIKI_RYUGU -> 24;
            case TONERI_MODE, HAMURA_TENSEIGAN, HAGOROMO_ORBS, HAMURA_ORBS, ASURA_AVATAR, INDRA_SUSANOO -> 30;
            case TONERI_SILVER -> 30;
            case TONERI_GOLDEN -> 7;
            case INDRA_ARROW -> 20;
            case HAGOROMO_CHIBAKU, HAMURA_CHIBAKU, ASURA_HANDS -> 70;
            case ASURA_BONDS -> 16;
            case MOMOSHIKI_ABSORB, HAGOROMO_YANG -> 10;
            default -> 4;
        };
        STEPS.add(new Step(p -> {
            clearTargets();
            var level = p.serverLevel();
            var base = net.minecraft.core.BlockPos.containing(px, py - 1, pz);
            for (int x = -24; x <= 24; x++) for (int z = -10; z <= 40; z++) for (int y = -2; y <= 6; y++)
                level.setBlock(base.offset(x, y, z), (y < 0 ? Blocks.DIRT : y == 0 ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
            if (art == org.narutoshinobinations.mod.OtsutsukiTechniques.Art.HAGOROMO_YANG) for (int x = -4; x <= 4; x++) level.setBlock(base.offset(x, 1, 4), Blocks.OAK_SAPLING.defaultBlockState(), 2);
            p.stopRiding();
            p.setDeltaMovement(0, 0, 0);
            p.connection.teleport(px, py, pz, 0, 5);
            fuel(p);
            double far = art.name().contains("GYOKKO") ? 6 : 11;
            zombie(p, 0, far, false);
            zombie(p, -3, far + 1, false);
            zombie(p, 3, far + 1, false);
            boolean tall = switch (art) { case ASURA_AVATAR, ASURA_HANDS, INDRA_SUSANOO, HAGOROMO_CHIBAKU, HAMURA_CHIBAKU, MOMOSHIKI_SPIRAL, TONERI_SILVER, TONERI_GOLDEN -> true; default -> false; };
            if (art == org.narutoshinobinations.mod.OtsutsukiTechniques.Art.ASURA_AVATAR || art == org.narutoshinobinations.mod.OtsutsukiTechniques.Art.INDRA_SUSANOO) view(-7, 5, 17, 205, 5);
            else if (tall) view(24, 8, 6, 90, 8);
            else view(11, 3.5, 6, 90, 14);
        }, back, 0, 5, 14, null));
        STEPS.add(new Step(p -> {
            face(p, ZOMBIES.get(0));
            if (art == org.narutoshinobinations.mod.OtsutsukiTechniques.Art.HAMURA_TELEPORT && !ctrl) org.narutoshinobinations.mod.OtsutsukiTechniques.testCast(p, art, true);
            int chakra = PlayerSkillData.getChakra(p);
            boolean cast = org.narutoshinobinations.mod.OtsutsukiTechniques.testCast(p, art, ctrl);
            if (!cast) DevSelfTest.say("130: refused: chakra " + chakra + " of " + PlayerSkillData.getMaxChakra(p) + " kind " + KinshikiForm.kind(p) + " susanoo " + org.narutoshinobinations.mod.SusanooManager.isActive(p) + " riding " + p.getVehicle());
            DevSelfTest.say("130: " + name + " cast=" + cast + " paid=" + (chakra - PlayerSkillData.getChakra(p)) + " foes" + hp());
            if (art == org.narutoshinobinations.mod.OtsutsukiTechniques.Art.MOMOSHIKI_ABSORB)
                p.serverLevel().addFreshEntity(new org.narutoshinobinations.mod.NinjaTechniqueProjectileEntity(p.serverLevel(), ZOMBIES.get(0), p, "great_fireball", 1.1D, 20, 0.4D));
        }, back, 0, 5, first, name));
        STEPS.add(new Step(p -> {
            boolean again = switch (art) { case MOMOSHIKI_ABSORB, ASURA_AVATAR, INDRA_SUSANOO -> true; default -> false; };
            if (again) org.narutoshinobinations.mod.OtsutsukiTechniques.testCast(p, art, false);
        }, back, 0, 5, art == org.narutoshinobinations.mod.OtsutsukiTechniques.Art.MOMOSHIKI_SPIRAL ? 18 : art == org.narutoshinobinations.mod.OtsutsukiTechniques.Art.MOMOSHIKI_CAGE ? 42 : art == org.narutoshinobinations.mod.OtsutsukiTechniques.Art.INDRA_SUSANOO ? 40 : 7, name + "_b"));
        STEPS.add(new Step(p -> {
            DevSelfTest.say("130: " + name + " after: foes" + hp() + " at " + p.position() + " " + org.narutoshinobinations.mod.OtsutsukiTechniques.testState(p));
            switch (art) {   // what stays on is put out before the next
                case TONERI_MODE, HAMURA_TENSEIGAN, HAGOROMO_ORBS, HAMURA_ORBS, ASURA_HANDS -> org.narutoshinobinations.mod.OtsutsukiTechniques.testCast(p, art, false);
                case INDRA_SUSANOO -> org.narutoshinobinations.mod.OtsutsukiTechniques.testCast(p, art, true);
                default -> { }
            }
        }, back, 0, 5, 26, null));
        STEPS.add(new Step(p -> DevSelfTest.say("130: " + name + " later: foes" + hp()), back, 0, 5, 2, null));
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        if (stage == 1000) {
            script();
            index = 0;
            mc.options.hideGui = true;
            oldFov = mc.options.fov().get();
            mc.options.fov().set(70);   // the test pictures at the default view
        }
        if (index >= STEPS.size()) {
            mc.options.hideGui = false;
            mc.options.fov().set(oldFov);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            view = null;
            mc.setCameraEntity(mc.player);
            server.execute(() -> DevSelfTest.say("kaguya: pictures done"));
            return 140;
        }
        Step s = STEPS.get(index);
        if (stage % 2 == 0) {   // even: act, then wait
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            server.execute(() -> s.server.accept(p));
            mc.options.setCameraType(s.camera);
            if (test130) mc.setCameraEntity(view == null ? mc.player : view);
            DevSelfTestClient.waitTicks(Math.max(1, s.ticks));
            return stage + 1;
        }
        // odd: the picture, then the next step
        if (test130 && view != null && mc.level != null) mc.setCameraEntity(view);
        else if (mc.player != null && mc.getCameraEntity() != mc.player) {
            DevSelfTest.say("kaguya: camera was on " + mc.getCameraEntity() + ", back to the player");
            mc.setCameraEntity(mc.player);
        }
        if (s.shot != null && mc.player != null) {
            DevSelfTest.say("kaguya: shot " + s.shot + " camera " + mc.gameRenderer.getMainCamera().getPosition() + " player " + mc.player.position()
                    + " cameraEntity " + mc.getCameraEntity().getType() + " fov " + mc.options.fov().get());
            DevSelfTestClient.shot(s.shot);
        }
        index++;
        return stage + 1;
    }
}
