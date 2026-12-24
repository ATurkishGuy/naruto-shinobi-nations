package org.narutoshinobinations.mod.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.MeleeCombo;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/** Self-test mode "combo": the eight plain bare-hand styles from the side, blow by blow, then quick clicking and first person. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ComboSelfTestClient {
    private static final int FLOOR = 220;
    private static int set, step, tick;
    private static BlockPos center;
    private static int eye = -1;

    private ComboSelfTestClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("combo", ComboSelfTestClient::step);
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.fov().set(50);
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    p.serverLevel().setDayTime(6000);
                    center = new BlockPos(p.getBlockX(), FLOOR, p.getBlockZ());
                    for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++)
                        p.serverLevel().setBlock(center.offset(x, 0, z), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2);
                    p.getInventory().selected = 8;
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                    p.getAbilities().flying = false;
                    p.onUpdateAbilities();
                    p.teleportTo(p.serverLevel(), center.getX() + .5, FLOOR + 1, center.getZ() + .5, 0, 0);
                    var stand = EntityType.ARMOR_STAND.create(p.serverLevel());
                    stand.setInvisible(true);
                    stand.setNoGravity(true);
                    stand.moveTo(center.getX() + 4.2, FLOOR + .9, center.getZ() + 2.6, 118, 6);   // front three-quarter
                    stand.setYHeadRot(118);   // a living camera looks where its head points
                    p.serverLevel().addFreshEntity(stand);
                    eye = stand.getId();
                });
                DevSelfTestClient.waitTicks(100);
                return 1001;
            }
            case 1001 -> {
                var camera = mc.level.getEntity(eye);
                if (camera == null) DevSelfTest.say("combo: no camera");
                else mc.setCameraEntity(camera);
                set = step = tick = 0;
                DevSelfTestClient.waitTicks(20);
                return 1002;
            }
            case 1002 -> {   // each blow a third of a second after the last: its landing and the way into the next one
                if (tick == 0) ClientAnimeJump.combo(mc.player.getId(), set, step);
                int lands = ShinobiComboPose.HITS[set][step];
                if (tick == lands || tick == lands + 2) DevSelfTestClient.shot("combo_" + set + "_" + step + (tick == lands ? "a" : "b"));
                if (++tick <= lands + 4) return 1002;
                tick = 0;
                if (++step < MeleeCombo.LENGTHS[set]) return 1002;
                step = 0;
                DevSelfTestClient.waitTicks(24);
                return ++set < 8 ? 1002 : 1003;
            }
            case 1003 -> {   // clicking as fast as the server lets: a blow every four ticks
                if (tick % 4 == 0 && tick < 24) ClientAnimeJump.combo(mc.player.getId(), 1, tick / 4);
                DevSelfTestClient.shot("combo_fast_" + String.format("%02d", tick));
                if (++tick < 40) return 1003;
                mc.setCameraEntity(mc.player);
                tick = 0;
                DevSelfTestClient.waitTicks(20);
                return 1004;
            }
            case 1004 -> {
                if (tick % 7 == 0 && tick < 42) ClientAnimeJump.combo(mc.player.getId(), 0, tick / 7);
                if (tick % 7 == 3 && tick < 42) DevSelfTestClient.shot("combo_first_" + tick / 7);
                if (++tick < 60) return 1004;
                DevSelfTest.say("combo: done");
                return 140;
            }
            default -> { return 140; }
        }
    }
}
