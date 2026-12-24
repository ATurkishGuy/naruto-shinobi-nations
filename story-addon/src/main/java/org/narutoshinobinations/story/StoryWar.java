package org.narutoshinobinations.story;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoNpcEntity;
import org.narutoshinobinations.mod.NarutoNpcPopulationManager;
import org.narutoshinobinations.mod.NarutoNpcVariant;
import org.narutoshinobinations.mod.PlayerNinjaProgressData;
import org.narutoshinobinations.mod.ShinobiCivilianEntity;
import org.narutoshinobinations.mod.ShinobiDimensions;
import org.narutoshinobinations.mod.ShinobiMapZones;
import org.narutoshinobinations.mod.ShinobiVillage;
import org.narutoshinobinations.mod.VillageRuinData;

/**
 * The Red Road's war (HIKAYE_BOLUM5_6_PLAN.md 4, chapter 6A). Declared from the story panel: the five villages unite
 * and meet the player and the organisation on the Red Plain in three rounds (their shinobi from five fronts, then their
 * best, then the Kage and those the player could not win over). Won, the panel lists the villages: one by one the
 * player's army falls on them and they burn and blow apart until no defender stands; then the village is ruined for good.
 * Dying restarts the round (or the raid). Never more than about thirty foes at once.
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID)
public final class StoryWar {
    static final String WAR = "War", ROUND = "WarRound", RAID = "Raid", RAID_T = "RaidT", RETRY = "WarRetry";
    static final String FOE = "war_foe", CMD = "war_cmd", RAID_FOE = "raid_foe";

    record Side(ShinobiVillage village, ShinobiMapZones.Zone zone, NarutoNpcVariant genin, NarutoNpcVariant chunin, NarutoNpcVariant jonin,
                List<NarutoNpcVariant> best) {
    }

    static final List<Side> SIDES = List.of(
            new Side(ShinobiVillage.LEAF, ShinobiMapZones.Zone.KONOHA, NarutoNpcVariant.LEAF_GENIN, NarutoNpcVariant.LEAF_CHUNIN, NarutoNpcVariant.LEAF_JONIN,
                    List.of(NarutoNpcVariant.TSUNADE, NarutoNpcVariant.NARUTO, NarutoNpcVariant.KAKASHI)),
            new Side(ShinobiVillage.SAND, ShinobiMapZones.Zone.SUNAGAKURE, NarutoNpcVariant.SAND_GENIN, NarutoNpcVariant.SAND_CHUNIN, NarutoNpcVariant.SAND_JONIN,
                    List.of(NarutoNpcVariant.GAARA, NarutoNpcVariant.TEMARI, NarutoNpcVariant.KANKURO)),
            new Side(ShinobiVillage.MIST, ShinobiMapZones.Zone.KIRIGAKURE, NarutoNpcVariant.MIST_GENIN, NarutoNpcVariant.MIST_CHUNIN, NarutoNpcVariant.MIST_JONIN,
                    List.of(NarutoNpcVariant.MEI, NarutoNpcVariant.CHOJURO, NarutoNpcVariant.AO)),
            new Side(ShinobiVillage.CLOUD, ShinobiMapZones.Zone.KUMOGAKURE, NarutoNpcVariant.CLOUD_GENIN, NarutoNpcVariant.CLOUD_CHUNIN, NarutoNpcVariant.CLOUD_JONIN,
                    List.of(NarutoNpcVariant.RAIKAGE, NarutoNpcVariant.KILLER_B, NarutoNpcVariant.DARUI)),
            new Side(ShinobiVillage.STONE, ShinobiMapZones.Zone.IWAGAKURE, NarutoNpcVariant.STONE_GENIN, NarutoNpcVariant.STONE_CHUNIN, NarutoNpcVariant.STONE_JONIN,
                    List.of(NarutoNpcVariant.ONOKI, NarutoNpcVariant.KUROTSUCHI, NarutoNpcVariant.AKATSUCHI)));

    private StoryWar() {
    }

    static Side side(String key) {
        for (Side s : SIDES) if (s.village.key().equals(key)) return s;
        return null;
    }

    /** "" (not declared), "battle" (the Red Plain), "campaign" (the villages), "done". */
    static String state(ServerPlayer player) {
        return StoryManager.data(player).getString(WAR);
    }

    /** The panel's war rows: "war|state|round|raid", then "vil|key|standing/attacked/ruined". */
    static List<String> rows(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        List<String> rows = new ArrayList<>();
        rows.add("war|" + state(player) + "|" + data.getInt(ROUND) + "|" + data.getString(RAID));
        VillageRuinData ruins = VillageRuinData.get(player.getServer());
        for (Side s : SIDES) {
            String st = ruins.isRuined(s.village) ? "ruined" : s.village.key().equals(data.getString(RAID)) ? "attacked" : "standing";
            rows.add("vil|" + s.village.key() + "|" + st);
        }
        return rows;
    }

    // ---------------------------------------------------------------- the declaration and the Red Plain

    /** From the panel: the question first (a scene with "yes" and "not yet"). */
    static void declare(ServerPlayer player) {
        if (!StoryRecruits.open(player) || !state(player).isEmpty() || !StoryManager.data(player).getString("Scene").isEmpty()
                || !StoryManager.data(player).getString(StoryRecruits.ACTIVE).isEmpty()) return;
        StoryManager.play(player, "war_declare");
    }

    /** war_start: war on the five villages; to the Red Plain with the organisation; the first round. */
    static void start(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        data.putString(WAR, "battle");
        PlayerNinjaProgressData.setDeclaredWar(player, true);
        StoryManager.run(player, "stage:ch6_red");
        StoryPlaces.teleport(player, "field");
        army(player);
        data.putInt(ROUND, 0);   // the first round comes when the plain's scene is read (war_field)
    }

    /** The organisation, brought beside the player and set loose on everything around them (children aside). */
    static void army(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int i = 0;
        for (StoryRecruits.Candidate c : StoryRecruits.ALL) {
            if (!StoryRecruits.state(player, c.id()).equals("joined")) continue;
            double a = Math.PI * 2 * i++ / 18.0D;
            BlockPos at = StoryManager.World.surface(level, (int) (player.getX() + Math.cos(a) * 4), (int) (player.getZ() + Math.sin(a) * 4));
            NarutoNpcEntity npc = NarutoNpcPopulationManager.bringUnique(level, c.variant(), at);
            if (npc == null) continue;
            npc.setHealth(npc.getMaxHealth());
            npc.setNoAi(false);
            npc.setInvulnerable(false);
            npc.assignOrder(player, NarutoNpcEntity.ShinobiOrder.ATTACK_ALL, null);
        }
    }

    /** Where the war waits for a player who left it: the Red Plain, or the village under attack; null between them. */
    static BlockPos target(ServerPlayer player) {
        Side s = side(StoryManager.data(player).getString(RAID));
        if (s != null) return s.zone.horizontalCenter();
        return state(player).equals("battle") && StoryPlaces.sameLevel(player, "field") ? StoryPlaces.pos(player, "field") : null;
    }

    /** One of five fronts round a centre: north, then clockwise. */
    private static BlockPos front(ServerLevel level, BlockPos center, int i, int radius) {
        double a = Math.PI * 2 * i / 5.0D - Math.PI / 2;
        return StoryManager.World.surface(level, (int) (center.getX() + Math.cos(a) * radius), (int) (center.getZ() + Math.sin(a) * radius));
    }

    /** war_round:N. 1: five of each village; 2: their seasoned; 3: the Kage, one of their best, and those who refused the player. */
    static void round(ServerPlayer player, int r) {
        CompoundTag data = StoryManager.data(player);
        data.putInt(ROUND, r);
        data.putString("Objective", "war_round" + r);
        ServerLevel level = player.serverLevel();
        StoryManager.tagged(player, FOE, 512).forEach(Entity::discard);
        BlockPos center = StoryPlaces.pos(player, "field");
        if (center == null) center = player.blockPosition();
        for (int i = 0; i < SIDES.size(); i++) {
            Side s = SIDES.get(i);
            BlockPos at = front(level, center, i, 28);
            if (r == 1) {
                for (int k = 0; k < 5; k++) foe(player, level, k < 4 ? s.genin : s.chunin, near(level, at, k), FOE, false);
            } else if (r == 2) {
                for (int k = 0; k < 5; k++) foe(player, level, k < 3 ? s.chunin : s.jonin, near(level, at, k), FOE, false);
            } else {
                for (NarutoNpcVariant v : s.best.subList(0, 2)) commander(player, level, v, near(level, at, v.ordinal()), CMD);
            }
        }
        if (r == 3) {   // the ones who said no stand with the villages now
            int k = 0;
            for (StoryRecruits.Candidate c : StoryRecruits.ALL) {
                if (StoryRecruits.state(player, c.id()).equals("refused")) commander(player, level, c.variant(), near(level, front(level, center, k++ % 5, 24), k), CMD);
            }
        }
        player.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    private static BlockPos near(ServerLevel level, BlockPos at, int k) {
        return StoryManager.World.surface(level, at.getX() + (k % 3) * 2 - 2, at.getZ() + (k / 3) * 2 - 1);
    }

    /** A shinobi of the villages for this fight (a story foe: near the player's own strength, like every story foe). */
    private static void foe(ServerPlayer player, ServerLevel level, NarutoNpcVariant variant, BlockPos at, String tag, boolean boss) {
        NarutoNpcEntity npc = StoryManager.character(level, player, variant, tag, "", at);
        if (npc == null) return;
        npc.setCustomNameVisible(false);
        arm(player, npc, boss);
        level.addFreshEntity(npc);
        npc.setTarget(player);
    }

    /** A named one (the one unique character, brought here), leading their side. */
    private static void commander(ServerPlayer player, ServerLevel level, NarutoNpcVariant variant, BlockPos at, String tag) {
        for (StoryRecruits.Candidate c : StoryRecruits.ALL) {   // the player's own (bought or won over) never fight for the villages
            if (c.variant() == variant && StoryRecruits.state(player, c.id()).equals("joined")) return;
        }
        StoryRomance.Heroine heroine = StoryRomance.of(variant);
        if (heroine != null && StoryRomance.tag(player, heroine.id()).getBoolean("Loyal")) return;   // she chose him (StoryRomance)
        if (StoryManager.tagged(player, tag, 512).stream().anyMatch(n -> n.getVariant() == variant)) return;   // already on this field
        NarutoNpcEntity npc = NarutoNpcPopulationManager.bringUnique(level, variant, at);
        if (npc == null) return;   // dead for good already
        npc.clearOrder(player);
        npc.getPersistentData().putString(StoryManager.NPC, tag);
        npc.getPersistentData().putString(StoryManager.FOR, player.getUUID().toString());
        npc.setNoAi(false);
        npc.setInvulnerable(false);
        arm(player, npc, true);
        npc.setTarget(player);
    }

    private static void arm(ServerPlayer player, NarutoNpcEntity npc, boolean boss) {
        StoryPower.match(player, npc, boss ? 1.6D : 0.6D);
        npc.getPersistentData().putFloat(StoryQuest.HIT, boss ? 0.12F : 0.07F);
        if (!boss) npc.getPersistentData().putBoolean("NsnStoryNoJutsu", true);
    }

    /** war_won: the Red Plain is the player's; on to the villages. */
    static void won(ServerPlayer player) {
        CompoundTag data = StoryManager.data(player);
        data.putString(WAR, "campaign");
        data.putString("Objective", "war_campaign");
        calm(player);
        StoryManager.run(player, "stage:ch6_red_campaign");
    }

    // ---------------------------------------------------------------- the villages

    /** From the panel (already confirmed twice there): the village's scene, then the raid. */
    static void askRaid(ServerPlayer player, String key) {
        Side s = side(key);
        CompoundTag data = StoryManager.data(player);
        if (s == null || !state(player).equals("campaign") || !data.getString(RAID).isEmpty() || !data.getString("Scene").isEmpty()
                || VillageRuinData.get(player.getServer()).isRuined(s.village)) return;
        StoryManager.play(player, "raid_" + key);
    }

    /** raid_start:key: to the village with the army; the defenders; the fire begins. */
    static void raid(ServerPlayer player, String key) {
        Side s = side(key);
        ServerLevel level = player.getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        if (s == null || level == null) return;
        CompoundTag data = StoryManager.data(player);
        data.putString(RAID, key);
        data.putInt(RAID_T, 0);
        data.putString("Objective", "war_raid");
        VillageRuinData.get(player.getServer()).setAttacked(s.village, true);
        BlockPos center = s.zone.horizontalCenter();
        BlockPos at = StoryManager.World.surface(level, center.getX(), center.getZ() + 24);
        player.teleportTo(level, at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 180.0F, 5.0F);
        army(player);
        defenders(player, s);
        BlockPos heart = StoryManager.World.surface(level, center.getX(), center.getZ());
        org.narutoshinobinations.mod.ShinobiCivilians.fill(level, heart, s.village, 18);   // its people: the fire finds them at home
    }

    private static void defenders(ServerPlayer player, Side s) {
        ServerLevel level = player.serverLevel();
        StoryManager.tagged(player, RAID_FOE, 512).forEach(n -> {
            if (!n.getVariant().unique()) n.discard();
        });
        BlockPos center = StoryManager.World.surface(level, s.zone.horizontalCenter().getX(), s.zone.horizontalCenter().getZ());
        for (int k = 0; k < 8; k++) foe(player, level, k < 5 ? s.chunin : s.jonin, front(level, center, k % 5, 8 + k), RAID_FOE, false);
        for (NarutoNpcVariant v : s.best) commander(player, level, v, front(level, center, v.ordinal() % 5, 6), RAID_FOE);
    }

    /** While a raid lasts: fires on the roofs every second, a blast every five; never right on the player. */
    private static void burn(ServerPlayer player, Side s) {
        ServerLevel level = player.serverLevel();
        if (!level.dimension().equals(ShinobiDimensions.SHINOBI_WORLD)) return;
        CompoundTag data = StoryManager.data(player);
        int t = data.getInt(RAID_T) + 1;
        data.putInt(RAID_T, t);
        if (t <= 3) player.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0F, 0.8F);   // the village's alarm
        for (int i = 0; i < 5; i++) fire(level, s, player.blockPosition(), 80);
        for (NarutoNpcEntity ally : level.getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(96.0D),
                n -> n.isAlive() && player.getUUID().equals(n.getCommanderUuid()))) {   // the organisation sets the village alight round them
            if (level.random.nextFloat() > 0.6F) continue;
            BlockPos at = ally.blockPosition().offset(level.random.nextInt(9) - 4, 0, level.random.nextInt(9) - 4);
            if (s.zone.contains(at) && org.narutoshinobinations.mod.WarFireBlock.igniteOnSurface(level, at.getX(), at.getZ(), 0)) {
                level.playSound(null, at, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 0.8F, 0.9F);
            }
        }
        if (t % 2 == 0) blast(level, s, player.blockPosition(), 80);   // the village blows apart while it is fought for
        if (t % 4 == 0) blast(level, s, player.blockPosition(), 80);
    }

    private static void fire(ServerLevel level, Side s, BlockPos around, int radius) {
        int x = around.getX() + level.random.nextInt(radius * 2 + 1) - radius, z = around.getZ() + level.random.nextInt(radius * 2 + 1) - radius;
        BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
        if (!s.zone.contains(top) || !level.hasChunkAt(top)) return;
        org.narutoshinobinations.mod.WarFireBlock.ignite(level, top, 0);   // any roof, any wall: stone and sand burn too
    }

    private static void blast(ServerLevel level, Side s, BlockPos around, int radius) {
        for (int attempt = 0; attempt < 6; attempt++) {
            int x = around.getX() + level.random.nextInt(radius * 2 + 1) - radius, z = around.getZ() + level.random.nextInt(radius * 2 + 1) - radius;
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
            if (!s.zone.contains(top) || !level.hasChunkAt(top) || top.distSqr(around) < 14 * 14) continue;
            explode(level, x + 0.5D, top.getY(), z + 0.5D);
            return;
        }
    }

    /** A blast that breaks and burns like TNT but sends no particles to anyone (no smoke, no flash): only its sound. */
    private static void explode(ServerLevel level, double x, double y, double z) {
        net.minecraft.world.level.Explosion explosion = new net.minecraft.world.level.Explosion(level, null, null, null, x, y, z, 4.0F, true,
                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
        if (net.minecraftforge.event.ForgeEventFactory.onExplosionStart(level, explosion)) return;
        explosion.explode();
        explosion.finalizeExplosion(false);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 0.8F + level.random.nextFloat() * 0.3F);
    }

    /** raid_ruin:key: the last defender is down: the village burns out; who is still inside dies in the fire. */
    static void ruin(ServerPlayer player, String key) {
        Side s = side(key);
        if (s == null || !player.level().dimension().equals(ShinobiDimensions.SHINOBI_WORLD)) return;
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < 6; i++) blast(level, s, player.blockPosition(), 80);
        for (int i = 0; i < 40; i++) fire(level, s, player.blockPosition(), 80);
        for (ShinobiCivilianEntity c : level.getEntitiesOfClass(ShinobiCivilianEntity.class, player.getBoundingBox().inflate(200.0D),
                c -> c.village() == s.village)) {
            c.setRemainingFireTicks(400);
            c.hurt(level.damageSources().inFire(), 1000.0F);
        }
        for (NarutoNpcEntity n : level.getEntitiesOfClass(NarutoNpcEntity.class, player.getBoundingBox().inflate(200.0D),
                n -> !n.getVariant().unique() && n.getCommanderUuid() == null && org.narutoshinobinations.mod.VillageAffiliation.of(n.getVariant()) == s.village)) {
            n.setRemainingFireTicks(400);
            n.hurt(level.damageSources().inFire(), 1000.0F);
        }
        VillageRuinData ruins = VillageRuinData.get(player.getServer());
        ruins.ruin(s.village);
        CompoundTag data = StoryManager.data(player);
        data.remove(RAID);
        data.putString("Objective", "war_campaign");
        calm(player);
        if (ruins.ruined().size() >= SIDES.size()) {
            data.putString(WAR, "done");
            StoryManager.play(player, "war_end");
        }
    }

    // ---------------------------------------------------------------- watching

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (StoryManager.mode(player) != StoryManager.STORY) return;
        CompoundTag data = StoryManager.data(player);
        String war = data.getString(WAR);
        if (war.isEmpty() || !data.getString("Scene").isEmpty() || data.getBoolean(RETRY)) return;
        if (war.equals("battle") && data.getInt(ROUND) == 0) return;   // the plain's scene first
        if (!player.level().dimension().equals(ShinobiDimensions.SHINOBI_WORLD)) return;   // nothing is won from elsewhere
        if (war.equals("battle")) {
            BlockPos field = StoryPlaces.pos(player, "field");
            if (field == null || player.blockPosition().distSqr(field) > 120 * 120) return;   // walked off the plain: the fight waits
            boolean left = StoryManager.tagged(player, FOE, 512).stream().anyMatch(Entity::isAlive)
                    || StoryManager.tagged(player, CMD, 512).stream().anyMatch(Entity::isAlive);
            if (!left) StoryManager.play(player, data.getInt(ROUND) < 3 ? "war_round" + (data.getInt(ROUND) + 1) : "war_won");
        } else if (war.equals("campaign") && data.getString(RAID).isEmpty()
                && VillageRuinData.get(player.getServer()).ruined().size() >= SIDES.size()) {
            data.putString(WAR, "done");
            StoryManager.play(player, "war_end");
        } else if (war.equals("campaign") && !data.getString(RAID).isEmpty()) {
            Side s = side(data.getString(RAID));
            if (s == null || !s.zone.contains(player.blockPosition())
                    || player.blockPosition().distSqr(s.zone.horizontalCenter().atY(player.getBlockY())) > 96 * 96) return;   // the raid is at the village's heart
            burn(player, s);
            if (data.getInt(RAID_T) > 10 && StoryManager.tagged(player, RAID_FOE, 512).stream().noneMatch(Entity::isAlive)) {
                StoryManager.play(player, "raid_" + s.village.key() + "_fall");
            }
        }
    }

    /** Fallen in the battle or a raid: the round (or the raid) begins again where the player wakes. */
    @SubscribeEvent
    public static void died(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.level().isClientSide && StoryManager.mode(player) == StoryManager.STORY) {
            String war = state(player);
            if (war.equals("battle") || (war.equals("campaign") && !StoryManager.data(player).getString(RAID).isEmpty())) {
                StoryManager.data(player).putBoolean(RETRY, true);
            }
        }
    }

    /** Logged out mid-war: the organisation stops where it stands (no army left loose on the world). */
    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !state(player).isEmpty()) calm(player);
    }

    /** The organisation, after a fight or while the player is away: guarding where they stand. */
    static void calm(ServerPlayer player) {
        for (ServerLevel level : player.getServer().getAllLevels()) {
            for (Entity e : level.getAllEntities()) {
                if (e instanceof NarutoNpcEntity n && player.getUUID().equals(n.getCommanderUuid())) {
                    n.assignOrder(player, NarutoNpcEntity.ShinobiOrder.GUARD, n.blockPosition());
                }
            }
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !StoryManager.data(player).getBoolean(RETRY)) return;
        CompoundTag data = StoryManager.data(player);
        data.remove(RETRY);
        data.putString("Scene", "");   // a scene of the lost fight no longer waits
        player.sendSystemMessage(ModText.text("story.war.retry").withStyle(ChatFormatting.DARK_RED));
        if (state(player).equals("battle")) {
            StoryPlaces.teleport(player, "field");
            StoryManager.tagged(player, CMD, 512).forEach(n -> n.setHealth(n.getMaxHealth()));
            army(player);
            round(player, Math.max(1, data.getInt(ROUND)));   // (dying before the first round still begins it)
        } else if (!data.getString(RAID).isEmpty()) {
            raid(player, data.getString(RAID));
        }
    }
}
