package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;

public final class PlayerMissionData {
    private static final String ROOT = "NarutoShinobiNationsMission";
    private static final String NEXT_KAGE_EVENT = "NextKageWorldEvent";
    private static final String MISSION_OWNER = "NarutoMissionOwner";
    static final String MISSION_ID = "NarutoMissionId";

    private PlayerMissionData() {
    }

    public static boolean hasActive(ServerPlayer player) {
        return data(player).getBoolean("Active");
    }

    public static List<String> recent(ServerPlayer player) {
        List<String> result = new ArrayList<>();
        ListTag list = data(player).getList("Recent", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) result.add(list.getString(i));
        return result;
    }

    public static MissionTemplate template(ServerPlayer player) {
        return MissionTemplate.fromKey(data(player).getString("Template"));
    }

    public static void assign(ServerPlayer player, MissionTemplate template, BlockPos origin) {
        assign(player, template, origin, null);
    }

    public static void assign(ServerPlayer player, MissionTemplate template, BlockPos origin, UUID giverUuid) {
        CompoundTag tag = data(player);
        tag.putBoolean("Active", true);
        tag.putBoolean("ReadyToTurnIn", false);
        tag.putString("Template", template.key());
        tag.putInt("Progress", 0);
        tag.putUUID("MissionId", UUID.randomUUID());
        tag.putBoolean("TargetsSpawned", false);
        if (origin.equals(BlockPos.ZERO)) origin = player.blockPosition();
        tag.putInt("GiverX", origin.getX());
        tag.putInt("GiverY", origin.getY());
        tag.putInt("GiverZ", origin.getZ());
        tag.putString("GiverDimension", player.level().dimension().location().toString());
        if (giverUuid == null) tag.remove("GiverUuid");
        else tag.putUUID("GiverUuid", giverUuid);
        int goal = template.goal();
        tag.putInt("Goal", goal);
        for (String key : new String[]{"Until", "Client", "Ambushed", "Wave", "TouchAt"}) tag.remove(key);
        if (template.kind() == MissionTemplate.Kind.DELIVERY) {
            Item item = template.deliveryItem();
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            tag.putString("Item", id == null ? "minecraft:oak_log" : id.toString());
        }
        if (travels(template)) {
            BlockPos target = createTargetPosition(player, origin, template);
            tag.putInt("TargetX", target.getX());
            tag.putInt("TargetY", target.getY());
            tag.putInt("TargetZ", target.getZ());
            tag.putString("TargetDimension", player.level().dimension().location().toString());
        }
        MissionPlay.start(player, template, tag);
        player.sendSystemMessage(ModText.text("message.mission.assigned", ModText.text("mission." + template.key()), goal));
        player.sendSystemMessage(ModText.text("mission." + template.key() + ".brief").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        sendInstructions(player, template);
        sendProgress(player);
    }

    private static void sendInstructions(ServerPlayer player, MissionTemplate template) {
        player.sendSystemMessage(ModText.text("message.mission.instructions.header").withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(template.instructions());
        player.sendSystemMessage(ModText.text("message.mission.instructions.finish"));
    }

    /** Everything with a place to go to. */
    static boolean travels(MissionTemplate template) {
        return template.kind() != MissionTemplate.Kind.DELIVERY && template.kind() != MissionTemplate.Kind.BELLS;
    }

    public static void onKill(ServerPlayer player, Entity target) {
        MissionTemplate template = template(player);
        if (template == null) return;
        CompoundTag mission = data(player);
        CompoundTag targetData = target.getPersistentData();
        if (targetData.hasUUID(MISSION_OWNER) && !targetData.getUUID(MISSION_OWNER).equals(player.getUUID())) return;
        if (targetData.hasUUID(MISSION_ID)
                && (!mission.hasUUID("MissionId") || !targetData.getUUID(MISSION_ID).equals(mission.getUUID("MissionId")))) return;
        boolean counts = template.kind() == MissionTemplate.Kind.KILL_HOSTILE && target instanceof Monster;
        if (template.kind() == MissionTemplate.Kind.KILL_SHINOBI && target instanceof NarutoNpcEntity npc) {
            counts = VillageAffiliation.isEnemy(player.serverLevel(), player, npc);
        }
        // the guards; the last step of a rescue is the captive
        if (template.kind() == MissionTemplate.Kind.RESCUE && targetData.hasUUID(MISSION_ID)) counts = mission.getInt("Progress") < template.goal() - 1;
        if (counts) advance(player, 1);
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % 20 != 0) return;
        // (Kage no longer get a mission thrown at them every hour: the user found it pointless; old players' timers are dropped)
        data(player).remove(NEXT_KAGE_EVENT);
        MissionTemplate template = template(player);
        if (template == null) {
            if (hasActive(player)) cancel(player);   // a mission of an older version that is no more
            MissionPlay.callOver(player, data(player));
            return;
        }
        ensureMissionState(player, template);
        spawnMissionTargets(player, template);
        MissionPlay.tick(player, template, data(player));
        if (template.kind() != MissionTemplate.Kind.PATROL && template.kind() != MissionTemplate.Kind.RACE) return;
        CompoundTag tag = data(player);
        if (tag.getBoolean("ReadyToTurnIn") || !isTargetDimension(player, tag)) return;
        double dx = player.getX() - tag.getInt("TargetX");
        double dz = player.getZ() - tag.getInt("TargetZ");
        if (dx * dx + dz * dz > 100.0D) return;
        advance(player, 1);
        if (tag.getBoolean("ReadyToTurnIn")) return;
        BlockPos next = createTargetPosition(player, player.blockPosition(), template);   // on to the next one
        tag.putInt("TargetX", next.getX());
        tag.putInt("TargetY", next.getY());
        tag.putInt("TargetZ", next.getZ());
        MissionPlay.clock(player, template, tag);
        player.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1, 1.4F);
        player.sendSystemMessage(ModText.text("message.mission.next_point", tag.getInt("Progress"), tag.getInt("Goal"), next.getX(), next.getZ()));
    }

    public static boolean deliver(ServerPlayer player, NarutoNpcEntity npc) {
        MissionTemplate template = template(player);
        if (template == null || template.kind() != MissionTemplate.Kind.DELIVERY) return false;
        if (!canTurnInAt(player, npc)) return false;
        CompoundTag tag = data(player);
        Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(tag.getString("Item")));
        int goal = tag.getInt("Goal");
        if (item == null || count(player, item) < goal) {
            player.sendSystemMessage(ModText.text("message.mission.delivery_missing", goal,
                    item == null ? Items.OAK_LOG.getDescription() : item.getDescription()));
            return true;
        }
        if (!tag.getBoolean("ReadyToTurnIn")) {
            consume(player, item, goal);
            markReady(player);
        }
        return true;
    }

    public static void sendProgress(ServerPlayer player) {
        MissionTemplate template = template(player);
        if (template == null) return;
        ensureMissionState(player, template);
        CompoundTag tag = data(player);
        if (template.kind() == MissionTemplate.Kind.BELLS) {
            player.sendSystemMessage(ModText.text("message.mission.progress", tag.getInt("Progress"), tag.getInt("Goal")));
        } else if (template.kind() == MissionTemplate.Kind.PATROL || template.kind() == MissionTemplate.Kind.RACE) {
            player.sendSystemMessage(ModText.text("message.mission.search_coordinates",
                    tag.getInt("TargetX"), tag.getInt("TargetY"), tag.getInt("TargetZ")));
        } else if (template.kind() == MissionTemplate.Kind.DELIVERY) {
            Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(tag.getString("Item")));
            player.sendSystemMessage(ModText.text("message.mission.delivery",
                    tag.getInt("Goal"), item == null ? Items.OAK_LOG.getDescription() : item.getDescription()));
            player.sendSystemMessage(ModText.text("message.mission.giver_coordinates",
                    tag.getInt("GiverX"), tag.getInt("GiverY"), tag.getInt("GiverZ")));
        } else {
            player.sendSystemMessage(template.instructions());
            player.sendSystemMessage(ModText.text("message.mission.progress", tag.getInt("Progress"), tag.getInt("Goal")));
            showLocation(player);
        }
        if (tag.getBoolean("ReadyToTurnIn")) {
            player.sendSystemMessage(ModText.text("message.mission.return_to_giver",
                    tag.getInt("GiverX"), tag.getInt("GiverY"), tag.getInt("GiverZ")));
        }
        sendActionButtons(player);
    }

    static void advance(ServerPlayer player, int amount) {
        CompoundTag tag = data(player);
        int progress = Math.min(tag.getInt("Goal"), tag.getInt("Progress") + amount);
        tag.putInt("Progress", progress);
        if (progress >= tag.getInt("Goal")) markReady(player);
        else player.displayClientMessage(ModText.text("message.mission.progress", progress, tag.getInt("Goal")), true);
    }

    private static void markReady(ServerPlayer player) {
        CompoundTag tag = data(player);
        if (tag.getBoolean("ReadyToTurnIn")) return;
        tag.putBoolean("ReadyToTurnIn", true);
        tag.putInt("Progress", tag.getInt("Goal"));
        tag.remove("Until");
        player.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.2F);
        if (!tag.hasUUID("GiverUuid")) {
            complete(player);
            return;
        }
        player.sendSystemMessage(ModText.text("message.mission.ready"));
        showLocation(player);
    }

    public static boolean tryTurnIn(ServerPlayer player, NarutoNpcEntity npc) {
        CompoundTag tag = data(player);
        if (!tag.getBoolean("Active") || !tag.getBoolean("ReadyToTurnIn") || !tag.hasUUID("GiverUuid")) {
            return false;
        }
        if (!canTurnInAt(player, npc)) {
            player.sendSystemMessage(ModText.text("message.mission.wrong_giver"));
            showLocation(player);
            return true;
        }
        complete(player);
        return true;
    }

    static boolean canTurnInAt(ServerPlayer player, NarutoNpcEntity npc) {
        CompoundTag tag = data(player);
        if (!tag.hasUUID("GiverUuid") || tag.getUUID("GiverUuid").equals(npc.getUUID())) return true;
        UUID giverId = tag.getUUID("GiverUuid");
        for (var level : player.getServer().getAllLevels()) {
            Entity giver = level.getEntity(giverId);
            if (giver != null && giver.isAlive()) return false;
        }
        return true;
    }

    public static int cancel(ServerPlayer player) {
        CompoundTag tag = data(player);
        if (!tag.getBoolean("Active")) {
            player.sendSystemMessage(ModText.text("message.mission.none"));
            return 0;
        }
        end(player, tag);
        player.sendSystemMessage(ModText.text("message.mission.cancelled"));
        return 1;
    }

    static void end(ServerPlayer player, CompoundTag tag) {
        removeMissionTargets(player, tag);
        tag.putBoolean("Active", false);
        tag.putBoolean("ReadyToTurnIn", false);
        tag.putString("Template", "");
    }

    /** Out of time, or the client fell. */
    static void fail(ServerPlayer player, String why) {
        end(player, data(player));
        player.playNotifySound(net.minecraft.sounds.SoundEvents.VILLAGER_NO, net.minecraft.sounds.SoundSource.PLAYERS, 1, 0.8F);
        player.sendSystemMessage(ModText.text(why).withStyle(ChatFormatting.RED));
    }

    /** Is this one of the player's current mission? */
    static boolean ofMission(ServerPlayer player, Entity entity) {
        CompoundTag tag = data(player), own = entity.getPersistentData();
        return tag.getBoolean("Active") && tag.hasUUID("MissionId") && own.hasUUID(MISSION_ID) && own.getUUID(MISSION_ID).equals(tag.getUUID("MissionId"));
    }

    static void mark(ServerPlayer player, Entity entity) {
        ShinobiSpawnRules.markManualSpawn(entity);   // the shinobi world turns other vanilla mobs away
        entity.getPersistentData().putUUID(MISSION_OWNER, player.getUUID());
        entity.getPersistentData().putUUID(MISSION_ID, data(player).getUUID("MissionId"));
    }

    static UUID owner(Entity entity) {
        CompoundTag own = entity.getPersistentData();
        return own.hasUUID(MISSION_OWNER) ? own.getUUID(MISSION_OWNER) : null;
    }

    public static int showLocation(ServerPlayer player) {
        MissionTemplate template = template(player);
        if (template == null) {
            player.sendSystemMessage(ModText.text("message.mission.none"));
            return 0;
        }
        CompoundTag tag = data(player);
        ensureMissionState(player, template);
        if (tag.getBoolean("ReadyToTurnIn") || !travels(template)) {
            player.sendSystemMessage(ModText.text("message.mission.giver_coordinates",
                    tag.getInt("GiverX"), tag.getInt("GiverY"), tag.getInt("GiverZ")));
            return 1;
        }

        Entity objective = nearestObjective(player, template);
        if (objective != null) {
            BlockPos pos = objective.blockPosition();
            player.sendSystemMessage(ModText.text("message.mission.target_coordinates",
                    pos.getX(), pos.getY(), pos.getZ()));
            return 1;
        }
        player.sendSystemMessage(ModText.text("message.mission.search_coordinates",
                tag.getInt("TargetX"), tag.getInt("TargetY"), tag.getInt("TargetZ")));
        return 1;
    }

    private static Entity nearestObjective(ServerPlayer player, MissionTemplate template) {
        if (!travels(template) || template.kind() == MissionTemplate.Kind.ESCORT) return null;
        AABB area = player.getBoundingBox().inflate(512.0D, 256.0D, 512.0D);
        UUID missionId = data(player).hasUUID("MissionId") ? data(player).getUUID("MissionId") : null;
        List<Entity> candidates = player.serverLevel().getEntities(player, area, entity -> {
                    if (!entity.isAlive()) return false;
                    if (missionId == null || !entity.getPersistentData().hasUUID(MISSION_ID)
                            || !missionId.equals(entity.getPersistentData().getUUID(MISSION_ID))) return false;
                    if (template.kind() != MissionTemplate.Kind.KILL_SHINOBI) return true;
                    return entity instanceof NarutoNpcEntity npc
                            && VillageAffiliation.isEnemy(player.serverLevel(), player, npc);
                });
        return candidates.stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
    }

    private static void sendActionButtons(ServerPlayer player) {
        if (!hasActive(player)) return;
        MutableComponent locate = ModText.text("message.mission.button.locate").withStyle(style -> style
                .withColor(ChatFormatting.AQUA)
                .withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/mission locate"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        ModText.text("message.mission.button.locate_hover"))));
        MutableComponent cancel = ModText.text("message.mission.button.cancel").withStyle(style -> style
                .withColor(ChatFormatting.RED)
                .withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/mission cancel"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        ModText.text("message.mission.button.cancel_hover"))));
        player.sendSystemMessage(Component.empty().append(locate).append(Component.literal("  ")).append(cancel));
    }

    private static void complete(ServerPlayer player) {
        MissionTemplate template = template(player);
        if (template == null) return;
        CompoundTag tag = data(player);
        Paid paid = reward(player, template, 1);
        remember(player, template.key());
        end(player, tag);
        player.sendSystemMessage(ModText.text("message.mission.completed",
                paid.missionPoints, paid.jutsuPoints, paid.skillPoints));
        player.sendSystemMessage(ModText.text("message.mission.ryo_reward", paid.ryo));
    }

    record Paid(int missionPoints, int jutsuPoints, int skillPoints, int ryo) {}

    /** Pays a finished mission: points (jutsu and skill points divided by {@code share}) and Ryo, a tenth more for each beast sealed inside. */
    static Paid reward(ServerPlayer player, MissionTemplate template, int share) {
        float more = 1 + 0.1F * PlayerBijuuData.livingBeasts(player);
        Paid paid = new Paid(Math.round(template.missionPoints() * more), Math.round(template.jutsuPoints() * more) / share,
                Math.round(template.skillPoints() * more) / share, Math.round(ryoReward(template.rank()) * more));
        PlayerNinjaProgressData.addMissionPoints(player, paid.missionPoints);
        PlayerShinobiData.addJutsuPointsWithoutSync(player, paid.jutsuPoints);
        PlayerSkillData.addAvailablePointsWithoutSync(player, paid.skillPoints);
        giveRyo(player, paid.ryo);
        ModNetworking.syncSkills(player);
        return paid;
    }

    private static int ryoReward(NinjaRank rank) {
        return switch (rank) {
            case ACADEMY_STUDENT, GENIN -> 16;
            case CHUNIN -> 32;
            case JONIN -> 64;
            case ANBU -> 96;
            case HALF_KAGE -> 128;
            case KAGE -> 256;
        };
    }

    private static void giveRyo(ServerPlayer player, int amount) {
        int remaining = amount;
        while (remaining > 0) {
            int stackSize = Math.min(64, remaining);
            ItemStack stack = new ItemStack(ModItems.RYO.get(), stackSize);
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            remaining -= stackSize;
        }
    }

    private static void remember(ServerPlayer player, String key) {
        List<String> recent = recent(player);
        recent.remove(key);
        recent.add(0, key);
        while (recent.size() > 3) recent.remove(recent.size() - 1);
        ListTag list = new ListTag();
        for (String value : recent) list.add(StringTag.valueOf(value));
        data(player).put("Recent", list);
    }

    private static int count(ServerPlayer player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static void consume(ServerPlayer player, Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(item)) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
    }

    private static void ensureMissionState(ServerPlayer player, MissionTemplate template) {
        CompoundTag tag = data(player);
        if (!tag.hasUUID("MissionId")) tag.putUUID("MissionId", UUID.randomUUID());
        if (tag.getInt("Goal") <= 0) tag.putInt("Goal", template.goal());
        if (template.kind() == MissionTemplate.Kind.DELIVERY && tag.getString("Item").isBlank()) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(template.deliveryItem());
            tag.putString("Item", id == null ? "minecraft:oak_log" : id.toString());
        }
        if (!travels(template)) return;

        boolean missing = !tag.contains("TargetX", Tag.TAG_INT)
                || !tag.contains("TargetY", Tag.TAG_INT)
                || !tag.contains("TargetZ", Tag.TAG_INT);
        boolean zero = tag.getInt("TargetX") == 0 && tag.getInt("TargetY") == 0 && tag.getInt("TargetZ") == 0;
        if (!missing && !zero && !tag.getString("TargetDimension").isBlank()) return;

        BlockPos origin = new BlockPos(tag.getInt("GiverX"), tag.getInt("GiverY"), tag.getInt("GiverZ"));
        BlockPos target = createTargetPosition(player, origin, template);
        tag.putInt("TargetX", target.getX());
        tag.putInt("TargetY", target.getY());
        tag.putInt("TargetZ", target.getZ());
        tag.putString("TargetDimension", player.level().dimension().location().toString());
        tag.putBoolean("TargetsSpawned", false);
    }

    static BlockPos createTargetPosition(ServerPlayer player, BlockPos origin, MissionTemplate template) {
        BlockPos base = origin.equals(BlockPos.ZERO) ? player.blockPosition() : origin;
        int range = template.maximumDistance() - template.minimumDistance() + 1;
        for (int attempt = 0; attempt < 24; attempt++) {
            int distance = template.minimumDistance() + player.getRandom().nextInt(Math.max(1, range));
            if (template.goal() > 1 && (template.kind() == MissionTemplate.Kind.PATROL || template.kind() == MissionTemplate.Kind.RACE)) distance /= 2;   // several legs
            double angle = player.getRandom().nextDouble() * Math.PI * 2.0D;
            int x = base.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = base.getZ() + (int) Math.round(Math.sin(angle) * distance);
            player.serverLevel().getChunk(x >> 4, z >> 4);   // unloaded land has no height, and the target fell at the player's feet
            int y = player.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos candidate = new BlockPos(x, y, z);
            if (y > player.serverLevel().getMinBuildHeight() + 2
                    && y < player.serverLevel().getMaxBuildHeight() - 3
                    && player.serverLevel().getBlockState(candidate.below()).isSolidRender(player.serverLevel(), candidate.below())) {
                return candidate;
            }
        }
        return player.blockPosition();
    }

    private static boolean isTargetDimension(ServerPlayer player, CompoundTag tag) {
        String targetDimension = tag.getString("TargetDimension");
        return targetDimension.isBlank()
                || targetDimension.equals(player.level().dimension().location().toString());
    }

    private static void spawnMissionTargets(ServerPlayer player, MissionTemplate template) {
        if (template.kind() != MissionTemplate.Kind.KILL_HOSTILE
                && template.kind() != MissionTemplate.Kind.KILL_SHINOBI && template.kind() != MissionTemplate.Kind.RESCUE) return;
        CompoundTag tag = data(player);
        if (tag.getBoolean("ReadyToTurnIn") || !isTargetDimension(player, tag)) return;
        BlockPos target = new BlockPos(tag.getInt("TargetX"), tag.getInt("TargetY"), tag.getInt("TargetZ"));
        if (player.distanceToSqr(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D) > 144.0D * 144.0D) return;

        UUID missionId = tag.getUUID("MissionId");
        int existing = player.serverLevel().getEntities(player,
                new AABB(target).inflate(96.0D, 64.0D, 96.0D),
                entity -> entity.isAlive()
                        && !(entity instanceof ShinobiCivilianEntity)
                        && entity.getPersistentData().hasUUID(MISSION_ID)
                        && missionId.equals(entity.getPersistentData().getUUID(MISSION_ID))).size();
        int count = Math.max(0, tag.getInt("Goal") - (template.kind() == MissionTemplate.Kind.RESCUE ? 1 : 0) - tag.getInt("Progress") - existing);
        if (count == 0) return;
        int spawned = 0;
        for (int index = 0; index < count; index++) {
            if (spawnFoe(player, template, nearbySpawnPosition(player, target, index)) != null) spawned++;
        }
        if (spawned > 0) tag.putBoolean("TargetsSpawned", true);
    }

    /** One enemy of the mission: a rogue ninja, or a monster in missions against monsters and for the youngest. */
    static Mob spawnFoe(ServerPlayer player, MissionTemplate template, BlockPos at) {
        Mob mob;
        if (template.kind() == MissionTemplate.Kind.KILL_HOSTILE || template.rank() == NinjaRank.GENIN) mob = createHostile(player, template);
        else {
            NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(player.serverLevel());
            if (npc != null) npc.setVariant(NarutoNpcVariant.ROGUE_NINJA);
            mob = npc;
        }
        if (mob == null) return null;
        mob.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, player.getRandom().nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(player.serverLevel(), player.serverLevel().getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
        mob.setPersistenceRequired();
        if (mob.isInvertedHealAndHarm() && mob.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty())
            mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));   // the sun must not do the mission
        mark(player, mob);
        return player.serverLevel().addFreshEntity(mob) ? mob : null;
    }

    private static Mob createHostile(ServerPlayer player, MissionTemplate template) {
        return switch (template.rank()) {
            case ACADEMY_STUDENT, GENIN -> player.getRandom().nextBoolean()
                    ? EntityType.ZOMBIE.create(player.serverLevel())
                    : EntityType.SKELETON.create(player.serverLevel());
            case CHUNIN -> player.getRandom().nextBoolean()
                    ? EntityType.SKELETON.create(player.serverLevel())
                    : EntityType.PILLAGER.create(player.serverLevel());
            case JONIN, ANBU -> player.getRandom().nextBoolean()
                    ? EntityType.PILLAGER.create(player.serverLevel())
                    : EntityType.VINDICATOR.create(player.serverLevel());
            case HALF_KAGE, KAGE -> player.getRandom().nextInt(3) == 0
                    ? EntityType.RAVAGER.create(player.serverLevel())
                    : EntityType.VINDICATOR.create(player.serverLevel());
        };
    }

    private static BlockPos nearbySpawnPosition(ServerPlayer player, BlockPos target, int index) {
        double angle = (Math.PI * 2.0D * index) / Math.max(1, data(player).getInt("Goal"));
        int radius = 4 + index % 5;
        int x = target.getX() + (int) Math.round(Math.cos(angle) * radius);
        int z = target.getZ() + (int) Math.round(Math.sin(angle) * radius);
        int y = player.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, y, z);
    }

    private static void removeMissionTargets(ServerPlayer player, CompoundTag mission) {
        if (!mission.hasUUID("MissionId")) return;
        UUID missionId = mission.getUUID("MissionId");
        for (var level : player.getServer().getAllLevels()) {
            java.util.List<Entity> mine = new java.util.ArrayList<>();   // removing while going through them breaks the walk
            for (Entity entity : level.getAllEntities()) {
                CompoundTag entityData = entity.getPersistentData();
                if (entityData.hasUUID(MISSION_ID) && missionId.equals(entityData.getUUID(MISSION_ID))) mine.add(entity);
            }
            mine.forEach(Entity::discard);
        }
    }

    static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT, Tag.TAG_COMPOUND)) persistent.put(ROOT, new CompoundTag());
        return persistent.getCompound(ROOT);
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        newPlayer.getPersistentData().put(ROOT, data(oldPlayer).copy());
    }
}
