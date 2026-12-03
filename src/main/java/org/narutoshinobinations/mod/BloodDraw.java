package org.narutoshinobinations.mod;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Drawing blood with the empty syringe (PLAN_SIMYA_DNA.md). Three seconds a tube, the tube filling each second.
 * An enemy's blood only from their body, within the minute it lies; a village mate's blood, alive, only by the Kage
 * or someone the Kage gave leave (by a clickable prompt). Each tube from the living costs the donor four hearts.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class BloodDraw {
    public static final int DRAW_TICKS = 60;
    public static final float TUBE_DAMAGE = 8.0F;
    private static final double REACH_SQR = 4.5D * 4.5D;

    private record Session(ServerPlayer drawer, int target, InteractionHand hand, long start) { }

    /** When each player last left a body: killed again within ten minutes, it gives no blood (no farm at a spawn). */
    private static final Map<UUID, Long> LAST_BODY = new HashMap<>();
    public static final long SAME_BODY_TICKS = 10 * 60 * 20;
    /** How often an enemy shinobi other than Kabuto or Orochimaru drops an alchemy scroll. */
    public static final float SCROLL_CHANCE = 0.03F;
    private static final Map<UUID, Session> SESSIONS = new java.util.concurrent.ConcurrentHashMap<>();   // a death mid-tick may remove one

    private BloodDraw() {
    }

    // ---------------------------------------------------------------- whose blood, and whether it may be drawn

    /** The clan an entity's blood carries, or null: a player's birth clan, a clan NPC's, a body's. */
    public static ShinobiClan clanOf(Entity entity) {
        if (entity instanceof CorpseEntity corpse) return corpse.clan();
        if (entity instanceof ServerPlayer player) return PlayerShinobiData.getClan(player);
        if (entity instanceof NarutoNpcEntity npc && !npc.isShadowClone()) return npcClan(npc.getVariant());
        return null;
    }

    /** The NPCs' clans, after the story (the variants carry no clan of their own). */
    static ShinobiClan npcClan(NarutoNpcVariant variant) {
        String key = variant.key();
        ShinobiClan named = switch (key) {
            case "sasuke", "itachi", "madara", "obito", "shisui" -> ShinobiClan.UCHIHA;
            case "hashirama", "tobirama", "tsunade" -> ShinobiClan.SENJU;
            case "naruto", "karin", "pain" -> ShinobiClan.UZUMAKI;
            case "hinata", "neji" -> ShinobiClan.HYUGA;
            case "minato" -> ShinobiClan.NAMIKAZE;
            case "rock_lee", "might_guy" -> ShinobiClan.LEE;
            case "shikamaru" -> ShinobiClan.NARA;
            case "shino" -> ShinobiClan.ABURAME;
            case "ino" -> ShinobiClan.YAMANAKA;
            case "deidara" -> ShinobiClan.DEIDARA;
            default -> null;
        };
        if (named != null) return named;
        if (key.endsWith("_uchiha")) return ShinobiClan.UCHIHA;
        if (key.endsWith("_senju")) return ShinobiClan.SENJU;
        if (key.endsWith("_uzumaki")) return ShinobiClan.UZUMAKI;
        if (key.endsWith("_hyuga")) return ShinobiClan.HYUGA;
        if (key.endsWith("_namikaze")) return ShinobiClan.NAMIKAZE;
        if (key.endsWith("_nara")) return ShinobiClan.NARA;
        if (key.endsWith("_yamanaka")) return ShinobiClan.YAMANAKA;
        if (key.endsWith("_aburame")) return ShinobiClan.ABURAME;
        return null;
    }

    /** Blood quality for the donor's strength (part 3.2): Jonin/ANBU +5, Half Kage/Kage +10, a legend +15. */
    static int bonus(LivingEntity donor) {
        if (legend(donor)) return 15;
        NinjaRank rank = donor instanceof ServerPlayer player ? PlayerNinjaProgressData.rank(player)
                : donor instanceof NarutoNpcEntity npc ? npc.getVariant().rank() : NinjaRank.GENIN;
        return switch (rank) {
            case JONIN, ANBU -> 5;
            case HALF_KAGE, KAGE -> 10;
            default -> 0;
        };
    }

    /** A named character of the story (Itachi, Hashirama, Minato...) with a clan: their blood is a legend's. */
    static boolean legend(LivingEntity donor) {
        return donor instanceof NarutoNpcEntity npc && npc.getVariant().unique() && npcClan(npc.getVariant()) != null;
    }

    static String village(Entity entity) {
        if (entity instanceof CorpseEntity corpse) return corpse.village().isEmpty() ? null : corpse.village();
        return VillageAffiliation.diplomacyKey(entity);
    }

    public static boolean isKage(ServerPlayer player) {
        return VillageGovernanceData.get(player.serverLevel()).isActiveKage(player)
                || PlayerNinjaProgressData.rank(player) == NinjaRank.KAGE;
    }

    static boolean sameVillage(ServerPlayer drawer, Entity target) {
        String mine = village(drawer);
        return mine != null && mine.equals(village(target));
    }

    public static boolean mayDrawVillageMates(ServerPlayer drawer) {
        String key = village(drawer);
        return key != null && (isKage(drawer) || Permissions.get(drawer.server).has(drawer.server, key, drawer.getUUID()));
    }

    /** Why this blood may not be drawn now (a message key), or null. */
    public static String refusal(ServerPlayer drawer, Entity target) {
        if (!AlchemyRules.on(drawer.level())) return "off";
        if (clanOf(target) == null) return "no_clan";
        if (target == drawer) {   // one's own blood, given freely (to trade with other villages)
            if (!AlchemyRules.livingBlood(drawer.level())) return "living_off";
            return drawer.getHealth() <= TUBE_DAMAGE ? "too_weak" : null;
        }
        boolean mate = sameVillage(drawer, target);
        if (target instanceof CorpseEntity corpse) {
            if (corpse.tubesLeft() <= 0) return "corpse_dry";
            return mate && !mayDrawVillageMates(drawer) ? "kage_only" : null;
        }
        if (!(target instanceof LivingEntity living) || !living.isAlive()) return "no_clan";
        if (!AlchemyRules.livingBlood(drawer.level())) return "living_off";   // the operators allow bodies only
        if (!mate) return "enemy_corpse_only";
        if (!mayDrawVillageMates(drawer)) return "kage_only";
        return living.getHealth() <= TUBE_DAMAGE ? "too_weak" : null;
    }

    // ---------------------------------------------------------------- the three seconds

    public static boolean start(ServerPlayer drawer, InteractionHand hand, Entity target) {
        String refusal = refusal(drawer, target);
        if (refusal != null) {
            drawer.displayClientMessage(ModText.text("message.alchemy." + refusal), true);
            return false;
        }
        SESSIONS.put(drawer.getUUID(), new Session(drawer, target.getId(), hand, drawer.level().getGameTime()));
        drawer.displayClientMessage(ModText.text("message.alchemy.drawing", 0, DRAW_TICKS / 20), true);
        drawer.level().playSound(null, target.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.6F, 0.7F);
        return true;
    }

    public static boolean drawing(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SESSIONS.isEmpty()) return;
        Iterator<Session> it = SESSIONS.values().iterator();
        while (it.hasNext()) {
            Session session = it.next();
            ServerPlayer drawer = session.drawer;
            ItemStack held = drawer.getItemInHand(session.hand);
            Entity target = drawer.isRemoved() ? null
                    : session.target == drawer.getId() ? drawer : drawer.level().getEntity(session.target);   // one's own blood
            boolean holding = held.getItem() instanceof AlchemyItems.EmptySyringeItem;
            if (target == null || target.isRemoved() || !holding || drawer.distanceToSqr(target) > REACH_SQR
                    || refusal(drawer, target) != null) {
                if (holding) AlchemyItems.EmptySyringeItem.setFill(held, 0);
                if (!drawer.isRemoved()) drawer.displayClientMessage(ModText.text("message.alchemy.interrupted"), true);
                it.remove();
                continue;
            }
            long age = drawer.level().getGameTime() - session.start;
            int stage = (int) Math.min(3, age / 20);
            if (AlchemyItems.EmptySyringeItem.fill(held) != stage) {
                AlchemyItems.EmptySyringeItem.setFill(held, stage);
                drawer.displayClientMessage(ModText.text("message.alchemy.drawing", stage, DRAW_TICKS / 20), true);
            }
            if (age >= DRAW_TICKS) {
                finish(drawer, held, target);
                it.remove();
            }
        }
    }

    private static void finish(ServerPlayer drawer, ItemStack syringe, Entity target) {
        ShinobiClan clan = clanOf(target);
        String donor = target instanceof CorpseEntity corpse ? corpse.donor() : target.getName().getString();
        int quality;
        boolean legend;
        if (target instanceof CorpseEntity corpse) {
            corpse.takeTube();
            quality = corpse.baseQuality() + corpse.bonus();
            legend = corpse.legend();
        } else {
            quality = 90 + (target instanceof LivingEntity living ? bonus(living) : 0);
            legend = target instanceof LivingEntity living && legend(living);
        }
        // second-hand: the newest clan the donor got by injection, never as good as blood born with it (part 3.4)
        if (AlchemyItems.EmptySyringeItem.secondHand(syringe) && target instanceof ServerPlayer donorPlayer) {
            List<ShinobiClan> transfers = GeneticData.transfers(donorPlayer);
            if (!transfers.isEmpty()) {
                clan = transfers.get(transfers.size() - 1);
                quality = Math.min(quality, 50);
            }
        }
        if (target instanceof LivingEntity living) {
            living.hurt(drawer.damageSources().magic(), TUBE_DAMAGE);
            if (living instanceof ServerPlayer donorPlayer && donorPlayer != drawer) {
                donorPlayer.displayClientMessage(ModText.text("message.alchemy.blood_taken_from_you", drawer.getDisplayName()), true);
            }
        }
        AlchemyItems.EmptySyringeItem.setFill(syringe, 0);
        syringe.shrink(1);
        ItemStack blood = AlchemyItems.BloodSampleItem.of(clan, donor, Math.min(100, quality), legend);
        AlchemyItems.BloodSampleItem.stamp(blood, drawer.level().getGameTime());   // it goes off after three days
        GeneticData.learn(drawer, "seen:" + clan.key());   // its card in the notebook's encyclopedia
        if (target instanceof CorpseEntity) GeneticData.learn(drawer, "done:corpse");
        AlchemyMentor.check(drawer);
        if (!drawer.getInventory().add(blood)) drawer.drop(blood, false);
        drawer.level().playSound(null, drawer.blockPosition(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 0.7F, 1.2F);
        drawer.displayClientMessage(ModText.text("message.alchemy.drawn", clan.displayComponent(), donor), true);
    }

    // ---------------------------------------------------------------- right-clicks with the syringe and the serum

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        boolean syringe = stack.getItem() instanceof AlchemyItems.EmptySyringeItem;
        boolean serum = stack.getItem() instanceof AlchemyItems.DnaSerumItem;
        if (!syringe && !serum) return;
        event.setCanceled(true);   // before an NPC's own right-click screen
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Entity target = event.getTarget();
        if (serum) {
            if (target instanceof ServerPlayer patient) AlchemyItems.DnaSerumItem.inject(player, patient, stack);
            else player.displayClientMessage(ModText.text("message.alchemy.players_only"), true);
            return;
        }
        if (player.isShiftKeyDown() && target instanceof ServerPlayer mate && isKage(player) && sameVillage(player, mate)) {
            offerLeave(player, mate);
            return;
        }
        if (!drawing(player)) start(player, event.getHand(), target);
    }

    // ---------------------------------------------------------------- bodies

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel level)) return;
        LivingEntity dead = event.getEntity();
        if (dead instanceof ServerPlayer player) SESSIONS.remove(player.getUUID());
        // the alchemists of the story always carry a scroll; other enemy shinobi now and then
        if (dead instanceof NarutoNpcEntity npc && !npc.isShadowClone()) {
            String key = npc.getVariant().key();
            boolean alchemist = key.equals("kabuto") || key.equals("orochimaru");
            if (alchemist || (npc.getVariant().hostile() && level.random.nextFloat() < SCROLL_CHANCE)) {
                npc.spawnAtLocation(new ItemStack(ModItems.ALCHEMY_SCROLL.get()));
            }
            if (alchemist) npc.spawnAtLocation(new ItemStack(ModItems.FORBIDDEN_SCROLL.get()));   // the master exam's
        }
        ShinobiClan clan = clanOf(dead);
        if (clan == null) return;
        CorpseEntity corpse = CorpseEntity.of(level, dead, clan);
        if (dead instanceof ServerPlayer) {
            long now = level.getGameTime();
            Long last = LAST_BODY.put(dead.getUUID(), now);
            if (last != null && now - last < SAME_BODY_TICKS && now >= last) corpse.dry();
        }
        level.addFreshEntity(corpse);
    }

    // ---------------------------------------------------------------- the Kage's leave

    /** The Kage is asked in chat: give (or take back) this mate's leave to draw the village's blood. */
    static void offerLeave(ServerPlayer kage, ServerPlayer mate) {
        boolean has = Permissions.get(kage.server).has(kage.server, village(kage), mate.getUUID());
        String action = has ? "revoke" : "grant";
        MutableComponent button = ModText.text("message.alchemy.leave_button." + action).withStyle(style -> style
                .withColor(has ? ChatFormatting.RED : ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                        "/naruto_shinobi_nations alchemy leave " + action + " " + mate.getUUID()))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, ModText.text("message.alchemy.leave_hover." + action))));
        kage.sendSystemMessage(ModText.text("message.alchemy.leave_prompt." + action, mate.getDisplayName())
                .append(Component.literal(" ")).append(button));
    }

    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("naruto_shinobi_nations")
                .then(Commands.literal("alchemy").then(Commands.literal("leave")
                        .then(Commands.argument("action", StringArgumentType.word())
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .executes(c -> leave(c.getSource(), StringArgumentType.getString(c, "action"),
                                                StringArgumentType.getString(c, "player"))))))));
    }

    private static int leave(CommandSourceStack source, String action, String id) {
        ServerPlayer kage = source.getPlayer();
        UUID mateId;
        try {
            mateId = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return 0;
        }
        if (kage == null || !isKage(kage) || village(kage) == null) {
            source.sendFailure(ModText.text("message.alchemy.leave_not_kage"));
            return 0;
        }
        Permissions permissions = Permissions.get(kage.server);
        ServerPlayer mate = kage.server.getPlayerList().getPlayer(mateId);
        if (action.equals("grant")) {
            if (mate == null || !sameVillage(kage, mate)) {
                source.sendFailure(ModText.text("message.alchemy.leave_not_mate"));
                return 0;
            }
            if (permissions.count(kage.server, village(kage)) >= Permissions.MAX) {
                source.sendFailure(ModText.text("message.alchemy.leave_full", Permissions.MAX));
                return 0;
            }
            permissions.grant(village(kage), mateId, kage.getUUID());
            kage.sendSystemMessage(ModText.text("message.alchemy.leave_granted", mate.getDisplayName()));
            mate.sendSystemMessage(ModText.text("message.alchemy.leave_granted_you", kage.getDisplayName()));
        } else if (action.equals("revoke")) {
            permissions.set(village(kage), mateId, false);
            kage.sendSystemMessage(ModText.text("message.alchemy.leave_revoked"));
            if (mate != null) mate.sendSystemMessage(ModText.text("message.alchemy.leave_revoked_you", kage.getDisplayName()));
        } else {
            return 0;
        }
        return 1;
    }

    /**
     * Who, in each village, may draw village blood besides the Kage: at most three, and given by a Kage; when the
     * village has another Kage now (a standard village's office), the old Kage's leave is gone (part 9).
     */
    public static final class Permissions extends SavedData {
        private static final String NAME = "naruto_shinobi_nations_alchemy_leave";
        public static final int MAX = 3;
        private final Map<String, Set<UUID>> granted = new HashMap<>();
        private final Map<String, UUID> grantor = new HashMap<>();

        public static Permissions get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Permissions::load, Permissions::new, NAME);
        }

        /** Clears a village's list given by a Kage who is no longer the Kage. */
        private void expire(MinecraftServer server, String village) {
            UUID by = grantor.get(village);
            ShinobiVillage standard = ShinobiVillage.fromKey(village);
            if (by == null || standard == null) return;
            UUID now = VillageGovernanceData.get(server.overworld()).activePlayerKage(standard);
            if (now != null && !now.equals(by)) {
                granted.remove(village);
                grantor.remove(village);
                setDirty();
            }
        }

        public boolean has(MinecraftServer server, String village, UUID player) {
            if (village == null) return false;
            expire(server, village);
            return granted.getOrDefault(village, Set.of()).contains(player);
        }

        public int count(MinecraftServer server, String village) {
            expire(server, village);
            return granted.getOrDefault(village, Set.of()).size();
        }

        public void grant(String village, UUID player, UUID kage) {
            granted.computeIfAbsent(village, k -> new HashSet<>()).add(player);
            grantor.put(village, kage);
            setDirty();
        }

        public void set(String village, UUID player, boolean allowed) {
            if (allowed) granted.computeIfAbsent(village, k -> new HashSet<>()).add(player);
            else if (granted.containsKey(village)) granted.get(village).remove(player);
            setDirty();
        }

        private static Permissions load(CompoundTag tag) {
            Permissions data = new Permissions();
            CompoundTag by = tag.getCompound("_grantors");
            for (String village : tag.getAllKeys()) {
                if (village.equals("_grantors")) continue;
                Set<UUID> set = new HashSet<>();
                for (Tag id : tag.getList(village, Tag.TAG_STRING)) set.add(UUID.fromString(id.getAsString()));
                data.granted.put(village, set);
                if (by.hasUUID(village)) data.grantor.put(village, by.getUUID(village));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            granted.forEach((village, ids) -> {
                ListTag list = new ListTag();
                ids.forEach(id -> list.add(StringTag.valueOf(id.toString())));
                tag.put(village, list);
            });
            CompoundTag by = new CompoundTag();
            grantor.forEach(by::putUUID);
            tag.put("_grantors", by);
            return tag;
        }
    }
}
