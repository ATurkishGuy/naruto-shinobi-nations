package org.narutoshinobinations.story;

import org.narutoshinobinations.mod.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * The story "Unutulan Shinobi" (HIKAYE_UNUTULAN_SHINOBI.md), chapters 0 and 1: the armband's question, the Silent
 * Cave in the shinobi world, Hana, Raijin's ambush (balanced to the player), the crossroads and the first village.
 * Scenes come from {@link StoryScenes}; this runs what they do and watches where the player goes. A player's story
 * is theirs (player NBT "NsnStory"); the cave, the crossroads and the paused hostile spawns are the world's.
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID)
public final class StoryManager {
    static final String ROOT = "NsnStory";
    static final String NPC = "NsnStoryNpc";
    static final String FOR = "NsnStoryFor";
    private static final String DOWN = "NsnStoryDown", DOOMED = "NsnStoryDoomed";
    /** 0 not asked, 1 story, 2 free play. */
    static final int ASKED_NOT = 0, STORY = 1, FREE = 2;
    static final String[] VILLAGES = new String[]{"leaf", "sand", "mist", "cloud", "stone"};

    private StoryManager() {
    }

    // ---------------------------------------------------------------- the player's story

    static CompoundTag data(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT, Tag.TAG_COMPOUND)) persistent.put(ROOT, new CompoundTag());
        return persistent.getCompound(ROOT);
    }

    public static int mode(ServerPlayer player) {
        return data(player).getInt("Mode");
    }

    public static String stage(ServerPlayer player) {
        return data(player).getString("Stage");
    }

    static boolean flag(ServerPlayer player, String flag) {
        for (Tag t : data(player).getList("Flags", Tag.TAG_STRING)) if (t.getAsString().equals(flag)) return true;
        return false;
    }

    /** The start items (origin scroll, village scroll) wait for the story to give them. */
    public static boolean holdsStartItems(ServerPlayer player) {
        return mode(player) == STORY && !stage(player).equals("ch1_done");
    }

    public static void copy(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        newPlayer.getPersistentData().put(ROOT, data(oldPlayer).copy());
    }

    // ---------------------------------------------------------------- scenes

    /** Shows a scene (runs its "do"); one with choices or text waits as the pending scene until answered. */
    public static void play(ServerPlayer player, String id) {
        StoryScenes.Scene scene = StoryScenes.get(id);
        if (scene == null) return;
        data(player).putString("Scene", id);
        String speaking = StoryQuest.acting;
        StoryQuest.acting = id;
        for (String action : scene.onShow()) run(player, action);
        StoryQuest.acting = speaking;
        if (id.startsWith("kage_")) kageComes(player, id.substring(5).split("_")[0]);
        else tagged(player, "kage", 48).forEach(Entity::discard);   // the Kage leaves when the talk moves on
        if (id.equals("ch1_dream") || id.equals("ch1_end")) moveToNightCamp(player);
        for (NarutoNpcEntity npc : player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(10),
                n -> player.getUUID().toString().equals(n.getPersistentData().getString(FOR)) && n.getTarget() == null)) npc.holdTalk(player, 1200);
        send(player, scene);
    }

    private static void endTalk(ServerPlayer player) {
        for (NarutoNpcEntity npc : player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(32),
                n -> n.getPersistentData().hasUUID("NsnTalkTo") && player.getUUID().equals(n.getPersistentData().getUUID("NsnTalkTo")))) {
            npc.getPersistentData().remove("NsnTalkTo");
        }
        tagged(player, "kage", 48).forEach(Entity::discard);
    }

    /** The village's Kage comes and stands before the player for the talk. */
    private static void kageComes(ServerPlayer player, String village) {
        if (!tagged(player, "kage", 24).isEmpty()) return;
        NarutoNpcVariant variant = switch (village) {
            case "sand" -> NarutoNpcVariant.GAARA;
            case "mist" -> NarutoNpcVariant.MEI;
            case "cloud" -> NarutoNpcVariant.RAIKAGE;
            case "stone" -> NarutoNpcVariant.ONOKI;
            default -> NarutoNpcVariant.TSUNADE;
        };
        float yaw = player.getYRot() * ((float) Math.PI / 180F);
        BlockPos at = BlockPos.containing(player.getX() - Math.sin(yaw) * 2.6D, player.getY(), player.getZ() + Math.cos(yaw) * 2.6D);
        NarutoNpcEntity kage = character(player, variant, "kage", "", at);
        if (kage == null) return;
        kage.setCustomName(ModText.text("story.who.kage_" + village));
        kage.setNoAi(true);
        kage.setInvulnerable(true);
        kage.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, player.getEyePosition());
        player.serverLevel().addFreshEntity(kage);
    }

    static void send(ServerPlayer player, StoryScenes.Scene scene) {
        String name = name(player);
        List<String> whos = new ArrayList<>(), lines = new ArrayList<>(), choiceIds = new ArrayList<>(), choiceTexts = new ArrayList<>();
        List<Boolean> cuts = new ArrayList<>(), remember = new ArrayList<>();
        for (StoryScenes.Line line : scene.lines()) {
            whos.add(line.who());
            lines.add(line.key() + "|" + name);
            cuts.add(line.cut());
        }
        List<StoryScenes.Choice> choices = new ArrayList<>(scene.choices());
        if (scene.id().startsWith("rec_") && scene.id().endsWith("_ask")) {
            java.util.Collections.shuffle(choices, new java.util.Random(player.getUUID().hashCode() * 31L + scene.id().hashCode()));
        }
        for (StoryScenes.Choice c : choices) {
            if (!allowed(player, c.cond())) continue;
            choiceIds.add(c.id());
            choiceTexts.add(c.key() + "|" + name);
            remember.add(c.remember());
        }
        StoryNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScenePacket(scene.id(), scene.mode(), scene.music(),
                whos, lines, cuts, choiceIds, choiceTexts, remember, scene.timer(), scene.defaultChoice()));
    }

    /** The player's chosen name, or the lang key for "Lost" (an argument starting with @ is translated on the client). */
    private static String name(ServerPlayer player) {
        String name = data(player).getString("Name");
        return name.isEmpty() ? "@story.lost_name" : name;
    }

    /** A choice's or a branch's condition; several joined with "&". */
    static boolean allowed(ServerPlayer player, String cond) {
        if (cond.contains("&")) {
            for (String c : cond.split("&")) if (!allowed(player, c)) return false;
            return true;
        }
        CompoundTag data = data(player);
        if (cond.startsWith("chose:")) {   // chose:scene=choice (an answer once given)
            for (Tag t : data.getList("Choices", Tag.TAG_STRING)) if (t.getAsString().equals(cond.substring(6).replace('=', ':'))) return true;
            return false;
        }
        if (cond.startsWith("seen:")) {   // seen:scene (any answer once given there)
            for (Tag t : data.getList("Choices", Tag.TAG_STRING)) if (t.getAsString().startsWith(cond.substring(5) + ":")) return true;
            return false;
        }
        if (cond.startsWith("rom:")) return StoryRomance.cond(player, cond.substring(4));
        if (cond.startsWith("flag:")) return flag(player, cond.substring(5));
        if (cond.startsWith("noflag:")) return !flag(player, cond.substring(7));
        return switch (cond) {
            case "no_village" -> PlayerNinjaProgressData.village(player) == null;
            case "has_village" -> PlayerNinjaProgressData.village(player) != null;
            case "nored" -> !"red".equals(data.getString(StoryPanel.PATH));   // not on the Red Road
            case "hana_by" -> !tagged(player, "hana", 48).isEmpty();   // Hana hears this
            case "light" -> data.getInt("Light") > data.getInt("Shadow");
            case "shadow" -> data.getInt("Shadow") > data.getInt("Light");
            case "dark" -> data.getInt("Shadow") >= 3;
            case "hana_here" -> (flag(player, "hana_stays") || flag(player, "hana_unsure"))   // still walking with the player
                    && !flag(player, "hana_left") && !flag(player, "hana_enemy");
            case "hana_ok" -> data.getInt("Light") >= data.getInt("Shadow");   // told everything: she stays if the light outweighs
            default -> true;
        };
    }

    /** An answer to the pending scene: a choice id, or "" for a scene without choices read to its end. */
    static void answer(ServerPlayer player, String sceneId, String choiceId) {
        CompoundTag data = data(player);
        if (!sceneId.equals(data.getString("Scene"))) return;
        StoryScenes.Scene scene = StoryScenes.get(sceneId);
        if (scene == null) return;
        data.putString("Scene", "");
        String next, speaking = StoryQuest.acting;
        StoryQuest.acting = sceneId;
        if (!scene.choices().isEmpty()) {
            StoryScenes.Choice choice = scene.choice(choiceId);
            if (choice == null || !allowed(player, choice.cond())) {
                data.putString("Scene", sceneId);
                StoryQuest.acting = speaking;
                return;
            }
            record(player, sceneId + ":" + choiceId);
            for (String action : choice.actions()) run(player, action);
            next = choice.next();
        } else {
            for (String action : scene.after()) run(player, action);
            next = scene.next();
        }
        StoryQuest.acting = speaking;
        if (!next.isEmpty() && mode(player) == STORY) play(player, next);
        if (data.getString("Scene").isEmpty()) endTalk(player);   // the talk is over: they may move again
    }

    private static void record(ServerPlayer player, String decision) {
        ListTag list = data(player).getList("Choices", Tag.TAG_STRING);
        list.add(StringTag.valueOf(decision));
        data(player).put("Choices", list);
    }

    /** What scenes and choices do. */
    static void run(ServerPlayer player, String action) {
        CompoundTag data = data(player);
        String[] p = action.split(":", 2);
        String arg = p.length > 1 ? p[1] : "";
        switch (p[0]) {
            case "begin" -> begin(player);
            case "free" -> {
                data.putInt("Mode", FREE);
                player.sendSystemMessage(ModText.text("story.free_chosen").withStyle(ChatFormatting.GRAY));
            }
            case "stage" -> {
                int before = StoryPanel.chapter(data.getString("Stage"));
                data.putString("Stage", arg);
                for (int c = Math.max(0, before); c < StoryPanel.chapter(arg); c++) StoryRewards.chapter(player, c);   // each chapter left behind pays once
                music(player);
            }
            case "objective" -> StoryQuest.slot(player).putString("Objective", arg);
            case "flag" -> {
                if (!flag(player, arg)) {
                    ListTag flags = data.getList("Flags", Tag.TAG_STRING);
                    flags.add(StringTag.valueOf(arg));
                    data.put("Flags", flags);
                }
            }
            case "leaf_keeper_home" -> {
                data.getList("Flags", Tag.TAG_STRING).removeIf(f -> f.getAsString().equals("wit_away_leaf"));
                if (tagged(player, "wit_leaf", 40).isEmpty()) spawnWitness(player, "leaf");
            }
            case "light" -> {
                data.putInt("Light", data.getInt("Light") + Integer.parseInt(arg));
                StoryRomance.mood(player, true, Integer.parseInt(arg));
            }
            case "shadow" -> {
                data.putInt("Shadow", data.getInt("Shadow") + Integer.parseInt(arg));
                StoryRomance.mood(player, false, Integer.parseInt(arg));
            }
            case "rom" -> StoryRomance.run(player, arg);
            case "side" -> StorySide.run(player, arg);
            case "tale" -> StoryTale.run(player, arg);
            case "name" -> data.putString("Name", arg.equals("own") ? player.getGameProfile().getName() : "");
            case "spawn_hana" -> spawnHana(player);
            case "hana_follow" -> hanaFollows(player);
            case "spawn_raijin" -> spawnRaijin(player);
            case "raijin_flee" -> raijin(player).forEach(Entity::discard);
            case "raijin_kill" -> raijin(player).forEach(npc -> {
                npc.getPersistentData().putBoolean(DOOMED, true);
                npc.setNoAi(false);
                npc.hurt(player.damageSources().playerAttack(player), Float.MAX_VALUE);
            });
            case "travel" -> data.putString("Target", arg);
            case "join_village" -> {
                ShinobiVillage village = ShinobiVillage.fromKey(data.getString("Here"));   // the village whose Kage asks
                if (village != null && PlayerNinjaProgressData.selectVillageOnce(player, village)) {
                    player.sendSystemMessage(ModText.text("message.village_selected", village.displayComponent()).withStyle(ChatFormatting.GOLD));
                }
            }
            case "give_origin" -> {
                if (!PlayerShinobiData.hasIdentity(player)) give(player, new ItemStack(ModItems.SHINOBI_ORIGIN_SCROLL.get()));
                if (PlayerNinjaProgressData.village(player) == null) give(player, new ItemStack(ModItems.VILLAGE_SELECTION_SCROLL.get()));
            }
            case "give_map" -> {
                if (!player.getInventory().contains(new ItemStack(StoryMod.STORY_MAP.get()))) give(player, new ItemStack(StoryMod.STORY_MAP.get()));
            }
            case "met_kage" -> {   // the Kage marked a piece on the map; after the first village, the night and the dream
                String here = data.getString("Here");
                run(player, "flag:kage_" + here);
                World.get(player.getServer()).fragment(player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD), here);
                if (stage(player).equals("ch1_travel")) play(player, "ch1_dream");
            }
            case "fragment" -> run(player, "flag:frag_" + data.getString("Here"));
            case "note" -> give(player, note(arg));
            case "watcher" -> watcher(player);
            case "check_crack" -> {
                if (!stage(player).equals("ch2")) return;
                if (fragments(player) >= 3) play(player, "ch2_crack");
                else if (fragments(player) == 1 && !allowed(player, "seen:ch2_fire")) play(player, "ch2_fire");   // a quiet hour by the fire after each light
                else if (fragments(player) == 2 && !allowed(player, "seen:ch2_lullaby")) play(player, "ch2_lullaby");
            }
            case "y_broken" -> StoryPlaces.home(player.getServer().getLevel(StoryPlaces.YANKI), new BlockPos(0, StoryPlaces.ground(player.getServer().getLevel(StoryPlaces.YANKI), 0), 0), true);
            case "chase" -> {   // the watcher is seen far off: there the chase leads
                double ang = player.getRandom().nextDouble() * Math.PI * 2;
                data.putLong("Chase", World.surface(player.serverLevel(), (int) (player.getX() + Math.cos(ang) * 40), (int) (player.getZ() + Math.sin(ang) * 40)).asLong());
            }
            default -> {
                if (!StoryQuest.run(player, p[0], arg)) StoryMod.LOGGER.warn("Unknown story action {}", action);
            }
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    // ---------------------------------------------------------------- the beginning

    private static void begin(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        ServerLevel world = server.getLevel(ShinobiDimensions.SHINOBI_WORLD);
        if (world == null) {
            player.sendSystemMessage(ModText.text("story.not_shinobi_world").withStyle(ChatFormatting.RED));
            return;
        }
        CompoundTag data = data(player);
        data.putInt("Mode", STORY);
        seal(player);
        // the clan and the village come in the story: the unread start scrolls go back
        if (!PlayerShinobiData.hasIdentity(player)) {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(ModItems.SHINOBI_ORIGIN_SCROLL.get()), -1, player.inventoryMenu.getCraftSlots());
        }
        if (PlayerNinjaProgressData.village(player) == null) {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(ModItems.VILLAGE_SELECTION_SCROLL.get()), -1, player.inventoryMenu.getCraftSlots());
        }
        // no hostile shinobi at first: the third chapter's broken seal lets them loose (HIKAYE_UNUTULAN_SHINOBI.md, part 5)
        World w = World.get(server);
        ShinobiWorldSettingsData settings = ShinobiWorldSettingsData.get(server.overworld());
        if (settings.shinobiWorldHostileShinobiSpawns()) {
            settings.toggleShinobiWorldHostileShinobiSpawns();
            w.spawnsPaused = true;
            w.setDirty();
            player.sendSystemMessage(ModText.text("story.spawns_paused").withStyle(ChatFormatting.GRAY));
        }
        BlockPos cave = w.cave(world);
        player.teleportTo(world, cave.getX() + 0.5D, cave.getY(), cave.getZ() - 2.5D, 0.0F, 10.0F);
        run(player, "stage:ch0_wake");
        play(player, "ch0_wake");
    }

    /** The armband: the first question, the pending scene again, or where to go now. */
    static void armband(ServerPlayer player) {
        int mode = mode(player);
        if (mode != STORY) {
            play(player, "start_ask");
            return;
        }
        String pending = data(player).getString("Scene");
        if (!pending.isEmpty() && StoryScenes.get(pending) != null) {
            if (pending.startsWith("kage_")) play(player, pending);   // the Kage must stand there for the talk
            else {
                if (pending.equals("ch1_dream") || pending.equals("ch1_end")) moveToNightCamp(player);
                send(player, StoryScenes.get(pending));   // only shown again: its actions already ran
            }
            return;
        }
        List<String> lines = objectiveLines(player);
        List<String> who = lines.size() == 1 ? List.of("narrator") : List.of("narrator", "narrator");
        List<Boolean> cuts = lines.size() == 1 ? List.of(false) : List.of(false, false);
        StoryNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScenePacket("journal", "normal", "",
                who, lines, cuts, List.of(), List.of(), List.of(), 0, ""));
    }

    /**
     * An ending (HIKAYE_BOLUM5_6_PLAN.md 3): the story is over for this player. "silence": the player listened to the
     * voice; they watch the world on as a spectator. Nothing more is played; the armband and the panel say it is over.
     */
    static void ending(ServerPlayer player, String which) {
        CompoundTag d = data(player);
        d.putString("Ended", which);
        d.putString("Stage", "end_" + which);
        d.putString("Objective", "end_" + which);
        d.remove(StoryQuest.GOAL);
        d.remove("Scene");
        d.putString("Bgm", "none");
        d.putString("Mood", "");
        if (which.equals("silence")) player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        else StoryRewards.chapter(player, 6);   // the last chapter, lived to its end
        music(player);
    }

    /** Where to go now, as lang lines with their arguments ("key|arg|@key"): the armband's journal and the story panel. */
    static List<String> objectiveLines(ServerPlayer player) {
        CompoundTag data = data(player);
        String objective = data.getString("Objective");
        if (objective.equals("wit_night") && data.getString(StoryQuest.GOAL).equals("night|wit_leaf_night|leaf_grave|24")
                && StoryQuest.isDay(player)) {
            objective = "wit_night_wait";
        }
        BlockPos target = target(player);
        String line = "story.objective." + (objective.isEmpty() ? "none" : objective);
        if (StoryQuest.target(player) == null && !objective.isEmpty() && !ShinobiDimensions.isShinobiWorld(player.level()) && !StoryPlaces.isYanki(player.level())) {
            return List.of("story.objective.elsewhere");   // e.g. respawned in the Overworld: say where the story goes on, not a broken distance
        }
        if (objective.equals("fragment")) {
            line += "|" + fragments(player);
            if (target != null) {
                int dx = target.getX() - player.getBlockX(), dz = target.getZ() - player.getBlockZ();
                int octant = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45.0D), 8);
                return List.of(line, "story.objective.next|" + (int) Math.sqrt((double) dx * dx + (double) dz * dz) + "|@story.dir." + octant);
            }
        } else if (target != null) {
            int dx = target.getX() - player.getBlockX(), dz = target.getZ() - player.getBlockZ();
            int distance = (int) Math.sqrt((double) dx * dx + (double) dz * dz);
            // 0 south, then clockwise as Minecraft's yaw turns: south-west, west...
            int octant = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45.0D), 8);
            line += "|" + distance + "|@story.dir." + octant;
        }
        return List.of(line);
    }

    /** Where the current objective lies, if anywhere. */
    static BlockPos target(ServerPlayer player) {
        BlockPos goal = StoryQuest.target(player);
        if (goal != null) return goal;
        String stage = stage(player);
        if (stage.startsWith("ch6_red")) return StoryWar.target(player);
        if (stage.equals("ch1_road")) return World.get(player.getServer()).crossroads;
        if (stage.equals("ch1_travel")) {
            ShinobiMapZones.Zone zone = zone(ShinobiVillage.fromKey(data(player).getString("Target")));
            return zone == null ? null : zone.horizontalCenter();
        }
        if (stage.equals("ch2")) {   // the nearest piece a Kage marked, else the nearest Kage not yet met
            World w = World.get(player.getServer());
            BlockPos best = null;
            for (String v : VILLAGES) {
                BlockPos frag = w.fragments.get(v);
                if (flag(player, "kage_" + v) && !flag(player, "frag_" + v) && frag != null && closer(player, frag, best)) best = frag;
            }
            if (best != null) return best;
            for (String v : VILLAGES) {
                BlockPos center = zone(ShinobiVillage.fromKey(v)).horizontalCenter();
                if (!flag(player, "kage_" + v) && closer(player, center, best)) best = center;
            }
            return best;
        }
        return null;
    }

    private static boolean closer(ServerPlayer player, BlockPos pos, BlockPos than) {
        return than == null || horizontal(player, pos) < horizontal(player, than);
    }

    static ShinobiMapZones.Zone zone(ShinobiVillage village) {
        if (village == null) return null;
        return switch (village) {
            case LEAF -> ShinobiMapZones.Zone.KONOHA;
            case SAND -> ShinobiMapZones.Zone.SUNAGAKURE;
            case MIST -> ShinobiMapZones.Zone.KIRIGAKURE;
            case CLOUD -> ShinobiMapZones.Zone.KUMOGAKURE;
            case STONE -> ShinobiMapZones.Zone.IWAGAKURE;
        };
    }

    // ---------------------------------------------------------------- the characters

    static List<NarutoNpcEntity> tagged(ServerPlayer player, String who, double range) {
        return player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(range),
                npc -> who.equals(npc.getPersistentData().getString(NPC)) && player.getUUID().toString().equals(npc.getPersistentData().getString(FOR)));
    }

    private static List<NarutoNpcEntity> raijin(ServerPlayer player) {
        return tagged(player, "raijin", 96);
    }

    private static NarutoNpcEntity character(ServerPlayer player, NarutoNpcVariant variant, String who, String name, BlockPos at) {
        return character(player.serverLevel(), player, variant, who, name, at);
    }

    static NarutoNpcEntity character(ServerLevel level, ServerPlayer player, NarutoNpcVariant variant, String who, String name, BlockPos at) {
        if (variant.unique() && World.get(level.getServer()).permadeath
                && org.narutoshinobinations.mod.NarutoWorldData.get(level.getServer().overworld()).wasKilled(variant)) return null;   // killed for good
        if (StoryRomance.slain(level.getServer(), variant)) return null;   // struck down on the red road (StoryRomance)
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(level);
        if (npc == null) return null;
        npc.setVariant(variant);
        if (!name.isEmpty()) npc.setCustomName(Component.literal(name));   // unnamed: the variant's own name, which death messages show
        npc.setCustomNameVisible(true);
        npc.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 180.0F, 0.0F);
        npc.getPersistentData().putString(NPC, who);
        npc.getPersistentData().putString(FOR, player.getUUID().toString());
        npc.markManualSpawn();
        return npc;
    }

    /** Hana, at the cave's mouth; after the first talk she walks with the player (as one of the squad). */
    static void spawnHana(ServerPlayer player) {
        if (!tagged(player, "hana", 48).isEmpty()) return;
        BlockPos cave = World.get(player.getServer()).cave;
        BlockPos at = cave == null ? player.blockPosition().offset(0, 0, 3) : cave.offset(1, 0, 3);
        NarutoNpcEntity hana = character(player, NarutoNpcVariant.SHINOBI_WORKER, "hana", "Hana Kurogane", at);
        if (hana == null) return;
        hana.setInvulnerable(true);
        hana.setNoAi(true);
        player.serverLevel().addFreshEntity(hana);
    }

    private static void hanaFollows(ServerPlayer player) {
        for (NarutoNpcEntity hana : tagged(player, "hana", 64)) {
            hana.setNoAi(false);
            hana.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
        }
    }

    private static void moveToNightCamp(ServerPlayer player) {
        String place = "camp_" + data(player).getString("Here");
        BlockPos camp = StoryPlaces.pos(player, place);
        if (camp == null || (StoryPlaces.sameLevel(player, place) && camp.equals(player.blockPosition()))) return;
        List<NarutoNpcEntity> companions = tagged(player, "hana", 160);
        StoryPlaces.teleport(player, place);
        BlockPos seat = camp.east();
        for (NarutoNpcEntity hana : companions) {
            if (hana.level() != player.level() || hana.getShinobiOrder() != NarutoNpcEntity.ShinobiOrder.FOLLOW) continue;
            hana.getNavigation().stop();
            hana.moveTo(seat.getX() + 0.5D, seat.getY(), seat.getZ() + 0.5D, hana.getYRot(), 0);
        }
    }

    /** At the chapter's end Hana stays in the village (the next chapters take her up again). */
    static int fragments(ServerPlayer player) {
        int n = 0;
        for (String v : VILLAGES) if (flag(player, "frag_" + v)) n++;
        return n;
    }

    /** A crumpled note in the player's own hand (a written book: the text is a lang key, so each reads it in their language). */
    private static ItemStack note(String village) {
        ItemStack book = new ItemStack(net.minecraft.world.item.Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", Component.translatable("text.naruto_shinobi_nations.story.note.title").getString());
        tag.putString("author", "?");
        ListTag pages = new ListTag();
        pages.add(StringTag.valueOf(Component.Serializer.toJson(ModText.text("story.note." + village))));
        tag.put("pages", pages);
        tag.putBoolean("resolved", true);
        return book;
    }

    /** Someone hooded, far off, watching; gone in a few seconds or as soon as the player comes near. */
    private static void watcher(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        double a = player.getRandom().nextDouble() * Math.PI * 2;
        BlockPos at = World.surface(level, (int) (player.getX() + Math.cos(a) * 24), (int) (player.getZ() + Math.sin(a) * 24));
        NarutoNpcEntity watcher = character(player, NarutoNpcVariant.ANBU, "watcher", "???", at);
        if (watcher == null) return;
        watcher.setNoAi(true);
        watcher.setInvulnerable(true);
        watcher.getPersistentData().putLong("NsnStoryUntil", level.getGameTime() + 200);
        watcher.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, player.getEyePosition());
        level.addFreshEntity(watcher);
    }

    /** Raijin no Gō: a rogue below a genin, made as strong as this player can take (part 5). */
    private static void spawnRaijin(ServerPlayer player) {
        if (!raijin(player).isEmpty()) return;
        float yaw = player.getYRot() * ((float) Math.PI / 180F);
        BlockPos ahead = BlockPos.containing(player.getX() - Math.sin(yaw) * 7, player.getY(), player.getZ() + Math.cos(yaw) * 7);
        BlockPos at = player.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ahead);
        NarutoNpcEntity raijin = character(player, NarutoNpcVariant.ROGUE_NINJA, "raijin", "???", at);
        if (raijin == null) return;
        // the first fight is bare fists (user, 3 Dec: "hard in practice, no weapon, he hits harder, we fall again and
        // again"): he has well under the player's health
        double health = player.getMaxHealth() * 0.6D;
        raijin.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        raijin.getPersistentData().putDouble(StoryPower.HP, health);   // so a reload mid-fight keeps him at this level (StoryPower.reapply)
        raijin.getPersistentData().putDouble(StoryPower.ARMOR, raijin.getAttribute(Attributes.ARMOR).getBaseValue());
        raijin.getPersistentData().putBoolean("NsnStoryNoJutsu", true);   // no fire on the tutorial's grass
        raijin.setHealth((float) health);
        player.serverLevel().addFreshEntity(raijin);
        raijin.setTarget(player);
    }

    // ---------------------------------------------------------------- the fight

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void hurt(LivingDamageEvent event) {   // after armour: the health it really loses
        if (event.isCanceled()) return;
        StoryQuest.hurt(event);
        if (event.getEntity() instanceof ServerPlayer player && mode(player) == STORY && stage(player).equals("ch0_fight")) {
            Entity attacker = event.getSource().getEntity();
            if (attacker instanceof NarutoNpcEntity npc && "raijin".equals(npc.getPersistentData().getString(NPC))) {
                event.setAmount(Math.min(event.getAmount(), 1.0F));   // half a heart a blow: a lesson, not a wall
            } else if (attacker instanceof net.minecraft.world.entity.Mob) {   // a stray shinobi's jutsu or blow: not part of the duel
                event.setCanceled(true);
                return;
            }
            if (player.getHealth() - event.getAmount() <= 6.0F) {   // the tutorial fight cannot kill: Hana steps in
                event.setCanceled(true);
                player.setHealth(player.getMaxHealth());
                long now = player.serverLevel().getGameTime();
                if (now - data(player).getLong("HanaSaved") > 200) {
                    data(player).putLong("HanaSaved", now);
                    sceneOver(player, "ch0_hana_saves");
                }
            }
            return;
        }
        if (event.getEntity() instanceof NarutoNpcEntity npc && "raijin".equals(npc.getPersistentData().getString(NPC))
                && !npc.getPersistentData().getBoolean(DOOMED)) {
            if (event.getSource().getEntity() instanceof ServerPlayer) event.setAmount(event.getAmount() * 2.0F);   // bare fists count double on him
            else if (event.getSource().getEntity() != null) {   // a passing shinobi does not steal the player's fight
                event.setCanceled(true);
                return;
            }
            float floor = npc.getMaxHealth() * 0.3F;
            if (npc.getHealth() - event.getAmount() > floor) return;
            event.setAmount(Math.max(0.0F, npc.getHealth() - floor));
            if (npc.getPersistentData().getBoolean(DOWN)) return;
            if (npc.getServer().getPlayerList().getPlayer(UUID.fromString(npc.getPersistentData().getString(FOR))) == null) return;   // only falls with his player here
            npc.getPersistentData().putBoolean(DOWN, true);
            npc.setTarget(null);
            npc.setNoAi(true);
            ServerPlayer player = npc.getServer().getPlayerList().getPlayer(UUID.fromString(npc.getPersistentData().getString(FOR)));
            if (player != null) {
                data(player).putString("Stage", "ch0_down");
                play(player, "ch0_raijin_down");
            }
        }
    }

    /**
     * Raijin fights his player and nobody else (user, 3 Dec: "in the middle of the fight he left me and went to other
     * NPCs"): he never turns to another target, and no one else takes him as theirs, until he is down.
     */
    @SubscribeEvent
    public static void target(net.minecraftforge.event.entity.living.LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide) return;
        NarutoNpcEntity raijin = fighting(event.getEntity());
        if (raijin != null) {
            ServerPlayer player = raijin.getServer().getPlayerList().getPlayer(UUID.fromString(raijin.getPersistentData().getString(FOR)));
            if (player != null && event.getNewTarget() != player) event.setNewTarget(player);
        } else if (fighting(event.getNewTarget()) != null && !(event.getEntity() instanceof ServerPlayer)) {
            event.setCanceled(true);
        } else if (event.getNewTarget() instanceof ServerPlayer player && duel(player) && event.getEntity() instanceof net.minecraft.world.entity.Mob) {
            event.setCanceled(true);   // nobody else joins in on the player while the duel is on (user, 3 Dec: "NPCs come and barge in")
        } else if (event.getNewTarget() != null && calm(event.getEntity()) && !provoked(event.getEntity(), event.getNewTarget())) {
            event.setCanceled(true);   // near a story player the wild shinobi keep the peace
        }
    }

    /**
     * A wild shinobi (not the story's own, not anyone's army) within 128 blocks of a player in story mode (user, 3 Dec: 128, so a chunk loading in brings no fight): it starts no fights,
     * with the player or with other shinobi (user, 3 Dec: "while the story is on NPCs must not barge in or fight each other").
     */
    static boolean calm(Entity entity) {
        if (!(entity instanceof NarutoNpcEntity npc) || npc.getServer() == null || npc.getCommanderUuid() != null) return false;
        CompoundTag tag = npc.getPersistentData();
        if (!tag.getString(NPC).isEmpty() || tag.contains(StoryQuest.HIT) || tag.contains(StoryRomance.FOE)
                || tag.contains("NarutoMissionId") || tag.contains("NsnArmorTrial")) return false;   // sent by a mission or a duel: they do fight
        for (net.minecraft.world.entity.player.Player p : npc.level().players()) {
            if (p instanceof ServerPlayer player && mode(player) == STORY && player.distanceToSqr(npc) < 128 * 128) return true;
        }
        return false;
    }

    /** The player struck it first: it may answer that player (and only that one). */
    private static boolean provoked(Entity npc, Entity target) {
        return target instanceof ServerPlayer && npc instanceof net.minecraft.world.entity.LivingEntity living && living.getLastHurtByMob() == target;
    }

    /** The opening duel with Raijin is on for this player. */
    static boolean duel(ServerPlayer player) {
        return mode(player) == STORY && stage(player).equals("ch0_fight");
    }

    /** Every 10 ticks of the duel: any other shinobi near drops what it is doing and walks off, so the ring stays the two of them. */
    private static void clearRing(ServerPlayer player) {
        for (NarutoNpcEntity npc : player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(28),
                n -> n.isAlive() && n.getPersistentData().getString(NPC).isEmpty() && !n.isOwnedBy(player))) {
            if (npc.getTarget() != null) npc.setTarget(null);
            net.minecraft.world.phys.Vec3 away = npc.position().subtract(player.position()).multiply(1, 0, 1);
            if (away.lengthSqr() < 1.0E-4D) away = new net.minecraft.world.phys.Vec3(1, 0, 0);
            away = npc.position().add(away.normalize().scale(36));
            npc.getNavigation().moveTo(away.x, npc.getY(), away.z, 1.2D);
        }
    }

    /** Raijin while his fight is on (not yet down), else null. */
    private static NarutoNpcEntity fighting(Entity entity) {
        return entity instanceof NarutoNpcEntity npc && "raijin".equals(npc.getPersistentData().getString(NPC))
                && !npc.getPersistentData().getBoolean(DOWN) && !npc.getPersistentData().getBoolean(DOOMED)
                && !npc.getPersistentData().getString(FOR).isEmpty() ? npc : null;
    }

    /** A scene that interrupts and then hands back to the scene that was pending. */
    private static void sceneOver(ServerPlayer player, String id) {
        StoryScenes.Scene scene = StoryScenes.get(id);
        if (scene != null) send(player, scene);
    }

    // ---------------------------------------------------------------- where the player goes

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        player.getPersistentData().putBoolean(VillageBoundaryManager.GUEST, mode(player) == STORY);   // a guest of the villages while the story runs
        if (mode(player) != STORY) return;
        if (player.tickCount > 60 && data(player).getBoolean("Reopen")) {
            data(player).remove("Reopen");
            armband(player);
        }
        pendingHint(player);
        resumeLeafWatch(player);
        StoryQuest.tick(player);
        if (duel(player)) clearRing(player);
        for (NarutoNpcEntity npc : player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(128),
                n -> n.getTarget() != null && calm(n) && !provoked(n, n.getTarget()))) npc.setTarget(null);   // a fight begun before the peace stops
        if (!ambient(player).equals(data(player).getString("BgmSent"))) music(player);   // the situation changed: so does the music
        if (player.tickCount % 20 == 0) StoryRomance.tick(player);
        if (player.tickCount % 20 == 10) StorySide.tick(player);
        if (player.tickCount % 20 == 10) StoryTale.tick(player);
        StoryTrack.tick(player);
        if (!ShinobiDimensions.isShinobiWorld(player.level())) return;
        CompoundTag data = data(player);
        for (NarutoNpcEntity watcher : tagged(player, "watcher", 64)) {   // the hooded one does not let itself be reached
            if (player.serverLevel().getGameTime() > watcher.getPersistentData().getLong("NsnStoryUntil") || watcher.distanceTo(player) < 9) watcher.discard();
        }
        if (!data.getString("Scene").isEmpty()) return;   // a scene is waiting for an answer first
        World w = World.get(player.getServer());
        String stage = data.getString("Stage");
        switch (stage) {
            case "ch0_hana" -> {   // the first talk is with her: she is always there
                if (player.tickCount % 100 == 0 && w.cave != null && horizontal(player, w.cave) < 32) spawnHana(player);
            }
            case "ch0_exit" -> {
                if (w.cave != null && horizontal(player, w.cave) > 9) play(player, "ch0_ambush");
            }
            case "ch0_fight" -> {
                if (player.tickCount % 100 == 0 && raijin(player).isEmpty()) spawnRaijin(player);   // he never just wanders off
            }
            case "ch1_road" -> {
                if (w.crossroads != null && horizontal(player, w.crossroads) < 6) play(player, "ch1_crossroads");
            }
            case "ch1_travel" -> {
                ShinobiMapZones.Zone zone = zone(ShinobiVillage.fromKey(data.getString("Target")));
                if (zone != null && zone.contains(player.blockPosition())) {
                    arrive(player, data.getString("Target"));
                }
            }
            case "ch1_done", "ch2" -> {   // (ch1_done: a story begun before chapter 2 existed)
                if (stage.equals("ch1_done")) run(player, "stage:ch2");
                for (String v : VILLAGES) {
                    ShinobiMapZones.Zone zone = zone(ShinobiVillage.fromKey(v));
                    BlockPos frag = w.fragments.get(v);
                    if (!flag(player, "kage_" + v) && zone.contains(player.blockPosition())) {
                        arrive(player, v);
                        return;
                    }
                    if (flag(player, "kage_" + v) && !flag(player, "frag_" + v) && frag != null && horizontal(player, frag) < 30) {
                        if (v.equals("leaf")) StoryPlaces.pos(player, "leaf_grave");
                        if (!flag(player, "wit_done_" + v)) {   // the light's witness waits there first, and the light pushes back
                            String goal = data.getString(StoryQuest.GOAL);
                            boolean escort = goal.startsWith("escort|wit_" + v + "|");
                            boolean away = v.equals("leaf") && flag(player, "wit_away_leaf");
                            if (!away && tagged(player, "wit_" + v, escort ? 160 : 40).isEmpty()) {
                                spawnWitness(player, v);
                                if (escort) StoryQuest.run(player, "follow", "wit_" + v);   // the escorted witness was lost: back at your side
                            }
                            if (!goal.isEmpty()) {   // one errand at a time: another village's task is still open
                                if (!goal.contains("wit_" + v) && horizontal(player, frag) < 7 && player.tickCount % 100 == 0) {
                                    player.displayClientMessage(ModText.text("story.goal.busy").withStyle(ChatFormatting.GRAY), true);
                                }
                            } else if ((!flag(player, "wit_met_" + v)
                                    || player.serverLevel().getGameTime() - data.getLong("WitAsked") > 600)   // an errand left undone is asked again
                                    && horizontal(player, frag) < 7) {
                                data.putLong("WitAsked", player.serverLevel().getGameTime());
                                data.putString("Here", v);
                                play(player, "wit_" + v);
                                return;
                            }
                        } else if (horizontal(player, frag) < 4.5) {
                            data.putString("Here", v);
                            play(player, "frag_" + v);
                            return;
                        }
                    }
                }
            }
            case "ch2_done" -> play(player, "ch3_begin");   // a story that ended at chapter 2's old end goes on
            case "ch4_done" -> {   // a story saved at chapter 4's old end ("to be continued") goes on to chapter 5
                if (data.getString(StoryQuest.GOAL).isEmpty() && data.getString("Scene").isEmpty()) {
                    StoryQuest.run(player, "goal", "nextnight|ch5_night");
                    data.putString("Objective", "ch5_night");
                }
            }
            default -> {
            }
        }
    }

    /** A talk closed with ESC halts every goal: after 20 s, and then every 20 s, say how to open it again. */
    private static void pendingHint(ServerPlayer player) {
        CompoundTag d = data(player);
        if (d.getString("Scene").isEmpty()) {
            d.remove("PendingTicks");
            return;
        }
        int t = d.getInt("PendingTicks") + 1;
        d.putInt("PendingTicks", t);
        if (t % 400 == 0) player.displayClientMessage(ModText.text("story.pending_hint").withStyle(ChatFormatting.YELLOW), true);
    }

    /** Who waits at each light (HIKAYE_TAM_METIN.md, chapter 2). */
    private static final java.util.Map<String, String> WITNESS = java.util.Map.of("leaf", "LEAF_GENIN", "sand", "MATSURI",
            "mist", "FUGUKI_SUIKAZAN", "cloud", "DODAI", "stone", "ROSHI");

    /** Inside a village whose Kage he hasn't met: a lower ninja meets him at the gate and the guides walk him in (lead goals). */
    private static void arrive(ServerPlayer player, String v) {
        data(player).putString("Here", v);
        if (data(player).getString(StoryQuest.GOAL).startsWith("wait|")) run(player, "nogoal");   // a road scene not yet met stays on the road
        if (!flag(player, v + "_guided")) play(player, v.equals("leaf") ? "leaf_hinata" : v + "_guide");
        else if (!data(player).getString(StoryQuest.GOAL).startsWith("lead|")) play(player, "kage_" + v);
    }

    private static void spawnWitness(ServerPlayer player, String v) {
        StoryQuest.run(player, "npc", "wit_" + v + "|" + WITNESS.get(v) + "|" + v + "_wit|who.wit_" + v + "|still|");
    }

    private static void resumeLeafWatch(ServerPlayer player) {
        if (flag(player, "kage_leaf") && !flag(player, "frag_leaf") && ShinobiDimensions.isShinobiWorld(player.level())) {
            for (NarutoNpcEntity witness : tagged(player, "wit_leaf", 40)) {
                if (witness.getVariant() == NarutoNpcVariant.LEAF_GENIN) continue;
                Component name = witness.getCustomName();
                boolean visible = witness.isCustomNameVisible();
                witness.setVariant(NarutoNpcVariant.LEAF_GENIN);
                witness.setCustomName(name);
                witness.setCustomNameVisible(visible);
            }
        }
        if (!flag(player, "wit_met_leaf") || flag(player, "wit_done_leaf")) return;
        CompoundTag data = data(player);
        String goal = data.getString(StoryQuest.GOAL);
        // A saved watch or active fight can predate the keeper's departure and the morning scene.
        boolean oldFight = goal.equals("clear|robber|wit_leaf_done");
        if (oldFight) data.putString(StoryQuest.GOAL, "clear|robber|wit_leaf_wait");
        if (!flag(player, "wit_away_leaf") && (oldFight || goal.equals("night|wit_leaf_night|leaf_grave|24")
                || data.getString("Scene").equals("wit_leaf_night"))) {
            run(player, "flag:wit_away_leaf");
        }
        if (flag(player, "wit_away_leaf")) tagged(player, "wit_leaf", 40).forEach(Entity::discard);
    }

    private static double horizontal(ServerPlayer player, BlockPos pos) {
        double dx = player.getX() - pos.getX() - 0.5D, dz = player.getZ() - pos.getZ() - 0.5D;
        return Math.sqrt(dx * dx + dz * dz);
    }

    // ---------------------------------------------------------------- the story's music

    /** What plays now: the cave's drone, the fight's drums, the roads' flute, or nothing. */
    static String ambient(ServerPlayer player) {
        if (mode(player) != STORY) return "";
        String bgm = data(player).getString("Bgm");
        if (!bgm.isEmpty()) return bgm.equals("none") ? "" : bgm;
        String stage = stage(player);
        if (stage.equals("ch0_fight") || stage.equals("ch0_down")) return "tension";
        if (stage.startsWith("ch0")) return "cave";
        // the moment's music (user, 3 Dec: "background music by the situation all through the story"): a fight's drums
        // while blows are traded and ten seconds after, the village's calm inside one, else the chapter's own
        boolean fight = foe(player.getLastHurtByMob()) && player.tickCount - player.getLastHurtByMobTimestamp() < 200
                || foe(player.getLastHurtMob()) && player.tickCount - player.getLastHurtMobTimestamp() < 200;
        if (fight) return "war";
        if (org.narutoshinobinations.mod.VillageBoundaryManager.villageAt(player.serverLevel(), player.blockPosition()) != null) return "home";
        if (stage.equals(StoryPanel.INTERLUDE)) return "memory";
        if (stage.startsWith("ch3")) return "stealth";
        if (stage.startsWith("ch1") || stage.equals("ch2") || stage.startsWith("ch4")) return "explore";
        return player.serverLevel().isNight() ? "memory" : "explore";   // later chapters: the roads by day, old memories by night
    }

    /** Worth a fight's music: a shinobi or a monster, not a cow. */
    private static boolean foe(net.minecraft.world.entity.LivingEntity mob) {
        return mob instanceof NarutoNpcEntity || mob instanceof net.minecraft.world.entity.monster.Enemy || mob instanceof Player;
    }

    static void music(ServerPlayer player) {
        data(player).putString("BgmSent", ambient(player));
        StoryNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MusicPacket(ambient(player), data(player).getString("Mood")));
    }

    // ---------------------------------------------------------------- the seal on the arm, for everyone who sees the player

    static int face(ServerPlayer player) {
        if (mode(player) != STORY) return 0;
        return data(player).contains("Face") ? data(player).getInt("Face") : 1;
    }

    static void seal(ServerPlayer player) {
        StoryNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new SealPacket(player.getId(), face(player)));
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && mode(target) == STORY && event.getEntity() instanceof ServerPlayer watcher) {
            StoryNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> watcher), new SealPacket(target.getId(), face(target)));
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        seal(player);
        keepsakes(player);
        String memory = data(player).getString("YankiAt");   // fell inside a memory: wake in it again, as strong as then
        if (mode(player) != STORY || memory.isEmpty()) return;
        boolean light = memory.startsWith("y_mem_");
        if (light && !data(player).getBoolean("MemVisit")) data(player).remove("YankiAt");   // that light's memory is long over
        else StoryPlaces.teleport(player, memory);
        if (!light) StoryQuest.run(player, "yanki", "on");
    }

    // ---------------------------------------------------------------- events

    /** What the story cannot be found again without: the armband (it reopens a talk) and, once given, the map. */
    private static void keepsakes(ServerPlayer player) {
        CompoundTag data = data(player);
        if (!data.getString("Ended").isEmpty()) return;
        if (data.getBoolean("ArmbandGiven") && !player.getInventory().contains(new ItemStack(StoryMod.SEALED_ARMBAND.get()))) {
            give(player, new ItemStack(StoryMod.SEALED_ARMBAND.get()));
        }
        if (mode(player) == STORY && StoryPanel.chapter(stage(player)) >= 1) run(player, "give_map");
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = data(player);
        if (mode(player) == ASKED_NOT && !data.getBoolean("ArmbandGiven")) {
            data.putBoolean("ArmbandGiven", true);
            give(player, new ItemStack(StoryMod.SEALED_ARMBAND.get()));
            player.sendSystemMessage(ModText.text("story.armband_received").withStyle(ChatFormatting.RED));
        } else keepsakes(player);
        if (StoryScenes.get(data.getString("Scene")) == null) data.putString("Scene", "");   // a scene this version no longer has must not hold every goal
        if (!data.getString("Scene").isEmpty()) data.putBoolean("Reopen", true);   // a talk left open (ESC, logout) comes back once the world is up
        music(player);
        seal(player);
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            music(player);
            seal(player);
        }
    }

    /** A scene waiting to be read: nothing strikes the reader, and the reader strikes no one (a pause in the fight). */
    @SubscribeEvent
    public static void truce(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        var source = event.getSource();
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;   // the void, /kill
        if (event.getEntity() instanceof ServerPlayer player && reading(player)) {   // nothing harms the reader: no blow, no fire
            event.setCanceled(true);
        } else if (source.getEntity() instanceof ServerPlayer player && reading(player)) {
            event.setCanceled(true);
            if (player.tickCount % 20 < 5) player.displayClientMessage(ModText.text("story.truce").withStyle(ChatFormatting.GRAY), true);
        } else if (readingCommander(source.getEntity()) || readingCommander(event.getEntity())) {
            event.setCanceled(true);   // the reader's own army pauses too, both ways
        } else if (calm(source.getEntity()) && !provoked(source.getEntity(), event.getEntity())) {
            event.setCanceled(true);   // a wild shinobi's blow or jutsu blast (it may have aimed before the peace) lands on no one
        }
    }

    private static boolean readingCommander(net.minecraft.world.entity.Entity entity) {
        if (!(entity instanceof NarutoNpcEntity npc) || npc.getCommanderUuid() == null || npc.getServer() == null) return false;
        ServerPlayer commander = npc.getServer().getPlayerList().getPlayer(npc.getCommanderUuid());
        return commander != null && reading(commander);
    }

    static boolean reading(ServerPlayer player) {
        return mode(player) == STORY && !data(player).getString("Scene").isEmpty();
    }

    /** Yankı is a memory: nothing lives in it but the story's own people. */
    @SubscribeEvent
    public static void noStrangers(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof NarutoNpcEntity npc) StoryPower.reapply(npc);   // a reload brought back the variant's stats
        if (StoryPlaces.isYanki(event.getLevel()) && event.getEntity() instanceof net.minecraft.world.entity.Mob
                && !(event.getEntity() instanceof NarutoNpcEntity)) event.setCanceled(true);
    }

    /** A right-click on a block the story asked the player to touch. */
    @SubscribeEvent
    public static void touch(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player && mode(player) == STORY
                && StoryQuest.touch(player, event.getPos())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** A story character talks: the pending scene, Hana's first talk, or a word on the way. */
    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || event.getEntity().isShiftKeyDown()) return;
        if (!(event.getTarget() instanceof NarutoNpcEntity npc) || npc.getPersistentData().getString(NPC).isEmpty()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.getUUID().toString().equals(npc.getPersistentData().getString(FOR))) return;
        if (!data(player).getString("Scene").isEmpty()) {
            armband(player);
        } else if (!npc.getPersistentData().getString(StoryQuest.TALK).isEmpty()) {
            play(player, npc.getPersistentData().getString(StoryQuest.TALK));
        } else if ("hana".equals(npc.getPersistentData().getString(NPC)) && stage(player).equals("ch0_hana")) {
            play(player, "ch0_hana");
        } else {
            armband(player);
        }
    }

    // ---------------------------------------------------------------- the world: cave, crossroads

    static final class World extends SavedData {
        private static final String NAME = "naruto_shinobi_nations_story";
        BlockPos cave, crossroads;
        boolean spawnsPaused;
        /** From chapter 5 on (HIKAYE_BOLUM5_6_PLAN.md): a unique character killed in this world never comes back. */
        boolean permadeath;
        /** Heroines the player struck down when they turned from him (StoryRomance): never back. Variant keys. */
        final java.util.Set<String> slain = new java.util.HashSet<>();
        BlockPos camp;
        final java.util.Map<String, BlockPos> fragments = new java.util.HashMap<>();
        /** Story places by name (StoryPlaces), and the names of the ones already built. */
        final java.util.Map<String, BlockPos> spots = new java.util.HashMap<>();
        final java.util.Set<String> places = new java.util.HashSet<>();
        /** Rows of each Yankı clearing already levelled; not saved: a restart levels that one again, to the same height. */
        final java.util.Map<Integer, Integer> levelled = new java.util.HashMap<>();

        /** The Seven Shadows' camp: an old mine camp north of the cave, built the first time it is needed. */
        BlockPos camp(ServerLevel level) {
            if (camp != null) return camp;
            BlockPos spot = clearing(level, cave.getX(), cave.getZ() - 260, 40, null);
            if (spot == null) spot = surface(level, cave.getX(), cave.getZ() - 60);   // nowhere ideal: near the cave, on its dry land
            buildCamp(level, spot);
            camp = spot;
            setDirty();
            return camp;
        }

        /** The flat clearing nearest to a point, in rings outward (not within 45 blocks of "apart"); null when there is none. */
        static BlockPos clearing(ServerLevel level, int cx, int cz, int rings, BlockPos apart) {
            for (int r = 0; r < rings; r++) {
                for (int i = 0; i < Math.max(1, r * 6); i++) {
                    double a = Math.PI * 2 * i / Math.max(1, r * 6);
                    int x = cx + (int) (Math.cos(a) * r * 16), z = cz + (int) (Math.sin(a) * r * 16);
                    if (apart != null && Math.hypot(x - apart.getX(), z - apart.getZ()) < 45) continue;
                    if (campFits(level, x, z)) return surface(level, x, z);
                }
            }
            return null;
        }

        /** A camp needs a dry, nearly flat clearing about thirty blocks across, away from villages and water. */
        private static boolean campFits(ServerLevel level, int x, int z) {
            BlockPos center = surface(level, x, z);
            if (center.getY() <= level.getSeaLevel() + 1) return false;
            for (int dx = -14; dx <= 14; dx += 7) {
                for (int dz = -14; dz <= 14; dz += 7) {
                    BlockPos p = surface(level, x + dx, z + dz);
                    if (Math.abs(p.getY() - center.getY()) > 2 || ShinobiMapZones.at(p) != null) return false;
                    if (!level.getFluidState(p).isEmpty() || !level.getFluidState(p.below()).isEmpty()) return false;
                    if (level.getBlockState(p.below()).is(Blocks.ICE) || level.getBlockState(p.below()).getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) return false;
                }
            }
            return true;
        }

        /** The camp on trodden earth levelled to c, so the tents stand straight and no tall grass hides them. */
        private static void buildCamp(ServerLevel level, BlockPos c) {
            BlockState air = Blocks.AIR.defaultBlockState();
            for (int dx = -13; dx <= 13; dx++) for (int dz = -12; dz <= 12; dz++) {
                for (int dy = 0; dy <= 12; dy++) if (!level.getBlockState(c.offset(dx, dy, dz)).isAir()) level.setBlock(c.offset(dx, dy, dz), air, 2);
                level.setBlock(c.offset(dx, -1, dz), (level.random.nextInt(4) == 0 ? Blocks.GRAVEL : Blocks.COARSE_DIRT).defaultBlockState(), 2);
                for (int dy = 2; dy <= 8 && level.getBlockState(c.offset(dx, -dy, dz)).canBeReplaced(); dy++) level.setBlock(c.offset(dx, -dy, dz), Blocks.DIRT.defaultBlockState(), 2);
            }
            for (int[] t : new int[][]{{-9, -8}, {9, -8}, {-9, 4}, {9, 4}, {0, -8}}) {   // tents of grey wool open to the south, the middle one the leaders'
                for (int dx = -3; dx <= 3; dx++) for (int dz = -2; dz <= 2; dz++) {
                    int h = 3 - Math.abs(dx);
                    for (int dy = dz == -2 ? 0 : h; dy <= h; dy++) level.setBlock(c.offset(t[0] + dx, dy, t[1] + dz), Blocks.GRAY_WOOL.defaultBlockState(), 2);
                }
            }
            level.setBlock(c.offset(0, 0, -9), Blocks.CARTOGRAPHY_TABLE.defaultBlockState(), 2);   // the map of the five lights
            for (int x : new int[]{0, -9, 9}) {   // dead fires
                level.setBlock(c.offset(x, 0, x == 0 ? 0 : -3), Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false), 2);
            }
            for (int dx = -13; dx <= 13; dx++) {   // the mine's old track, pieces of it gone
                if (Math.floorMod(dx, 6) != 0) level.setBlock(c.offset(dx, 0, 9), Blocks.RAIL.defaultBlockState().setValue(
                        net.minecraft.world.level.block.RailBlock.SHAPE, net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST), 2);
            }
            level.setBlock(c.offset(12, 0, -2), Blocks.CHEST.defaultBlockState(), 2);
            for (int dy = 0; dy <= 1; dy++) level.setBlock(c.offset(-12, dy, 11), Blocks.IRON_ORE.defaultBlockState(), 2);
            level.setBlock(c.offset(-11, 0, 11), Blocks.IRON_ORE.defaultBlockState(), 2);
        }

        /** Where each village's piece lies: outside its walls, toward the place its Kage names. */
        private static final java.util.Map<String, int[]> FRAGMENT_AT = java.util.Map.of(
                "leaf", new int[]{765, -1230}, "sand", new int[]{-978, -712}, "mist", new int[]{1993, -757},
                "cloud", new int[]{2038, -2315}, "stone", new int[]{-26, -1701});

        /** The piece's shrine near a village, built the first time a Kage marks it: a mossy pillar under a pale lantern. */
        BlockPos fragment(ServerLevel level, String village) {
            if (level == null || !FRAGMENT_AT.containsKey(village)) return null;
            BlockPos known = fragments.get(village);
            if (known != null) return known;
            int[] base = FRAGMENT_AT.get(village);
            BlockPos spot = null;
            for (int r = 0; r < 10 && spot == null; r++) {
                for (int i = 0; i < Math.max(1, r * 6) && spot == null; i++) {
                    double a = Math.PI * 2 * i / Math.max(1, r * 6);
                    BlockPos top = surface(level, base[0] + (int) (Math.cos(a) * r * 6), base[1] + (int) (Math.sin(a) * r * 6));
                    if (ShinobiMapZones.at(top) == null && level.getFluidState(top).isEmpty() && level.getFluidState(top.below()).isEmpty()) spot = top;
                }
            }
            if (spot == null) spot = surface(level, base[0], base[1]);
            level.setBlock(spot, Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(spot.above(), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(spot.above(2), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(spot.above(3), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) level.setBlock(spot.offset(d[0], -1, d[1]), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
            fragments.put(village, spot);
            setDirty();
            return spot;
        }

        static World get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(World::load, World::new, NAME);
        }

        /** The Silent Cave, built the first time anyone begins the story: a stone mound in the wild near the map's arrival point. */
        BlockPos cave(ServerLevel level) {
            if (cave != null && cave.getY() > level.getMinBuildHeight() + 2) return cave;
            BlockPos spot = null;
            for (int r = 0; r < 24 && spot == null; r++) {
                for (int i = 0; i < Math.max(1, r * 6) && spot == null; i++) {
                    double a = Math.PI * 2 * i / Math.max(1, r * 6);
                    int x = 560 + (int) (Math.cos(a) * r * 14), z = -1720 + (int) (Math.sin(a) * r * 14);
                    if (fits(level, x, z)) spot = surface(level, x, z);
                }
            }
            if (spot == null) spot = surface(level, 560, -1720);
            build(level, spot);
            cave = spot;
            BlockPos road = surface(level, spot.getX(), spot.getZ() + 48);
            buildCrossroads(level, road);
            crossroads = road;
            setDirty();
            return cave;
        }

        /** The ground's top there; the chunk is loaded first (an unloaded one reports the bottom of the world). */
        static BlockPos surface(ServerLevel level, int x, int z) {
            level.getChunk(x >> 4, z >> 4);
            return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        }

        /** Dry, fairly flat, outside every village and hideout, with a dry way south to the crossroads. */
        private static boolean fits(ServerLevel level, int x, int z) {
            BlockPos top = surface(level, x, z);
            if (top.getY() <= level.getSeaLevel() + 1 || ShinobiMapZones.at(top) != null || ShinobiMapZones.at(top.offset(0, 0, 60)) != null) return false;
            for (int[] d : new int[][]{{0, 0}, {6, 0}, {-6, 0}, {0, 6}, {0, -6}, {0, 12}, {0, 48}}) {
                BlockPos p = surface(level, x + d[0], z + d[1]);
                if (Math.abs(p.getY() - top.getY()) > 3 && d[1] < 48) return false;
                if (!level.getFluidState(p).isEmpty() || !level.getFluidState(p.below()).isEmpty()) return false;
            }
            return true;
        }

        private static void build(ServerLevel level, BlockPos c) {
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    for (int dy = -1; dy <= 6; dy++) {
                        double d = Math.sqrt(dx * dx + dy * 1.25 * dy * 1.25 + dz * dz);
                        BlockPos at = c.offset(dx, dy, dz);
                        if (dy == -1 && d <= 5.5) {
                            level.setBlock(at, Blocks.STONE.defaultBlockState(), 2);
                        } else if (dy >= 0 && d <= 5.5) {
                            int h = Math.floorMod(dx * 31 + dy * 17 + dz * 7, 5);
                            BlockState shell = h == 0 ? Blocks.COBBLESTONE.defaultBlockState() : h == 1 ? Blocks.STONE.defaultBlockState()
                                    : Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                            level.setBlock(at, d > 4.4 ? shell : Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
            for (int dz = 3; dz <= 7; dz++) {   // the mouth, to the south
                for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy <= 2; dy++) level.setBlock(c.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
            }
            level.setBlock(c.offset(-3, 0, -2), Blocks.LANTERN.defaultBlockState(), 2);
            level.setBlock(c.offset(3, 0, -1), Blocks.LANTERN.defaultBlockState(), 2);
            level.setBlock(c.offset(-2, 0, -3), Blocks.COBWEB.defaultBlockState(), 2);
            level.setBlock(c.offset(0, 0, -4), Blocks.MOSS_CARPET.defaultBlockState(), 2);
            level.setBlock(c.offset(1, 0, -4), Blocks.MOSS_CARPET.defaultBlockState(), 2);
        }

        private static void buildCrossroads(ServerLevel level, BlockPos c) {
            level.setBlock(c.below(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(c, Blocks.STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(c.above(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(c.above(2), Blocks.STONE_BRICK_WALL.defaultBlockState(), 2);
            level.setBlock(c.above(3), Blocks.LANTERN.defaultBlockState(), 2);
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) level.setBlock(c.offset(d[0], -1, d[1]), Blocks.COBBLESTONE.defaultBlockState(), 2);
        }

        static World load(CompoundTag tag) {
            World w = new World();
            if (tag.contains("Cave")) w.cave = BlockPos.of(tag.getLong("Cave"));
            if (tag.contains("Crossroads")) w.crossroads = BlockPos.of(tag.getLong("Crossroads"));
            w.spawnsPaused = tag.getBoolean("SpawnsPaused");
            w.permadeath = tag.getBoolean("Permadeath");
            for (Tag t : tag.getList("Slain", Tag.TAG_STRING)) w.slain.add(t.getAsString());
            if (tag.contains("CampV2")) w.camp = BlockPos.of(tag.getLong("CampV2"));
            CompoundTag spots = tag.getCompound("Spots");
            for (String k : spots.getAllKeys()) w.spots.put(k, BlockPos.of(spots.getLong(k)));
            for (Tag t : tag.getList("Built", Tag.TAG_STRING)) w.places.add(t.getAsString());
            CompoundTag frags = tag.getCompound("Fragments");
            for (String v : frags.getAllKeys()) w.fragments.put(v, BlockPos.of(frags.getLong(v)));
            return w;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (cave != null) tag.putLong("Cave", cave.asLong());
            if (crossroads != null) tag.putLong("Crossroads", crossroads.asLong());
            tag.putBoolean("SpawnsPaused", spawnsPaused);
            tag.putBoolean("Permadeath", permadeath);
            ListTag slainTag = new ListTag();
            slain.forEach(n -> slainTag.add(StringTag.valueOf(n)));
            tag.put("Slain", slainTag);
            if (camp != null) tag.putLong("CampV2", camp.asLong());
            CompoundTag spotTag = new CompoundTag();
            spots.forEach((k, p) -> spotTag.putLong(k, p.asLong()));
            tag.put("Spots", spotTag);
            ListTag built = new ListTag();
            places.forEach(n -> built.add(StringTag.valueOf(n)));
            tag.put("Built", built);
            CompoundTag frags = new CompoundTag();
            fragments.forEach((v, p) -> frags.putLong(v, p.asLong()));
            tag.put("Fragments", frags);
            return tag;
        }
    }

    // ---------------------------------------------------------------- the armband

    public static class SealedArmbandItem extends Item {
        public SealedArmbandItem(Properties properties) {
            super(properties.stacksTo(1).rarity(Rarity.RARE));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer server) armband(server);
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("story.tooltip").withStyle(ChatFormatting.DARK_RED));
        }
    }

    // ---------------------------------------------------------------- Hana's map

    /** The quest the journal follows: "" the main story, a heroine's id, "side_<id>" or "tale_<id>" (StoryTrack). */
    static final String TRACK_ROM = "TrackRom";

    /** Where the followed quest leads when it is not the main story, else null (the map's second mark). */
    static BlockPos romTarget(ServerPlayer player) {
        String key = StoryTrack.key(player);
        StoryTrack.TrackPacket way = key.isEmpty() || key.equals("main") ? null : StoryTrack.packet(player, key);
        return way == null || way.place() == StoryTrack.NOWHERE ? null : way.at();
    }

    /** The marks the story has for this player now: "kind|x|z" (cave, cross, village, kage, frag, done, heart). */
    static List<String> marks(ServerPlayer player) {
        World w = World.get(player.getServer());
        String stage = stage(player);
        List<String> out = new ArrayList<>();
        if (w.cave != null) out.add("cave|" + w.cave.getX() + "|" + w.cave.getZ());
        if (w.crossroads != null) out.add("cross|" + w.crossroads.getX() + "|" + w.crossroads.getZ());
        if (stage.equals("ch1_travel")) {
            ShinobiMapZones.Zone zone = zone(ShinobiVillage.fromKey(data(player).getString("Target")));
            if (zone != null) out.add("village|" + zone.horizontalCenter().getX() + "|" + zone.horizontalCenter().getZ());
        }
        BlockPos goal = StoryQuest.target(player);
        if (goal != null && ShinobiDimensions.isShinobiWorld(player.level())) out.add("goal|" + goal.getX() + "|" + goal.getZ());
        BlockPos her = romTarget(player);
        if (her != null) out.add("heart|" + her.getX() + "|" + her.getZ());
        if (stage.startsWith("ch2") || stage.equals("ch1_done")) {
            for (String v : VILLAGES) {
                BlockPos center = zone(ShinobiVillage.fromKey(v)).horizontalCenter(), frag = w.fragments.get(v);
                if (!flag(player, "kage_" + v)) out.add("kage|" + center.getX() + "|" + center.getZ());
                else if (frag != null) out.add((flag(player, "frag_" + v) ? "done|" : "frag|") + frag.getX() + "|" + frag.getZ());
            }
        }
        return out;
    }

    public static class StoryMapItem extends Item {
        public StoryMapItem(Properties properties) {
            super(properties.stacksTo(1).rarity(Rarity.UNCOMMON));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer server) {
                StoryNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> server), new MapPacket(marks(server),
                        server.getBlockX(), server.getBlockZ(), ShinobiDimensions.isShinobiWorld(server.level())));
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("story.map.tooltip").withStyle(ChatFormatting.GRAY));
        }
    }

    public record MapPacket(List<String> marks, int x, int z, boolean here) {
        public static void encode(MapPacket p, FriendlyByteBuf b) {
            b.writeCollection(p.marks, (buf, s) -> buf.writeUtf(s, 64));
            b.writeVarInt(p.x);
            b.writeVarInt(p.z);
            b.writeBoolean(p.here);
        }

        public static MapPacket decode(FriendlyByteBuf b) {
            return new MapPacket(b.readList(buf -> buf.readUtf(64)), b.readVarInt(), b.readVarInt(), b.readBoolean());
        }

        public static void handle(MapPacket p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> ClientHandler.map(p));
            c.get().setPacketHandled(true);
        }
    }

    // ---------------------------------------------------------------- packets

    public record ScenePacket(String id, String mode, String music, List<String> whos, List<String> lines, List<Boolean> cuts,
                              List<String> choiceIds, List<String> choiceTexts, List<Boolean> remember, int timer, String defaultChoice) {
        public static void encode(ScenePacket p, FriendlyByteBuf b) {
            b.writeUtf(p.id, 64);
            b.writeUtf(p.mode, 16);
            b.writeUtf(p.music, 32);
            b.writeCollection(p.whos, (buf, s) -> buf.writeUtf(s, 32));
            b.writeCollection(p.lines, (buf, s) -> buf.writeUtf(s, 256));
            b.writeCollection(p.cuts, FriendlyByteBuf::writeBoolean);
            b.writeCollection(p.choiceIds, (buf, s) -> buf.writeUtf(s, 32));
            b.writeCollection(p.choiceTexts, (buf, s) -> buf.writeUtf(s, 256));
            b.writeCollection(p.remember, FriendlyByteBuf::writeBoolean);
            b.writeVarInt(p.timer);
            b.writeUtf(p.defaultChoice, 32);
        }

        public static ScenePacket decode(FriendlyByteBuf b) {
            return new ScenePacket(b.readUtf(64), b.readUtf(16), b.readUtf(32), b.readList(buf -> buf.readUtf(32)), b.readList(buf -> buf.readUtf(256)),
                    b.readList(FriendlyByteBuf::readBoolean), b.readList(buf -> buf.readUtf(32)), b.readList(buf -> buf.readUtf(256)),
                    b.readList(FriendlyByteBuf::readBoolean), b.readVarInt(), b.readUtf(32));
        }

        public static void handle(ScenePacket p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> ClientHandler.scene(p));
            c.get().setPacketHandled(true);
        }
    }

    public record AnswerPacket(String scene, String choice) {
        public static void encode(AnswerPacket p, FriendlyByteBuf b) {
            b.writeUtf(p.scene, 64);
            b.writeUtf(p.choice, 32);
        }

        public static AnswerPacket decode(FriendlyByteBuf b) {
            return new AnswerPacket(b.readUtf(64), b.readUtf(32));
        }

        public static void handle(AnswerPacket p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                ServerPlayer player = c.get().getSender();
                if (player != null) answer(player, p.scene, p.choice);
            });
            c.get().setPacketHandled(true);
        }
    }

    public record MusicPacket(String track, String mood) {
        public static void encode(MusicPacket p, FriendlyByteBuf b) {
            b.writeUtf(p.track, 32);
            b.writeUtf(p.mood, 32);
        }

        public static MusicPacket decode(FriendlyByteBuf b) {
            return new MusicPacket(b.readUtf(32), b.readUtf(32));
        }

        public static void handle(MusicPacket p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> ClientHandler.music(p.track, p.mood));
            c.get().setPacketHandled(true);
        }
    }

    public record SealPacket(int entity, int face) {
        public static void encode(SealPacket p, FriendlyByteBuf b) {
            b.writeVarInt(p.entity);
            b.writeVarInt(p.face);
        }

        public static SealPacket decode(FriendlyByteBuf b) {
            return new SealPacket(b.readVarInt(), b.readVarInt());
        }

        public static void handle(SealPacket p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> ClientHandler.seal(p.entity, p.face));
            c.get().setPacketHandled(true);
        }
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientHandler {
        static void map(MapPacket p) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new org.narutoshinobinations.story.client.StoryMapScreen(p));
        }

        static void seal(int entity, int face) {
            org.narutoshinobinations.story.client.StorySealLayer.mark(entity, face);
        }

        static void scene(ScenePacket p) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new org.narutoshinobinations.story.client.StoryScreen(p));
        }

        static void music(String track, String mood) {
            org.narutoshinobinations.story.client.StoryMusic.ambient(track);
            org.narutoshinobinations.story.client.StoryMood.mood = mood;
        }
    }
}
