package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What happens during the livelier missions (user, 24 Dec 2026): races, runaway animals, the bell test, rescues, escorts,
 * defences, and higher shinobi calling a lower one over. PlayerMissionData keeps the mission itself.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
final class MissionPlay {
    private MissionPlay() {
    }

    private static final int CALL_EVERY = 6000;   // five minutes between two calls

    static void start(ServerPlayer player, MissionTemplate template, CompoundTag tag) {
        long now = player.level().getGameTime();
        if (template.kind() == MissionTemplate.Kind.BELLS) tag.putLong("Until", now + 20L * (45 + 15 * template.goal()));
        if (template.kind() == MissionTemplate.Kind.ESCORT) tag.putDouble("Way", away(player, tag));
        clock(player, template, tag);
    }

    /** Time for the next leg of a race: a steady run and ten seconds to spare. */
    static void clock(ServerPlayer player, MissionTemplate template, CompoundTag tag) {
        if (template.kind() == MissionTemplate.Kind.RACE)
            tag.putLong("Until", player.level().getGameTime() + 200 + (long) (away(player, tag) / 4.5 * 20));
    }

    private static double away(ServerPlayer player, CompoundTag tag) {
        return Math.hypot(player.getX() - tag.getInt("TargetX"), player.getZ() - tag.getInt("TargetZ"));
    }

    /** Every second of an active mission. */
    static void tick(ServerPlayer player, MissionTemplate template, CompoundTag tag) {
        if (tag.getBoolean("ReadyToTurnIn")) return;
        long now = player.level().getGameTime();
        if (tag.contains("Until") && now > tag.getLong("Until")) {
            PlayerMissionData.fail(player, "message.mission.failed_time");
            return;
        }
        if (!player.level().dimension().location().toString().equals(tag.getString(PlayerMissionData.travels(template) ? "TargetDimension" : "GiverDimension"))) return;
        guide(player, template, tag, now);
        switch (template.kind()) {
            case BELLS -> bells(player, tag);
            case CATCH -> runaway(player, template, tag);
            case RESCUE -> captive(player, template, tag);
            case ESCORT -> escort(player, template, tag);
            case DEFEND -> defend(player, template, tag);
            default -> { }
        }
    }

    /** Which way and how far, over the hotbar: every second against the clock, else every five. */
    private static void guide(ServerPlayer player, MissionTemplate template, CompoundTag tag, long now) {
        boolean clock = tag.contains("Until");
        if (template.kind() == MissionTemplate.Kind.DELIVERY || !clock && player.tickCount % 100 != 0) return;
        double x = tag.getInt("TargetX") + 0.5, z = tag.getInt("TargetZ") + 0.5;
        if (template.kind() == MissionTemplate.Kind.BELLS) {
            Entity giver = giver(player, tag);
            if (giver == null) return;
            x = giver.getX();
            z = giver.getZ();
        }
        double dx = x - player.getX(), dz = z - player.getZ(), far = Math.hypot(dx, dz);
        if (!clock && far < 12) return;
        String arrow = arrow(player, x, z);
        player.displayClientMessage((clock ? ModText.text("message.mission.guide_time", arrow, (int) far, (tag.getLong("Until") - now) / 20)
                : ModText.text("message.mission.guide", arrow, (int) far)).withStyle(ChatFormatting.GOLD), true);
    }

    static String arrow(ServerPlayer player, double x, double z) {
        float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(player.getX() - x, z - player.getZ())) - player.getYRot());
        return "\u2191\u2197\u2192\u2198\u2193\u2199\u2190\u2196".substring(Math.floorMod(Math.round(turn / 45), 8)).substring(0, 1);
    }

    private static Entity giver(ServerPlayer player, CompoundTag tag) {
        return tag.hasUUID("GiverUuid") ? player.serverLevel().getEntity(tag.getUUID("GiverUuid")) : null;
    }

    /** A free spot on the ground some blocks away, about as high as here; null if there is none. */
    static BlockPos spot(ServerLevel level, BlockPos from, int near, int far, RandomSource random) {
        for (int i = 0; i < 24; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = near + random.nextInt(far - near + 1);
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, from.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r)));
            if (Math.abs(at.getY() - from.getY()) <= 5 && level.getFluidState(at.below()).isEmpty()) return at;
        }
        return null;
    }

    /** Gone in a blink, there in the next. */
    private static void slip(Entity entity, int near, int far) {
        ServerLevel level = (ServerLevel) entity.level();
        BlockPos to = spot(level, entity.blockPosition(), near, far, level.random);
        if (to == null) return;
        JutsuModelEntity.at(level, "ots_ring_wind", entity.position().add(0, 0.2, 0), 1.6F, 8);
        entity.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
        level.playSound(null, to, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.NEUTRAL, 0.8F, 1.8F);
    }

    // ---------------------------------------------------------------- the bell test

    /** The master does not wait to be touched: standing beside them, they are soon gone. */
    private static void bells(ServerPlayer player, CompoundTag tag) {
        Entity giver = giver(player, tag);
        if (giver != null && giver.distanceToSqr(player) < 20 && player.getRandom().nextInt(4) == 0) slip(giver, 5, 9);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTouch(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !PlayerMissionData.hasActive(player)) return;
        MissionTemplate template = PlayerMissionData.template(player);
        CompoundTag tag = PlayerMissionData.data(player);
        if (template == null || template.kind() != MissionTemplate.Kind.BELLS || tag.getBoolean("ReadyToTurnIn")
                || !tag.hasUUID("GiverUuid") || !tag.getUUID("GiverUuid").equals(event.getTarget().getUUID())) return;
        event.setCanceled(true);   // a bell is taken, nobody is hurt
        long now = player.level().getGameTime();
        if (now - tag.getLong("TouchAt") < 15) return;
        tag.putLong("TouchAt", now);
        player.level().playSound(null, event.getTarget().blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1, 1.6F);
        PlayerMissionData.advance(player, 1);
        if (!tag.getBoolean("ReadyToTurnIn")) slip(event.getTarget(), 6, 10);
    }

    // ---------------------------------------------------------------- the runaway

    private static Entity own(ServerPlayer player, CompoundTag tag) {
        return tag.hasUUID("Client") ? player.serverLevel().getEntity(tag.getUUID("Client")) : null;
    }

    private static void keep(ServerPlayer player, CompoundTag tag, Entity entity) {
        PlayerMissionData.mark(player, entity);
        tag.putUUID("Client", entity.getUUID());
        player.serverLevel().addFreshEntity(entity);
    }

    private static void runaway(ServerPlayer player, MissionTemplate template, CompoundTag tag) {
        if (own(player, tag) != null || away(player, tag) > 48) return;
        EntityType<? extends PathfinderMob> type = switch (template) {
            case CHUNIN_NINJA_HOUND -> EntityType.WOLF;
            case ANBU_SPIRIT_FOX -> EntityType.FOX;
            default -> EntityType.CAT;
        };
        PathfinderMob animal = type.create(player.serverLevel());
        BlockPos at = ground(player, tag);
        if (animal == null) return;
        animal.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        animal.setCustomName(ModText.text("mission." + template.key() + ".animal"));
        animal.setInvulnerable(true);
        animal.setGlowingTag(true);
        animal.setPersistenceRequired();
        animal.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, MobEffectInstance.INFINITE_DURATION, template.rank().ordinal() / 2, false, false));
        animal.goalSelector.addGoal(0, new AvoidEntityGoal<>(animal, Player.class, 7, 1.2, 1.5));
        keep(player, tag, animal);
    }

    private static BlockPos ground(ServerPlayer player, CompoundTag tag) {
        return player.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(tag.getInt("TargetX"), 0, tag.getInt("TargetZ")));
    }

    // ---------------------------------------------------------------- captives and clients

    private static ShinobiCivilianEntity person(ServerPlayer player, ShinobiCivilianEntity.Kind kind, BlockPos at) {
        ShinobiCivilianEntity person = ModEntities.SHINOBI_CIVILIAN.get().create(player.serverLevel());
        if (person == null) return null;
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        person.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        person.setup(village == null ? ShinobiVillage.LEAF : village, kind, player.getRandom().nextInt(ShinobiCivilianEntity.SKINS), at);
        return person;
    }

    private static void captive(ServerPlayer player, MissionTemplate template, CompoundTag tag) {
        if (own(player, tag) != null || away(player, tag) > 48) return;
        ShinobiCivilianEntity captive = person(player, template == MissionTemplate.GENIN_LOST_CHILD ? ShinobiCivilianEntity.Kind.CHILD
                : player.getRandom().nextBoolean() ? ShinobiCivilianEntity.Kind.MAN : ShinobiCivilianEntity.Kind.WOMAN, ground(player, tag));
        if (captive == null) return;
        captive.setNoAi(true);
        captive.setInvulnerable(true);
        captive.setGlowingTag(true);
        keep(player, tag, captive);
    }

    private static void escort(ServerPlayer player, MissionTemplate template, CompoundTag tag) {
        Entity seen = own(player, tag);
        if (seen == null) {   // at the start, or left behind in a place no longer loaded
            BlockPos at = spot(player.serverLevel(), player.blockPosition(), 2, 4, player.getRandom());
            ShinobiCivilianEntity client = person(player, template == MissionTemplate.JONIN_PRINCESS ? ShinobiCivilianEntity.Kind.WOMAN
                    : ShinobiCivilianEntity.Kind.MAN, at == null ? player.blockPosition() : at);
            if (client == null) return;
            client.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40 * template.rank().ordinal());
            client.setHealth(client.getMaxHealth());
            client.setGlowingTag(true);
            client.setCustomName(ModText.text("mission." + template.key() + ".client"));
            keep(player, tag, client);
            return;
        }
        if (!(seen instanceof ShinobiCivilianEntity client) || !client.isAlive()) return;
        client.goalSelector.removeAllGoals(g -> !(g instanceof FloatGoal) && !(g instanceof OpenDoorGoal));   // walks with the player, nowhere else
        double apart = client.distanceTo(player);
        if (apart > 28) client.teleportTo(player.getX(), player.getY(), player.getZ());
        else if (apart > 4) client.getNavigation().moveTo(player, 0.8);
        else client.getNavigation().stop();
        if (!tag.getBoolean("Ambushed") && away(player, tag) < tag.getDouble("Way") / 2) {
            tag.putBoolean("Ambushed", true);
            for (int i = 0; i < 1 + template.rank().ordinal(); i++) {
                BlockPos at = spot(player.serverLevel(), player.blockPosition(), 9, 14, player.getRandom());
                var foe = at == null ? null : PlayerMissionData.spawnFoe(player, template, at);
                if (foe != null) foe.setTarget(i % 2 == 0 ? player : client);
            }
            player.sendSystemMessage(ModText.text("message.mission.ambush").withStyle(ChatFormatting.RED));
        }
        if (Math.hypot(client.getX() - tag.getInt("TargetX"), client.getZ() - tag.getInt("TargetZ")) < 12) {
            PlayerMissionData.advance(player, 1);
            client.discard();   // home at last
        }
    }

    // ---------------------------------------------------------------- hold the place

    private static void defend(ServerPlayer player, MissionTemplate template, CompoundTag tag) {
        double far = away(player, tag);
        if (far > (tag.getInt("Wave") == 0 ? 14 : 48)) return;
        BlockPos post = ground(player, tag);
        List<Entity> left = player.serverLevel().getEntities(player, new AABB(post).inflate(96), e -> e.isAlive() && PlayerMissionData.ofMission(player, e));
        if (!left.isEmpty()) return;
        if (tag.getInt("Wave") > 0) PlayerMissionData.advance(player, 1);
        if (tag.getBoolean("ReadyToTurnIn")) return;
        tag.putInt("Wave", tag.getInt("Wave") + 1);
        for (int i = 0; i < 2 + template.rank().ordinal(); i++) {
            BlockPos at = spot(player.serverLevel(), post, 12, 18, player.getRandom());
            var foe = PlayerMissionData.spawnFoe(player, template, at == null ? post : at);
            if (foe != null) foe.setTarget(player);
        }
        player.level().playSound(null, post, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 8, 1);
        player.sendSystemMessage(ModText.text("message.mission.wave", tag.getInt("Wave"), template.goal()).withStyle(ChatFormatting.RED));
    }

    // ---------------------------------------------------------------- what the world tells

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !PlayerMissionData.ofMission(player, event.getTarget())) return;
        MissionTemplate template = PlayerMissionData.template(player);
        CompoundTag tag = PlayerMissionData.data(player);
        Entity target = event.getTarget();
        if (template == null || !tag.hasUUID("Client") || !tag.getUUID("Client").equals(target.getUUID())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() != InteractionHand.MAIN_HAND || tag.getBoolean("ReadyToTurnIn")) return;
        if (template.kind() == MissionTemplate.Kind.CATCH) {
            PlayerMissionData.advance(player, 1);
            if (tag.getBoolean("ReadyToTurnIn")) target.discard();
            else {
                slip(target, 9, 16);
                player.sendSystemMessage(ModText.text("message.mission.slipped", target.getDisplayName()).withStyle(ChatFormatting.YELLOW));
            }
        } else if (template.kind() == MissionTemplate.Kind.RESCUE) {
            if (tag.getInt("Progress") < template.goal() - 1) {
                player.sendSystemMessage(ModText.text("message.mission.guards_first").withStyle(ChatFormatting.YELLOW));
                return;
            }
            player.sendSystemMessage(ModText.text("message.mission.freed").withStyle(ChatFormatting.GREEN));
            PlayerMissionData.advance(player, 1);
            target.discard();
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ShinobiCivilianEntity client) || client.level().isClientSide || client.getServer() == null) return;
        java.util.UUID owner = PlayerMissionData.owner(client);
        ServerPlayer player = owner == null ? null : client.getServer().getPlayerList().getPlayer(owner);
        if (player != null && PlayerMissionData.ofMission(player, client)) PlayerMissionData.fail(player, "message.mission.failed_client");
    }

    /** Someone of a mission long over, loaded again with an old piece of land, is not let back in. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() || event.getLevel().isClientSide || event.getLevel().getServer() == null) return;
        java.util.UUID owner = PlayerMissionData.owner(event.getEntity());
        ServerPlayer player = owner == null ? null : event.getLevel().getServer().getPlayerList().getPlayer(owner);
        if (player == null) return;
        CompoundTag tag = PlayerMissionData.data(player);
        boolean replaced = event.getEntity() instanceof ShinobiCivilianEntity && tag.hasUUID("Client") && !tag.getUUID("Client").equals(event.getEntity().getUUID());
        if (replaced || !PlayerMissionData.ofMission(player, event.getEntity())) event.setCanceled(true);
    }

    // ---------------------------------------------------------------- "hey, you there"

    /** Now and then a higher shinobi of the village calls the player over: there is work. */
    static void callOver(ServerPlayer player, CompoundTag tag) {
        long now = player.level().getGameTime();
        if (now < tag.getLong("NextCall") || player.isSpectator()) return;
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (village == null) return;
        List<NarutoNpcEntity> near = player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(12),
                npc -> npc.isAlive() && !npc.isSleeping() && npc.getTarget() == null && npc.hasLineOfSight(player) && MissionManager.offersWork(player, npc));
        if (near.isEmpty()) return;
        tag.putLong("NextCall", now + CALL_EVERY);
        NarutoNpcEntity npc = near.get(player.getRandom().nextInt(near.size()));
        npc.holdTalk(player, 200);
        npc.swing(InteractionHand.MAIN_HAND);
        player.sendSystemMessage(ModText.text("message.mission.call." + player.getRandom().nextInt(4), npc.getDisplayName(), player.getDisplayName()).withStyle(ChatFormatting.AQUA));
    }
}
