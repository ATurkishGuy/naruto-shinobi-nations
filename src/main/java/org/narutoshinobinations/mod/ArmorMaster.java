package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * The three ways to armour (user, 24 Dec 2026): the village gives the set of one's rank, the armour master sews a
 * character's set from scraps of cloth and Ryo, and a legendary set is won in a duel with the one who wears it.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class ArmorMaster {
    /** The masters and the village each works for; Kakuzu, who sews himself, works for the Akatsuki (no village). */
    private static final Map<NarutoNpcVariant, ShinobiVillage> MASTERS = new EnumMap<>(NarutoNpcVariant.class);

    static {
        MASTERS.put(NarutoNpcVariant.TENTEN, ShinobiVillage.LEAF);
        MASTERS.put(NarutoNpcVariant.KOTETSU_HAGANE, ShinobiVillage.LEAF);
        MASTERS.put(NarutoNpcVariant.KANKURO, ShinobiVillage.SAND);
        MASTERS.put(NarutoNpcVariant.MATSURI, ShinobiVillage.SAND);
        MASTERS.put(NarutoNpcVariant.UTAKATA, ShinobiVillage.MIST);
        MASTERS.put(NarutoNpcVariant.NAMIHA_YUKI, ShinobiVillage.MIST);
        MASTERS.put(NarutoNpcVariant.KARUI, ShinobiVillage.CLOUD);
        MASTERS.put(NarutoNpcVariant.OMOI, ShinobiVillage.CLOUD);
        MASTERS.put(NarutoNpcVariant.KUROTSUCHI, ShinobiVillage.STONE);
        MASTERS.put(NarutoNpcVariant.GENZAN_IWAGANE, ShinobiVillage.STONE);
        MASTERS.put(NarutoNpcVariant.KAKUZU, null);
    }

    /** Legendary sets won in a duel, and with whom. The Kage robes come with the office instead. */
    private static final Map<ShinobiArmorSet, NarutoNpcVariant> TRIALS = new EnumMap<>(Map.of(
            ShinobiArmorSet.MADARA, NarutoNpcVariant.MADARA,
            ShinobiArmorSet.HASHIRAMA, NarutoNpcVariant.HASHIRAMA,
            ShinobiArmorSet.SAMURAI, NarutoNpcVariant.MIFUNE));

    /** What the master can do about a set for this player. */
    public enum Way { BUY, SEW, TRIAL, KAGE, RANK }

    private static final int[] CLOTH = {2, 4, 3, 2};   // helmet, chestplate, leggings, boots
    static final String FOE = "NsnArmorTrial";          // on the one fought in a duel: the player's id
    private static final double LEAVE = 96;

    private ArmorMaster() {
    }

    public static boolean isMaster(NarutoNpcEntity npc) {
        return MASTERS.containsKey(npc.getVariant()) && !npc.isShadowClone() && !isFoe(npc);
    }

    static MutableComponent names(ShinobiVillage village) {
        MutableComponent all = Component.empty();
        MASTERS.forEach((variant, of) -> {
            if (of == village) all.append(all.getSiblings().isEmpty() ? "" : ", ").append(variant.displayComponent());
        });
        return all;
    }

    /** Scraps for one piece. */
    public static int cloth(ArmorItem.Type type) {
        return CLOTH[type.ordinal()];
    }

    public static NarutoNpcVariant rival(ShinobiArmorSet set) {
        return TRIALS.get(set);
    }

    // ---------------------------------------------------------------- what the village gives

    static boolean earned(ServerPlayer player, ShinobiArmorSet set) {
        return PlayerNinjaProgressData.armor(player).getBoolean("Got_" + set.key());
    }

    private static void markEarned(ServerPlayer player, ShinobiArmorSet set) {
        PlayerNinjaProgressData.armor(player).putBoolean("Got_" + set.key(), true);
    }

    /** The sets that go with the player's rank, office and organisation now. */
    static List<ShinobiArmorSet> due(ShinobiVillage village, NinjaRank rank, BuiltInOrganization organization) {
        List<ShinobiArmorSet> sets = new ArrayList<>();
        if (village != null && rank.ordinal() >= NinjaRank.GENIN.ordinal()) {
            NinjaRank worn = rank.ordinal() >= NinjaRank.JONIN.ordinal() ? NinjaRank.JONIN : rank;
            sets.add(ShinobiArmorSet.valueOf(village.name() + "_" + worn.name()));
            if (rank.ordinal() >= NinjaRank.ANBU.ordinal()) sets.add(ShinobiArmorSet.ANBU);
            if (rank == NinjaRank.KAGE) sets.add(robe(village));
        }
        if (organization == BuiltInOrganization.AKATSUKI) sets.add(ShinobiArmorSet.AKATSUKI);
        if (organization == BuiltInOrganization.SOUND) sets.add(ShinobiArmorSet.SOUND_JONIN);
        return sets;
    }

    private static ShinobiArmorSet robe(ShinobiVillage village) {
        return switch (village) {
            case LEAF -> ShinobiArmorSet.HOKAGE;
            case SAND -> ShinobiArmorSet.KAZEKAGE;
            case MIST -> ShinobiArmorSet.MIZUKAGE;
            case CLOUD -> ShinobiArmorSet.RAIKAGE;
            case STONE -> ShinobiArmorSet.TSUCHIKAGE;
        };
    }

    static void tick(ServerPlayer player) {
        if (player.tickCount % 20 != 7 || player.isSpectator() || !player.isAlive()) return;
        if (villageGives(player)) {
            for (ShinobiArmorSet set : due(PlayerNinjaProgressData.village(player), PlayerNinjaProgressData.rank(player), AffiliationManager.organizationOf(player))) {
                if (!earned(player, set)) give(player, set, "message.armor.gift");
            }
        }
        trial(player);
    }

    private static boolean villageGives(ServerPlayer player) {
        return ShinobiWorldSettingsData.get(player.serverLevel()).villageArmor();
    }

    /** The whole set, once; a lost piece is bought from the master afterwards. */
    static void give(ServerPlayer player, ShinobiArmorSet set, String message) {
        markEarned(player, set);
        for (ArmorItem.Type type : ShinobiArmorSet.TYPES) player.getInventory().placeItemBackInInventory(new ItemStack(set.item(type)));
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        player.sendSystemMessage(ModText.text(message, set.displayName()).withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(ModText.text("message.armor.lost", names(village)).withStyle(ChatFormatting.GRAY));
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1);
    }

    // ---------------------------------------------------------------- cloth

    /** Scraps from a shinobi a player killed with their own hands; never from the player's own village or clones. */
    static void dropOnDeath(NarutoNpcEntity npc, ServerPlayer player) {
        if (npc.isShadowClone() || npc.isWorker() || isFoe(npc)) return;
        ShinobiArmorSet set = ShinobiArmorSet.forNpc(npc.getVariant());
        if (set == null || set.tier() == ShinobiArmorSet.Tier.LEGENDARY) return;
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (village != null && village == VillageAffiliation.of(npc.getVariant()) || npc.isOwnedBy(player)) return;
        boolean known = npc.getVariant().unique();
        double chance = (known ? 1.0D : 0.25D) * ShinobiWorldSettingsData.get(player.serverLevel()).armorDropPercent() / 100.0D;
        if (npc.getRandom().nextDouble() >= chance) return;
        // one who never comes back leaves enough for the whole set
        boolean last = known && !NarutoNpcPopulationManager.uniqueRespawn.test(player.serverLevel(), npc.getVariant());
        npc.spawnAtLocation(ArmorClothItem.of(set, last ? 11 : known ? 3 : 2));
    }

    // ---------------------------------------------------------------- the master's shop

    /** How this player comes by a set, or null when the master does not show it. */
    static Way way(ServerPlayer player, ShinobiArmorSet set) {
        if (earned(player, set) && villageGives(player)) return Way.BUY;
        if (TRIALS.containsKey(set)) return Way.TRIAL;
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (set.tier() == ShinobiArmorSet.Tier.LEGENDARY) return village != null && set == robe(village) ? Way.KAGE : null;
        if (set.tier() == ShinobiArmorSet.Tier.CHARACTER || ArmorClothItem.count(player, set) > 0) return Way.SEW;
        return village != null && set.key().startsWith(village.name().toLowerCase(java.util.Locale.ROOT) + "_") ? Way.RANK : null;
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || event.getEntity().isShiftKeyDown()) return;
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof NarutoNpcEntity npc) || !isMaster(npc)) return;
        if (npc.getCommanderUuid() != null || npc.isHostileTo(player)) return;
        // missions come first with a shinobi of one's own village (the shop is a button there), unless cloth is in hand
        boolean own = PlayerNinjaProgressData.village(player) != null && PlayerNinjaProgressData.village(player) == MASTERS.get(npc.getVariant());
        if (own && !(event.getItemStack().getItem() instanceof ArmorClothItem)
                && (PlayerMissionData.hasActive(player) ? PlayerMissionData.canTurnInAt(player, npc) : MissionManager.offersWork(player, npc))) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        open(player, npc);
    }

    static void open(ServerPlayer player, NarutoNpcEntity npc) {
        npc.holdTalk(player, 600);
        Map<ShinobiArmorSet, Way> ways = new EnumMap<>(ShinobiArmorSet.class);
        for (ShinobiArmorSet set : ShinobiArmorSet.values()) {
            Way way = way(player, set);
            if (way != null) ways.put(set, way);
        }
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Shop(npc.getId(), npc.getDisplayName().getString(), ways));
    }

    /** One piece for Ryo (and cloth), or off to the duel. Returns the message's key. */
    static String order(ServerPlayer player, ShinobiArmorSet set, ArmorItem.Type type) {
        Way way = way(player, set);
        if (way == Way.TRIAL) return startTrial(player, set) ? "trial_start" : "trial_place";
        if (way != Way.BUY && way != Way.SEW) return "not_yet";
        int cloth = way == Way.SEW && !player.isCreative() ? cloth(type) : 0;
        if (ArmorClothItem.count(player, set) < cloth) return "cloth";
        if (!NarutoNpcEntity.payRyo(player, set.piecePrice())) return "ryo";
        ArmorClothItem.take(player, set, cloth);
        player.getInventory().placeItemBackInInventory(new ItemStack(set.item(type)));
        player.playNotifySound(SoundEvents.VILLAGER_WORK_LEATHERWORKER, SoundSource.PLAYERS, 1, 1);
        return "done";
    }

    // ---------------------------------------------------------------- the duel

    static boolean isFoe(Entity entity) {
        return entity.getPersistentData().hasUUID(FOE);
    }

    private static CompoundTag duel(ServerPlayer player) {
        return PlayerNinjaProgressData.armor(player).getCompound("Trial");
    }

    private static boolean startTrial(ServerPlayer player, ShinobiArmorSet set) {
        BlockPos at = field(player.serverLevel(), player.blockPosition(), player.getRandom());
        if (at == null) return false;
        dismiss(player);
        CompoundTag tag = new CompoundTag();
        tag.putString("Set", set.key());
        tag.putInt("X", at.getX());
        tag.putInt("Z", at.getZ());
        tag.putString("Dim", player.level().dimension().location().toString());
        PlayerNinjaProgressData.armor(player).put("Trial", tag);
        return true;
    }

    /** Dry ground outside the villages, as near as there is: nobody's house should pay for the duel. */
    private static BlockPos field(ServerLevel level, BlockPos from, RandomSource random) {
        int looked = 0;
        for (int i = 0; i < 120 && looked < 6; i++) {
            double angle = random.nextDouble() * Math.PI * 2, far = 80 + i * 6;
            BlockPos at = from.offset((int) (Math.cos(angle) * far), 0, (int) (Math.sin(angle) * far));
            if (VillageBoundaryManager.villageAt(level, at) != null || !level.getWorldBorder().isWithinBounds(at)) continue;
            looked++;   // only a few times: far land has no height until its chunk is there
            level.getChunk(at);
            at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            if (at.getY() > level.getMinBuildHeight() + 1 && level.getFluidState(at.below()).isEmpty()) return at;
        }
        NarutoShinobiNationsMod.LOGGER.warn("No field for a duel round {}: {} places looked at, border {}", from, looked, level.getWorldBorder().getSize());
        return null;
    }

    /** Every second: the way there, the rival when the player arrives, and gone again when the player walks off. */
    private static void trial(ServerPlayer player) {
        CompoundTag tag = duel(player);
        ShinobiArmorSet set = ShinobiArmorSet.fromKey(tag.getString("Set"));
        if (set == null) return;
        boolean here = player.level().dimension().location().toString().equals(tag.getString("Dim"));
        double far = Math.hypot(player.getX() - tag.getInt("X"), player.getZ() - tag.getInt("Z"));
        Entity foe = here && tag.hasUUID("Foe") ? player.serverLevel().getEntity(tag.getUUID("Foe")) : null;
        if (!here || foe != null && foe.distanceTo(player) > LEAVE) {
            dismiss(player);
            return;
        }
        if (foe != null) return;
        if (far > 24) {
            player.displayClientMessage(ModText.text("message.mission.guide", MissionPlay.arrow(player, tag.getInt("X") + 0.5, tag.getInt("Z") + 0.5), (int) far)
                    .withStyle(ChatFormatting.GOLD), true);
            return;
        }
        NarutoNpcEntity rival = ModEntities.NARUTO_NPC.get().create(player.serverLevel());
        if (rival == null) return;
        BlockPos at = player.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(tag.getInt("X"), 0, tag.getInt("Z")));
        rival.setVariant(TRIALS.get(set));
        rival.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, player.getYRot() + 180.0F, 0.0F);
        rival.markManualSpawn();   // not the world's one Madara: no place on its lists
        rival.getPersistentData().putUUID(FOE, player.getUUID());
        rival.getPersistentData().putBoolean("NsnStoryFoe", true);   // fights whoever it was sent against, ally or not
        rival.finalizeSpawn(player.serverLevel(), player.serverLevel().getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
        if (!player.serverLevel().addFreshEntity(rival)) return;
        rival.setTarget(player);
        tag.putUUID("Foe", rival.getUUID());
        player.sendSystemMessage(ModText.text("message.armor.trial_foe", rival.getDisplayName()).withStyle(ChatFormatting.RED));
        player.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 8, 1);
    }

    /** The rival leaves; the duel itself stays open. */
    private static void dismiss(ServerPlayer player) {
        CompoundTag tag = duel(player);
        if (!tag.hasUUID("Foe") || player.getServer() == null) return;
        UUID id = tag.getUUID("Foe");
        for (ServerLevel level : player.getServer().getAllLevels()) {
            Entity foe = level.getEntity(id);
            if (foe != null) foe.discard();
        }
        tag.remove("Foe");
    }

    /** Alone means alone: only the player, their clones and their summons can hurt the rival. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide || !isFoe(event.getEntity())) return;
        Entity by = VillageAffiliation.responsibleEntity(event.getSource().getDirectEntity(), event.getSource().getEntity());
        UUID owner = event.getEntity().getPersistentData().getUUID(FOE);
        if (by == null || by == event.getEntity() || by.getUUID().equals(owner)
                || by instanceof OwnableEntity pet && owner.equals(pet.getOwnerUUID())
                || by instanceof NarutoNpcEntity clone && clone.isShadowClone() && owner.equals(clone.getCommanderUuid())) return;
        event.setCanceled(true);
        if (by instanceof ServerPlayer other) other.displayClientMessage(ModText.text("message.armor.trial_alone").withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && duel(player).hasUUID("Foe")) {
            dismiss(player);
            player.sendSystemMessage(ModText.text("message.armor.trial_lost").withStyle(ChatFormatting.RED));
        }
        if (event.getEntity().getServer() == null || !isFoe(event.getEntity())) return;
        ServerPlayer winner = event.getEntity().getServer().getPlayerList().getPlayer(event.getEntity().getPersistentData().getUUID(FOE));
        if (winner != null) won(winner, event.getEntity().getUUID());
    }

    static void won(ServerPlayer player, UUID foe) {
        CompoundTag tag = duel(player);
        if (!tag.hasUUID("Foe") || !tag.getUUID("Foe").equals(foe) || !player.isAlive()) return;
        ShinobiArmorSet set = ShinobiArmorSet.fromKey(tag.getString("Set"));
        PlayerNinjaProgressData.armor(player).remove("Trial");
        if (set != null) give(player, set, "message.armor.trial_won");
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) dismiss(player);
    }

    /** One left in the land by a server that stopped is not let back in: the duel calls a fresh one. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && !event.getLevel().isClientSide && isFoe(event.getEntity())) event.setCanceled(true);
    }

    // ---------------------------------------------------------------- packets

    public record Shop(int entity, String name, Map<ShinobiArmorSet, Way> ways) {
        public static void encode(Shop p, FriendlyByteBuf b) {
            b.writeVarInt(p.entity);
            b.writeUtf(p.name, 96);
            b.writeMap(p.ways, FriendlyByteBuf::writeEnum, FriendlyByteBuf::writeEnum);
        }

        public static Shop decode(FriendlyByteBuf b) {
            return new Shop(b.readVarInt(), b.readUtf(96), b.readMap(size -> new EnumMap<>(ShinobiArmorSet.class),
                    buf -> buf.readEnum(ShinobiArmorSet.class), buf -> buf.readEnum(Way.class)));
        }

        public static void handle(Shop p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> ClientHandler.open(p));
            c.get().setPacketHandled(true);
        }
    }

    public record Order(int entity, ShinobiArmorSet set, ArmorItem.Type type) {
        public static void encode(Order p, FriendlyByteBuf b) {
            b.writeVarInt(p.entity);
            b.writeEnum(p.set);
            b.writeEnum(p.type);
        }

        public static Order decode(FriendlyByteBuf b) {
            return new Order(b.readVarInt(), b.readEnum(ShinobiArmorSet.class), b.readEnum(ArmorItem.Type.class));
        }

        public static void handle(Order p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                ServerPlayer player = c.get().getSender();
                if (player == null || !(player.level().getEntity(p.entity) instanceof NarutoNpcEntity npc) || !isMaster(npc)
                        || player.distanceToSqr(npc) > 100.0D || npc.isHostileTo(player)) return;
                String reply = order(player, p.set, p.type);
                Object what = reply.equals("ryo") ? p.set.piecePrice() : reply.startsWith("trial") ? TRIALS.get(p.set).displayComponent()
                        : reply.equals("done") ? new ItemStack(p.set.item(p.type)).getHoverName() : p.set.displayName();
                player.sendSystemMessage(ModText.text("message.armor." + reply, what)
                        .withStyle(reply.equals("done") || reply.equals("trial_start") ? ChatFormatting.GREEN : ChatFormatting.RED));
            });
            c.get().setPacketHandled(true);
        }
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientHandler {
        static void open(Shop p) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new org.narutoshinobinations.mod.client.ArmorMasterScreen(p));
        }
    }
}
