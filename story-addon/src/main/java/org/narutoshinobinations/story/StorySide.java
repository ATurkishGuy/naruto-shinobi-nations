package org.narutoshinobinations.story;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.ModItems;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.PlayerNinjaProgressData;
import org.narutoshinobinations.mod.ShinobiDimensions;
import org.narutoshinobinations.mod.ShinobiVillage;
import org.narutoshinobinations.mod.VillageBoundaryManager;
import org.narutoshinobinations.story.StoryRomance.Step;

/**
 * Side stories (user, 3 Dec 2026: "the villages' own stories, and a master and his pupil"; story-addon/SIDE_STORIES_PLAN.md).
 * Each village has a chain of three steps given by one of its own (Iruka, Kankuro, Chojuro, Darui, Kurotsuchi); the
 * player's own village sends him a pupil, Kenta, with four. The steps are the romance's (StoryRomance.Step) plus "find":
 * a marked place the way arrow points to. Scenes side_<chain>_intro / _q<n>_ask / _q<n>_done / _wait / _thanks, written
 * in assets-source/story/story_side.py. Ryo is paid at each step, more at the end.
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID)
public final class StorySide {
    /** giver null: the pupil, a genin of the player's own village that the story sends. */
    record Chain(String id, NarutoNpcVariant giver, List<Step> steps) {
    }

    static final List<Chain> ALL = List.of(
            new Chain("leaf", NarutoNpcVariant.IRUKA, List.of(new Step("fetch", "minecraft:cod", 3), new Step("find", "cat", 0), new Step("time", "night", 0))),
            new Chain("sand", NarutoNpcVariant.KANKURO, List.of(new Step("fight", "", 4), new Step("fetch", "minecraft:string", 8), new Step("find", "child", 0))),
            new Chain("mist", NarutoNpcVariant.CHOJURO, List.of(new Step("find", "orphans", 0), new Step("fetch", "minecraft:cooked_salmon", 4), new Step("fight", "", 4))),
            new Chain("cloud", NarutoNpcVariant.DARUI, List.of(new Step("find", "notebook", 0), new Step("fight", "", 3), new Step("time", "dawn", 0))),
            new Chain("stone", NarutoNpcVariant.KUROTSUCHI, List.of(new Step("find", "miners", 0), new Step("fetch", "minecraft:oak_log", 8), new Step("fight", "", 4))),
            new Chain("pupil", null, List.of(new Step("time", "dawn", 0), new Step("fight", "", 3), new Step("trip", "mountain", 0), new Step("time", "night", 0))));
    static final int STEP_RYO = 40, END_RYO = 150;
    static final String ROOT = "Side", PUPIL = "NsnStoryPupil";

    private StorySide() {
    }

    static Chain get(String id) {
        for (Chain c : ALL) if (c.id.equals(id)) return c;
        return null;
    }

    static CompoundTag tag(ServerPlayer player, String id) {
        CompoundTag data = StoryManager.data(player);
        if (!data.contains(ROOT)) data.put(ROOT, new CompoundTag());
        CompoundTag side = data.getCompound(ROOT);
        if (!side.contains(id)) side.put(id, new CompoundTag());
        return side.getCompound(id);
    }

    private static boolean pupilOf(NarutoNpcEntity npc, ServerPlayer player) {
        return npc.getPersistentData().hasUUID(PUPIL) && npc.getPersistentData().getUUID(PUPIL).equals(player.getUUID());
    }

    private static Chain of(NarutoNpcEntity npc, ServerPlayer player) {
        if (pupilOf(npc, player)) return get("pupil");
        for (Chain c : ALL) if (c.giver != null && c.giver == npc.getVariant()) return c;
        return null;
    }

    /** The one who gives the chain, if within range. */
    static NarutoNpcEntity giver(ServerPlayer player, Chain c, double range) {
        return player.serverLevel().getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(range),
                n -> n.isAlive() && (c.giver == null ? pupilOf(n, player) : n.getVariant() == c.giver)).stream().findFirst().orElse(null);
    }

    private static boolean storyOn(ServerPlayer player) {
        return StoryManager.mode(player) == StoryManager.STORY && player.getPersistentData().getCompound(StoryManager.ROOT).getString("Ended").isEmpty();
    }

    // ---------------------------------------------------------------- talking

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || event.getEntity().isShiftKeyDown()) return;
        if (!(event.getTarget() instanceof NarutoNpcEntity npc) || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!npc.getPersistentData().getString(StoryManager.NPC).isEmpty() || npc.isShadowClone() || npc.getTarget() == player || !storyOn(player)) return;
        Chain c = of(npc, player);
        if (c == null || tag(player, c.id).getBoolean("Fallen")) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!StoryManager.data(player).getString("Scene").isEmpty()) {
            StoryManager.armband(player);
            return;
        }
        talk(player, c, npc);
    }

    static void talk(ServerPlayer player, Chain c, NarutoNpcEntity npc) {
        CompoundTag t = tag(player, c.id);
        int q = t.getInt("Q"), n = c.steps.size();
        npc.getLookControl().setLookAt(player);
        if (q == 0) StoryManager.play(player, "side_" + c.id + "_intro");
        else if (q >= n * 2) StoryManager.play(player, "side_" + c.id + "_thanks");
        else if (q % 2 == 0) next(player, c);
        else {
            Step st = c.steps.get(q / 2);
            if (!st.kind().equals("find") && StoryRomance.stepDone(player, c.id, t, st, npc)) complete(player, c, t, npc);
            else StoryManager.play(player, "side_" + c.id + "_wait" + (q / 2 + 1));
        }
    }

    /** The step under way is done: pay, and its scene (which goes on to the next, StoryManager "side:next"). */
    private static void complete(ServerPlayer player, Chain c, CompoundTag t, NarutoNpcEntity npc) {
        int q = t.getInt("Q");
        Step st = c.steps.get(q / 2);
        if (st.kind().equals("fetch")) StoryRomance.take(player, st.arg(), st.n());
        if (st.kind().equals("find")) StoryRomance.clearMarks(player, c.id);
        if (st.kind().equals("trip") && npc != null) npc.clearOrder(player);   // home again
        t.putBoolean("F", false);
        t.remove("FindX");
        t.remove("FindZ");
        t.putInt("Q", q + 1);
        ryo(player, STEP_RYO);
        StoryManager.play(player, "side_" + c.id + "_q" + (q / 2 + 1) + "_done");
    }

    private static void ryo(ServerPlayer player, int count) {
        ItemStack stack = new ItemStack(ModItems.RYO.get(), count);
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    /** "side:start|c", "side:next|c", "side:kenta" (the boy on the Red Plain) (StoryManager.run). */
    static void run(ServerPlayer player, String arg) {
        if (arg.equals("kenta")) {
            ShinobiVillage home = PlayerNinjaProgressData.village(player);
            StoryQuest.run(player, "npc", "kenta|" + genin(home == null ? ShinobiVillage.LEAF : home).name() + "|here|who.pupil|still|");
            return;
        }
        String[] a = arg.split("\\|");
        Chain c = a.length > 1 ? get(a[1]) : null;
        if (c == null) return;
        CompoundTag t = tag(player, c.id);
        switch (a[0]) {
            case "start" -> {
                if (t.getInt("Q") != 0) return;
                t.putInt("Q", 1);
                StoryRomance.begin(player, c.id, t, c.steps.get(0), giver(player, c, 24));
            }
            case "next" -> next(player, c);
            default -> {
            }
        }
    }

    private static void next(ServerPlayer player, Chain c) {
        CompoundTag t = tag(player, c.id);
        int q = t.getInt("Q"), n = c.steps.size();
        if (q % 2 == 1 || q == 0) return;
        if (q >= n * 2) {
            if (!t.getBoolean("Paid")) {   // the chain's end
                t.putBoolean("Paid", true);
                ryo(player, END_RYO);
                player.sendSystemMessage(ModText.text("story.side.finished", ModText.text("story.side." + c.id + ".title")).withStyle(ChatFormatting.GOLD));
            }
            return;
        }
        t.putInt("Q", q + 1);
        StoryRomance.begin(player, c.id, t, c.steps.get(q / 2), giver(player, c, 24));
        StoryManager.play(player, "side_" + c.id + "_q" + (q / 2 + 1) + "_ask");
    }

    // ---------------------------------------------------------------- every second (StoryManager.tick)

    static void tick(ServerPlayer player) {
        if (!StoryManager.data(player).getString("Scene").isEmpty() || !ShinobiDimensions.isShinobiWorld(player.level())) return;
        if (!settled(player)) return;   // errands and the pupil wait until the story has given him a place (not on the road to Konoha)
        for (Chain c : ALL) {   // a marked place reached: the find is done where he stands
            CompoundTag t = tag(player, c.id);
            int q = t.getInt("Q");
            if (q % 2 == 1 && q / 2 < c.steps.size() && c.steps.get(q / 2).kind().equals("find")
                    && StoryRomance.stepDone(player, c.id, t, c.steps.get(q / 2), null)) {
                complete(player, c, t, null);
                return;
            }
        }
        for (Chain c : ALL) {   // the one who has a favour to ask calls out when he passes close (once)
            CompoundTag t = tag(player, c.id);
            if (c.giver == null || t.getInt("Q") != 0 || t.getBoolean("Hailed")) continue;
            NarutoNpcEntity npc = giver(player, c, 6);
            if (npc != null && npc.getTarget() == null && npc.hasLineOfSight(player)) {
                t.putBoolean("Hailed", true);
                npc.getLookControl().setLookAt(player);
                StoryManager.play(player, "side_" + c.id + "_intro");
                return;
            }
        }
        CompoundTag pupil = tag(player, "pupil");
        ShinobiVillage home = PlayerNinjaProgressData.village(player);
        if (!pupil.getBoolean("Born") && StoryManager.flag(player, "kenta_saved") && calm(player) && home != null && home == VillageBoundaryManager.villageAt(player.serverLevel(), player.blockPosition())) bringPupil(player, home);
    }

    /** Free play, a finished story, or the story past chapter 2. */
    static boolean settled(ServerPlayer player) {
        return StoryManager.mode(player) != StoryManager.STORY || !StoryManager.data(player).getString("Ended").isEmpty()
                || StoryPanel.chapter(StoryManager.stage(player)) >= 3;
    }

    private static NarutoNpcVariant genin(ShinobiVillage home) {
        return switch (home) {
            case SAND -> NarutoNpcVariant.SAND_GENIN;
            case MIST -> NarutoNpcVariant.MIST_GENIN;
            case CLOUD -> NarutoNpcVariant.CLOUD_GENIN;
            case STONE -> NarutoNpcVariant.STONE_GENIN;
            default -> NarutoNpcVariant.LEAF_GENIN;
        };
    }

    /** No task of the story under way (waiting for a night is a pause): the pupil does not cut into a quest. */
    static boolean calm(ServerPlayer player) {
        String goal = StoryManager.data(player).getString(StoryQuest.GOAL);
        return goal.isEmpty() || goal.startsWith("nextnight|");
    }

    /** The boy saved on the Red Plain (ch3_kenta) finds him at home, the first time he is there with nothing pressing to do. */
    private static void bringPupil(ServerPlayer player, ShinobiVillage home) {
        ServerLevel level = player.serverLevel();
        NarutoNpcEntity kid = ModEntities.NARUTO_NPC.get().create(level);
        if (kid == null) return;
        kid.setVariant(genin(home));
        BlockPos at = StoryPlaces.before(player);
        kid.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, player.getYRot() + 180.0F, 0.0F);
        kid.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
        kid.markManualSpawn();
        kid.setCustomName(Component.literal("Kenta"));
        kid.getPersistentData().putUUID(PUPIL, player.getUUID());
        level.addFreshEntity(kid);
        kid.holdTalk(player, 1200);
        tag(player, "pupil").putBoolean("Born", true);
        StoryManager.play(player, "side_pupil_intro");
    }

    @SubscribeEvent
    public static void died(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof NarutoNpcEntity npc) || !npc.getPersistentData().hasUUID(PUPIL)) return;
        UUID master = npc.getPersistentData().getUUID(PUPIL);
        ServerPlayer player = npc.getServer() == null ? null : npc.getServer().getPlayerList().getPlayer(master);
        if (player == null) return;
        CompoundTag t = tag(player, "pupil");
        if (t.getInt("Q") >= get("pupil").steps.size() * 2) return;
        t.putBoolean("Fallen", true);
        player.sendSystemMessage(ModText.text("story.side.pupil.fallen").withStyle(ChatFormatting.DARK_RED));
    }

    // ---------------------------------------------------------------- the journal and the way arrow

    /** Where the arrow points for a chain: the marked place of a find, else the one who gives it. */
    static BlockPos target(ServerPlayer player, String id) {
        Chain c = get(id);
        if (c == null) return null;
        CompoundTag t = tag(player, id);
        if (t.contains("FindX")) return new BlockPos(t.getInt("FindX"), 64, t.getInt("FindZ"));
        if (c.giver != null) return StoryRomance.whereabouts(player, c.giver);
        NarutoNpcEntity kid = giver(player, c, 128);
        return kid == null ? null : kid.blockPosition();
    }

    /** Journal rows: "side_<id>|state|step|steps|fallen(0/1)|x|z" for every chain begun (the pupil once he came). */
    static List<String> rows(ServerPlayer player) {
        List<String> out = new ArrayList<>();
        for (Chain c : ALL) {
            CompoundTag t = tag(player, c.id);
            int q = t.getInt("Q");
            if (q == 0) continue;
            boolean over = q >= c.steps.size() * 2 || t.getBoolean("Fallen");
            BlockPos at = over ? null : target(player, c.id);
            out.add("side_" + c.id + "|" + (over ? "done" : "open") + "|" + q + "|" + c.steps.size() + "|" + (t.getBoolean("Fallen") ? 1 : 0)
                    + "|" + (at == null ? "" : at.getX() + "|" + at.getZ()));
        }
        return out;
    }
}
