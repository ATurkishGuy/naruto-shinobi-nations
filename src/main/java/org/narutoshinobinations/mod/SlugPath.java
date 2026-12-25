package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * The Slug Path (PLAN_SENJUTSU.md parts 2c, 4d, 10b; phase S5): Tsunade's invitation for a Master Alchemist, the Slug
 * Contract, Shikkotsu with Katsuyu, healing the wounded with natural energy, and at the top Katsuyu's Thousand Pieces:
 * up to 50 pieces at the summoner's command, on the summoner alone or shared with allies.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class SlugPath {
    private SlugPath() {
    }

    static final int HEAL = SageTraining.BALANCE;   // the slugs' second step: healing three wounded with natural energy
    static final int HEALS_NEEDED = 3, HEAL_COST = 250;

    static net.minecraft.nbt.CompoundTag data(ServerPlayer player) {
        return Senjutsu.data(player);
    }

    static void send(ServerPlayer player, Entity speaker, List<String> pages, List<String> choices) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new AlchemyMentor.Dialogue(speaker.getId(), speaker.getDisplayName().getString(), "slug", pages, choices));
    }

    static boolean isKatsuyu(Entity entity) {
        return entity instanceof SageBeastEntity b && b.kind() == SageBeastEntity.Kind.KATSUYU;
    }

    static boolean isInviter(Entity entity) {
        return entity instanceof NarutoNpcEntity npc && (npc.getVariant() == NarutoNpcVariant.TSUNADE || npc.getVariant() == NarutoNpcVariant.SHIZUNE
                || npc.getVariant() == NarutoNpcVariant.SAKURA);
    }

    // ---------------------------------------------------------------- the invitation, ahead of the alchemy mentors' own talk

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)
                || player.isShiftKeyDown()) return;
        Entity target = event.getTarget();
        boolean handled = false;
        if (isInviter(target) && GeneticData.title(player) >= 3 && SageExtras.canStart(player, Senjutsu.Path.SLUG) && !data(player).getBoolean("SlugInvited")) {
            ((NarutoNpcEntity) target).holdTalk(player, 600);
            send(player, target, List.of("sage.tsunade.invite.1|" + player.getGameProfile().getName(), "sage.tsunade.invite.2"), List.of("slug_accept", "slug_later"));
            handled = true;
        } else if (event.getItemStack().getItem() instanceof SplitItem && target instanceof NarutoNpcEntity ally && send(player, ally)) {
            player.displayClientMessage(ModText.text("message.sage.katsuyu.sent", ally.getDisplayName()).withStyle(ChatFormatting.AQUA), true);
            handled = true;   // before their own talk
        } else if (isKatsuyu(target)) {
            handled = talkKatsuyu(player, (SageBeastEntity) target, event.getItemStack());
        } else if (Senjutsu.path(player) == Senjutsu.Path.SLUG && SageTraining.step(player) == HEAL && target instanceof LivingEntity wounded
                && event.getItemStack().isEmpty()) {
            handled = healTouch(player, wounded);
        }
        if (handled) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    static boolean talks(Entity entity) {
        return isKatsuyu(entity) || isInviter(entity);
    }

    static boolean choose(ServerPlayer player, Entity speaker, String choice) {
        switch (choice) {
            case "slug_accept" -> {
                if (!SageExtras.canStart(player, Senjutsu.Path.SLUG) || GeneticData.title(player) < 3) return true;
                data(player).putBoolean("SlugInvited", true);
                ItemStack contract = new ItemStack(SageRealm.SLUG_CONTRACT.get());
                if (!player.getInventory().add(contract)) player.drop(contract, false);
                send(player, speaker, List.of("sage.tsunade.contract"), List.of());
            }
            case "slug_later" -> send(player, speaker, List.of("sage.tsunade.later"), List.of());
            case "go_shikkotsu" -> {
                if (Senjutsu.path(player) != Senjutsu.Path.SLUG) return true;
                if (speaker instanceof SageBeastEntity guide && player.getUUID().equals(guide.owner())) guide.discard();
                SageRealm.enter(player, SageRealm.Land.SLUG);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- the contract

    static void useContract(ServerPlayer player) {
        Senjutsu.Path path = Senjutsu.path(player);
        if (SageExtras.canStart(player, Senjutsu.Path.SLUG)) {
            if (!data(player).getBoolean("SlugInvited")) {
                player.displayClientMessage(ModText.text("message.sage.slug.not_given").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            sign(player);
        } else if (path != Senjutsu.Path.SLUG) {
            player.displayClientMessage(ModText.text("message.sage.contract.other_path").withStyle(ChatFormatting.GRAY), true);
        } else if (player.level().dimension() != SageRealm.REALM && SageTraining.step(player) < SageTraining.DONE) {
            SageRealm.enter(player, SageRealm.Land.SLUG);   // Katsuyu's reverse summoning
        } else {
            SageBeastEntity small = SageTraining.beast(player.serverLevel(), SageBeastEntity.Kind.KATSUYU_SMALL, player.blockPosition().offset(2, 0, 0));
            if (small != null) small.summon(player, 2400);   // a small Katsuyu keeps you company
        }
    }

    static boolean sign(ServerPlayer player) {
        if (player.getHealth() <= 5.0F) {
            player.displayClientMessage(ModText.text("message.sage.contract.too_weak").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        player.hurt(player.damageSources().magic(), 4.0F);
        SageExtras.keepCurrent(player);
        Senjutsu.set(player, Senjutsu.Path.SLUG, 0);
        SageExtras.giveGuide(player);
        SageTraining.setStep(player, SageTraining.FEEL);
        data(player).putInt("Bond", 0);
        SageTraining.addBond(player, 1);
        SageRealm.Data.get(player.server).sign(SageRealm.Land.SLUG, player.getGameProfile().getName());
        player.sendSystemMessage(ModText.text("message.sage.slug.signed").withStyle(ChatFormatting.AQUA));
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0F, 0.7F);
        return true;
    }

    // ---------------------------------------------------------------- Katsuyu and the steps

    static boolean talkKatsuyu(ServerPlayer player, SageBeastEntity katsuyu, ItemStack held) {
        String name = player.getGameProfile().getName();
        if (Senjutsu.path(player) != Senjutsu.Path.SLUG) {
            send(player, katsuyu, List.of("sage.katsuyu.stranger"), List.of());
            return true;
        }
        if (held.is(Items.POTION) && SageTraining.daily(player, "GiftDay")) {   // clean water, Katsuyu's favourite gift
            if (!player.getAbilities().instabuild) held.shrink(1);
            player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE));
            SageTraining.addBond(player, 1);
            send(player, katsuyu, List.of("sage.katsuyu.thanks"), List.of());
            return true;
        }
        if (SageTraining.daily(player, "TalkDay")) SageTraining.addBond(player, 1);
        int step = SageTraining.step(player), bond = SageTraining.bond(player);
        List<String> pages = new ArrayList<>();
        switch (step) {
            case SageTraining.FEEL -> {
                pages.add("sage.katsuyu.feel.1|" + name);
                pages.add("sage.katsuyu.feel.2");
            }
            case HEAL -> pages.add(bond < 3 ? "sage.katsuyu.wait_bond|3|" + bond : "sage.katsuyu.heal|" + data(player).getInt("Heals") + "|" + HEALS_NEEDED);
            case SageTraining.APPROVE -> {
                if (bond < 5) pages.add("sage.katsuyu.wait_bond|5|" + bond);
                else {
                    pages.add("sage.katsuyu.approve.1|" + name);
                    pages.add("sage.katsuyu.approve.2");
                    approve(player);
                }
            }
            case SageTraining.PERFECT_TRIAL -> {
                int skill = PlayerSkillData.get(player, SkillType.SENJUTSU);
                if (skill < SageTraining.PERFECT_SKILL || bond < SageTraining.PERFECT_BOND) {
                    pages.add("sage.katsuyu.perfect_wait|" + skill + "|" + SageTraining.PERFECT_SKILL + "|" + bond + "|" + SageTraining.PERFECT_BOND);
                } else {
                    pages.add("sage.katsuyu.split.1|" + name);
                    pages.add("sage.katsuyu.split.2");
                    perfect(player);
                }
            }
            default -> pages.add("sage.katsuyu.done|" + name);
        }
        send(player, katsuyu, pages, List.of());
        return true;
    }

    /** Step 1: a full bar while standing in a Healing Spring. */
    static void onFull(ServerPlayer player) {
        if (Senjutsu.path(player) != Senjutsu.Path.SLUG || SageTraining.step(player) != SageTraining.FEEL) return;
        var spring = SageRealm.block(SageRealm.Kind.HEALING_SPRING);
        BlockPos feet = player.blockPosition();
        if (!player.level().getBlockState(feet).is(spring) && !player.level().getBlockState(feet.below()).is(spring)) return;
        SageTraining.setStep(player, HEAL);
        data(player).putInt("Heals", 0);
        player.sendSystemMessage(ModText.text("message.sage.slug.felt").withStyle(ChatFormatting.AQUA));
        SageTraining.addBond(player, 1);
    }

    /** Step 2: an empty hand on someone hurt (not a hostile) gives them natural energy as healing; three of them. */
    static boolean healTouch(ServerPlayer player, LivingEntity wounded) {
        if (SageTraining.bond(player) < 3) {
            player.displayClientMessage(ModText.text("message.sage.train.need_bond", 3, SageTraining.bond(player)).withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        if (wounded.getHealth() >= wounded.getMaxHealth() || wounded instanceof net.minecraft.world.entity.monster.Enemy) {
            player.displayClientMessage(ModText.text("message.sage.slug.not_wounded").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        if (Senjutsu.energy(player) < HEAL_COST) {
            player.displayClientMessage(ModText.text("message.sage.slug.need_energy").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        Senjutsu.setEnergy(player, Senjutsu.energy(player) - HEAL_COST);
        wounded.heal(8.0F);
        player.level().playSound(null, wounded.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.4F);
        if (wounded instanceof NarutoNpcEntity npc) player.displayClientMessage(ModText.text("message.sage.slug.thanked", npc.getDisplayName()).withStyle(ChatFormatting.AQUA), false);
        int n = data(player).getInt("Heals") + 1;
        data(player).putInt("Heals", n);
        player.displayClientMessage(ModText.text("message.sage.slug.healed", n, HEALS_NEEDED).withStyle(ChatFormatting.AQUA), true);
        if (n >= HEALS_NEEDED * SageExtras.hardness(player)) {
            SageTraining.setStep(player, SageTraining.APPROVE);
            player.sendSystemMessage(ModText.text("message.sage.slug.healed_all").withStyle(ChatFormatting.AQUA));
            SageTraining.addBond(player, 1);
        }
        Senjutsu.sync(player);
        return true;
    }

    static void approve(ServerPlayer player) {
        Senjutsu.set(player, Senjutsu.Path.SLUG, Senjutsu.IMPERFECT);
        Senjutsu.setEnergy(player, Senjutsu.MAX_ENERGY);
        SageTraining.setStep(player, SageTraining.PERFECT_TRIAL);
        player.sendSystemMessage(ModText.text("message.sage.slug.imperfect").withStyle(ChatFormatting.AQUA));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.2F);
        SageTraining.addBond(player, 1);
    }

    /** Perfect Sage Mode: Katsuyu splits for the first time, a piece settles on the student, and the art is theirs. */
    static void perfect(ServerPlayer player) {
        Senjutsu.set(player, Senjutsu.Path.SLUG, Senjutsu.PERFECT);
        SageTraining.setStep(player, SageTraining.DONE);
        ItemStack art = new ItemStack(SageRealm.KATSUYU_SPLIT.get());
        if (!player.getInventory().add(art)) player.drop(art, false);
        player.sendSystemMessage(ModText.text("message.sage.slug.perfect").withStyle(ChatFormatting.AQUA));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.1F);
    }

    /** Katsuyu rests by the Shikkotsu shrine. */
    static void ensureMasters(ServerLevel realm, BlockPos shrine) {
        if (!SageRealm.ready(realm, shrine, 20)) return;   // the masters may be there, not loaded yet: look again later (SageRealm.mastersTick)
        if (realm.getEntitiesOfClass(SageBeastEntity.class, new net.minecraft.world.phys.AABB(shrine).inflate(30), SlugPath::isKatsuyu).isEmpty()) {
            SageBeastEntity katsuyu = SageTraining.beast(realm, SageBeastEntity.Kind.KATSUYU, shrine.offset(0, 0, -12));
            if (katsuyu != null) katsuyu.setNoAi(true);
        }
    }

    /** The slugs' sage mode: allies within 8 blocks mend a heart every 3 seconds (Senjutsu.tick, every second). */
    static void auraTick(ServerPlayer player, long now) {
        if (now % 60 != 0) return;
        for (LivingEntity ally : allies(player, 8)) ally.heal(2.0F);
    }

    /** Players and ninja on this player's side within reach, players first, then the nearest. */
    static List<LivingEntity> allies(ServerPlayer player, double reach) {
        List<LivingEntity> found = player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach),
                e -> e != player && e.isAlive() && e.distanceToSqr(player) <= reach * reach
                        && (e instanceof ServerPlayer || e instanceof NarutoNpcEntity npc && !npc.isShadowClone())
                        && (e instanceof NarutoNpcEntity npc && npc.isOwnedBy(player) || VillageAffiliation.areProtectedAllies(player.serverLevel(), player, e)));
        found.sort(java.util.Comparator.<LivingEntity>comparingInt(e -> e instanceof ServerPlayer ? 0 : 1).thenComparingDouble(e -> e.distanceToSqr(player)));
        return found;
    }

    /** A host by id: a player, or an allied ninja in a loaded place. */
    static LivingEntity host(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) return player;
        for (ServerLevel level : server.getAllLevels()) if (level.getEntity(id) instanceof LivingEntity living) return living;
        return null;
    }

    // ---------------------------------------------------------------- Katsuyu's Thousand Pieces (PLAN_SENJUTSU.md 4d)

    static final int BOND_TICKS = 1800, COOLDOWN_TICKS = 12000, PIECE_HP = 6, SAVE_MIN = 3, RANGE = 64, LEASH = 128;

    /** One summoner's bond: whom the pieces sit on and how many, plus what each host has already given. */
    static final class Bond {
        final UUID caster;
        final boolean allies;
        final long until;
        final Map<UUID, Integer> pieces = new LinkedHashMap<>();
        final Map<UUID, Float> absorbed = new HashMap<>();
        final Map<UUID, Boolean> saved = new HashMap<>();
        final Map<UUID, Long> acidAt = new HashMap<>();

        Bond(UUID caster, boolean allies, long until) {
            this.caster = caster;
            this.allies = allies;
            this.until = until;
        }

        int total() {
            return pieces.values().stream().mapToInt(Integer::intValue).sum();
        }
    }

    static final Map<UUID, Bond> BONDS = new HashMap<>();

    /** 20 pieces, one more for every 25 Senjutsu points, at most 50. */
    static int pieceCount(ServerPlayer player) {
        return Math.min(50, 20 + PlayerSkillData.get(player, SkillType.SENJUTSU) / 25);
    }

    static boolean alliesMode(ServerPlayer player) {
        return data(player).getBoolean("KatsuyuAllies");
    }

    /** The bond that has pieces on this player, if any. */
    static Bond bondOn(UUID host) {
        for (Bond bond : BONDS.values()) if (bond.pieces.getOrDefault(host, 0) > 0) return bond;
        return null;
    }

    static boolean split(ServerPlayer caster) {
        if (!Senjutsu.active(caster) || Senjutsu.path(caster) != Senjutsu.Path.SLUG || Senjutsu.stage(caster) < Senjutsu.PERFECT) {
            caster.displayClientMessage(ModText.text("message.sage.katsuyu.need_mode").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        long now = caster.level().getGameTime();
        if (data(caster).getLong("KatsuyuReady") > now) {
            caster.displayClientMessage(ModText.text("message.sage.katsuyu.cooldown", (data(caster).getLong("KatsuyuReady") - now) / 20).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (Senjutsu.energy(caster) < Senjutsu.MAX_ENERGY / 2) {
            caster.displayClientMessage(ModText.text("message.senjutsu.low").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        Senjutsu.setEnergy(caster, Senjutsu.energy(caster) - Senjutsu.MAX_ENERGY / 2F);
        Bond bond = new Bond(caster.getUUID(), alliesMode(caster), now + BOND_TICKS);
        List<LivingEntity> hosts = new ArrayList<>();
        hosts.add(caster);
        int total = pieceCount(caster);
        // nobody gets fewer than the three pieces that stop a deadly blow: in a whole village the nearest are chosen
        if (bond.allies) hosts.addAll(allies(caster, RANGE).stream().limit(total / SAVE_MIN - 1).toList());
        int each = total / hosts.size();
        for (LivingEntity h : hosts) bond.pieces.put(h.getUUID(), each);
        bond.pieces.merge(caster.getUUID(), total - each * hosts.size(), Integer::sum);   // what does not divide stays with you
        BONDS.put(caster.getUUID(), bond);
        data(caster).putLong("KatsuyuReady", now + COOLDOWN_TICKS);
        caster.level().playSound(null, caster.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2F, 0.6F);
        caster.sendSystemMessage(ModText.text(bond.allies ? "message.sage.katsuyu.split_allies" : "message.sage.katsuyu.split_self", total, hosts.size())
                .withStyle(ChatFormatting.AQUA));
        refreshRiders(caster.server, bond);
        sync(caster.server, bond);
        return true;
    }

    static void recall(MinecraftServer server, Bond bond, String reason) {
        BONDS.remove(bond.caster);
        bond.pieces.replaceAll((k, v) -> 0);
        refreshRiders(server, bond);
        sync(server, bond);
        ServerPlayer caster = server.getPlayerList().getPlayer(bond.caster);
        if (caster != null) caster.displayClientMessage(ModText.text(reason).withStyle(ChatFormatting.AQUA), true);
    }

    /** The caster's order: five more pieces to this ally, taken from whoever has the most. */
    static boolean send(ServerPlayer caster, LivingEntity ally) {
        Bond bond = BONDS.get(caster.getUUID());
        if (bond == null || !bond.allies || !bond.pieces.containsKey(ally.getUUID())) return false;
        int moved = 0;
        for (int i = 0; i < 5; i++) {
            UUID richest = null;
            for (var e : bond.pieces.entrySet()) {
                if (!e.getKey().equals(ally.getUUID()) && e.getValue() > 0 && (richest == null || e.getValue() > bond.pieces.get(richest))) richest = e.getKey();
            }
            if (richest == null) break;
            bond.pieces.merge(richest, -1, Integer::sum);
            bond.pieces.merge(ally.getUUID(), 1, Integer::sum);
            moved++;
        }
        refreshRiders(caster.server, bond);
        sync(caster.server, bond);
        return moved > 0;
    }

    /** Every tick for each bond: healing, cleansing, the leash, the time limit, the caster's open mode. */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || BONDS.isEmpty()) return;
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        for (Bond bond : new ArrayList<>(BONDS.values())) {
            ServerPlayer caster = server.getPlayerList().getPlayer(bond.caster);
            if (caster == null || !Senjutsu.active(caster)) {
                recall(server, bond, "message.sage.katsuyu.mode_closed");
                continue;
            }
            if (now > bond.until) {
                recall(server, bond, "message.sage.katsuyu.ended");
                continue;
            }
            boolean changed = false;
            for (var e : bond.pieces.entrySet()) {
                if (e.getValue() <= 0) continue;
                LivingEntity host = host(server, e.getKey());
                if (host == null || !host.isAlive() || host.level() != caster.level() || host.distanceToSqr(caster) > LEASH * LEASH) {
                    if (host != caster) {   // too far: the pieces come home
                        bond.pieces.merge(bond.caster, e.getValue(), Integer::sum);
                        e.setValue(0);
                        changed = true;
                    }
                    continue;
                }
                if (now % 40 == 0) host.heal(Math.min(e.getValue() * 0.5F, 6.0F));   // 0.5 a piece every 2 s, at most 3 a second
                if (now % 20 == 0) {   // Katsuyu's healing puts out poison, wither and fire
                    host.removeEffect(MobEffects.POISON);
                    host.removeEffect(MobEffects.WITHER);
                    host.clearFire();
                }
            }
            if (changed) {
                refreshRiders(server, bond);
                sync(server, bond);
            }
        }
    }

    /** A host's damage: each piece takes 5% (at most 60%), a lethal blow is stopped by 3+ pieces once, the attacker gets acid. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity host = event.getEntity();
        if (BONDS.isEmpty() || host.level().isClientSide) return;
        Bond bond = bondOn(host.getUUID());
        if (bond == null) return;
        int pieces = bond.pieces.get(host.getUUID());
        float cut = Math.min(0.6F, pieces * 0.05F);
        float taken = event.getAmount() * cut;
        event.setAmount(event.getAmount() - taken);
        float soaked = bond.absorbed.getOrDefault(host.getUUID(), 0F) + taken;
        int lost = (int) (soaked / PIECE_HP);
        bond.absorbed.put(host.getUUID(), soaked - lost * PIECE_HP);
        pieces = Math.max(0, pieces - lost);
        if (event.getAmount() >= host.getHealth() && pieces >= SAVE_MIN && !bond.saved.getOrDefault(host.getUUID(), false)) {
            event.setAmount(0);   // the pieces give themselves up
            host.setHealth(8.0F);
            bond.saved.put(host.getUUID(), true);
            pieces = 0;
            host.sendSystemMessage(ModText.text("message.sage.katsuyu.saved").withStyle(ChatFormatting.AQUA));
            host.level().playSound(null, host.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
        }
        bond.pieces.put(host.getUUID(), pieces);
        long now = host.level().getGameTime();
        if (pieces > 0 && event.getSource().getDirectEntity() instanceof LivingEntity attacker && attacker != host && attacker.distanceToSqr(host) < 25
                && now - bond.acidAt.getOrDefault(attacker.getUUID(), -100L) >= 40) {
            bond.acidAt.put(attacker.getUUID(), now);   // a piece spits acid back
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack armor = attacker.getItemBySlot(slot);
                if (!armor.isEmpty() && armor.isDamageableItem()) armor.hurtAndBreak(4, attacker, a -> a.broadcastBreakEvent(slot));
            }
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            for (Entity p : host.getPassengers()) if (p instanceof SageBeastEntity b) b.triggerAnim("action", "attack");
        }
        if (lost > 0 || pieces == 0) {
            refreshRiders(host.getServer(), bond);
            sync(host.getServer(), bond);
        }
    }

    /** The seen part: one small Katsuyu riding each host's shoulders, bigger the more pieces sit there. */
    static void refreshRiders(MinecraftServer server, Bond bond) {
        for (var e : bond.pieces.entrySet()) {
            LivingEntity host = host(server, e.getKey());
            if (host == null) continue;
            SageBeastEntity rider = null;
            for (Entity p : host.getPassengers()) if (p instanceof SageBeastEntity b && b.kind() == SageBeastEntity.Kind.KATSUYU_SMALL) rider = b;
            if (e.getValue() <= 0) {
                if (rider != null) rider.discard();
                continue;
            }
            if (rider == null) {
                rider = (SageBeastEntity) ModEntities.SAGE_BEASTS.get(SageBeastEntity.Kind.KATSUYU_SMALL).get().create(host.level());
                if (rider == null) continue;
                rider.moveTo(host.getX(), host.getY() + 1.8, host.getZ());
                rider.setNoAi(true);
                rider.summon(bond.caster, BOND_TICKS + 40);
                host.level().addFreshEntity(rider);
                rider.startRiding(host, true);
                SageExtras.tellRider(host);   // the one ridden is not told by the game itself
            }
            rider.setGrowth(0.25F + Math.min(50, e.getValue()) * 0.006F);
        }
    }

    /** Pieces can never hurt their host (the rider is part of the bond). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void riderSafe(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getEntity() instanceof SageBeastEntity b && b.kind() == SageBeastEntity.Kind.KATSUYU_SMALL && b.getVehicle() instanceof LivingEntity) event.setCanceled(true);
    }

    // ---------------------------------------------------------------- what each one is shown

    /** The caster's panel (every host and their pieces) or a host's line (their own count); empty when the bond is gone. */
    public record Panel(boolean caster, boolean allies, List<String> names, List<Integer> counts) {
        public static void encode(Panel p, FriendlyByteBuf b) {
            b.writeBoolean(p.caster);
            b.writeBoolean(p.allies);
            b.writeCollection(p.names, (buf, s) -> buf.writeUtf(s, 32));
            b.writeCollection(p.counts, FriendlyByteBuf::writeVarInt);
        }

        public static Panel decode(FriendlyByteBuf b) {
            return new Panel(b.readBoolean(), b.readBoolean(), b.readList(buf -> buf.readUtf(32)), b.readList(FriendlyByteBuf::readVarInt));
        }

        public static void handle(Panel p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> CLIENT = p);
            c.get().setPacketHandled(true);
        }
    }

    public static volatile Panel CLIENT = new Panel(false, false, List.of(), List.of());

    static void sync(MinecraftServer server, Bond bond) {
        boolean alive = BONDS.containsKey(bond.caster);
        List<String> names = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (var e : bond.pieces.entrySet()) {
            LivingEntity host = host(server, e.getKey());
            String name = host == null ? "?" : host instanceof ServerPlayer p ? p.getGameProfile().getName() : host.getDisplayName().getString();
            names.add(name.length() > 32 ? name.substring(0, 32) : name);
            counts.add(e.getValue());
        }
        for (var e : bond.pieces.entrySet()) {
            ServerPlayer host = server.getPlayerList().getPlayer(e.getKey());
            if (host == null || host instanceof net.minecraftforge.common.util.FakePlayer) continue;
            boolean isCaster = e.getKey().equals(bond.caster);
            Panel panel = !alive ? new Panel(false, false, List.of(), List.of())
                    : isCaster ? new Panel(true, bond.allies, names, counts) : new Panel(false, bond.allies, List.of(names.get(0)), List.of(e.getValue()));
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> host), panel);
        }
    }

    /** Sage Art: Katsuyu, Thousand Pieces. See the class comment and PLAN_SENJUTSU.md 4d for the controls. */
    public static final class SplitItem extends Item {
        public SplitItem(Properties properties) {
            super(properties);
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return 72000;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.BOW;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide || !(player instanceof ServerPlayer caster)) return InteractionResultHolder.consume(stack);
            Bond bond = BONDS.get(caster.getUUID());
            if (bond == null) {
                if (caster.isShiftKeyDown()) {
                    data(caster).putBoolean("KatsuyuAllies", !alliesMode(caster));
                    caster.displayClientMessage(ModText.text(alliesMode(caster) ? "message.sage.katsuyu.mode_allies" : "message.sage.katsuyu.mode_self")
                            .withStyle(ChatFormatting.AQUA), true);
                } else {
                    split(caster);
                }
                return InteractionResultHolder.consume(stack);
            }
            if (caster.isShiftKeyDown()) {
                recall(caster.server, bond, "message.sage.katsuyu.recalled");
                return InteractionResultHolder.consume(stack);
            }
            player.startUsingItem(hand);   // held: chakra flows through the pieces
            return InteractionResultHolder.consume(stack);
        }

        /** Right-click on an ally while the bond holds: five more pieces to them. */
        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            if (player instanceof ServerPlayer caster && target instanceof ServerPlayer ally && send(caster, ally)) {
                caster.displayClientMessage(ModText.text("message.sage.katsuyu.sent", ally.getDisplayName()).withStyle(ChatFormatting.AQUA), true);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        /** Held: 20 chakra a second from the caster, shared among the hosts (Katsuyu carries chakra too). */
        @Override
        public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
            if (level.isClientSide || !(user instanceof ServerPlayer caster) || remaining % 20 != 0) return;
            Bond bond = BONDS.get(caster.getUUID());
            if (bond == null || !PlayerSkillData.consumeChakra(caster, 20)) return;
            List<ServerPlayer> hosts = new ArrayList<>();
            for (var e : bond.pieces.entrySet()) {
                ServerPlayer h = caster.server.getPlayerList().getPlayer(e.getKey());
                if (h != null && h != caster && e.getValue() > 0) hosts.add(h);
            }
            for (ServerPlayer h : hosts) PlayerSkillData.restoreChakra(h, Math.max(1, 20 / hosts.size()));
        }
    }

    /** Server stops: no bond outlives its world. */
    @SubscribeEvent
    public static void onStop(net.minecraftforge.event.server.ServerStoppingEvent event) {
        BONDS.clear();
    }
}
