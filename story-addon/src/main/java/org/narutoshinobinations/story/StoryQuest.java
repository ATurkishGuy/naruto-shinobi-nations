package org.narutoshinobinations.story;

import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.narutoshinobinations.mod.*;

/**
 * The story's quest engine (HIKAYE_TAM_METIN.md, chapters 2-4): scenes set a goal (go somewhere, gather things, beat a
 * wave, touch something, slip past guards, bring someone along, wait for night) and the goal plays its scene when done.
 * Everything is written in assets-source/story/story.py; the arguments of these actions are separated by "|".
 * Places ({@link StoryPlaces}) build themselves the first time the story needs them.
 */
public final class StoryQuest {
    static final String GOAL = "Goal", FLOOR = "NsnStoryFloor", FLOOR_SCENE = "NsnStoryFloorScene", GENTLE = "NsnStoryGentle",
            TALK = "NsnStoryTalk", HIT = "NsnStoryHit";

    private StoryQuest() {
    }

    // ---------------------------------------------------------------- actions

    /** The actions this engine knows; false for one it does not. */
    static boolean run(ServerPlayer player, String name, String arg) {
        String[] a = arg.split("\\|", -1);
        CompoundTag data = StoryManager.data(player);
        switch (name) {
            case "goal" -> {
                data.putString(GOAL, arg);
                data.putInt("GoalStep", 0);
                StoryPlaces.prepare(player, arg);
            }
            case "nogoal" -> data.remove(GOAL);
            case "npc" -> npc(player, a);
            case "wave" -> wave(player, a);
            case "gone" -> StoryManager.tagged(player, a[0], 160).forEach(Entity::discard);
            case "follow" -> StoryManager.tagged(player, a[0], 96).forEach(n -> {
                n.setNoAi(false);
                n.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
            });
            case "talk" -> StoryManager.tagged(player, a[0], 96).forEach(n -> n.getPersistentData().putString(TALK, a.length > 1 ? a[1] : ""));
            case "branch" -> StoryManager.play(player, StoryManager.allowed(player, a[0]) ? a[1] : a[2]);
            case "play" -> StoryManager.play(player, a[0]);
            case "item" -> {
                Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(a[0]));
                give(player, new ItemStack(item, a.length > 1 ? Integer.parseInt(a[1]) : 1));
            }
            case "tp" -> StoryPlaces.teleport(player, a[0]);
            case "yanki" -> yanki(player, a[0].equals("on"));
            case "face" -> {
                data.putInt("Face", Integer.parseInt(a[0]));
                StoryManager.seal(player);
            }
            case "bgm" -> {
                data.putString("Bgm", a[0]);
                StoryManager.music(player);
            }
            case "mood" -> {
                data.putString("Mood", a[0]);
                StoryManager.music(player);
            }
            case "permadeath" -> {   // chapter 5: from here a killed unique character stays dead
                StoryManager.World w = StoryManager.World.get(player.getServer());
                w.permadeath = true;
                w.setDirty();
            }
            case "spawns_on" -> {
                // only undo the story's own pause: a player who turned hostile spawns off keeps them off
                StoryManager.World w = StoryManager.World.get(player.getServer());
                ShinobiWorldSettingsData settings = ShinobiWorldSettingsData.get(player.getServer().overworld());
                if (w.spawnsPaused && !settings.hostileSpawnsChosenByPlayer()) {
                    if (!settings.shinobiWorldHostileShinobiSpawns()) settings.toggleShinobiWorldHostileShinobiSpawns();
                    w.spawnsPaused = false;
                    w.setDirty();
                    player.sendSystemMessage(ModText.text("story.spawns_on").withStyle(ChatFormatting.DARK_RED));
                } else if (w.spawnsPaused) {
                    w.spawnsPaused = false;
                    w.setDirty();
                }
            }
            case "collapse" -> data.putInt("Collapse", 1);
            case "guards" -> guards(player, a);
            case "hostile" -> StoryManager.tagged(player, a[0], 64).forEach(n -> {   // the sentries saw you
                n.getPersistentData().putBoolean("NsnStoryFoe", true);
                n.getPersistentData().putFloat(HIT, 0.07F);
                StoryPower.match(player, n, 0.5D);   // near the player's level, like every story foe
                n.setNoAi(false);
                n.setInvulnerable(false);
                n.setTarget(player);
                data.putLong("WaveAt", player.blockPosition().asLong());   // the fight is here now, not where an old wave was
                data.putString("WaveDim", player.level().dimension().location().toString());
            });
            case "vplay" -> {   // vplay:prefix|suffix: the scene of the player's village (or the first one they walked to)
                ShinobiVillage v = PlayerNinjaProgressData.village(player);
                String key = v != null ? v.name().toLowerCase(java.util.Locale.ROOT) : data.getString("Target");
                StoryManager.play(player, a[0] + (key.isEmpty() ? "leaf" : key) + (a.length > 1 ? a[1] : ""));
            }
            case "sound" -> player.playNotifySound(switch (a[0]) {
                case "glass" -> SoundEvents.GLASS_BREAK;
                case "boom" -> SoundEvents.GENERIC_EXPLODE;
                case "bell" -> SoundEvents.BELL_BLOCK;
                case "door" -> SoundEvents.WOODEN_DOOR_OPEN;
                case "wood" -> SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR;
                case "breath" -> SoundEvents.PLAYER_BREATH;
                case "heartbeat", "whisper" -> storySound(a[0]);
                default -> SoundEvents.AMETHYST_BLOCK_CHIME;
            }, SoundSource.PLAYERS, 1.0F, 1.0F);
            case "smash" -> StoryPlaces.smash(player, Integer.parseInt(a[0]));   // chapter 5: the hidden room, by the player's hand
            case "path" -> {   // chapter 5's road: "red" or "white"; on the Red Road the killed stay dead, even after the story
                data.putString(StoryPanel.PATH, a[0]);
                if (a[0].equals("red")) run(player, "permadeath", "");
            }
            case "ending" -> StoryManager.ending(player, a[0]);
            case "ureq_done" -> StoryUnion.requestDone(player);   // a council request answered
            case "memory_gift" -> StoryRewards.memory(player);   // chapter 5: the memory whole, and the choice to live
            case "rec_duel" -> StoryRecruits.duel(player, a[0], a[1]);   // the Red Road's recruits (StoryRecruits)
            case "rec_follow" -> StoryRecruits.follow(player, a[0]);
            case "rec_join" -> StoryRecruits.join(player, a[0]);
            case "rec_refuse" -> StoryRecruits.refuse(player, a[0]);
            case "rec_after" -> StoryRecruits.after(player);
            case "war_start" -> StoryWar.start(player);   // the Red Road's war (StoryWar)
            case "war_round" -> StoryWar.round(player, Integer.parseInt(a[0]));
            case "war_won" -> StoryWar.won(player);
            case "raid_start" -> StoryWar.raid(player, a[0]);
            case "raid_ruin" -> StoryWar.ruin(player, a[0]);
            case "trust" -> StoryUnion.addTrust(player, a[0], Integer.parseInt(a[1]));   // the White Road (StoryUnion)
            case "utask_done" -> StoryUnion.taskDone(player, a[0]);
            case "uhelp_done" -> StoryUnion.helpDone(player, a[0]);
            case "ucard" -> StoryUnion.card(player, a[0], a[1]);
            case "uname" -> StoryUnion.name(player, arg);
            case "kages_come" -> StoryUnion.kagesCome(player);
            case "kages_home" -> StoryUnion.kagesHome(player);
            case "ally" -> StoryUnion.ally(player, a[0]);
            case "union_form" -> StoryUnion.form(player);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static net.minecraft.sounds.SoundEvent storySound(String name) {
        net.minecraft.sounds.SoundEvent sound = net.minecraftforge.registries.ForgeRegistries.SOUND_EVENTS.getValue(
                ResourceLocation.fromNamespaceAndPath(StoryMod.MOD_ID, "story." + name));
        return sound != null ? sound : SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    /** npc:who|VARIANT|place|name key|still or follow|talk scene: a story character. */
    private static void npc(ServerPlayer player, String[] a) {
        StoryManager.tagged(player, a[0], 160).forEach(Entity::discard);
        BlockPos at = StoryPlaces.pos(player, a[2]);
        if (at == null) return;
        ServerLevel level = StoryPlaces.level(player, a[2]);
        if (level == null) return;
        NarutoNpcEntity npc = StoryManager.character(level, player, NarutoNpcVariant.valueOf(a[1]), a[0], "", at);
        if (npc == null) return;
        if (a.length > 3 && !a[3].isEmpty()) npc.setCustomName(ModText.text("story." + a[3]));
        boolean follow = a.length > 4 && a[4].equals("follow");
        npc.setInvulnerable(true);
        npc.setNoAi(!follow);
        if (a.length > 5 && !a[5].isEmpty()) npc.getPersistentData().putString(TALK, a[5]);
        npc.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, player.getEyePosition());
        level.addFreshEntity(npc);
        if (follow) npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
    }

    /** guards:tag|VARIANT|place|count: sentries standing in a ring round a place, looking outward. */
    private static void guards(ServerPlayer player, String[] a) {
        StoryManager.tagged(player, a[0], 160).forEach(Entity::discard);
        BlockPos center = StoryPlaces.pos(player, a[2]);
        ServerLevel level = StoryPlaces.level(player, a[2]);
        if (center == null || level == null) return;
        int count = Integer.parseInt(a[3]);
        for (int i = 0; i < count; i++) {
            double ang = Math.PI * 2 * i / count;
            BlockPos at = StoryManager.World.surface(level, center.getX() + (int) (Math.cos(ang) * 7), center.getZ() + (int) (Math.sin(ang) * 7));
            NarutoNpcEntity npc = StoryManager.character(level, player, NarutoNpcVariant.valueOf(a[1]), a[0], "", at);
            if (npc == null) continue;
            npc.setCustomName(net.minecraft.network.chat.Component.empty());
            npc.setCustomNameVisible(false);
            npc.setNoAi(true);
            npc.setInvulnerable(true);
            npc.getPersistentData().putBoolean("NsnStoryNoJutsu", true);
            npc.setYRot((float) Math.toDegrees(ang) - 90.0F);
            npc.setYHeadRot(npc.getYRot());
            level.addFreshEntity(npc);
        }
    }

    /**
     * wave:tag|VARIANT|count|chapter|kind|name key: foes around the player, made as strong as the chapter expects of this
     * player (StoryPower). kind: "" plain, "boss" (one strong foe, jutsu), "spar" (cannot hurt, kneels at half health),
     * "floor:scene" (kneels at 30% and plays the scene).
     */
    private static void wave(ServerPlayer player, String[] a) {
        ServerLevel level = player.serverLevel();
        StoryManager.data(player).putLong("WaveAt", player.blockPosition().asLong());
        StoryManager.data(player).putString("WaveDim", level.dimension().location().toString());
        int count = Integer.parseInt(a[2]);
        int chapter = Integer.parseInt(a[3]);
        String kind = a.length > 4 ? a[4] : "";
        // the user's wish: story foes stay near the player's own level, never a wall (the chapter only nudges it)
        boolean boss = kind.equals("boss") || kind.startsWith("floor:");
        double share = (boss ? 1.4D : 0.55D) * (0.9D + 0.05D * Math.min(chapter, 4));
        for (int i = 0; i < count; i++) {
            BlockPos at = null;
            for (int attempt = 0; attempt < 12 && at == null; attempt++) {
                double ang = Math.PI * 2 * i / count + player.getRandom().nextDouble() * (1 + attempt);
                double r = kind.equals("spar") ? 4.0D : 6.0D + player.getRandom().nextDouble() * 6.0D;
                BlockPos p = StoryManager.World.surface(level, (int) (player.getX() + Math.cos(ang) * r), (int) (player.getZ() + Math.sin(ang) * r));
                if (Math.abs(p.getY() - player.getBlockY()) <= 2 && level.getFluidState(p).isEmpty()) at = p;
            }
            if (at == null) at = player.blockPosition();
            NarutoNpcEntity npc = StoryManager.character(level, player, NarutoNpcVariant.valueOf(a[1]), a[0], "", at);
            if (npc == null) continue;
            npc.setCustomName(a.length > 5 && !a[5].isEmpty() ? ModText.text("story." + a[5]) : net.minecraft.network.chat.Component.empty());
            npc.setCustomNameVisible(a.length > 5 && !a[5].isEmpty());
            npc.getPersistentData().putFloat(HIT, boss ? 0.12F : 0.07F);   // the most of the player's health one blow may take
            StoryPower.match(player, npc, share);
            if (!kind.equals("boss")) npc.getPersistentData().putBoolean("NsnStoryNoJutsu", true);
            if (kind.equals("spar")) {
                npc.getPersistentData().putBoolean(GENTLE, true);
                npc.getPersistentData().putFloat(FLOOR, 0.5F);
                npc.getPersistentData().putString(FLOOR_SCENE, a.length > 6 ? a[6] : "");
            } else if (kind.startsWith("floor:")) {
                npc.getPersistentData().putFloat(FLOOR, 0.3F);
                npc.getPersistentData().putString(FLOOR_SCENE, kind.substring(6));
            }
            level.addFreshEntity(npc);
            npc.setTarget(player);
        }
    }

    // ---------------------------------------------------------------- the past (Yankı)

    private static void yanki(ServerPlayer player, boolean enter) {
        CompoundTag data = StoryManager.data(player);
        if (enter) {
            if (!StoryPlaces.isYanki(player.level())) {
                data.putString("ReturnDim", player.level().dimension().location().toString());
                data.putLong("ReturnPos", player.blockPosition().asLong());
            }
            data.putInt("Face", 2);
            StoryManager.seal(player);
            power(player);
        } else {
            data.putInt("Face", 1);
            data.remove("Mood");
            data.remove("YankiAt");
            for (var e : new net.minecraft.world.effect.MobEffect[]{MobEffects.DAMAGE_BOOST, MobEffects.DAMAGE_RESISTANCE, MobEffects.MOVEMENT_SPEED, MobEffects.HEALTH_BOOST}) {
                player.removeEffect(e);
            }
            ServerLevel back = player.getServer().getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,
                    new ResourceLocation(data.getString("ReturnDim").isEmpty() ? "naruto_shinobi_nations:shinobi_world" : data.getString("ReturnDim"))));
            if (back == null) back = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
            BlockPos to = data.contains("ReturnPos") ? BlockPos.of(data.getLong("ReturnPos")) : StoryManager.World.get(player.getServer()).cave;
            player.teleportTo(back, to.getX() + 0.5D, to.getY(), to.getZ() + 0.5D, player.getYRot(), 20.0F);
            StoryManager.seal(player);
            StoryManager.music(player);
        }
    }

    /** Twenty years ago they were far stronger than now: the player feels it in their hands. */
    private static void power(ServerPlayer player) {
        int ticks = 20 * 60 * 2;
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, 2, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, ticks, 4, false, false, true));
    }

    // ---------------------------------------------------------------- goals

    /** Checked every half second, wherever the player is. */
    static void tick(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        if (StoryPlaces.isYanki(player.level())) {
            if (player.tickCount % 400 == 0) power(player);
            StoryPlaces.fog(player);
        }
        collapse(player, data);
        String goal = data.getString(GOAL);
        if (goal.isEmpty() || !data.getString("Scene").isEmpty()) return;
        String[] a = goal.split("\\|", -1);
        String done = switch (a[0]) {
            case "reach" -> near(player, a[1], Double.parseDouble(a[2])) ? a[3] : "";
            case "nextnight" -> {   // the next night: some daylight first
                long time = player.level().getDayTime() % 24000L;
                if (time < 12000L) data.putInt("GoalStep", 1);
                yield data.getInt("GoalStep") == 1 && time > 13500L && time < 23000L ? a[1] : "";
            }
            case "night" -> {
                long time = player.level().getDayTime() % 24000L;
                boolean night = time > 13000L && time < 23000L;
                boolean there = a.length < 4 || a[2].isEmpty() || near(player, a[2], Double.parseDouble(a[3]));
                if (night && !there) away(player);
                yield night && there ? a[1] : "";
            }
            case "clear" -> foughtHere(player, data) && StoryManager.tagged(player, a[1], 512).stream().noneMatch(Entity::isAlive) ? a[2] : "";
            case "collect" -> collect(player, a[1]) ? a[2] : "";
            case "escort" -> near(player, a[2], Double.parseDouble(a[3])) && StoryManager.tagged(player, a[1], 12).stream().anyMatch(Entity::isAlive) ? a[4] : "";
            case "sneak" -> sneak(player, a);
            case "meet" -> StoryRecruits.arrive(player, a[1]) ? "rec_" + a[1] + "_meet" : "";   // the Red Road: the recruit, in person
            case "wait" -> {   // wait|ticks|scene[|place|radius]: the time counts only at the place
                if (a.length > 4 && !a[3].isEmpty() && !near(player, a[3], Double.parseDouble(a[4]))) {
                    away(player);
                    yield "";
                }
                int step = data.getInt("GoalStep") + 10;
                data.putInt("GoalStep", step);
                yield step >= Integer.parseInt(a[1]) ? a[2] : "";
            }
            default -> "";   // touch and touchall are done by right-clicks (StoryManager.interact)
        };
        if (!done.isEmpty()) finish(player, done);
    }

    /** Gone from the task's place: a word now and then (the time stands still until they are back). */
    private static void away(ServerPlayer player) {
        if (player.tickCount % 200 < 10) player.displayClientMessage(ModText.text("story.goal.away").withStyle(ChatFormatting.GRAY), true);
    }

    /** Near where the last wave came (same world, 160 blocks): only there can a fight be over. */
    private static boolean foughtHere(ServerPlayer player, CompoundTag data) {
        if (!data.contains("WaveAt")) return true;
        return player.level().dimension().location().toString().equals(data.getString("WaveDim"))
                && player.blockPosition().distSqr(BlockPos.of(data.getLong("WaveAt"))) < 160 * 160;
    }

    static void finish(ServerPlayer player, String scene) {
        StoryManager.data(player).remove(GOAL);
        StoryManager.data(player).remove("WaveAt");   // a stale fight spot must not hold the next "clear" goal
        StoryManager.data(player).remove("WaveDim");
        StoryManager.play(player, scene);
    }

    private static boolean near(ServerPlayer player, String place, double radius) {
        BlockPos at = StoryPlaces.pos(player, place);
        if (at == null || !StoryPlaces.sameLevel(player, place) || Math.abs(player.getY() - at.getY()) > radius + 8) return false;
        double dx = player.getX() - at.getX() - 0.5D, dz = player.getZ() - at.getZ() - 0.5D;
        return dx * dx + dz * dz < radius * radius;
    }

    /** "id*count,id*count": all of it in the inventory, then taken. */
    private static boolean collect(ServerPlayer player, String list) {
        String[] parts = list.split(",");
        for (String part : parts) {
            String[] p = part.split("\\*");
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(p[0]));
            if (player.getInventory().countItem(item) < Integer.parseInt(p[1])) return false;
        }
        for (String part : parts) {
            String[] p = part.split("\\*");
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(p[0]));
            player.getInventory().clearOrCountMatchingItems(s -> s.is(item), Integer.parseInt(p[1]), player.inventoryMenu.getCraftSlots());
        }
        return true;
    }

    /** sneak|place|radius|guard tag|scene|caught scene: reach the place without a guard seeing you stand near. */
    private static String sneak(ServerPlayer player, String[] a) {
        if (near(player, a[1], Double.parseDouble(a[2]))) return a[4];
        if (player.isCrouching() || player.isShiftKeyDown()) return "";
        for (NarutoNpcEntity guard : StoryManager.tagged(player, a[3], 7)) {
            if (guard.hasLineOfSight(player)) {
                StoryManager.data(player).remove(GOAL);
                return a[5];
            }
        }
        return "";
    }

    /** A right-click on a block: touch|place|scene, or touchall|prefix|count|scene (each place once, in any order). */
    static boolean touch(ServerPlayer player, BlockPos clicked) {
        CompoundTag data = StoryManager.data(player);
        String goal = data.getString(GOAL);
        if (goal.isEmpty() || !data.getString("Scene").isEmpty()) return false;
        String[] a = goal.split("\\|", -1);
        if (a[0].equals("touch")) {
            BlockPos at = StoryPlaces.pos(player, a[1]);
            if (at != null && StoryPlaces.sameLevel(player, a[1]) && at.distSqr(clicked) <= 9.0D) {
                finish(player, a[2]);
                return true;
            }
        } else if (a[0].equals("touchall")) {
            int count = Integer.parseInt(a[2]);
            for (int i = 1; i <= count; i++) {
                if ((data.getInt("GoalStep") & (1 << i)) != 0) continue;
                BlockPos at = StoryPlaces.pos(player, a[1] + i);
                if (at != null && StoryPlaces.sameLevel(player, a[1] + i) && at.distSqr(clicked) <= 9.0D) {
                    int step = data.getInt("GoalStep") | (1 << i);
                    data.putInt("GoalStep", step);
                    int found = Integer.bitCount(step);
                    player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.8F + found * 0.15F);
                    player.displayClientMessage(ModText.text("story.found", found, count).withStyle(ChatFormatting.GOLD), true);
                    if (found >= count) finish(player, a[3]);
                    return true;
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- the temple falls (no explosion: the stones just go)

    private static void collapse(ServerPlayer player, CompoundTag data) {
        int step = data.getInt("Collapse");
        if (step <= 0 || player.tickCount % 2 != 0) return;
        BlockPos temple = StoryPlaces.pos(player, "y_temple");
        if (temple == null || !StoryPlaces.isYanki(player.level())) return;
        ServerLevel level = player.serverLevel();
        int y = 16 - step;   // from the roof down, a layer each second
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            BlockPos at = temple.offset(dx, y, dz);
            if (!level.getBlockState(at).isAir() && player.getRandom().nextInt(4) != 0) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        }
        level.playSound(null, temple, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 2.0F, 0.6F + step * 0.03F);
        data.putInt("Collapse", step >= 16 ? 0 : step + 1);
    }

    // ---------------------------------------------------------------- fights: kneeling at a floor, a sparring partner who cannot hurt

    static void hurt(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        if (event.getSource().getEntity() instanceof NarutoNpcEntity attacker && attacker.getPersistentData().getBoolean(GENTLE)) {
            event.setAmount(0.0F);
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof NarutoNpcEntity attacker
                && attacker.getPersistentData().contains(HIT)) {
            event.setAmount(Math.min(event.getAmount(), player.getMaxHealth() * attacker.getPersistentData().getFloat(HIT)));
            return;
        }
        if (!(event.getEntity() instanceof NarutoNpcEntity npc) || !npc.getPersistentData().contains(FLOOR)) return;
        float floor = npc.getMaxHealth() * npc.getPersistentData().getFloat(FLOOR);
        if (npc.getHealth() - event.getAmount() > floor) return;
        event.setAmount(Math.max(0.0F, npc.getHealth() - floor));
        String scene = npc.getPersistentData().getString(FLOOR_SCENE);
        String who = npc.getPersistentData().getString(StoryManager.FOR);
        if (!scene.isEmpty() && !who.isEmpty() && npc.getServer().getPlayerList().getPlayer(UUID.fromString(who)) == null) return;   // keep the floor until its player is here
        npc.getPersistentData().remove(FLOOR);
        npc.setTarget(null);
        npc.setNoAi(true);
        npc.setInvulnerable(true);
        String owner = npc.getPersistentData().getString(StoryManager.FOR);
        if (scene.isEmpty() || owner.isEmpty()) return;
        ServerPlayer player = npc.getServer().getPlayerList().getPlayer(UUID.fromString(owner));
        if (player != null) {
            StoryManager.data(player).remove(GOAL);
            StoryManager.play(player, scene);
        }
    }

    /** Where the current goal leads, if anywhere in this level (the journal, the map, the seal's warmth). */
    static BlockPos target(ServerPlayer player) {
        String goal = StoryManager.data(player).getString(GOAL);
        if (goal.isEmpty()) return null;
        String[] a = goal.split("\\|", -1);
        String place = switch (a[0]) {
            case "reach", "touch" -> a[1];
            case "meet" -> "rec";
            case "touchall" -> nextTouch(player, a);
            case "escort" -> a[2];
            case "sneak" -> a[1];
            case "night" -> a.length > 2 ? a[2] : "";
            case "wait" -> a.length > 3 ? a[3] : "";
            default -> "";
        };
        if (place.isEmpty() || !StoryPlaces.sameLevel(player, place)) return null;
        return StoryPlaces.pos(player, place);
    }

    private static String nextTouch(ServerPlayer player, String[] a) {
        int step = StoryManager.data(player).getInt("GoalStep");
        for (int i = 1; i <= Integer.parseInt(a[2]); i++) if ((step & (1 << i)) == 0) return a[1] + i;
        return "";
    }

}
