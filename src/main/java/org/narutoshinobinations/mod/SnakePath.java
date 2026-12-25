package org.narutoshinobinations.mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/**
 * The Snake Path (PLAN_SENJUTSU.md parts 2b, 10b, 11; phase S4): Orochimaru's offer to a ninja with no village, the
 * Snake Contract, Ryuchi with the White Snake Sage and Kabuto, the blind trial felt through the chalk-white sense, a
 * Snake Eye that grows with each stage, Orochimaru's price, Earth Ripping and the shed skin.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class SnakePath {
    private SnakePath() {
    }

    static final int BLIND = SageTraining.BALANCE;   // the snakes' second step: the blind trial (no balance lesson: their way is quicker)
    static final int BLIND_HITS = 5, BLIND_MISSES = 3, BLIND_TICKS = 1200;

    static CompoundTag data(ServerPlayer player) {
        return Senjutsu.data(player);
    }

    static void send(ServerPlayer player, Entity speaker, List<String> pages, List<String> choices) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new AlchemyMentor.Dialogue(speaker.getId(), speaker.getDisplayName().getString(), "snake", pages, choices));
    }

    static boolean speaks(Entity entity) {
        return entity instanceof NarutoNpcEntity npc && (npc.getVariant() == NarutoNpcVariant.OROCHIMARU || npc.getVariant() == NarutoNpcVariant.KABUTO)
                || entity instanceof SageBeastEntity b && b.kind() == SageBeastEntity.Kind.WHITE_SNAKE_SAGE;
    }

    // ---------------------------------------------------------------- who talks

    /** Right-click on Orochimaru, Kabuto or the White Snake Sage (SageTraining.interact sends these here). */
    static boolean talk(ServerPlayer player, Entity speaker) {
        String name = player.getGameProfile().getName();
        Senjutsu.Path path = Senjutsu.path(player);
        int step = SageTraining.step(player), bond = SageTraining.bond(player);
        if (speaker instanceof NarutoNpcEntity npc && npc.getVariant() == NarutoNpcVariant.OROCHIMARU) {
            if (!(Senjutsu.spared(npc, player) || path == Senjutsu.Path.SNAKE)) return false;   // he only talks to the ones he spares
            npc.holdTalk(player, 600);
            if (CurseMark.offer(player, npc)) return true;   // one who found his laboratory
            if (SageExtras.canStart(player, Senjutsu.Path.SNAKE) && !data(player).getBoolean("OroAccepted")) {
                send(player, npc, List.of("sage.oro.meet.1", "sage.oro.meet.2|" + name), List.of("oro_what", "oro_away"));
            } else if (SageExtras.canStart(player, Senjutsu.Path.SNAKE)) {
                send(player, npc, List.of("sage.oro.contract"), List.of());
            } else if (path != Senjutsu.Path.SNAKE) {
                send(player, npc, List.of("sage.oro.other"), List.of());
            } else if (step == SageTraining.PERFECT_TRIAL) {
                int skill = PlayerSkillData.get(player, SkillType.SENJUTSU);
                if (skill < SageTraining.PERFECT_SKILL || bond < SageTraining.PERFECT_BOND) {
                    send(player, npc, List.of("sage.oro.not_yet|" + skill + "|" + SageTraining.PERFECT_SKILL + "|" + bond + "|" + SageTraining.PERFECT_BOND), List.of());
                } else {
                    send(player, npc, List.of("sage.oro.price.1", "sage.oro.price.2"), List.of("oro_give", "oro_refuse"));
                }
            } else if (step >= SageTraining.DONE) {
                send(player, npc, List.of(data(player).getBoolean("OroGave") ? "sage.oro.after_gave" : "sage.oro.after_refused"), List.of());
            } else {
                send(player, npc, List.of("sage.oro.student|" + name), List.of());
            }
            return true;
        }
        if (path != Senjutsu.Path.SNAKE) {
            send(player, speaker, List.of(speaker instanceof SageBeastEntity ? "sage.whitesnake.stranger" : "sage.kabuto.stranger"), List.of());
            return true;
        }
        if (speaker instanceof NarutoNpcEntity kabuto) {   // Kabuto: the jealous senior, warmer with the bond
            kabuto.holdTalk(player, 400);
            send(player, kabuto, List.of(bond < 4 ? "sage.kabuto.cold|" + name : bond < 8 ? "sage.kabuto.warm|" + name : "sage.kabuto.friend|" + name), List.of());
            return true;
        }
        if (SageTraining.daily(player, "TalkDay")) SageTraining.addBond(player, 1);
        bond = SageTraining.bond(player);   // today's heart counts at once: no "wait" with the hearts already there
        List<String> pages = new ArrayList<>(), choices = new ArrayList<>();
        switch (step) {
            case SageTraining.FEEL -> {
                pages.add("sage.whitesnake.feel.1|" + name);
                pages.add("sage.whitesnake.feel.2");
            }
            case BLIND -> {
                if (bond < 3) pages.add("sage.whitesnake.wait_bond|3|" + bond);
                else {
                    pages.add("sage.whitesnake.blind");
                    choices.add("blind_start");
                }
            }
            case SageTraining.APPROVE -> {
                if (bond < 5) pages.add("sage.whitesnake.wait_bond|5|" + bond);
                else {
                    pages.add("sage.whitesnake.approve.1|" + name);
                    pages.add("sage.whitesnake.approve.2");
                    approve(player);
                }
            }
            case SageTraining.PERFECT_TRIAL -> pages.add("sage.whitesnake.go_to_oro");
            default -> pages.add("sage.whitesnake.done");
        }
        send(player, speaker, pages, choices);
        return true;
    }

    static boolean choose(ServerPlayer player, Entity speaker, String choice) {
        if (CurseMark.choose(player, speaker, choice)) return true;
        switch (choice) {
            case "oro_what" -> {
                send(player, speaker, List.of("sage.oro.offer.1", "sage.oro.offer.2"), List.of("oro_accept", "oro_away"));
            }
            case "oro_away" -> send(player, speaker, List.of("sage.oro.away"), List.of());
            case "oro_accept" -> {
                if (!SageExtras.canStart(player, Senjutsu.Path.SNAKE)) return true;
                data(player).putBoolean("OroAccepted", true);
                ItemStack contract = new ItemStack(SageRealm.SNAKE_CONTRACT.get());
                if (!player.getInventory().add(contract)) player.drop(contract, false);
                send(player, speaker, List.of("sage.oro.accepted", "sage.kabuto.contract"), List.of());
            }
            case "blind_start" -> {
                if (SageTraining.step(player) == BLIND && SageTraining.bond(player) >= 3) startBlind(player);
            }
            case "oro_give", "oro_refuse" -> {
                if (SageTraining.step(player) != SageTraining.PERFECT_TRIAL || PlayerSkillData.get(player, SkillType.SENJUTSU) < SageTraining.PERFECT_SKILL
                        || SageTraining.bond(player) < SageTraining.PERFECT_BOND) return true;
                boolean give = choice.equals("oro_give");
                if (give) player.hurt(player.damageSources().magic(), 4.0F);
                data(player).putBoolean(give ? "OroGave" : "OroRefused", true);
                perfect(player);
                send(player, speaker, List.of(give ? "sage.oro.gave" : "sage.oro.refused", "sage.whitesnake.last_word"), List.of());
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- the contract

    /** Only for whom Orochimaru accepted; signing makes the snakes' student. Afterwards it opens Ryuchi, or calls Aoda. */
    static void useContract(ServerPlayer player) {
        Senjutsu.Path path = Senjutsu.path(player);
        if (SageExtras.canStart(player, Senjutsu.Path.SNAKE)) {
            if (!data(player).getBoolean("OroAccepted")) {
                player.displayClientMessage(ModText.text("message.sage.snake.not_given").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            sign(player);
        } else if (path != Senjutsu.Path.SNAKE) {
            player.displayClientMessage(ModText.text("message.sage.contract.other_path").withStyle(ChatFormatting.GRAY), true);
        } else if (player.level().dimension() != SageRealm.REALM && SageTraining.step(player) < SageTraining.DONE) {
            SageRealm.enter(player, SageRealm.Land.SNAKE);   // the White Snake's reverse summoning
        } else {
            summonAoda(player);
        }
    }

    static boolean sign(ServerPlayer player) {
        if (player.getHealth() <= 5.0F) {
            player.displayClientMessage(ModText.text("message.sage.contract.too_weak").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        player.hurt(player.damageSources().magic(), 4.0F);
        SageExtras.keepCurrent(player);
        Senjutsu.set(player, Senjutsu.Path.SNAKE, 0);
        SageExtras.giveGuide(player);
        SageTraining.setStep(player, SageTraining.FEEL);
        data(player).putInt("Bond", 0);
        SageTraining.addBond(player, 1);
        SageRealm.Data.get(player.server).sign(SageRealm.Land.SNAKE, player.getGameProfile().getName());
        player.sendSystemMessage(ModText.text("message.sage.snake.signed").withStyle(ChatFormatting.DARK_PURPLE));
        player.level().playSound(null, player.blockPosition(), SoundEvents.CAT_HISS, SoundSource.PLAYERS, 1.0F, 0.6F);
        return true;
    }

    static void summonAoda(ServerPlayer player) {
        if (!PlayerSkillData.consumeChakra(player, 150)) {
            player.displayClientMessage(ModText.text("message.sage.summon.no_chakra").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        for (SageBeastEntity old : player.serverLevel().getEntitiesOfClass(SageBeastEntity.class, player.getBoundingBox().inflate(64),
                b -> b.kind() == SageBeastEntity.Kind.AODA && player.getUUID().equals(b.owner()))) old.discard();
        SageBeastEntity aoda = SageTraining.beast(player.serverLevel(), SageBeastEntity.Kind.AODA, player.blockPosition().offset(3, 0, 0));
        if (aoda == null) return;
        aoda.summon(player, 2400);
        aoda.setGrowth(0.45F);
        player.level().playSound(null, aoda.blockPosition(), SoundEvents.CAT_HISS, SoundSource.NEUTRAL, 1.0F, 0.5F);
    }

    // ---------------------------------------------------------------- the steps

    /** Step 1: a full bar while the Sage Eye Crystals watch (within 6 blocks of one). */
    static void onFull(ServerPlayer player) {
        if (Senjutsu.path(player) != Senjutsu.Path.SNAKE || SageTraining.step(player) != SageTraining.FEEL) return;
        var eye = SageRealm.block(SageRealm.Kind.SAGE_EYE_CRYSTAL);
        boolean watched = false;
        for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-6, -3, -6), player.blockPosition().offset(6, 6, 6))) {
            if (player.level().getBlockState(p).is(eye)) {
                watched = true;
                break;
            }
        }
        if (!watched) return;
        SageTraining.setStep(player, BLIND);
        Senjutsu.setEnergy(player, 0);
        player.sendSystemMessage(ModText.text("message.sage.snake.felt").withStyle(ChatFormatting.DARK_PURPLE));
        SageTraining.addBond(player, 1);
    }

    static void startBlind(ServerPlayer player) {
        long now = player.level().getGameTime();
        CompoundTag d = data(player);
        d.putLong("BlindUntil", now + BLIND_TICKS);
        d.putLong("BlindNext", now + 60);
        d.putInt("BlindOk", 0);
        d.putInt("BlindMiss", 0);
        d.remove("BlindAt");
        player.sendSystemMessage(ModText.text("message.sage.blind.start", BLIND_HITS).withStyle(ChatFormatting.DARK_PURPLE));
    }

    /** The blind trial, every tick: an attack is felt from a random side (the chalk-white edge); face it within 1.5 s. */
    static void tickBlind(ServerPlayer player) {
        CompoundTag d = data(player);
        long until = d.getLong("BlindUntil"), now = player.level().getGameTime();
        if (until == 0) return;
        if (now > until) {
            endBlind(player, false);
            return;
        }
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, true, false, false));
        if (d.contains("BlindAt")) {
            float want = d.getFloat("BlindYaw");
            float diff = Math.abs(net.minecraft.util.Mth.wrapDegrees(player.getYRot() - want));
            if (diff < 40) {
                int ok = d.getInt("BlindOk") + 1;
                d.putInt("BlindOk", ok);
                d.remove("BlindAt");
                d.putLong("BlindNext", now + 40 + player.getRandom().nextInt(40));
                player.displayClientMessage(ModText.text("message.sage.blind.dodged", ok, BLIND_HITS).withStyle(ChatFormatting.DARK_PURPLE), true);
                player.level().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8F, 1.2F);
                if (ok >= BLIND_HITS * SageExtras.hardness(player)) endBlind(player, true);
            } else if (now - d.getLong("BlindAt") > 30) {
                int miss = d.getInt("BlindMiss") + 1;
                d.putInt("BlindMiss", miss);
                d.remove("BlindAt");
                d.putLong("BlindNext", now + 40 + player.getRandom().nextInt(40));
                player.hurt(player.damageSources().magic(), 2.0F);
                player.displayClientMessage(ModText.text("message.sage.blind.missed", miss, BLIND_MISSES).withStyle(ChatFormatting.RED), true);
                if (miss >= BLIND_MISSES) endBlind(player, false);
            }
        } else if (now >= d.getLong("BlindNext")) {
            strike(player, player.getRandom().nextFloat() * 360F - 180F);
        }
    }

    /** One felt attack from the given world yaw: the edge flashes that way and a hiss comes from there. */
    static void strike(ServerPlayer player, float yaw) {
        CompoundTag d = data(player);
        d.putLong("BlindAt", player.level().getGameTime());
        d.putFloat("BlindYaw", yaw);
        double x = player.getX() - Math.sin(Math.toRadians(yaw)) * 8, z = player.getZ() + Math.cos(Math.toRadians(yaw)) * 8;
        if (!(player instanceof net.minecraftforge.common.util.FakePlayer)) {
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Senjutsu.Ping(-1, x, player.getY(), z));
        }
        player.level().playSound(null, x, player.getY(), z, SoundEvents.CAT_HISS, SoundSource.HOSTILE, 1.0F, 0.5F);
    }

    static void endBlind(ServerPlayer player, boolean passed) {
        CompoundTag d = data(player);
        for (String k : new String[]{"BlindUntil", "BlindNext", "BlindAt", "BlindYaw", "BlindOk", "BlindMiss"}) d.remove(k);
        player.removeEffect(MobEffects.BLINDNESS);
        if (passed) {
            SageTraining.setStep(player, SageTraining.APPROVE);
            player.sendSystemMessage(ModText.text("message.sage.blind.passed").withStyle(ChatFormatting.DARK_PURPLE));
            SageTraining.addBond(player, 1);
        } else {
            player.sendSystemMessage(ModText.text("message.sage.trial.failed").withStyle(ChatFormatting.GRAY));
        }
    }

    /** The snakes' price: each stage the Snake Eye mutation grows one step (PLAN_SENJUTSU.md 2b). */
    static void growEye(ServerPlayer player) {
        int now = AlchemyMutations.stage(player, AlchemyMutations.Mutation.SNAKE_EYE);
        if (now < 3) AlchemyMutations.set(player, AlchemyMutations.Mutation.SNAKE_EYE, now + 1);
    }

    static void approve(ServerPlayer player) {
        Senjutsu.set(player, Senjutsu.Path.SNAKE, Senjutsu.IMPERFECT);
        Senjutsu.setEnergy(player, Senjutsu.MAX_ENERGY);
        SageTraining.setStep(player, SageTraining.PERFECT_TRIAL);
        growEye(player);
        ItemStack art = new ItemStack(SageRealm.EARTH_RIP.get());
        if (!player.getInventory().add(art)) player.drop(art, false);
        player.sendSystemMessage(ModText.text("message.sage.snake.imperfect").withStyle(ChatFormatting.DARK_PURPLE));
        player.sendSystemMessage(ModText.text("message.sage.lab.hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));   // Kabuto, under his breath
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 0.7F);
        SageTraining.addBond(player, 1);
    }

    static void perfect(ServerPlayer player) {
        Senjutsu.set(player, Senjutsu.Path.SNAKE, Senjutsu.PERFECT);
        SageTraining.setStep(player, SageTraining.DONE);
        growEye(player);
        player.sendSystemMessage(ModText.text("message.sage.snake.perfect").withStyle(ChatFormatting.DARK_PURPLE));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (data(player).contains("BlindUntil")) tickBlind(player);
        // another item in the hand, or death: the clump is let go, it never hangs in the air
        if (HELD.containsKey(player.getUUID()) && !(player.isUsingItem() && player.getUseItem().getItem() instanceof EarthRipItem)) fling(player);
    }

    /** Who Ryuchi's guard snakes bite: anyone who never learned the snakes' way (not in creative or spectator mode). */
    static boolean stranger(ServerPlayer player) {
        return !player.isCreative() && !player.isSpectator() && Senjutsu.path(player) != Senjutsu.Path.SNAKE && !SageExtras.learned(player).contains("snake");
    }

    /** The masters of Ryuchi: the White Snake Sage coiled behind the shrine and Kabuto beside it; the laboratory to the east. */
    static void ensureMasters(ServerLevel realm, BlockPos shrine) {
        SnakeLands.lab(realm, shrine);
        if (!SageRealm.ready(realm, shrine, 20)) return;   // the masters may be there, not loaded yet: look again later (SageRealm.mastersTick)
        if (realm.getEntitiesOfClass(SageBeastEntity.class, new net.minecraft.world.phys.AABB(shrine).inflate(30),
                b -> b.kind() == SageBeastEntity.Kind.WHITE_SNAKE_SAGE).isEmpty()) {
            SageBeastEntity sage = SageTraining.beast(realm, SageBeastEntity.Kind.WHITE_SNAKE_SAGE, shrine.offset(0, 0, -12));
            if (sage != null) sage.setNoAi(true);
        }
        if (realm.getEntitiesOfClass(NarutoNpcEntity.class, new net.minecraft.world.phys.AABB(shrine).inflate(24),
                n -> n.getVariant() == NarutoNpcVariant.KABUTO).isEmpty()) {
            NarutoNpcEntity kabuto = ModEntities.NARUTO_NPC.get().create(realm);
            if (kabuto != null) {
                kabuto.moveTo(shrine.getX() + 3.5, shrine.getY(), shrine.getZ() - 2.5, 0, 0);
                kabuto.finalizeSpawn(realm, realm.getCurrentDifficultyAt(shrine), net.minecraft.world.entity.MobSpawnType.STRUCTURE, null, null);
                kabuto.setVariant(NarutoNpcVariant.KABUTO);
                kabuto.setNoAi(true);
                kabuto.setPersistenceRequired();
                realm.addFreshEntity(kabuto);
            }
        }
    }

    // ---------------------------------------------------------------- the snake sage's arts

    /** Shed skin: once each time the mode opens, a blow that would leave a quarter of the health sheds the old skin instead. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Senjutsu.active(player) || Senjutsu.path(player) != Senjutsu.Path.SNAKE
                || data(player).getBoolean("ShedUsed")) return;
        float after = player.getHealth() - event.getAmount();
        if (after > player.getMaxHealth() * 0.25F || after <= 0) return;
        data(player).putBoolean("ShedUsed", true);
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + player.getMaxHealth() * 0.3F));
        ItemEntity skin = new ItemEntity(player.level(), player.getX(), player.getY() + 0.3, player.getZ(), new ItemStack(SageRealm.SNAKE_SKIN.get()));
        player.level().addFreshEntity(skin);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1.0F, 0.5F);
        player.displayClientMessage(ModText.text("message.sage.snake.shed").withStyle(ChatFormatting.DARK_PURPLE), true);
    }

    /** Sage Art: Earth Ripping. Hold right-click: a piece of ground tears loose and floats where you look. Let go: it flies. */
    public static final class EarthRipItem extends Item {
        public EarthRipItem(Properties properties) {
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
            if (level.isClientSide) {
                player.startUsingItem(hand);
                return InteractionResultHolder.consume(stack);
            }
            ServerPlayer sp = (ServerPlayer) player;
            if (!Senjutsu.active(sp) || Senjutsu.path(sp) != Senjutsu.Path.SNAKE) {
                sp.displayClientMessage(ModText.text("message.sage.rip.need_mode").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(stack);
            }
            if (Senjutsu.energy(sp) < 80 || rip(sp) == 0) return InteractionResultHolder.fail(stack);
            Senjutsu.setEnergy(sp, Senjutsu.energy(sp) - 80);
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }

        @Override
        public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
            if (!level.isClientSide && user instanceof ServerPlayer player) hold(player);
        }

        @Override
        public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
            if (!level.isClientSide && user instanceof ServerPlayer player) fling(player);
        }
    }

    private static final Map<UUID, List<FallingBlockEntity>> HELD = new HashMap<>();

    /** How many blocks tear loose: 6, 18 or 40 by stage. */
    static int ripSize(int stage) {
        return stage >= Senjutsu.SIX_PATHS ? 40 : stage >= Senjutsu.PERFECT ? 18 : 6;
    }

    /** Tears a connected clump of ground where the player looks (20 blocks); protected, hard and container blocks stay. */
    static int rip(ServerPlayer player) {
        fling(player);
        HitResult hit = player.level().clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(20)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return 0;
        BlockPos start = ((BlockHitResult) hit).getBlockPos();
        ServerLevel level = player.serverLevel();
        boolean tear = level.getGameRules().getBoolean(AlchemyRules.SAGE_TERRAIN);
        List<FallingBlockEntity> held = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        queue.add(start);
        int limit = ripSize(Senjutsu.stage(player));
        while (!queue.isEmpty() && held.size() < limit) {
            BlockPos pos = queue.poll();
            if (!seen.add(pos) || pos.distSqr(start) > 16) continue;
            BlockState state = level.getBlockState(pos);
            if (!rippable(level, pos, state, player)) continue;
            FallingBlockEntity chunk = FallingBlockEntity.fall(level, pos, state);   // also lifts the block out of the world
            if (!tear) level.setBlock(pos, state, 3);   // nsnSageTerrain off: the ground is copied, never torn
            chunk.setNoGravity(true);
            chunk.dropItem = tear;
            if (!tear) chunk.disableDrop();   // a copy never becomes a second block
            held.add(chunk);
            for (Direction d : Direction.values()) queue.add(pos.relative(d));
        }
        if (held.isEmpty()) return 0;
        HELD.put(player.getUUID(), held);
        level.playSound(null, start, SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
        return held.size();
    }

    static boolean rippable(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        if (state.isAir() || !state.getFluidState().isEmpty() || state.hasBlockEntity()) return false;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || hardness >= 30) return false;   // bedrock, obsidian and their kind stay
        BlockEvent.BreakEvent asked = new BlockEvent.BreakEvent(level, pos, state, player);   // village protection, shrines, claims
        return !net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(asked);
    }

    /** Keeps the clump floating four blocks ahead of the eyes, in a loose ball. */
    static void hold(ServerPlayer player) {
        List<FallingBlockEntity> held = HELD.get(player.getUUID());
        if (held == null) return;
        Vec3 centre = player.getEyePosition().add(player.getLookAngle().scale(4.5));
        for (int i = 0; i < held.size(); i++) {
            FallingBlockEntity chunk = held.get(i);
            if (!chunk.isAlive()) continue;
            double a = i * 2.399963, r = 0.6 + 0.35 * Math.sqrt(i);
            Vec3 at = centre.add(Math.cos(a) * r, (i % 3 - 1) * 0.9, Math.sin(a) * r);
            chunk.setPos(at.x, at.y, at.z);
            chunk.setDeltaMovement(Vec3.ZERO);
            chunk.time = 1;   // never times out while held
        }
    }

    /** A flung clump: whom it has struck already (each foe once), and till when it is watched. */
    private record Flight(ServerPlayer owner, List<FallingBlockEntity> chunks, java.util.Set<UUID> struck, long until) {}

    private static final List<Flight> FLYING = new ArrayList<>();

    /** What a flung clump does to a foe, by stage. */
    static float ripDamage(int stage) {
        return stage >= Senjutsu.SIX_PATHS ? 40 : stage >= Senjutsu.PERFECT ? 26 : 14;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) FLYING.removeIf(f -> !fly(f));
    }

    private static boolean fly(Flight f) {
        boolean any = false;
        for (FallingBlockEntity chunk : f.chunks) {
            if (!chunk.isAlive() || chunk.level().getGameTime() > f.until) continue;
            any = true;
            for (LivingEntity e : chunk.level().getEntitiesOfClass(LivingEntity.class, chunk.getBoundingBox().expandTowards(chunk.getDeltaMovement()).inflate(0.4),
                    e -> OtsutsukiTechniques.foe(f.owner, e) && !f.struck.contains(e.getUUID()))) {
                f.struck.add(e.getUUID());
                Vec3 push = chunk.getDeltaMovement().scale(0.5);
                e.hurt(e.damageSources().indirectMagic(null, f.owner), ripDamage(Senjutsu.stage(f.owner)));
                e.push(push.x, 0.25, push.z);
                e.hurtMarked = true;
            }
        }
        return any;
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) fling(player);
    }

    @SubscribeEvent
    public static void onStop(net.minecraftforge.event.server.ServerStoppedEvent event) {
        HELD.clear();
        FLYING.clear();
    }

    /** Lets the clump fly where the player looks; it strikes whatever it hits and falls where it lands. */
    static void fling(ServerPlayer player) {
        List<FallingBlockEntity> held = HELD.remove(player.getUUID());
        if (held == null) return;
        Vec3 look = player.getLookAngle();
        FLYING.add(new Flight(player, held, new java.util.HashSet<>(), player.level().getGameTime() + 100));
        for (FallingBlockEntity chunk : held) {
            if (!chunk.isAlive()) continue;
            chunk.setNoGravity(false);
            chunk.setDeltaMovement(look.scale(1.8).add((player.getRandom().nextDouble() - 0.5) * 0.2, 0.15, (player.getRandom().nextDouble() - 0.5) * 0.2));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.0F, 1.4F);
    }
}
