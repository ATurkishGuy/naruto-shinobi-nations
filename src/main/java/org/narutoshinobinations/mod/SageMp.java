package org.narutoshinobinations.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Self-test mode "sagemp" (client/SageMpClient, a second client joins over LAN as in "herbmp"): the senjutsu parts that
 * need two real players. The host's client sees the guest's sage marks and Curse Mark; Katsuyu's pieces cling to an ally,
 * five more are sent, chakra flows through them, they heal; Mystical Palm heals more from a slug sage.
 */
public final class SageMp {
    private SageMp() {
    }

    static float before;
    static int chakraBefore;

    static ServerPlayer host(MinecraftServer server) {
        return HerbMp.host(server);
    }

    static ServerPlayer guest(MinecraftServer server) {
        return HerbMp.guest(server);
    }

    /** Both of Konoha (allies), far out on a stone floor, facing each other two blocks apart, in daylight. */
    public static void setup(MinecraftServer server) {
        ServerPlayer host = host(server), guest = guest(server);
        ServerLevel level = server.overworld();
        int x = (int) host.getX() + 6000, z = (int) host.getZ();
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(x - 6, y - 1, z - 6), new BlockPos(x + 6, y + 4, z + 6))) {
            level.setBlock(pos, pos.getY() < y ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        level.setDayTime(6000);
        for (ServerPlayer p : new ServerPlayer[]{host, guest}) {
            p.setGameMode(GameType.SURVIVAL);
            PlayerNinjaProgressData.setVillage(p, ShinobiVillage.LEAF);
            PlayerSkillData.setLevel(p, SkillType.NINJUTSU, 100);
            PlayerSkillData.restoreChakra(p, 100000);
        }
        host.teleportTo(level, x + 0.5, y, z - 1.0, 0, 10);      // looking south
        guest.teleportTo(level, x + 0.5, y, z + 1.5, 180, 0);    // looking north, at the host
        HerbCheck.passed = HerbCheck.failed = 0;
    }

    /** The guest opens Sage Mode in front of the host. */
    public static void openMode(MinecraftServer server) {
        ServerPlayer guest = guest(server);
        Senjutsu.set(guest, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
        Senjutsu.setEnergy(guest, Senjutsu.MAX_ENERGY);
        HerbCheck.check("mp_guest_opens_the_mode", Senjutsu.open(guest), "open");
    }

    /** The host walks out of sight and back: the marks must come again when the guest is seen anew (SageExtras.onTrack). */
    public static void away(MinecraftServer server) {
        ServerPlayer host = host(server);
        host.teleportTo(host.serverLevel(), host.getX() + 400, host.getY() + 40, host.getZ(), 0, 10);
        host.getAbilities().flying = true;
        host.getAbilities().mayfly = true;
        host.onUpdateAbilities();
    }

    public static void back(MinecraftServer server) {
        ServerPlayer host = host(server);
        host.teleportTo(host.serverLevel(), host.getX() - 400, host.getY() - 40, host.getZ(), 0, 10);
        host.getAbilities().flying = false;
        host.getAbilities().mayfly = false;
        host.onUpdateAbilities();
    }

    /** The guest's sage mode closed, the Curse Mark woken instead. */
    public static void curse(MinecraftServer server) {
        ServerPlayer guest = guest(server);
        Senjutsu.close(guest, false);
        CurseMark.data(guest).putBoolean("Has", true);
        CurseMark.toggle(guest, false);
    }

    /** The host, a perfect slug sage, splits Katsuyu in the allies' mode. */
    public static void katsuyu(MinecraftServer server) {
        ServerPlayer host = host(server), guest = guest(server);
        CurseMark.close(guest);
        guest.removeAllEffects();
        Senjutsu.set(host, Senjutsu.Path.SLUG, Senjutsu.PERFECT);
        PlayerSkillData.setLevel(host, SkillType.SENJUTSU, 750);   // 50 pieces
        Senjutsu.setEnergy(host, Senjutsu.MAX_ENERGY);
        Senjutsu.open(host);
        SlugPath.data(host).putBoolean("KatsuyuAllies", true);
        boolean split = SlugPath.split(host);
        SlugPath.Bond bond = SlugPath.BONDS.get(host.getUUID());
        int onGuest = bond == null ? 0 : bond.pieces.getOrDefault(guest.getUUID(), 0);
        HerbCheck.check("mp_katsuyu_clings_to_the_ally", split && onGuest > 0, onGuest + " pieces on the guest of " + (bond == null ? 0 : bond.pieces.values().stream().mapToInt(i -> i).sum()));
        guest.setHealth(10.0F);
        before = guest.getHealth();
    }

    /** The pieces heal the ally; five more go over; chakra flows from the host through them. */
    public static void katsuyuWork(MinecraftServer server) {
        ServerPlayer host = host(server), guest = guest(server);
        HerbCheck.check("mp_katsuyu_heals_the_ally", guest.getHealth() > before, "health " + before + " -> " + guest.getHealth());
        boolean rider = guest.getPassengers().stream().anyMatch(e -> e instanceof SageBeastEntity b && b.kind() == SageBeastEntity.Kind.KATSUYU_SMALL);
        HerbCheck.check("mp_katsuyu_rides_the_ally", rider, "a piece on the guest's head");
        SlugPath.Bond bond = SlugPath.BONDS.get(host.getUUID());
        int was = bond == null ? 0 : bond.pieces.getOrDefault(guest.getUUID(), 0);
        boolean sent = bond != null && SlugPath.send(host, guest);
        int now = bond == null ? 0 : bond.pieces.getOrDefault(guest.getUUID(), 0);
        HerbCheck.check("mp_katsuyu_five_more_sent", sent && now == was + 5, was + " -> " + now);
        PlayerSkillData.consumeChakra(guest, PlayerSkillData.getChakra(guest) / 2);
        chakraBefore = PlayerSkillData.getChakra(guest);
        ItemStack split = new ItemStack(SageRealm.KATSUYU_SPLIT.get());
        host.setItemInHand(InteractionHand.MAIN_HAND, split);
        for (int i = 0; i < 3; i++) split.getItem().onUseTick(host.level(), host, split, 0);   // three seconds held
        HerbCheck.check("mp_katsuyu_carries_chakra", PlayerSkillData.getChakra(guest) > chakraBefore, "guest chakra " + chakraBefore + " -> " + PlayerSkillData.getChakra(guest));
        host.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (bond != null) SlugPath.recall(server, bond, "message.sage.katsuyu.recalled");
    }

    /** Mystical Palm from a slug sage with the mode open, on the guest standing in front. */
    public static void palm(MinecraftServer server) {
        ServerPlayer host = host(server), guest = guest(server);
        guest.setHealth(6.0F);
        guest.getFoodData().setFoodLevel(10);   // no natural regeneration to blur the count
        before = guest.getHealth();
        boolean cast = LegacySkillJutsuManager.cast(host, JutsuType.MEDICAL_MYSTICAL_PALM);
        HerbCheck.check("mp_mystical_palm_on_the_ally", cast, "channel started");
    }

    static float healedInMode;

    /** Three seconds of the palm with the mode open measured; now the same with the mode closed. */
    public static void palmClosed(MinecraftServer server) {
        ServerPlayer host = host(server), guest = guest(server);
        healedInMode = guest.getHealth() - before;
        Senjutsu.close(host, false);
        guest.setHealth(6.0F);
        before = guest.getHealth();
    }

    public static void palmEnd(MinecraftServer server) {
        ServerPlayer host = host(server), guest = guest(server);
        float closed = guest.getHealth() - before;
        HerbCheck.check("mp_slug_sage_palm_heals_more", healedInMode > closed * 1.3F, "three seconds of the palm: " + healedInMode + " in the mode, " + closed + " with it closed");
        LegacySkillJutsuManager.cast(host, JutsuType.MEDICAL_MYSTICAL_PALM);   // let go
        DevSelfTest.say("sagemp: " + HerbCheck.passed + " passed, " + HerbCheck.failed + " failed");
    }
}
