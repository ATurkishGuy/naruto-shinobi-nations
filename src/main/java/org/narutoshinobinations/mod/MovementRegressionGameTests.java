package org.narutoshinobinations.mod;

import java.util.UUID;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MovementRegressionGameTests {
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void namikazeSpeedBeyondOrdinaryCap(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"SpeedTest"));
        PlayerShinobiData.setClan(p,ShinobiClan.NAMIKAZE);
        PlayerSkillData.setLevel(p,SkillType.SPEED,300);
        double ordinary=p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        PlayerSkillData.setLevel(p,SkillType.SPEED,1000);
        h.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED)>ordinary*2,
                "1000 Namikaze Speed must move faster than 300, not just raise the GUI limit");
        h.succeed();
    }
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=100)
    public static void namikazeJumpBeyondOrdinaryCap(GameTestHelper h) {
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"JumpTest"));
        PlayerShinobiData.setClan(p,ShinobiClan.NAMIKAZE);
        PlayerSkillData.setLevel(p,SkillType.JUMP,500);
        p.setDeltaMovement(0,0.42,0);
        NarutoShinobiNationsEvents.onLivingJump(new LivingEvent.LivingJumpEvent(p));
        h.assertTrue(Math.abs(p.getDeltaMovement().y-5.67)<0.001,
                "500 Jump must multiply the initial jump by 13.5, without a hidden 100-point cap");
        h.succeed();
    }


    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100)
    public static void animeJumpRaisesApexWithoutChangingHorizontalMotion(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "AnimeJumpTest"));
        for (double velocity : new double[]{0.42, 1.2, 5.67}) {
            player.setDeltaMovement(0.27, velocity, -0.14);
            AnimeJump.boost(player);
            var motion = player.getDeltaMovement();
            double target = simulatedApex(velocity) * 1.5;
            helper.assertTrue(Math.abs(simulatedApex(motion.y) - target) / target < 0.001,
                    "Anime jump must raise the apex by 50% at each tested skill level");
            helper.assertTrue(motion.x == 0.27 && motion.z == -0.14,
                    "Anime jump must preserve horizontal motion");
        }
        helper.succeed();
    }

    private static double simulatedApex(double speed) {
        double height = 0;
        while (speed > 0) {
            height += speed;
            speed = (speed - 0.08) * 0.98;
        }
        return height;
    }


    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100)
    public static void shinobiTakeoffDamageScalesPastTwoHundred(GameTestHelper helper) {
        var threshold = JumpImpact.strength(200, 0, 0, false, false, 0, 0);
        var start = JumpImpact.strength(201, 0, 0, false, false, 0, 0);
        var middle = JumpImpact.strength(500, 0, 0, false, false, 0, 0);
        var high = JumpImpact.strength(1000, 0, 0, false, false, 0, 0);
        helper.assertTrue(threshold.blocks() == 0 && start.blocks() >= 4, "200 must be the damage threshold, with a visible footprint at 201");
        helper.assertTrue(start.blocks() < middle.blocks() && middle.blocks() < high.blocks()
                && start.radius() < middle.radius() && middle.radius() < high.radius()
                && start.wind() < middle.wind() && middle.wind() < high.wind(),
                "Both footprint and wind must grow with continued training");

        var susanooThree = JumpImpact.strength(250, 3, 0, false, false, 0, 0);
        var susanooFour = JumpImpact.strength(250, 4, 0, false, false, 0, 0);
        var susanooSix = JumpImpact.strength(250, 6, 0, false, false, 0, 0);
        var bijuuThree = JumpImpact.strength(250, 0, 3, false, false, 0, 0);
        var bijuuFour = JumpImpact.strength(250, 0, 4, false, false, 0, 0);
        var juubi = JumpImpact.strength(250, 0, 4, true, false, 0, 0);
        helper.assertTrue(susanooFour.wind() > susanooThree.wind() * 1.5F && susanooSix.blocks() > susanooFour.blocks(),
                "Higher Susanoo stages need a stronger scale and footprint");
        var trainedJuubi = JumpImpact.strength(500, 0, 4, true, false, 0, 0);
        helper.assertTrue(trainedJuubi.wind() > juubi.wind() && trainedJuubi.radius() > juubi.radius()
                && trainedJuubi.blocks() > juubi.blocks(), "Even Juubi should keep scaling through the training range");
        helper.assertTrue(bijuuFour.wind() > bijuuThree.wind() * 2 && juubi.wind() > bijuuFour.wind()
                && juubi.blocks() > bijuuFour.blocks(), "Full Bijuu and Juubi need separate, stronger takeoffs");
        helper.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100)
    public static void shinobiTakeoffScarsWithoutRemovingBlocks(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "TakeoffTest"));
        BlockPos dirt = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos chest = dirt.east();
        BlockPos paving = dirt.west();
        level.setBlockAndUpdate(paving, Blocks.STONE_BRICKS.defaultBlockState());
        level.setBlockAndUpdate(dirt, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(dirt.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(chest.below(), Blocks.STONE.defaultBlockState());
        player.setPos(dirt.getX() + 0.5, dirt.getY() + 1, dirt.getZ() + 0.5);
        Vec3 ground = player.position();
        var base = JumpImpact.strength(200, 0, 0, false, false, 0, 0);
        var first = JumpImpact.strength(201, 0, 0, false, false, 0, 0);
        helper.assertTrue(JumpImpact.damageSurface(player, ground, base).blocks() == 0 && level.getBlockState(dirt).is(Blocks.DIRT),
                "The threshold must not change blocks");
        var impact = JumpImpact.damageSurface(player, ground, first);
        helper.assertTrue(impact.blocks() >= 2 && level.getBlockState(dirt).is(Blocks.DIRT) && level.getBlockState(paving).is(Blocks.STONE_BRICKS),
                "The first level over 200 must mark dirt and ordinary paving while leaving both blocks intact");
        helper.assertTrue(impact.fragments().contains(new AnimeJump.Fragment(dirt, Block.getId(Blocks.DIRT.defaultBlockState())))
                && impact.fragments().contains(new AnimeJump.Fragment(paving, Block.getId(Blocks.STONE_BRICKS.defaultBlockState()))),
                "Debris must retain the pre-impact block textures and source positions");
        var visual = new AnimeJump.Visual(player.getId(), ground, first.wind(), impact.radius(), true, impact.fragments());
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            AnimeJump.Visual.encode(visual, buffer);
            helper.assertTrue(visual.equals(AnimeJump.Visual.decode(buffer)), "Tracking clients must receive the exact debris");
        } finally {
            buffer.release();
        }
        var scars = JumpScars.get(level);
        var mark = scars.at(dirt);
        int days = PerformanceSettings.get(level.getServer()).value(PerformanceSettings.JUMP_HEAL_DAYS);
        helper.assertTrue(mark != null && mark.end() - mark.start() == days * 24_000L,
                "Healing duration must use actual game days");
        helper.assertTrue(JumpScars.load(scars.save(new CompoundTag())).at(dirt).equals(mark),
                "The original block, start time, expiry and crack stage must survive a save");

        var entry = new ClientboundJumpScarsPacket.Entry(dirt, Block.getId(mark.state()), mark.start(), mark.end(), mark.stage(), mark.center(), mark.radius());
        var scarsPacket = new ClientboundJumpScarsPacket(false, level.dimension().location(), new ChunkPos(dirt), java.util.List.of(entry));
        FriendlyByteBuf scarsBuffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ClientboundJumpScarsPacket.encode(scarsPacket, scarsBuffer);
            helper.assertTrue(scarsPacket.equals(ClientboundJumpScarsPacket.decode(scarsBuffer)), "Watching clients must receive the same scar");
        } finally {
            scarsBuffer.release();
        }
        helper.assertTrue(ClientboundJumpScarsPacket.stageAt(mark.start(), mark.end(), mark.stage(), mark.end() - 1) == 1
                && ClientboundJumpScarsPacket.stageAt(mark.start(), mark.end(), mark.stage(), mark.end()) == -1,
                "Cracks must fade and clear precisely when they heal");
        scars.expire(level, mark.end());
        helper.assertTrue(scars.at(dirt) == null && level.getBlockState(dirt).is(Blocks.DIRT)
                && level.getBlockState(chest).is(Blocks.CHEST) && level.getBlockState(chest.below()).is(Blocks.STONE),
                "Healing must clear the scar and leave the original terrain and containers untouched");

        var settings = PerformanceSettings.get(level.getServer());
        int previous = settings.value(PerformanceSettings.JUMP_SCARS);
        int oldDays = settings.value(PerformanceSettings.JUMP_HEAL_DAYS);
        try {
            settings.change(PerformanceSettings.JUMP_SCARS, "0");
            var disabled = JumpImpact.damageSurface(player, ground, first);
            helper.assertTrue(disabled.blocks() == 0 && disabled.fragments().isEmpty() && scars.at(dirt) == null,
                    "The switch must suppress both scar creation and chip emission");
            settings.change(PerformanceSettings.JUMP_SCARS, "1");
            settings.change(PerformanceSettings.JUMP_HEAL_DAYS, "90");
            JumpImpact.damageSurface(player, ground, first);
            var longScar = scars.at(dirt);
            helper.assertTrue(longScar != null && longScar.end() - longScar.start() == 90 * 24_000L,
                    "The configured 90-day healing time must apply to new scars");
        } finally {
            settings.change(PerformanceSettings.JUMP_SCARS, Integer.toString(previous));
            settings.change(PerformanceSettings.JUMP_HEAL_DAYS, Integer.toString(oldDays));
        }
        helper.succeed();
    }


    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 100)
    public static void shinobiTakeoffMakesProportionalRoundFootprints(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "RoundTakeoffTest"));
        BlockPos center = helper.absolutePos(new BlockPos(3, 3, 3));
        Vec3 ground = Vec3.atBottomCenterOf(center.above());
        player.setPos(ground.x, ground.y, ground.z);

        float[] sizes = {1.25F, 2.3F};
        int[] expected = {5, 21};
        for (int run = 0; run < sizes.length; run++) {
            float radius = sizes[run];
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    level.setBlockAndUpdate(center.offset(x, 0, z), Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
            var impact = JumpImpact.damageSurface(player, ground, new JumpImpact.Strength(4, radius, 1, 32));
            helper.assertTrue(impact.blocks() == expected[run], "Scars must fill the expected circular area");
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    boolean inside = x * x + z * z <= radius * radius;
                    BlockPos position = center.offset(x, 0, z);
                    helper.assertTrue(impact.fragments().stream().anyMatch(fragment -> fragment.position().equals(position)) == inside
                            && level.getBlockState(position).is(Blocks.STONE_BRICKS),
                            "Scars must be symmetric and stop at the selected radius, without removing the floor");
                }
            }
        }
        helper.succeed();
    }
}
