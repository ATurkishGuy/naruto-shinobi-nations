package org.narutoshinobinations.story;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.ShinobiDimensions;

/**
 * The followed quest (user, 22 Dec 2026: "like The Witcher: pick a quest and the game shows the way to it"): what the
 * journal's picked quest wants right now, where that is, how far along it is, and which hour it waits for. Sent to the
 * client whenever it changes; client/StoryWay draws it. Which quest is picked stays in TRACK_ROM ("" the main story,
 * a heroine's id, "side_<id>", "tale_<id>") and NO_TRACK, as older saves have it.
 */
public final class StoryTrack {
    /** The place is unknown / a spot whose ground height the client reads / an exact spot. */
    static final int NOWHERE = 0, SURFACE = 1, EXACT = 2;
    private static final Map<ServerPlayer, TrackPacket> SENT = new WeakHashMap<>();
    private static final TrackPacket EMPTY = new TrackPacket("", "", "", NOWHERE, BlockPos.ZERO, List.of());

    private StoryTrack() {
    }

    /** What a quest wants now, being put together. */
    private static final class Aim {
        String title = "", goal = "";
        BlockPos at;
        int place = EXACT;
        final List<String> counts = new ArrayList<>();
    }

    // ---------------------------------------------------------------- which quest

    /** "" when nothing is followed, else "main", "rom_<id>", "side_<id>" or "tale_<id>" (the journal's keys). */
    static String key(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        if (StoryManager.mode(player) != StoryManager.STORY || data.getBoolean(StoryPanel.NO_TRACK)) return "";
        String t = data.getString(StoryManager.TRACK_ROM);
        String key = t.isEmpty() ? "main" : t.startsWith("side_") || t.startsWith("tale_") ? t : "rom_" + t;
        return open(player, key) ? key : "main";   // a finished quest hands the way back to the story
    }

    static boolean open(ServerPlayer player, String key) {
        if (key.equals("main")) return true;
        if (key.startsWith("tale_")) return StoryTale.get(key.substring(5)) != null
                && (StoryTale.state(player, key.substring(5)) == StoryTale.RUMOUR || StoryTale.state(player, key.substring(5)) == StoryTale.OPEN);
        if (key.startsWith("side_")) {
            StorySide.Chain c = StorySide.get(key.substring(5));
            if (c == null) return false;
            CompoundTag t = StorySide.tag(player, c.id());
            return t.getInt("Q") > 0 && t.getInt("Q") < c.steps().size() * 2 && !t.getBoolean("Fallen");
        }
        return key.startsWith("rom_") && StoryRomance.get(key.substring(4)) != null && StoryRomance.stage(player, key.substring(4)) >= StoryRomance.MET;
    }

    /** The journal's pick: this quest, and no other, is followed; "" follows nothing. */
    static void pick(ServerPlayer player, String key) {
        CompoundTag data = StoryManager.data(player);
        if (!key.isEmpty() && !open(player, key)) return;
        data.putBoolean(StoryPanel.NO_TRACK, key.isEmpty());
        if (!key.isEmpty()) data.putString(StoryManager.TRACK_ROM, key.equals("main") ? "" : key.startsWith("rom_") ? key.substring(4) : key);
        send(player);
    }

    // ---------------------------------------------------------------- what it wants

    static TrackPacket packet(ServerPlayer player) {
        return packet(player, key(player));
    }

    static TrackPacket packet(ServerPlayer player, String key) {
        CompoundTag data = StoryManager.data(player);
        if (key.isEmpty() || data.getBoolean("MemVisit") || !data.getString("Ended").isEmpty()) return EMPTY;   // inside a light's memory the world's goal has no place
        Aim aim = key.equals("main") ? main(player) : key.startsWith("tale_") ? tale(player, key.substring(5))
                : key.startsWith("side_") ? side(player, key.substring(5)) : heart(player, key.substring(4));
        if (aim == null) return EMPTY;
        boolean yanki = StoryPlaces.isYanki(player.level());
        if (!ShinobiDimensions.isShinobiWorld(player.level()) && !(yanki && key.equals("main"))) {   // the quest is in the other world: say so, point nowhere
            if (!yanki) aim.goal = "story.objective.elsewhere";
            aim.at = null;
        }
        return new TrackPacket(key, aim.title, aim.goal, aim.at == null ? NOWHERE : aim.place, aim.at == null ? BlockPos.ZERO : aim.at.immutable(), List.copyOf(aim.counts));
    }

    private static Aim main(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        String stage = StoryManager.stage(player), objective = data.getString("Objective");
        int chapter = StoryPanel.chapter(stage);
        if (chapter < 0 || objective.isEmpty()) return null;
        Aim aim = new Aim();
        aim.title = "story.panel.ch." + (stage.equals(StoryPanel.INTERLUDE) ? "3b" : chapter) + (chapter == 6 ? "." + data.getString(StoryPanel.PATH) : "");
        aim.goal = StoryManager.objectiveLines(player).get(0).replaceFirst("\\|\\d+\\|@story\\.dir\\.\\d$", "|#|#");   // the marker shows the distance live
        goal(player, data, aim);
        if (aim.at == null) aim.at = StoryManager.target(player);
        if (aim.at == null && stage.equals("ch0_hana")) aim.at = nearest(player, StoryManager.tagged(player, "hana", 64));
        if (aim.at == null && stage.equals("ch0_hana")) aim.at = StoryManager.World.get(player.getServer()).cave;   // she waits at the cave's mouth
        if (aim.at == null && stage.equals("ch0_exit") && StoryManager.World.get(player.getServer()).cave != null) aim.at = StoryManager.World.get(player.getServer()).cave.offset(0, 0, 10);
        if (stage.equals("ch1_travel") || stage.equals("ch2") && data.getString(StoryQuest.GOAL).isEmpty()) aim.place = SURFACE;   // a village's middle has no height of its own
        return aim;
    }

    private static Aim tale(ServerPlayer player, String id) {
        StoryTale.Tale t = StoryTale.get(id);
        CompoundTag tag = StoryTale.tag(player, id);
        Aim aim = new Aim();
        aim.title = "story.tale." + id + ".title";
        if (StoryTale.state(player, id) == StoryTale.RUMOUR) {
            aim.goal = "story.tale." + id + ".go";
            aim.at = StoryPlaces.sameLevel(player, t.place()) ? StoryPlaces.pos(player, t.place()) : null;
            return aim;
        }
        aim.goal = "story.objective." + tag.getString("Objective") + "|#|#";
        goal(player, tag, aim);
        return aim;
    }

    /** Where a quest engine goal leads and how much of it is done. */
    private static void goal(ServerPlayer player, CompoundTag slot, Aim aim) {
        String[] a = slot.getString(StoryQuest.GOAL).split("\\|", -1);
        aim.at = StoryQuest.target(player, slot);
        String hour = hour(slot);
        if (!hour.isEmpty() && !now(player, hour, slot)) aim.counts.add("hour|" + hour);
        switch (a[0]) {
            case "clear", "duel" -> {
                List<NarutoNpcEntity> foes = StoryManager.tagged(player, a[1], 512).stream().filter(Entity::isAlive).toList();
                if (!foes.isEmpty()) aim.counts.add("foes|" + foes.size());
                if (!foes.isEmpty()) aim.at = nearest(player, foes);
            }
            case "collect" -> {
                for (String part : a[1].split(",")) {
                    String[] p = part.split("\\*");
                    aim.counts.add("item|" + p[0] + "|" + StoryRomance.count(player, p[0]) + "|" + p[1]);
                }
            }
            case "touchall" -> aim.counts.add("found|" + Integer.bitCount(slot.getInt("GoalStep")) + "|" + a[2]);
            case "" -> {   // a fight that ends at a floor has no goal of its own: the one who is fighting him
                if (slot == StoryManager.data(player)) aim.at = nearest(player, player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(64),
                        n -> n.isAlive() && (n.getTarget() == player || n.getPersistentData().contains(StoryQuest.FLOOR)) && player.getUUID().toString().equals(n.getPersistentData().getString(StoryManager.FOR))));
            }
            default -> {
            }
        }
    }

    private static Aim side(ServerPlayer player, String id) {
        StorySide.Chain c = StorySide.get(id);
        CompoundTag t = StorySide.tag(player, id);
        int q = t.getInt("Q");
        Aim aim = new Aim();
        String base = "story.side." + id;
        if (q % 2 == 0) {
            aim.title = base + ".title";
            aim.goal = base + ".next";
            aim.at = StorySide.target(player, id);
            aim.place = SURFACE;
            return aim;
        }
        String j = base + ".j" + (q + 1) / 2;
        aim.title = j + ".title";
        aim.goal = j + ".goal";
        if (c == StorySide.TORU) {
            aim.at = StorySide.target(player, id);
            aim.counts.add("item|minecraft:oxeye_daisy|" + Math.min(StorySide.flowers(player), StorySide.FLOWERS) + "|" + StorySide.FLOWERS);
        } else step(player, id, t, c.steps().get(q / 2), aim, StorySide.target(player, id));
        return aim;
    }

    private static Aim heart(ServerPlayer player, String id) {
        StoryRomance.Heroine h = StoryRomance.get(id);
        CompoundTag t = StoryRomance.tag(player, id);
        int q = t.getInt("Q"), d = t.getInt("D");
        String name = "@story.rom." + id + ".name", me = player.getGameProfile().getName();
        BlockPos her = StoryRomance.whereabouts(player, h);
        Aim aim = new Aim();
        aim.title = "story.rom." + id + ".name";
        if (d > 0) {
            aim.goal = "story.rom." + id + ".date" + d + ".goal|" + name;
            List<StoryRomance.Step> dates = StoryRomance.DATES.get(id);
            if (dates != null && d <= dates.size()) step(player, id, t.getCompound("Date"), dates.get(d - 1), aim, her);
        } else if (q % 2 == 1) {
            String j = "story.rom." + id + ".j" + (q + 1) / 2;
            aim.title = j + ".title|" + me;
            aim.goal = j + ".goal|" + me;
            step(player, id, t, h.steps().get(q / 2), aim, her);
        } else {
            aim.goal = "story.journal.bond." + StoryRomance.bond(player, id) + "|" + name;
            aim.at = her;
            aim.place = SURFACE;
        }
        return aim;
    }

    /** A step of an errand or a date (StoryRomance.Step): the thing to do first, then the one to talk to. */
    private static void step(ServerPlayer player, String key, CompoundTag t, StoryRomance.Step st, Aim aim, BlockPos giver) {
        aim.at = giver;
        aim.place = SURFACE;
        switch (st.kind()) {
            case "fetch" -> aim.counts.add("item|" + st.arg() + "|" + Math.min(StoryRomance.count(player, st.arg()), st.n()) + "|" + st.n());
            case "fight" -> {
                List<NarutoNpcEntity> foes = StoryRomance.foes(player, key);
                if (foes.isEmpty()) return;
                aim.counts.add("foes|" + foes.size());
                aim.at = nearest(player, foes);
                aim.place = EXACT;
            }
            case "time" -> {
                String hour = st.arg().equals("dawn") || st.arg().equals("rain") ? st.arg() : "night";
                if (!StoryRomance.stepDone(player, key, t, st, null)) aim.counts.add("hour|" + hour);
            }
            case "trip" -> {
                BlockPos land = land(player, t, st.arg());
                if (land != null) aim.at = land;
            }
            default -> {
            }
        }
    }

    /** The nearest land of the kind a journey goes to, looked for once a day; null while standing in it (then: talk) or when none is near. */
    private static BlockPos land(ServerPlayer player, CompoundTag t, String land) {
        ServerLevel level = player.serverLevel();
        if (!ShinobiDimensions.isShinobiWorld(level) || StoryRomance.land(level.getBiome(player.blockPosition()), land)) return null;
        String key = land + StoryRomance.day(player);
        if (!key.equals(t.getString("TripKey"))) {
            t.putString("TripKey", key);
            Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(b -> StoryRomance.land(b, land), player.blockPosition(), 2400, 64, 128);
            if (found == null) t.remove("TripAt");
            else t.putLong("TripAt", found.getFirst().asLong());
        }
        return t.contains("TripAt") ? BlockPos.of(t.getLong("TripAt")) : null;
    }

    private static BlockPos nearest(ServerPlayer player, List<NarutoNpcEntity> them) {
        return them.stream().min(Comparator.comparingDouble(n -> n.distanceToSqr(player))).map(Entity::blockPosition).orElse(null);
    }

    // ---------------------------------------------------------------- waiting for an hour ("Bekle")

    /** The hour a goal waits for: "night", "day", or "". */
    private static String hour(CompoundTag slot) {
        String goal = slot.getString(StoryQuest.GOAL);
        return goal.startsWith("night|") || goal.startsWith("nextnight|") ? "night" : goal.startsWith("day|") ? "day" : "";
    }

    private static boolean now(ServerPlayer player, String hour, CompoundTag slot) {
        long time = Math.floorMod(player.level().getDayTime(), 24000L);
        if (hour.equals("day")) return time <= 12000L && slot.getInt("GoalStep") == 1;
        return time > 13500L && time < 23000L && (!slot.getString(StoryQuest.GOAL).startsWith("nextnight|") || slot.getInt("GoalStep") == 1);
    }

    /** The hour the quest waits for now, "" for none (rain is not his to call). */
    static String waits(ServerPlayer player, String key) {
        for (String c : packet(player, key).counts()) if (c.startsWith("hour|") && !c.endsWith("rain")) return c.substring(5);
        return "";
    }

    /**
     * Sits down until the hour the quest needs. Only alone in the world (the hour is everyone's), with no one fighting
     * him and no talk open; nothing else about the day changes.
     */
    static void rest(ServerPlayer player, String key) {
        String hour = waits(player, key);
        if (hour.isEmpty()) return;
        boolean danger = !player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(32), m -> m.getTarget() == player).isEmpty();
        if (player.getServer().getPlayerCount() > 1 || danger || StoryPlaces.isYanki(player.level()) || StoryManager.reading(player)) {
            player.displayClientMessage(ModText.text(danger ? "story.wait.danger" : "story.wait.no").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        ServerLevel over = player.getServer().overworld();
        long need = switch (hour) {
            case "night" -> 13700L;
            case "dawn" -> 22700L;
            default -> 1000L;
        };
        long time = over.getDayTime(), next = time - Math.floorMod(time, 24000L) + need;
        over.setDayTime(next > time ? next : next + 24000L);
        CompoundTag slot = key.equals("main") ? StoryManager.data(player) : key.startsWith("tale_") ? StoryTale.tag(player, key.substring(5)) : null;
        if (slot != null && (slot.getString(StoryQuest.GOAL).startsWith("nextnight|") || slot.getString(StoryQuest.GOAL).startsWith("day|"))) slot.putInt("GoalStep", 1);   // the night (or the day) he sat through
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false, false));
        player.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.6F, 0.7F);
        player.displayClientMessage(ModText.text("story.wait.done." + hour).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
    }

    // ---------------------------------------------------------------- to the client

    /** Every half second: sent only when something changed, and the seal's word when its warmth does. */
    static void tick(ServerPlayer player) {
        TrackPacket now = packet(player);
        if (!now.equals(SENT.get(player))) {
            SENT.put(player, now);
            StoryNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), now);
        }
        heat(player, now);
    }

    static void send(ServerPlayer player) {
        SENT.remove(player);
        tick(player);
    }

    /** The seal warms as the goal comes near: a word over the hotbar and a low hum, once at each step (no particles). */
    private static void heat(ServerPlayer player, TrackPacket now) {
        CompoundTag data = StoryManager.data(player);
        int level = -1;
        if (now.place() != NOWHERE && !StoryPlaces.isYanki(player.level())) {
            double d = Math.hypot(player.getX() - now.at().getX() - 0.5D, player.getZ() - now.at().getZ() - 0.5D);
            level = d > 600 ? 0 : d > 250 ? 1 : d > 80 ? 2 : 3;
        }
        int before = data.contains("Heat") ? data.getInt("Heat") : -1;
        if (level == before) return;
        data.putInt("Heat", level);
        if (level < 1 || level < before) return;   // only as it warms
        player.displayClientMessage(ModText.text("story.seal." + level).withStyle(level == 3 ? ChatFormatting.RED : level == 2 ? ChatFormatting.GOLD : ChatFormatting.YELLOW), true);
        player.playNotifySound(SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.15F + level * 0.15F, 0.6F + level * 0.2F);
    }

    /**
     * key: the followed quest ("" none); title and goal: lang lines with arguments ("#" where a distance would stand, the
     * marker shows it live); counts: "hour|night", "foes|n", "found|n|of", "item|id|have|need".
     */
    public record TrackPacket(String key, String title, String goal, int place, BlockPos at, List<String> counts) {
        public static void encode(TrackPacket p, FriendlyByteBuf b) {
            b.writeUtf(p.key, 64);
            b.writeUtf(p.title, 256);
            b.writeUtf(p.goal, 256);
            b.writeVarInt(p.place);
            b.writeBlockPos(p.at);
            b.writeCollection(p.counts, (buf, s) -> buf.writeUtf(s, 128));
        }

        public static TrackPacket decode(FriendlyByteBuf b) {
            return new TrackPacket(b.readUtf(64), b.readUtf(256), b.readUtf(256), b.readVarInt(), b.readBlockPos(), b.readList(buf -> buf.readUtf(128)));
        }

        public static void handle(TrackPacket p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> org.narutoshinobinations.story.client.StoryWay.set(p)));
            c.get().setPacketHandled(true);
        }
    }
}
