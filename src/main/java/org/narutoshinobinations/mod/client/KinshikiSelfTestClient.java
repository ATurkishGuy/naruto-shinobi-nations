package org.narutoshinobinations.mod.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.KinshikiCombo;
import org.narutoshinobinations.mod.KinshikiWeaponItem;
import org.narutoshinobinations.mod.ModItems;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.OtsutsukiLineage;

/**
 * Self-test mode "kinshiki": every move of all four of Kinshiki's weapons (KinshikiCombo) on three still zombies in front,
 * seen from the front in third person (a shot at each blow's landing: kin_<weapon>_<move>), the zombies' health logged
 * after each, the ring switch (Shift + right click) between the weapons. The dash push is done here as the client does it.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class KinshikiSelfTestClient {
    private static final int[] SHOT_AFTER = {4, 4, 6, 9, 7, 10, 12, 14};
    private static int weapon, move;
    private static net.minecraft.world.phys.Vec3 center;

    private KinshikiSelfTestClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("kinshiki", KinshikiSelfTestClient::step);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** A flat stone floor high in open air (the world's ground is a mesa: the front camera ended up in the rock). */
    private static void platform(MinecraftServer server) {
        ServerPlayer p = player(server);
        var level = p.serverLevel();
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);   // a peaceful world removes zombies
        var base = net.minecraft.core.BlockPos.containing(p.getX(), 230, p.getZ());
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            level.setBlockAndUpdate(base.offset(x, 0, z), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState());
            for (int y = 1; y <= 8; y++) level.setBlockAndUpdate(base.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        }
        center = new net.minecraft.world.phys.Vec3(base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5);
        home(server);
    }

    private static void home(MinecraftServer server) {
        ServerPlayer p = player(server);
        p.teleportTo(p.serverLevel(), center.x, center.y, center.z, 0, 0);
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        p.fallDistance = 0;
    }

    private static void arena(MinecraftServer server) {
        ServerPlayer p = player(server);
        var level = p.serverLevel();
        level.getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(16), z -> z.getTags().contains("nsn_kin_dummy")).forEach(z -> z.discard());
        var look = net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot());
        for (int i = -1; i <= 1; i++) {
            Zombie z = EntityType.ZOMBIE.create(level);
            if (z == null) continue;
            var side = new net.minecraft.world.phys.Vec3(-look.z, 0, look.x).scale(i * 1.6);
            var at = p.position().add(look.scale(3.2)).add(side);
            z.moveTo(at.x, p.getY(), at.z, p.getYRot() + 180, 0);
            z.setNoAi(true);
            z.setPersistenceRequired();
            z.addTag("nsn_kin_dummy");
            z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400);
            z.setHealth(400);
            z.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 20000, 0, false, false));
            level.addFreshEntity(z);
        }
    }

    private static String health(MinecraftServer server) {
        ServerPlayer p = player(server);
        StringBuilder out = new StringBuilder();
        for (LivingEntity z : p.serverLevel().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(30), z -> z.getTags().contains("nsn_kin_dummy"))) {
            out.append(String.format(" %.0f@%.1f", z.getHealth(), z.distanceTo(p)));
        }
        return out.toString();
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        String[] names = {"axe", "kanabo", "trident", "odachi"};
        switch (stage) {
            case 1000 -> {
                server.execute(() -> {
                    ServerPlayer p = player(server);
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    OtsutsukiLineage.force(p, OtsutsukiLineage.KINSHIKI);
                    org.narutoshinobinations.mod.KinshikiForm.set(p, true);   // his weapons work only in his form
                    p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KINSHIKI_AXE.get()));
                    p.setYRot(0);
                    p.setXRot(0);
                    p.serverLevel().setDayTime(6000);
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 20000, 4, false, false));
                    platform(server);
                    arena(server);
                    DevSelfTest.say("kinshiki: lineage " + OtsutsukiLineage.of(p) + ", holding " + p.getMainHandItem().getItem());
                });
                weapon = 0;
                move = 0;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                KinshikiFormRenderer.compare = false;   // true: the normal player drawn beside him, to compare poses
                DevSelfTestClient.waitTicks(60);
                return 1001;
            }
            case 1001 -> {
                DevSelfTestClient.shot("kin_" + names[weapon] + "_ready");
                server.execute(() -> DevSelfTest.say("kinshiki: " + names[weapon] + " ready, ring " + !player(server).serverLevel()
                        .getEntitiesOfClass(org.narutoshinobinations.mod.JutsuModelEntity.class, player(server).getBoundingBox().inflate(3),
                                e -> e.kind().equals("kinshiki_ring")).isEmpty() + ", zombies" + health(server)));
                return 1002;
            }
            case 1002 -> {   // the blow
                final int m = move;
                if (m == KinshikiCombo.DASH && mc.player != null) {
                    mc.player.setDeltaMovement(net.minecraft.world.phys.Vec3.directionFromRotation(0, mc.player.getYRot()).scale(1.7).add(0, 0.1, 0));
                }
                server.execute(() -> {
                    ServerPlayer p = player(server);
                    if (m == KinshikiCombo.SLAM) p.teleportTo(p.getX(), p.getY() + 4, p.getZ());
                    KinshikiCombo.testSwing(p, m);
                });
                DevSelfTestClient.waitTicks(SHOT_AFTER[m]);
                return 1003;
            }
            case 1003 -> {
                DevSelfTestClient.shot("kin_" + names[weapon] + "_" + KinshikiCombo.MOVES[move]);
                DevSelfTestClient.waitTicks(move < KinshikiCombo.CHAIN - 1 ? 1 : 30);
                return 1004;
            }
            case 1004 -> {
                final String label = names[weapon] + " " + KinshikiCombo.MOVES[move];
                server.execute(() -> DevSelfTest.say("kinshiki: " + label + " -> zombies" + health(server)));
                move++;
                if (move < KinshikiCombo.MOVES.length) {
                    if (move >= KinshikiCombo.CHAIN) server.execute(() -> {   // back to the start spot, zombies back in place
                        home(server);
                        arena(server);
                    });
                    DevSelfTestClient.waitTicks(move < KinshikiCombo.CHAIN ? 0 : 12);
                    return 1002;
                }
                move = 0;
                weapon++;
                if (weapon >= names.length) { KinshikiFormRenderer.compare = false; return 140; }
                server.execute(() -> {   // Shift + right click: the next weapon out of the ring
                    ServerPlayer p = player(server);
                    p.setShiftKeyDown(true);
                    p.getMainHandItem().use(p.serverLevel(), p, InteractionHand.MAIN_HAND);
                    p.setShiftKeyDown(false);
                    home(server);
                    arena(server);
                    DevSelfTest.say("kinshiki: switched to " + p.getMainHandItem().getItem() + " (" + (p.getMainHandItem().getItem() instanceof KinshikiWeaponItem w ? w.form : "?") + ")");
                });
                DevSelfTestClient.waitTicks(6);
                return 1005;
            }
            case 1005 -> {
                DevSelfTestClient.shot("kin_" + names[weapon] + "_summon");
                DevSelfTestClient.waitTicks(30);
                return 1001;
            }
            default -> { return 140; }
        }
    }
}
