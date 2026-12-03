package org.narutoshinobinations.story;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.ModEntities;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcPopulationManager;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.NarutoWorldData;
import org.narutoshinobinations.mod.ShinobiDimensions;
import org.narutoshinobinations.mod.ShinobiMapZones;

/**
 * The Red Road's organisation (HIKAYE_BOLUM5_6_PLAN.md 4, chapter 5A): the shinobi of no village the player tries to
 * win over, each on a road of their own. The player picks one in the story panel; the story finds the real character
 * in the world (the unique one: killed for good from chapter 5 on), the character asks a task of the player, then a
 * question with three answers, two of which win them over (their order is shuffled per player). Who refuses fights
 * for the five villages in the Great War (F6).
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID)
public final class StoryRecruits {
    public record Candidate(String id, NarutoNpcVariant variant, ShinobiMapZones.Zone home) {
    }

    public static final List<Candidate> ALL = List.of(
            new Candidate("itachi", NarutoNpcVariant.ITACHI, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("kisame", NarutoNpcVariant.KISAME, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("deidara", NarutoNpcVariant.DEIDARA, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("sasori", NarutoNpcVariant.SASORI, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("hidan", NarutoNpcVariant.HIDAN, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("kakuzu", NarutoNpcVariant.KAKUZU, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("pain", NarutoNpcVariant.PAIN, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("konan", NarutoNpcVariant.KONAN, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("obito", NarutoNpcVariant.OBITO, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("zetsu", NarutoNpcVariant.ZETSU, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("orochimaru", NarutoNpcVariant.OROCHIMARU, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("kabuto", NarutoNpcVariant.KABUTO, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("madara", NarutoNpcVariant.MADARA, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("zabuza", NarutoNpcVariant.ZABUZA, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("haku", NarutoNpcVariant.HAKU, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("suigetsu", NarutoNpcVariant.SUIGETSU, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("karin", NarutoNpcVariant.KARIN, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("jugo", NarutoNpcVariant.JUGO, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            // 26 Nov: the whole Akatsuki, the Seven Swordsmen, and those who travel with the recruits in the story
            new Candidate("yahiko", NarutoNpcVariant.YAHIKO, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("mangetsu", NarutoNpcVariant.MANGETSU_HOZUKI, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("fuguki", NarutoNpcVariant.FUGUKI_SUIKAZAN, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("raiga", NarutoNpcVariant.RAIGA_KUROSUKI, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("ranmaru", NarutoNpcVariant.RANMARU, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("ameyuri", NarutoNpcVariant.AMEYURI_RINGO, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("kushimaru", NarutoNpcVariant.KUSHIMARU_KURIARARE, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("jinin", NarutoNpcVariant.JININ_AKEBINO, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("jinpachi", NarutoNpcVariant.JINPACHI_MUNASHI, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("chojuro", NarutoNpcVariant.CHOJURO, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("kinkaku", NarutoNpcVariant.KINKAKU, ShinobiMapZones.Zone.KUMOGAKURE),
            new Candidate("ginkaku", NarutoNpcVariant.GINKAKU, ShinobiMapZones.Zone.KUMOGAKURE),
            new Candidate("dosu", NarutoNpcVariant.DOSU_KINUTA, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("zaku", NarutoNpcVariant.ZAKU_ABUMI, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("kin", NarutoNpcVariant.KIN_TSUCHI, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("yoroi", NarutoNpcVariant.YOROI_AKADO, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("misumi", NarutoNpcVariant.MISUMI_TSURUGI, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("kimimaro", NarutoNpcVariant.KIMIMARO, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("guren", NarutoNpcVariant.GUREN, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("gozu", NarutoNpcVariant.GOZU, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("rinji", NarutoNpcVariant.RINJI, ShinobiMapZones.Zone.SOUND_HIDEOUT),
            new Candidate("yukimaru", NarutoNpcVariant.YUKIMARU, ShinobiMapZones.Zone.SOUND_HIDEOUT));

    /**
     * The organisations of the panel's pages (in this order); a shinobi may be in two (Kisame, Suigetsu). For the three
     * real ones, once any member has refused, the player may buy the whole organisation for ORG_RYO (the user, 26 Nov).
     */
    public static final java.util.LinkedHashMap<String, List<String>> GROUPS = new java.util.LinkedHashMap<>();
    static {
        GROUPS.put("akatsuki", List.of("itachi", "kisame", "deidara", "sasori", "hidan", "kakuzu", "pain", "konan", "obito", "zetsu", "yahiko"));
        GROUPS.put("swordsmen", List.of("zabuza", "kisame", "mangetsu", "fuguki", "raiga", "ameyuri", "kushimaru", "jinin", "jinpachi", "chojuro",
                "suigetsu", "haku", "ranmaru"));
        GROUPS.put("sound", List.of("orochimaru", "kabuto", "karin", "jugo", "suigetsu", "kimimaro", "dosu", "zaku", "kin", "yoroi", "misumi",
                "guren", "gozu", "rinji", "yukimaru"));
        GROUPS.put("others", List.of("madara", "kinkaku", "ginkaku"));
    }
    /**
     * The organisations themselves (the user, 26 Nov): the player first tries to win the whole organisation at once, through
     * its leader (one road like a recruit's, id "org_<group>"). Yes: every member joins. No: the members can be talked to
     * one by one (until then their roads are shut), and the whole can still be bought for ORG_RYO.
     */
    public static final List<Candidate> ORGS = List.of(
            new Candidate("org_akatsuki", NarutoNpcVariant.PAIN, ShinobiMapZones.Zone.AMEGAKURE),
            new Candidate("org_swordsmen", NarutoNpcVariant.ZABUZA, ShinobiMapZones.Zone.KIRIGAKURE),
            new Candidate("org_sound", NarutoNpcVariant.OROCHIMARU, ShinobiMapZones.Zone.SOUND_HIDEOUT));

    static boolean isOrg(String id) {
        return id.startsWith("org_");
    }

    /** Has the player tried this organisation as a whole and been turned down (or is its leader dead)? */
    static boolean orgSaidNo(ServerPlayer player, String group) {
        String s = state(player, "org_" + group);
        return s.equals("refused") || s.equals("dead") || StoryManager.data(player).getBoolean("RecSaidNo_org_" + group);
    }

    /** A member's own road is shut while none of their organisations has been asked as a whole (or turned the player down). */
    static boolean orgFirst(ServerPlayer player, String id) {
        boolean inOrg = false;
        for (String g : BUYABLE) {
            if (!GROUPS.get(g).contains(id)) continue;
            inOrg = true;
            if (orgSaidNo(player, g)) return false;
        }
        return inOrg;
    }

    /** The organisations that can be bought whole (the "others" are not one). */
    public static final List<String> BUYABLE = List.of("akatsuki", "swordsmen", "sound");
    public static final int ORG_RYO = 512;

    /** What one who refused asks to come after all (ryo): the legends dearest, the young ones cheapest. */
    public static int price(String id) {
        return switch (id) {
            case "madara", "obito", "pain", "itachi" -> 192;
            case "kisame", "deidara", "sasori", "kakuzu", "konan", "orochimaru", "kabuto", "zabuza", "mangetsu", "kimimaro", "kinkaku", "ginkaku" -> 128;
            case "haku", "karin" -> 64;
            case "ranmaru", "dosu", "zaku", "kin", "yoroi", "misumi", "gozu", "rinji", "yukimaru" -> 32;
            default -> 96;
        };
    }
    /** Madara only listens once the organisation is something: this many joined first. */
    public static final int MADARA_NEEDS = 6;
    static final String STATES = "Recruits", ACTIVE = "RecActive", AT = "RecAt", ORG = "OrgName";

    private StoryRecruits() {
    }

    static Candidate get(String id) {
        for (Candidate c : ALL) if (c.id.equals(id)) return c;
        for (Candidate c : ORGS) if (c.id.equals(id)) return c;
        return null;
    }

    /** "" (not yet sought), "found" (being sought), "joined", "refused", "dead". */
    static String state(ServerPlayer player, String id) {
        String s = StoryManager.data(player).getCompound(STATES).getString(id);
        Candidate c = get(id);
        if (c != null && StoryManager.World.get(player.getServer()).permadeath
                && NarutoWorldData.get(player.getServer().overworld()).wasKilled(c.variant)) return "dead";
        return s;
    }

    static void set(ServerPlayer player, String id, String state) {
        CompoundTag data = StoryManager.data(player);
        CompoundTag states = data.getCompound(STATES);
        states.putString(id, state);
        data.put(STATES, states);
    }

    static int count(ServerPlayer player, String state) {
        int n = 0;
        for (Candidate c : ALL) if (state(player, c.id).equals(state)) n++;
        return n;
    }

    /**
     * The panel's rows for the organisation tab: "org|name|joined|refused|active", "grp|key|buyable" for each page (buyable:
     * a member refused and some are still not with the player), then "rec|id|state|variantKey|price|groups" ("locked" for Madara).
     */
    static List<String> rows(ServerPlayer player) {
        List<String> rows = new ArrayList<>();
        CompoundTag data = StoryManager.data(player);
        rows.add("org|" + data.getString(ORG) + "|" + count(player, "joined") + "|" + count(player, "refused") + "|" + data.getString(ACTIVE));
        for (String g : GROUPS.keySet()) rows.add("grp|" + g + "|" + canBuyOrg(player, g));
        for (Candidate o : ORGS) rows.add("rec|" + o.id + "|" + state(player, o.id) + "|" + o.variant.key() + "|" + ORG_RYO + "|" + o.id.substring(4));
        for (Candidate c : ALL) {
            String s = state(player, c.id);
            if (s.isEmpty() && c.id.equals("madara") && count(player, "joined") < MADARA_NEEDS) s = "locked";
            if (s.isEmpty() && orgFirst(player, c.id)) s = "orglocked";
            List<String> in = new ArrayList<>();
            GROUPS.forEach((g, members) -> {
                if (members.contains(c.id)) in.add(g);
            });
            rows.add("rec|" + c.id + "|" + s + "|" + c.variant.key() + "|" + price(c.id) + "|" + String.join(",", in));
        }
        return rows;
    }

    // ---------------------------------------------------------------- ryo: who refused can still be bought

    static int ryo(ServerPlayer player) {
        return player.getInventory().countItem(org.narutoshinobinations.mod.ModItems.RYO.get());
    }

    /** Takes this much ryo from the player's bag; false (and nothing taken) if they have less. */
    static boolean pay(ServerPlayer player, int amount) {
        if (ryo(player) < amount) return false;
        var inv = player.getInventory();
        int left = amount;
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            var stack = inv.getItem(i);
            if (!stack.is(org.narutoshinobinations.mod.ModItems.RYO.get())) continue;
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
        inv.setChanged();
        return true;
    }

    /** From the panel: one who refused comes after all, for their price. */
    static void buy(ServerPlayer player, String id) {
        Candidate c = get(id);
        if (c == null || !open(player) || !state(player, id).equals("refused") || !StoryManager.data(player).getString("Scene").isEmpty()) return;
        if (!pay(player, price(id))) {
            player.displayClientMessage(ModText.text("story.rec.no_ryo", price(id), ryo(player)).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        bought(player, c);
        player.sendSystemMessage(ModText.text("story.rec.bought", c.variant.displayComponent(), price(id)).withStyle(ChatFormatting.GOLD));
    }

    static boolean canBuyOrg(ServerPlayer player, String group) {
        if (!BUYABLE.contains(group)) return false;
        boolean refused = false, missing = false;
        for (String id : GROUPS.get(group)) {
            String s = state(player, id);
            refused |= s.equals("refused") || StoryManager.data(player).getBoolean("RecSaidNo_" + id) || orgSaidNo(player, group);
            missing |= !s.equals("joined") && !s.equals("dead");
        }
        return refused && missing;
    }

    /** From the panel: the whole organisation, after one of them refused, for ORG_RYO: every one still not with the player. */
    static void buyOrg(ServerPlayer player, String group) {
        if (!open(player) || !canBuyOrg(player, group) || !StoryManager.data(player).getString("Scene").isEmpty()) return;
        if (!pay(player, ORG_RYO)) {
            player.displayClientMessage(ModText.text("story.rec.no_ryo", ORG_RYO, ryo(player)).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        CompoundTag data = StoryManager.data(player);
        if (GROUPS.get(group).contains(data.getString(ACTIVE)) || ("org_" + group).equals(data.getString(ACTIVE))) abandon(player, data.getString(ACTIVE));   // the trail is bought out
        set(player, "org_" + group, "joined");
        int n = 0;
        for (String id : GROUPS.get(group)) {
            String s = state(player, id);
            if (s.equals("joined") || s.equals("dead")) continue;
            bought(player, get(id));
            n++;
        }
        player.sendSystemMessage(ModText.text("story.rec.bought_org", ModText.text("story.panel.org.group." + group), n, ORG_RYO).withStyle(ChatFormatting.GOLD));
    }

    /** Bought: one of the organisation, brought to the base (the cave) under the player's orders. */
    private static void bought(ServerPlayer player, Candidate c) {
        set(player, c.id, "joined");
        ServerLevel level = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        BlockPos base = StoryManager.World.get(player.getServer()).cave;
        if (level == null || base == null) return;
        BlockPos at = StoryManager.World.surface(level, base.getX() + 2 + level.random.nextInt(5), base.getZ() + 3 + level.random.nextInt(5));
        NarutoNpcEntity npc = NarutoNpcPopulationManager.bringUnique(level, c.variant, at);
        if (npc == null) return;
        release(npc);
        npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.GUARD, base);
    }

    /** The organisation's name, from the panel: short, plain letters. */
    static void name(ServerPlayer player, String name) {
        String clean = name.replaceAll("[^\\p{L}\\p{N} '\\-]", "").trim();
        if (clean.length() > 24) clean = clean.substring(0, 24).trim();
        if (clean.isEmpty()) return;
        StoryManager.data(player).putString(ORG, clean);
        player.sendSystemMessage(ModText.text("story.rec.org_named", clean).withStyle(ChatFormatting.DARK_RED));
    }

    static boolean open(ServerPlayer player) {
        return StoryManager.mode(player) == StoryManager.STORY && "red".equals(StoryManager.data(player).getString(StoryPanel.PATH))
                && StoryManager.stage(player).startsWith("ch5_red");
    }

    /** From the panel: go after this one. Nothing while a scene waits, another is under way, or the door is shut. */
    static void start(ServerPlayer player, String id) {
        Candidate c = get(id);
        CompoundTag data = StoryManager.data(player);
        if (c == null || !open(player) || !data.getString("Scene").isEmpty()) return;
        String s = state(player, id);
        boolean again = id.equals(data.getString(ACTIVE));
        if (again) {   // the one under way, clicked again: let the road go for now (nothing is lost but the trail)
            abandon(player, id);
            return;
        }
        if (!data.getString(ACTIVE).isEmpty()) {
            player.displayClientMessage(ModText.text("story.rec.busy").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (s.equals("joined") || s.equals("refused") || s.equals("dead")) return;
        if (!isOrg(id) && orgFirst(player, id)) {   // the organisation first, as a whole
            player.displayClientMessage(ModText.text("story.rec.org_first").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (id.equals("madara") && count(player, "joined") < MADARA_NEEDS) {
            player.displayClientMessage(ModText.text("story.rec.madara_locked", MADARA_NEEDS).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        BlockPos at = whereabouts(player, c);
        if (at == null) return;
        data.putString(ACTIVE, id);
        data.putLong(AT, at.asLong());
        set(player, id, "found");
        StoryManager.play(player, "rec_" + id + "_start");
    }

    /** The trail let go: the character (if talking) walks free, the state back to unknown, the goal cleared. */
    static void abandon(ServerPlayer player, String id) {
        NarutoNpcEntity npc = talking(player, id);
        if (npc != null) {
            release(npc);
            npc.clearOrder(player);
        }
        set(player, id, "");
        StoryManager.data(player).remove(ACTIVE);
        StoryManager.tagged(player, "rec_" + id + "_foe", 512).forEach(net.minecraft.world.entity.Entity::discard);
        after(player);
        player.displayClientMessage(ModText.text("story.rec.abandoned").withStyle(ChatFormatting.GRAY), true);
    }

    /** Where the character was last seen (the unique one, if alive), else somewhere in their part of the map. */
    static BlockPos whereabouts(ServerPlayer player, Candidate c) {
        ServerLevel world = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        if (world == null) return null;
        NarutoWorldData tracked = NarutoWorldData.get(world);
        if (tracked.isAlive(c.variant) && tracked.position(c.variant) != null) return tracked.position(c.variant);
        BlockPos center = c.home.horizontalCenter();
        int dx = Math.floorMod(c.id.hashCode(), 61) - 30, dz = Math.floorMod(c.id.hashCode() / 61, 61) - 30;
        return StoryManager.World.surface(world, center.getX() + dx, center.getZ() + dz);
    }

    /**
     * Goal "meet|id", checked twice a second: near where they were seen, the real character steps before the player.
     * Found near: them. Alive but elsewhere (moved, unloaded): the trail goes on to where they are now. Never seen in this
     * world: they come. Killed for good: the road ends. Never a second copy of a unique character.
     */
    static boolean arrive(ServerPlayer player, String id) {
        Candidate c = get(id);
        CompoundTag data = StoryManager.data(player);
        if (c == null || !data.contains(AT) || !StoryPlaces.sameLevel(player, "rec")) return false;
        BlockPos at = BlockPos.of(data.getLong(AT));
        if (player.blockPosition().distSqr(at) > 24 * 24) return false;
        ServerLevel level = player.serverLevel();
        String me = player.getUUID().toString();
        NarutoNpcEntity npc = level.getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(96.0D),
                n -> n.isAlive() && n.getVariant() == c.variant && n.getCommanderUuid() == null
                        && (n.getPersistentData().getString(StoryManager.FOR).isEmpty() || n.getPersistentData().getString(StoryManager.FOR).equals(me)))
                .stream().findFirst().orElse(null);
        NarutoWorldData tracked = NarutoWorldData.get(level);
        if (npc == null && state(player, id).equals("dead")) {
            set(player, id, "dead");
            data.remove(ACTIVE);
            after(player);
            player.sendSystemMessage(ModText.text("story.rec.died", c.variant.displayComponent()).withStyle(ChatFormatting.DARK_GRAY));
            return false;
        }
        if (npc == null && tracked.isAlive(c.variant)) {   // they are somewhere else now (or another's talk holds them)
            BlockPos now = tracked.position(c.variant);
            if (now != null && now.distSqr(at) > 16 * 16) {
                data.putLong(AT, now.asLong());
                player.displayClientMessage(ModText.text("story.rec.moved").withStyle(ChatFormatting.GRAY), true);
            }
            return false;
        }
        float yaw = player.getYRot() * ((float) Math.PI / 180F);
        BlockPos before = StoryManager.World.surface(level, (int) Math.floor(player.getX() - Math.sin(yaw) * 3.0D),
                (int) Math.floor(player.getZ() + Math.cos(yaw) * 3.0D));
        if (npc == null) {   // never yet in this world: they come, as the one unique character
            npc = ModEntities.NARUTO_NPC.get().create(level);
            if (npc == null) return false;
            npc.setVariant(c.variant);
            npc.moveTo(before.getX() + 0.5D, before.getY(), before.getZ() + 0.5D, 180.0F, 0.0F);
            npc.finalizeSpawn(level, level.getCurrentDifficultyAt(before), MobSpawnType.EVENT, null, null);
            if (!level.addFreshEntity(npc)) {   // the real one lives elsewhere (another world): bring that one
                npc = NarutoNpcPopulationManager.bringUnique(level, c.variant(), before);
                if (npc == null) return false;
            }
        } else {
            npc.teleportTo(before.getX() + 0.5D, before.getY(), before.getZ() + 0.5D);
        }
        npc.getPersistentData().putString(StoryManager.NPC, "rec_" + id);
        npc.getPersistentData().putString(StoryManager.FOR, player.getUUID().toString());
        npc.setTarget(null);
        npc.setNoAi(true);
        npc.setInvulnerable(true);
        npc.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, player.getEyePosition());
        return true;
    }

    static NarutoNpcEntity talking(ServerPlayer player, String id) {
        return StoryManager.tagged(player, "rec_" + id, 160).stream().findFirst().orElse(null);
    }

    /** rec_duel:id|scene: a fight to half their health (the story's floor), then the scene. */
    static void duel(ServerPlayer player, String id, String scene) {
        NarutoNpcEntity npc = talking(player, id);
        if (npc == null) return;
        npc.setInvulnerable(false);
        npc.setNoAi(false);
        CompoundTag tag = npc.getPersistentData();
        StoryPower.match(player, npc, 1.4D);   // Kisame or Madara too: a duel at the player's level, not a wall
        tag.putFloat(StoryQuest.HIT, 0.10F);
        tag.putFloat(StoryQuest.FLOOR, 0.5F);
        tag.putString(StoryQuest.FLOOR_SCENE, scene);
        npc.setTarget(player);
    }

    /** rec_follow:id: they walk with the player (an escort task). */
    static void follow(ServerPlayer player, String id) {
        NarutoNpcEntity npc = talking(player, id);
        if (npc == null) return;
        npc.setNoAi(false);
        npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
    }

    /** rec_join:id: one of the organisation now; they wait at the cave (the base) under the player's orders. */
    static void join(ServerPlayer player, String id) {
        set(player, id, "joined");
        if (isOrg(id)) {   // the whole organisation: every member still free comes to the cave
            String group = id.substring(4);
            for (String m : GROUPS.get(group)) {
                String s = state(player, m);
                if (s.equals("joined") || s.equals("dead")) continue;
                if (m.equals(StoryManager.data(player).getString(ACTIVE))) continue;
                bought(player, get(m));
            }
            player.sendSystemMessage(ModText.text("story.rec.org_joined", ModText.text("story.panel.org.group." + group)).withStyle(ChatFormatting.DARK_RED));
        }
        NarutoNpcEntity npc = talking(player, id);
        StoryManager.data(player).remove(ACTIVE);
        if (npc == null) return;
        release(npc);
        BlockPos base = StoryManager.World.get(player.getServer()).cave;
        if (base != null && StoryPlaces.sameLevel(player, "cave_room")) {
            npc.teleportTo(base.getX() + 2.5D, base.getY(), base.getZ() + 3.5D);
            npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.GUARD, base);
        } else {
            npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.FOLLOW, null);
        }
    }

    /** rec_refuse:id: they go their own way, and will stand with the villages when the war comes. */
    static void refuse(ServerPlayer player, String id) {
        set(player, id, "refused");
        if (isOrg(id)) player.sendSystemMessage(ModText.text("story.rec.org_refused", ModText.text("story.panel.org.group." + id.substring(4))).withStyle(ChatFormatting.GRAY));
        StoryManager.data(player).putBoolean("RecSaidNo_" + id, true);   // the organisations' sale opens on this, for good
        NarutoNpcEntity npc = talking(player, id);
        StoryManager.data(player).remove(ACTIVE);
        if (npc == null) return;
        release(npc);
        npc.clearOrder(player);
    }

    /** The story lets go of them: no more story tags, no more protection, back to full health. */
    private static void release(NarutoNpcEntity npc) {
        CompoundTag tag = npc.getPersistentData();
        for (String key : new String[]{StoryManager.NPC, StoryManager.FOR, "NsnStoryFoe", StoryQuest.HIT, StoryQuest.FLOOR,
                StoryQuest.FLOOR_SCENE, StoryQuest.GENTLE, StoryQuest.TALK, StoryPower.HP, StoryPower.ARMOR}) tag.remove(key);
        net.minecraft.network.chat.Component name = npc.getCustomName();
        npc.setVariant(npc.getVariant());   // their own health and armor again: the duel's match is over
        if (name != null) npc.setCustomName(name);
        npc.setTarget(null);
        npc.setInvulnerable(false);
        npc.setNoAi(false);
        npc.setHealth(npc.getMaxHealth());
    }

    /** A character killed while the player was after them: their road ends there. */
    @SubscribeEvent
    public static void died(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof NarutoNpcEntity npc) || npc.level().isClientSide()) return;
        String tag = npc.getPersistentData().getString(StoryManager.NPC), owner = npc.getPersistentData().getString(StoryManager.FOR);
        if (!tag.startsWith("rec_") || owner.isEmpty()) return;
        ServerPlayer player = npc.getServer().getPlayerList().getPlayer(UUID.fromString(owner));
        if (player == null) return;
        String id = tag.substring(4);
        set(player, id, "dead");
        CompoundTag data = StoryManager.data(player);
        if (id.equals(data.getString(ACTIVE))) {
            data.remove(ACTIVE);
            data.remove(StoryQuest.GOAL);
            data.putString("Objective", "ch5_red");
        }
        player.sendSystemMessage(ModText.text("story.rec.died", npc.getVariant().displayComponent()).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** rec_after: back to the organisation page. */
    static void after(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        data.remove(StoryQuest.GOAL);
        data.putString("Objective", "ch5_red");
    }
}
