package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.JutsuType;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ReleaseManager;

/** Self-test mode "releases": every jutsu of the blended natures on five ninjas: two pictures and the damage each does. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ReleaseSelfTestClient {
    private static final List<JutsuType> ALL = Arrays.stream(JutsuType.values()).filter(j -> j.requiredKekkeiGenkai() != null && j.requiredKekkeiGenkai().isRelease()).toList();
    private static final int FLOOR = 220;
    private static final List<NarutoNpcEntity> HERD = new ArrayList<>();
    private static BlockPos center;
    private static int at;

    private ReleaseSelfTestClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("releases", ReleaseSelfTestClient::step);
    }

    private static boolean worn(JutsuType j) {
        return j == JutsuType.FUTTON_STEAM_ARMOR || j == JutsuType.SHAKUTON_SCORCH_ORBS || j == JutsuType.JITON_SAND_SHIELD || j == JutsuType.SHOTON_CRYSTAL_FIELD || j == JutsuType.BAKUTON_EXPLOSION_WAVE || j == JutsuType.SHAKUTON_SCORCHING_SUN
                || j == JutsuType.SWIFT_HUNDRED_AFTERIMAGES || j == JutsuType.SWIFT_SONIC_STEP;
    }

    /** When the first and the second picture are taken. */
    private static int[] shots(JutsuType j) {
        return switch (j) {
            case YOTON_MELTING_APPARITION, YOTON_QUICKLIME -> new int[] {9, 22};
            case YOTON_SCORCHING_ROCKS -> new int[] {8, 12};
            case YOTON_RASENSHURIKEN -> new int[] {27, 16};
            case FUTTON_CORROSIVE_MIST, FUTTON_STEAM_ARMOR, SHAKUTON_SCORCH_ORBS, JITON_SAND_SHIELD -> new int[] {30, 20};
            case FUTTON_GEYSERS -> new int[] {8, 9};
            case RANTON_LASER_CIRCUS -> new int[] {6, 5};
            case RANTON_THUNDER_CLOUD -> new int[] {21, 24};
            case RANTON_BLACK_PANTHER -> new int[] {5, 8};
            case BAKUTON_LANDMINE_FIST -> new int[] {7, 4};
            case BAKUTON_GROUND_BLAST -> new int[] {10, 8};
            case BAKUTON_EXPLOSION_WAVE -> new int[] {18, 9};
            case SHAKUTON_STEAMING_MURDER -> new int[] {6, 8};
            case SHAKUTON_SCORCHING_SUN -> new int[] {30, 22};
            case JITON_IRON_DRIZZLE -> new int[] {8, 6};
            case JITON_SAND_COFFIN -> new int[] {30, 19};
            case JITON_IRON_WORLD -> new int[] {22, 16};
            case SHOTON_HEXAGONAL_SHURIKEN -> new int[] {5, 5};
            case SHOTON_CRYSTAL_PRISON -> new int[] {30, 73};
            case SHOTON_CRYSTAL_FIELD -> new int[] {6, 20};
            case SHOTON_CRYSTAL_DRAGON -> new int[] {12, 14};
            case JINTON_DETACHMENT_CUBE -> new int[] {8, 6};
            case JINTON_DETACHMENT_BEAM -> new int[] {7, 8};
            case SWIFT_SHADOWLESS_FLIGHT, SWIFT_SONIC_STEP -> new int[] {6, 5};
            case SWIFT_HUNDRED_AFTERIMAGES -> new int[] {4, 6};
            case KOTON_PLASMA_LANCES -> new int[] {6, 5};
            case KOTON_CLOSING_HALO -> new int[] {24, 60};
            case KOTON_SKY_PILLAR -> new int[] {30, 60};
            default -> new int[] {20, 9};
        };
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        String name = at < ALL.size() ? ALL.get(at).key() : "";
        switch (stage) {
            case 1000 -> {
                mc.options.hideGui = true;
                mc.options.renderDistance().set(10);
                mc.options.fov().set(70);
                mc.options.fovEffectScale().set(0.0);
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    p.serverLevel().setDayTime(5000);
                    center = new BlockPos(p.getBlockX(), FLOOR, p.getBlockZ());
                });
                DevSelfTestClient.waitTicks(20);
                return 1001;
            }
            case 1001 -> {   // a whole floor and fresh ninjas
                mc.options.setCameraType(worn(ALL.get(at)) ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    var level = p.serverLevel();
                    for (int x = -24; x <= 24; x++) for (int z = -10; z <= 40; z++) for (int y = -2; y <= 0; y++) level.setBlock(center.offset(x, y, z), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2);
                    HERD.forEach(net.minecraft.world.entity.Entity::discard);
                    HERD.clear();
                    int far = ALL.get(at) == JutsuType.BAKUTON_LANDMINE_FIST ? 6 : worn(ALL.get(at)) ? 7 : 13;
                    for (int i = -2; i <= 2; i++) {
                        NarutoNpcEntity h = ModEntities.NARUTO_NPC.get().create(level);   // vanilla mobs are kept out of this world
                        h.setVariant(Arrays.stream(NarutoNpcVariant.values()).filter(v -> v.hostile() && !v.unique() && !v.heroine()).findFirst().orElseThrow());
                        h.markManualSpawn();
                        h.getPersistentData().putBoolean("NsnStoryFoe", true);
                        h.setNoAi(true);
                        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
                        h.setHealth(1000);
                        h.moveTo(center.getX() + .5 + i * 3, FLOOR + 1, center.getZ() + .5 + far + Math.abs(i), 180, 0);
                        level.addFreshEntity(h);
                        HERD.add(h);
                    }
                    p.getAbilities().flying = false;
                    p.teleportTo(level, center.getX() + .5, FLOOR + 1, center.getZ() + .5, 0, 4);
                });
                DevSelfTestClient.waitTicks(12);
                return 1002;
            }
            case 1002 -> {
                server.execute(() -> DevSelfTest.say("release: " + name + " cast " + ReleaseManager.testCast(server.getPlayerList().getPlayers().get(0), ALL.get(at))));
                DevSelfTestClient.waitTicks(shots(ALL.get(at))[0]);
                return 1003;
            }
            case 1003 -> {
                DevSelfTestClient.shot("rel_" + name + "_a");
                DevSelfTestClient.waitTicks(shots(ALL.get(at))[1]);
                return 1004;
            }
            case 1004 -> {
                DevSelfTestClient.shot("rel_" + name + "_b");
                DevSelfTestClient.waitTicks(45);
                return 1005;
            }
            case 1005 -> {
                server.execute(() -> DevSelfTest.say("release: " + name + " hit " + HERD.stream().map(h -> h.isAlive() ? "" + Math.round(1000 - h.getHealth()) : "dead").toList()));
                DevSelfTestClient.waitTicks(6);
                return ++at < ALL.size() ? 1001 : 140;
            }
            default -> { return 140; }
        }
    }
}
