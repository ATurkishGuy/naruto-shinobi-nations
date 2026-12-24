package org.narutoshinobinations.mod.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.narutoshinobinations.mod.BijuuBombEntity;
import org.narutoshinobinations.mod.BijuuEntity;
import org.narutoshinobinations.mod.BijuuManager;
import org.narutoshinobinations.mod.BijuuType;
import org.narutoshinobinations.mod.DevSelfTest;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.PlayerBijuuData;

/** Self-test mode "bijuu": every tailed beast on a floor in the sky: standing, walking, roaring, its tails, its bomb; frames per second. */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BijuuSelfTestClient {
    private static final String[] MOVES = {"roar", "special", "bomb", "primary", "secondary", "bite", "slam"};
    private static final int[] AT = {14, 12, 17, 7, 7, 7, 8};
    private static final int FLOOR = 220;
    private static int beast, move, walked;
    private static BijuuEntity model;
    private static BlockPos center;
    private static net.minecraft.world.entity.decoration.ArmorStand eye;

    private BijuuSelfTestClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        DevSelfTestClient.ADDON_MODES.put("bijuu", BijuuSelfTestClient::step);
    }

    private static void spawn(MinecraftServer server) {
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        var level = p.serverLevel();
        if (model != null) model.discard();
        BijuuType type = BijuuType.values()[beast];
        float size = type == BijuuType.JUUBI ? 80 : type == BijuuType.CHOMEI ? 24 : type.renderScale() > 1 ? 34 : 24;
        model = ModEntities.BIJUU.get().create(level);
        model.setBijuuType(type);
        model.setNoAi(true);
        model.moveTo(center.getX() + .5, FLOOR + 1, center.getZ() + .5, 215, 0);
        model.setYBodyRot(215);
        model.setYHeadRot(215);
        level.addFreshEntity(model);
        p.getAbilities().mayfly = p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(level, center.getX() + .5, FLOOR + size * .42, center.getZ() - size * 1.05, 0, 8);
        DevSelfTest.say("bijuu: " + type.key() + " box " + model.getBbWidth() + " x " + model.getBbHeight());
    }

    private static boolean startBomb(ServerPlayer p) {   // it burns 50 chakra a tick
        org.narutoshinobinations.mod.PlayerSkillData.grantLevels(p, org.narutoshinobinations.mod.SkillType.NINJUTSU, 6000);
        org.narutoshinobinations.mod.PlayerSkillData.restoreChakra(p, org.narutoshinobinations.mod.PlayerSkillData.getMaxChakra(p));
        return BijuuManager.startBombCharge(p);
    }

    private static int step(int stage, Minecraft mc, MinecraftServer server) {
        String name = beast < BijuuType.values().length ? BijuuType.values()[beast].key() : "";
        switch (stage) {
            case 1000 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = true;
                mc.options.renderDistance().set(12);
                mc.options.fov().set(70);
                mc.options.fovEffectScale().set(0.0);   // a flying god's speed stretched the view to a point
                mc.options.enableVsync().set(false);
                mc.options.framerateLimit().set(260);
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    p.serverLevel().setDayTime(6000);
                    center = new BlockPos(p.getBlockX(), FLOOR, p.getBlockZ());
                    for (int x = -34; x <= 34; x++) for (int z = -30; z <= 38; z++)
                        p.serverLevel().setBlock(center.offset(x, 0, z), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2);
                    if (!java.nio.file.Files.exists(java.nio.file.Path.of("nsn_bijuu_bombs_only.txt"))) spawn(server);   // a second one of a kind is refused
                });
                DevSelfTestClient.waitTicks(140);
                return java.nio.file.Files.exists(java.nio.file.Path.of("nsn_bijuu_bombs_only.txt")) ? 1010 : 1001;
            }
            case 1001 -> {
                DevSelfTestClient.shot("bijuu_" + name);
                DevSelfTest.say("bijuu: " + name + " fps " + mc.getFps());
                walked = 0;
                if (!name.equals("kurama")) return 1003;
                BakedCubes.on = false;   // the same picture drawn GeckoLib's own way
                DevSelfTestClient.waitTicks(50);
                return 1002;
            }
            case 1002 -> {
                DevSelfTest.say("bijuu: " + name + " fps the old way " + mc.getFps());
                DevSelfTestClient.shot("bijuu_" + name + "_oldway");
                BakedCubes.on = true;
                return 1003;
            }
            case 1003 -> {   // a few steps ahead
                server.execute(() -> {
                    var look = model.getForward().multiply(1, 0, 1).normalize().scale(walked < 24 ? .22 : .62);
                    model.setPos(model.getX() + look.x, model.getY(), model.getZ() + look.z);
                });
                if (++walked == 13 || walked == 20 || walked == 36 || walked == 39) DevSelfTestClient.shot("bijuu_" + name + "_walk" + walked);
                if (walked < 42) return 1003;
                move = 0;
                DevSelfTestClient.waitTicks(20);
                return 1004;
            }
            case 1004 -> {
                server.execute(() -> {
                    if (move == 0) model.setPos(center.getX() + .5, FLOOR + 1, center.getZ() + .5);
                    model.triggerAction(MOVES[move]);
                    if (!MOVES[move].equals("bomb")) return;
                    var ball = new BijuuBombEntity(ModEntities.BIJUU_BOMB.get(), model.level());   // the real one, sent into the sky
                    ball.configure(model, new net.minecraft.world.phys.Vec3(0, 1, 0), 21, 1);
                    ball.setPos(model.position().add(0, 8, 0));
                    model.level().addFreshEntity(ball);
                });
                DevSelfTestClient.waitTicks(AT[move]);
                return 1005;
            }
            case 1005 -> {
                DevSelfTestClient.shot("bijuu_" + name + "_" + MOVES[move]);
                DevSelfTestClient.waitTicks(24);
                if (++move < MOVES.length) return 1004;
                if (++beast < BijuuType.values().length) {
                    server.execute(() -> spawn(server));
                    DevSelfTestClient.waitTicks(50);
                    return 1001;
                }
                return 1009;
            }
            case 1009 -> {
                server.execute(() -> {   // the player inside Kurama
                    if (model != null) model.discard();
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    p.teleportTo(p.serverLevel(), center.getX() + .5, FLOOR + 1, center.getZ() + .5, 0, 0);
                    PlayerBijuuData.seal(p, BijuuType.KURAMA);
                    PlayerBijuuData.setUnlockedStage(p, BijuuType.KURAMA, 4);
                    PlayerBijuuData.select(p, BijuuType.KURAMA);
                    BijuuManager.activate(p, 4);
                    DevSelfTest.say("bijuu: player form stage " + PlayerBijuuData.activeStage(p));
                });
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                DevSelfTestClient.waitTicks(80);
                return 1006;
            }
            case 1006 -> {
                DevSelfTestClient.shot("bijuu_player");
                server.execute(() -> DevSelfTest.say("bijuu: player strikes " + BijuuManager.performFullFormMelee(server.getPlayerList().getPlayers().get(0))));
                DevSelfTestClient.waitTicks(6);
                return 1007;
            }
            case 1007 -> {
                DevSelfTestClient.shot("bijuu_player_strike");
                server.execute(() -> DevSelfTest.say("bijuu: player bomb " + startBomb(server.getPlayerList().getPlayers().get(0))));
                DevSelfTestClient.waitTicks(60);
                return 1008;
            }
            case 1008 -> {
                DevSelfTestClient.shot("bijuu_player_bomb");
                server.execute(() -> BijuuManager.deactivate(server.getPlayerList().getPlayers().get(0)));
                DevSelfTestClient.waitTicks(20);
                return 140;
            }
            case 1010 -> {   // only the bombs, from the side: each beast, then the player as that beast
                server.execute(() -> {
                    spawn(server);
                    model.setYRot(270);
                    model.setYBodyRot(270);
                    model.setYHeadRot(270);
                });
                DevSelfTestClient.waitTicks(40);
                return 1011;
            }
            case 1011 -> {
                server.execute(() -> {
                    model.triggerAction("bomb");
                    var ball = new BijuuBombEntity(ModEntities.BIJUU_BOMB.get(), model.level());
                    ball.configure(model, new net.minecraft.world.phys.Vec3(0, 1, 0), 21, 1);
                    ball.setPos(model.position().add(0, 8, 0));
                    model.level().addFreshEntity(ball);
                });
                DevSelfTestClient.waitTicks(18);
                return 1012;
            }
            case 1012 -> {
                DevSelfTestClient.shot("bijuu_side_" + name + "_npc");
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    eye = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(p.level());
                    eye.setInvisible(true);
                    eye.setNoGravity(true);
                    eye.moveTo(p.getX(), p.getY(), p.getZ(), 0, 8);
                    eye.setYHeadRot(0);
                    p.level().addFreshEntity(eye);
                    model.discard();
                    BijuuType type = BijuuType.values()[beast];
                    p.getAbilities().flying = false;
                    p.onUpdateAbilities();
                    p.teleportTo(p.serverLevel(), center.getX() + .5, FLOOR + 1, center.getZ() + .5, 270, 0);
                    PlayerBijuuData.seal(p, type);
                    PlayerBijuuData.setUnlockedStage(p, type, 4);
                    PlayerBijuuData.select(p, type);
                    BijuuManager.activate(p, 4);
                });
                DevSelfTestClient.waitTicks(40);
                return 1013;
            }
            case 1013 -> {
                mc.setCameraEntity(mc.level.getEntity(eye.getId()));
                server.execute(() -> DevSelfTest.say("bijuu: " + name + " player bomb " + startBomb(server.getPlayerList().getPlayers().get(0))));
                DevSelfTestClient.waitTicks(70);
                return 1014;
            }
            case 1014 -> {
                DevSelfTestClient.shot("bijuu_side_" + name + "_player");
                mc.player.setYRot(mc.player.getYRot() - 50);   // a look aside: beast and ball must turn together
                DevSelfTestClient.waitTicks(3);
                return 1015;
            }
            case 1015 -> {
                DevSelfTestClient.shot("bijuu_side_" + name + "_player_turned");
                server.execute(() -> {   // the half form, from close by
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    BijuuManager.deactivate(p);
                    p.teleportTo(p.serverLevel(), center.getX() + .5, FLOOR + 1, center.getZ() + .5, 270, 0);
                    eye.teleportTo(center.getX() + 1.5, FLOOR + 1.5, center.getZ() - 6.5);
                    BijuuManager.activate(p, 3);
                });
                DevSelfTestClient.waitTicks(25);
                return 1016;
            }
            case 1016 -> {
                server.execute(() -> DevSelfTest.say("bijuu: " + name + " half form bomb " + startBomb(server.getPlayerList().getPlayers().get(0))));
                DevSelfTestClient.waitTicks(25);
                return 1018;
            }
            case 1018 -> {
                DevSelfTestClient.shot("bijuu_side_" + name + "_half_early");
                DevSelfTestClient.waitTicks(150);
                return 1017;
            }
            case 1017 -> {
                DevSelfTestClient.shot("bijuu_side_" + name + "_half");
                mc.setCameraEntity(mc.player);
                server.execute(() -> {
                    BijuuManager.deactivate(server.getPlayerList().getPlayers().get(0));
                    eye.discard();
                });
                DevSelfTestClient.waitTicks(25);
                return ++beast < BijuuType.values().length ? 1010 : 140;
            }
            default -> { return 140; }
        }
    }
}
