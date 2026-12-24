package org.narutoshinobinations.mod.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.ModItems;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Self-test mode "heroines" (second line of run/nsn_selftest.txt, copy only): the romance women on a floor in the sky.
 * The player stands still looking south; the women are brought in front of the camera one at a time (moving the player
 * did not move the camera). Pictures: the row, then each one's front, face and back, last the Kinshiki club held in his
 * form: run/screenshots/nsn_her_*.png. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HeroineSelfTestClient {
    private static final List<NarutoNpcVariant> WOMEN = Arrays.stream(NarutoNpcVariant.values()).filter(NarutoNpcVariant::heroine).toList();
    private static final List<Integer> ids = new ArrayList<>();
    private static double px, py, pz;   // where the player stands
    private static int index;

    private HeroineSelfTestClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("heroines", HeroineSelfTestClient::step);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** Woman i to a spot (dz south of the player, dx east), turned by yaw; the rest wait behind the camera. */
    private static void place(MinecraftServer server, int only, double dx, double dz, float yaw, boolean row) {
        var me = Minecraft.getInstance().player;   // where the camera really is (the server's idea can differ)
        if (me != null) {
            px = me.getX();
            py = me.getY();
            pz = me.getZ();
        }
        DevSelfTest.say("heroines: camera at " + String.format("%.2f %.2f %.2f", px, py, pz) + " placing " + only + " dz " + dz);
        server.execute(() -> {
            var level = player(server).serverLevel();
            for (int i = 0; i < ids.size(); i++) {
                if (!(level.getEntity(ids.get(i)) instanceof NarutoNpcEntity n)) continue;
                double x, z;
                float y = yaw;
                if (row) {
                    x = px + (i - (ids.size() - 1) / 2.0) * 1.6;
                    z = pz + dz;
                } else if (i == only) {
                    x = px + dx;
                    z = pz + dz;
                } else {
                    x = px + (i - 5) * 1.5;
                    z = pz - 5;
                    y = 0;
                }
                n.teleportTo(x, py, z);
                n.setYRot(y);
                n.setYHeadRot(y);
                n.setYBodyRot(y);
                n.setXRot(0);
                n.setDeltaMovement(0, 0, 0);
            }
        });
    }

    /** The camera: the client owns the player's rotation. */
    private static void aim(Minecraft mc, float pitch) {
        if (mc.player == null) return;
        if (mc.getCameraEntity() != mc.player) mc.setCameraEntity(mc.player);   // the copied world left the camera on someone else
        mc.player.setYRot(0);
        mc.player.setXRot(pitch);
        mc.player.yRotO = 0;
        mc.player.xRotO = pitch;
        mc.player.setYHeadRot(0);
    }

    private static String key() {
        return WOMEN.get(index).key();
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        switch (stage) {
            case 1000 -> {
                server.execute(() -> {
                    ServerPlayer p = player(server);
                    var level = p.serverLevel();
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    level.setDayTime(6000);
                    var base = net.minecraft.core.BlockPos.containing(p.getX(), 230, p.getZ());
                    for (int x = -14; x <= 14; x++) for (int z = -10; z <= 16; z++) {
                        level.setBlockAndUpdate(base.offset(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState());
                        for (int y = 1; y <= 6; y++) level.setBlockAndUpdate(base.offset(x, y, z), Blocks.AIR.defaultBlockState());
                    }
                    px = base.getX() + 0.5;
                    py = base.getY() + 1;
                    pz = base.getZ() + 0.5;
                    p.connection.teleport(px, py, pz, 0, 0);
                    ids.clear();
                    for (NarutoNpcVariant v : WOMEN) {
                        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
                        if (npc == null) continue;
                        npc.setVariant(v);
                        npc.moveTo(px, py, pz - 5, 0, 0);
                        npc.setNoAi(true);
                        npc.markManualSpawn();   // no unique limit: the world's own Sakura etc. would get this one removed
                        npc.setInvulnerable(true);
                        level.addFreshEntity(npc);
                        ids.add(npc.getId());
                    }
                    DevSelfTest.say("heroines: " + ids.size() + " spawned: " + WOMEN + " at " + px + " " + py + " " + pz);
                });
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                DevSelfTestClient.waitTicks(60);
                return 1001;
            }
            case 1001 -> {
                place(server, -1, 0, 7.5, 180, true);
                aim(mc, 8);
                DevSelfTestClient.waitTicks(30);
                return 1002;
            }
            case 1002 -> {
                aim(mc, 8);
                DevSelfTestClient.shot("her_row");
                index = 0;
                return 1003;
            }
            case 1003 -> {   // full body
                place(server, index, 0, 3.2, 180, false);
                aim(mc, 12);
                DevSelfTestClient.waitTicks(20);
                return 1004;
            }
            case 1004 -> {
                aim(mc, 12);
                DevSelfTestClient.shot("her_" + key() + "_front");
                place(server, index, 0, 1.15, 180, false);
                DevSelfTestClient.waitTicks(20);
                return 1005;
            }
            case 1005 -> {
                aim(mc, -4);
                DevSelfTestClient.waitTicks(3);
                return 1006;
            }
            case 1006 -> {
                aim(mc, -4);
                DevSelfTestClient.shot("her_" + key() + "_face");
                place(server, index, 0, 3.2, 0, false);   // turned around
                DevSelfTestClient.waitTicks(20);
                return 1007;
            }
            case 1007 -> {
                aim(mc, 12);
                DevSelfTestClient.shot("her_" + key() + "_back");
                index++;
                return index < ids.size() ? 1003 : 1008;
            }
            case 1008 -> {   // the Kinshiki club, held in his form, seen from the front
                place(server, -1, 0, -5, 0, false);
                server.execute(() -> {
                    ServerPlayer p = player(server);
                    org.narutoshinobinations.mod.OtsutsukiLineage.force(p, org.narutoshinobinations.mod.OtsutsukiLineage.KINSHIKI);
                    org.narutoshinobinations.mod.KinshikiForm.set(p, true);
                    p.getInventory().setItem(p.getInventory().selected, new ItemStack(ModItems.KINSHIKI_KANABO.get()));
                });
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                aim(mc, 0);
                DevSelfTestClient.waitTicks(60);
                return 1009;
            }
            case 1009 -> {
                DevSelfTestClient.shot("her_kanabo_held");
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                DevSelfTestClient.waitTicks(20);
                return 1010;
            }
            case 1010 -> {
                DevSelfTestClient.shot("her_kanabo_back");
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> DevSelfTest.say("heroines: pictures done"));
                return 140;
            }
            default -> {
                return 140;
            }
        }
    }
}
