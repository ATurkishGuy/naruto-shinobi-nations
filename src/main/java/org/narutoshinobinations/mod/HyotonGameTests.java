package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HyotonGameTests {
    private static final String ARENA = "hyoton_arena";
    private static final BlockPos START = new BlockPos(10, 1, 9);

    @GameTest(templateNamespace = "forge", template = "empty")
    public static void startRollNeedsWaterAndWind(GameTestHelper h) {
        var natures = List.of(NatureRelease.WATER, NatureRelease.WIND);
        long winningSeed = seedForRoll(true);
        for (var missing : List.of(List.of(NatureRelease.WATER), List.of(NatureRelease.WIND))) {
            CompoundTag tag = new CompoundTag();
            h.assertTrue(!PlayerShinobiData.grantAutomaticKekkeiGenkai(tag, List.of(), missing,
                    RandomSource.create(winningSeed), true).contains(KekkeiGenkai.HYOTON),
                    "Either nature alone must be ineligible");
            h.assertTrue(!tag.getBoolean("hyoton_initial_roll_done"), "Ineligible players must not spend their roll");
        }
        CompoundTag won = new CompoundTag();
        h.assertTrue(PlayerShinobiData.grantAutomaticKekkeiGenkai(won, List.of(), natures,
                RandomSource.create(winningSeed), true).equals(List.of(KekkeiGenkai.HYOTON)),
                "Both natures qualify without a clan");
        CompoundTag missed = new CompoundTag();
        h.assertTrue(PlayerShinobiData.grantAutomaticKekkeiGenkai(missed, List.of(), natures,
                RandomSource.create(seedForRoll(false)), true).isEmpty(), "A roll above 35 percent must fail");
        h.assertTrue(missed.getBoolean("hyoton_initial_roll_done"), "A failed roll must still count");
        h.assertTrue(PlayerShinobiData.grantAutomaticKekkeiGenkai(missed, List.of(), natures,
                RandomSource.create(winningSeed), true).isEmpty(), "A failed initial roll must not repeat");
        h.assertTrue(PlayerShinobiData.grantAutomaticKekkeiGenkai(new CompoundTag(), List.of(), natures,
                RandomSource.create(winningSeed), false).isEmpty(), "The automatic roll must respect the start flag");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty")
    public static void hScreenCandidateAndScroll(GameTestHelper h) {
        FakePlayer player = fake(h);
        PlayerShinobiData.addNatureRelease(player, NatureRelease.WATER);
        h.assertTrue(!PlayerShinobiData.eligibleMissingKekkeiGenkai(player).contains(KekkeiGenkai.HYOTON),
                "Water by itself must not unlock the H-screen roll");
        PlayerShinobiData.addNatureRelease(player, NatureRelease.WIND);
        h.assertTrue(PlayerShinobiData.eligibleMissingKekkeiGenkai(player).equals(List.of(KekkeiGenkai.HYOTON)),
                "The H-screen pool should have exactly Hyoton with these natures and no clan");
        PlayerShinobiData.addJutsuPoints(player, PlayerShinobiData.RANDOM_KEKKEI_GENKAI_COST + 50);
        h.assertTrue(PlayerShinobiData.addRandomKekkeiGenkaiForCost(player), "H-screen purchase must succeed");
        h.assertTrue(PlayerShinobiData.hasKekkeiGenkai(player, KekkeiGenkai.HYOTON), "Purchase must grant Hyoton");
        h.assertTrue(PlayerShinobiData.eligibleMissingKekkeiGenkai(player).isEmpty(), "Owned Hyoton must leave the pool");
        var scroll = ModItems.scrollFor(KekkeiGenkai.HYOTON);
        h.assertTrue(player.getInventory().contains(new ItemStack(scroll)), "Purchase must grant the scroll");
        PlayerSkillData.grantLevels(player, SkillType.NINJUTSU, 2500);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(scroll));
        h.assertTrue(scroll.use(h.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "Using the scroll must teach the first Hyoton technique");
        h.assertTrue(PlayerJutsuUnlockData.hasUnlocked(player, JutsuType.HYOTON_ICE_SENBON),
                "The first unlock should be Ice Senbon");
        h.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 145)
    public static void iceSenbonHitsAndExpires(GameTestHelper h) {
        FakePlayer caster = arenaCaster(h);
        Cow target = target(h, START.south(4));
        aimAt(caster, target);
        cast(h, caster, JutsuType.HYOTON_ICE_SENBON, () -> {
            int needles = models(h).size();
            h.assertTrue(needles >= 3 && needles <= 5, "Initial volley must have three to five models");
            h.runAfterDelay(7, () -> {
                h.assertTrue(target.getHealth() < 100, "A straight needle must hit the aimed target");
                h.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "A hit should briefly slow the target");
            });
            h.runAfterDelay(50, () -> models(h).forEach(Entity::discard));   // senbon that missed fly on out of the arena
            checkCleanup(h, 52);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 145)
    public static void iceSpearsBurstInSequence(GameTestHelper h) {
        FakePlayer caster = arenaCaster(h);
        Cow onLine = target(h, START.south(5));
        Cow toSide = target(h, START.south(3).east(5));
        cast(h, caster, JutsuType.HYOTON_ICE_SPEARS, () -> {
            h.runAfterDelay(20, () -> {
                h.assertTrue(models(h).size() >= 9, "Three fanning lines must grow many spikes");
                h.assertTrue(onLine.getHealth() < 100 && toSide.getHealth() == 100, "Standing between the lines must avoid damage");
            });
            checkCleanup(h, 70);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 145)
    public static void icePrisonClosesAndBreaks(GameTestHelper h) {
        FakePlayer caster = arenaCaster(h);
        Cow target = target(h, START.south(4));
        Vec3 center = target.position();
        aimAt(caster, target);
        cast(h, caster, JutsuType.HYOTON_ICE_PRISON, () -> {
            JutsuModelEntity cell = models(h).get(0);
            h.runAfterDelay(11, () -> {
                target.setPos(center.add(3, 0, 0));
            });
            h.runAfterDelay(14, () -> {
                h.assertTrue(target.distanceToSqr(center) < 1, "The closed cell must contain its target");
                h.assertTrue(target.getHealth() < 100, "The cell must deal cold damage");
                h.assertTrue(cell.hurt(caster.damageSources().playerAttack(caster), 10) && !cell.isRemoved(),
                        "A blow chips the cell but it stands until broken");
                h.assertTrue(Math.abs(cell.iceHealth() - (HyotonManager.PRISON_HEALTH - 10)) < 0.01, "The blow must cost the ice 10");
                cell.hurt(h.getLevel().damageSources().inFire(), 12);   // fire release: 12 x 2.5 = 30, the rest of it
                h.assertTrue(cell.isRemoved(), "Fire must break the cell 2.5 times as fast");
                target.setPos(center.add(3, 0, 0));
            });
            h.runAfterDelay(19, () -> h.assertTrue(target.distanceToSqr(center) > 4, "The broken cell must release its target"));
            checkCleanup(h, 25);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 240)
    public static void blackEagleWingsLandWithoutFallDamage(GameTestHelper h) {
        FakePlayer caster = arenaCaster(h);
        // Keep descending flight within the test structure so it always reaches the arena floor.
        for (int x = 0; x <= 20; x++) {
            for (int y = 1; y <= 14; y++) h.setBlock(new BlockPos(x, y, 18), Blocks.STONE);
        }
        double floor = caster.getY();
        float health = caster.getHealth();
        cast(h, caster, JutsuType.HYOTON_BLACK_EAGLE_WINGS, () -> {
            h.assertTrue(models(h).size() == 1, "The wings must spawn with the caster");
            h.runAfterDelay(14, () -> h.assertTrue(caster.getY() > floor + 9, "Wings must lift the caster high"));
            h.runAfterDelay(40, () -> {
                h.assertTrue(caster.getY() > floor + 3, "The glide must come down slowly, not drop");
                h.assertTrue(!caster.causeFallDamage(18, 1, caster.damageSources().fall()), "Active wings must suppress a fall hit");
            });
            h.runAfterDelay(170, () -> {
                h.assertTrue(caster.onGround() && Math.abs(caster.getY() - floor) < 0.2, "The glide must reach the floor");
                h.assertTrue(caster.getHealth() == health && caster.fallDistance == 0, "Landing must cause no fall damage");
            });
            checkCleanup(h, 215);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 145)
    public static void demonicIceMirrorsRotateAndBreak(GameTestHelper h) {
        FakePlayer caster = arenaCaster(h);
        Cow target = target(h, START.south(5));
        aimAt(caster, target);
        Vec3 center = target.position();
        cast(h, caster, JutsuType.HYOTON_DEMONIC_ICE_MIRRORS, () -> {
            List<JutsuModelEntity> panes = h.getLevel().getEntitiesOfClass(JutsuModelEntity.class,
                    new AABB(center, center).inflate(14), e -> e.kind().equals(HyotonManager.MIRROR));
            h.assertTrue(panes.size() == 38 && panes.stream().allMatch(p -> p.looksLikeId() == caster.getId()),
                    "The dome must hold 38 mirrors in three rings, each showing the caster, not " + panes.size());
            h.assertTrue(HyotonManager.MIRROR_DURATION == 2400, "The dome must last 120 seconds");
            JutsuModelEntity panel = panes.get(0);
            JutsuModelEntity other = panes.get(panes.size() - 1);
            Vec3 initial = panel.position();
            h.runAfterDelay(18, () -> {
                h.assertTrue(initial.distanceTo(panel.position()) > 0.5, "The mirrors must turn");
                aimAt(caster, target);
                HyotonManager.mirrorAction(caster, 1);   // left-click: senbon from the mirror
            });
            h.runAfterDelay(26, () -> {
                h.assertTrue(target.getHealth() < 100, "Senbon thrown from a mirror must hit");
                double before = other.position().subtract(other.orbitCenter()).horizontalDistance();
                panel.hurt(caster.damageSources().playerAttack(caster), HyotonManager.MIRROR_HEALTH);
                h.assertTrue(panel.isRemoved(), "A mirror must break when its ice is spent");
                target.setPos(center.add(20, 0, 0));   // tries to run off
                h.runAfterDelay(12, () -> {
                    h.assertTrue(target.position().distanceTo(center) < HyotonManager.MIRROR_RADIUS + 1,
                            "The target must not leave the dome");
                    h.assertTrue(other.position().subtract(other.orbitCenter()).horizontalDistance() < before - 0.05,
                            "A broken mirror must narrow the dome");
                    HyotonManager.clearPlayer(caster);
                });
            });
            checkCleanup(h, 45);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 260)
    public static void endlessWinterSlowsAndThaws(GameTestHelper h) {
        FakePlayer caster = arenaCaster(h);
        Cow enemy = target(h, START.south(4));
        double baseSpeed = enemy.getAttributeValue(Attributes.MOVEMENT_SPEED);
        // the winter snows the top of each column, roofs and mountains included: find this column's top
        int topY = h.getLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                h.absolutePos(START.south(3)).getX(), h.absolutePos(START.south(3)).getZ()) - 1;
        BlockPos ground = new BlockPos(h.absolutePos(START.south(3)).getX(), topY, h.absolutePos(START.south(3)).getZ());
        net.minecraft.world.level.block.state.BlockState original = h.getLevel().getBlockState(ground);
        h.assertTrue(HyotonManager.WINTER_RADIUS == 256 && HyotonManager.WINTER_DURATION >= 3600
                && HyotonManager.WINTER_COOLDOWN == 300, "Endless Winter must cover 512 blocks across for minutes, 15 s apart");
        HyotonManager.winterRadius = 6;   // in a test it must stay inside its own structure
        HyotonManager.winterDuration = 100;
        cast(h, caster, JutsuType.HYOTON_ENDLESS_WINTER, () -> {
            HyotonManager.winterRadius = HyotonManager.WINTER_RADIUS;
            HyotonManager.winterDuration = HyotonManager.WINTER_DURATION;
            h.runAfterDelay(11, () -> {
                h.assertTrue(h.getLevel().getBlockState(ground).is(ModBlocks.HYOTON_FROST.get()), "Winter must coat the top of the land: " + original);
                double multiplier = enemy.getAttributeValue(Attributes.MOVEMENT_SPEED) / baseSpeed;
                h.assertTrue(Math.abs(multiplier - 0.4) < 0.02, "Movement speed must remain at about 40 percent");
                enemy.setDeltaMovement(0, 0.42, 0);
                MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(enemy));
                double ratio = height(enemy.getDeltaMovement().y) / height(0.42);
                h.assertTrue(Math.abs(ratio - 0.4) < 0.02, "Jump height must remain at about 40 percent");
                h.assertTrue(!caster.hasEffect(HyotonChill.CHILL.get()), "The caster must be spared");
            });
            h.runAfterDelay(190, () -> {
                h.assertTrue(Math.abs(enemy.getAttributeValue(Attributes.MOVEMENT_SPEED) - baseSpeed) < 0.001,
                        "Speed must recover after winter");
                h.assertTrue(enemy.getHealth() <= 94, "Winter must inflict sustained cold damage");
                h.assertTrue(h.getLevel().getBlockState(ground).equals(original), "The original terrain must return");
            });
            checkCleanup(h, 200);
        });
    }

    private static long seedForRoll(boolean win) {
        for (long seed = 0; ; seed += 37) {
            if ((RandomSource.create(seed).nextFloat() < 0.35F) == win) return seed;
        }
    }

    private static double height(double velocity) {
        double height = 0;
        for (double y = velocity; y > 0; y = (y - 0.08) * 0.98) height += y;
        return height;
    }

    private static FakePlayer fake(GameTestHelper h) {
        return new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "HyotonTest"));
    }

    private static FakePlayer arenaCaster(GameTestHelper h) {
        for (int x = 0; x <= 20; x++) {
            for (int z = 0; z <= 23; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        FakePlayer caster = fake(h);
        caster.setPos(Vec3.atBottomCenterOf(h.absolutePos(START)));
        caster.setYRot(0);
        PlayerShinobiData.addKekkeiGenkai(caster, KekkeiGenkai.HYOTON);
        PlayerSkillData.grantLevels(caster, SkillType.NINJUTSU, 6000);
        PlayerSkillData.restoreChakra(caster, PlayerSkillData.getMaxChakra(caster));
        return caster;
    }

    private static Cow target(GameTestHelper h, BlockPos pos) {
        Cow cow = EntityType.COW.create(h.getLevel());
        cow.setNoAi(true);
        cow.setPos(Vec3.atBottomCenterOf(h.absolutePos(pos)));
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        cow.setHealth(100);
        h.getLevel().addFreshEntity(cow);
        return cow;
    }

    private static void aimAt(FakePlayer caster, Cow target) {
        Vec3 direction = target.getEyePosition().subtract(caster.getEyePosition());
        caster.setYRot((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        caster.setXRot((float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())));
    }

    private static void cast(GameTestHelper h, FakePlayer player, JutsuType type, Runnable afterCast) {
        PlayerJutsuUnlockData.unlock(player, type);
        int before = PlayerSkillData.getChakra(player);
        h.assertTrue(type.cast(player), "Cast failed: " + type.key());
        var pending = HandSealManager.pending(player);
        Runnable confirm = () -> {
            h.assertTrue(PlayerSkillData.getChakra(player) < before, "Cast must spend chakra: " + type.key());
            afterCast.run();
        };
        if (pending == null) {
            confirm.run();
        } else {
            h.runAfterDelay(pending.finishTick() - h.getLevel().getGameTime(), () -> {
                HandSealManager.tick(player);
                confirm.run();
            });
        }
    }

    private static List<JutsuModelEntity> models(GameTestHelper h) {
        AABB room = new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(21, 15, 24)));
        return h.getLevel().getEntitiesOfClass(JutsuModelEntity.class, room, e -> e.kind().startsWith("hyoton_"));
    }

    private static void checkCleanup(GameTestHelper h, int tick) {
        h.runAfterDelay(tick, () -> {
            h.assertTrue(models(h).isEmpty(), "Hyoton model entities must expire");
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(20, 3, 23))) {
                h.assertTrue(!h.getBlockState(pos).is(ModBlocks.HYOTON_FROST.get()), "Temporary frost must melt: " + pos);
            }
            h.succeed();
        });
    }
}
