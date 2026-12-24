package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/**
 * The Toad Path (PLAN_SENJUTSU.md parts 2a, 3, 10; phase S3): Jiraiya's invitation, the Toad Contract signed in blood,
 * Fukasaku's reverse summoning, four steps of training with a bond (0-10 hearts) that opens them, Shima's bug stew,
 * Gamakichi who grows with your bond, the Gamabunta trial for perfect Sage Mode and Jiraiya's letter.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class SageTraining {
    private SageTraining() {
    }

    public static final int NONE = 0, FEEL = 1, BALANCE = 2, KATA = 3, APPROVE = 4, PERFECT_TRIAL = 5, DONE = 6;
    static final int BALANCE_NEEDED = 3, KATA_HITS = 3, BUNTA_HITS = 10, KATA_TICKS = 800, BUNTA_TICKS = 1800;
    static final int PERFECT_SKILL = 500, PERFECT_BOND = 8;

    // ---------------------------------------------------------------- the record (inside Senjutsu's own)

    public static CompoundTag data(ServerPlayer player) {
        return Senjutsu.data(player);
    }

    public static int step(ServerPlayer player) {
        return data(player).getInt("Step");
    }

    static void setStep(ServerPlayer player, int step) {
        data(player).putInt("Step", step);
    }

    public static int bond(ServerPlayer player) {
        return data(player).getInt("Bond");
    }

    static void addBond(ServerPlayer player, int n) {
        int bond = Math.max(0, Math.min(10, bond(player) + n));
        data(player).putInt("Bond", bond);
        player.displayClientMessage(ModText.text(n >= 0 ? "message.sage.bond_up" : "message.sage.bond_down", "❤".repeat(bond) + "♡".repeat(10 - bond))
                .withStyle(n >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED), true);
    }

    static int kichiBond(ServerPlayer player) {
        return data(player).getInt("KichiBond");
    }

    static long day(Level level) {
        return level.getDayTime() / 24000L;
    }

    /** True once a game day for this key (a daily talk, a daily meal). */
    static boolean daily(ServerPlayer player, String key) {
        long today = day(player.level());
        if (data(player).contains(key) && data(player).getLong(key) == today) return false;
        data(player).putLong(key, today);
        return true;
    }

    // ---------------------------------------------------------------- the contract

    public static final class ContractItem extends Item {
        private final SageRealm.Land land;

        public ContractItem(Properties properties, SageRealm.Land land) {
            super(properties);
            this.land = land;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && land == SageRealm.Land.SNAKE) {
                SnakePath.useContract(sp);
            } else if (!level.isClientSide && player instanceof ServerPlayer sp && land == SageRealm.Land.SLUG) {
                SlugPath.useContract(sp);
            } else if (!level.isClientSide && player instanceof ServerPlayer sp) {
                if (SageExtras.canStart(sp, Senjutsu.Path.TOAD)) sign(sp);
                else if (Senjutsu.path(sp) == Senjutsu.Path.TOAD && sp.isShiftKeyDown() && step(sp) >= DONE) SageExtras.toggleShoulders(sp);
                else if (Senjutsu.path(sp) == Senjutsu.Path.TOAD) summonToad(sp);
                else sp.displayClientMessage(ModText.text("message.sage.contract.other_path").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    /** Signed in blood (2 hearts): the toads' student, the name written into the Lectern, and Fukasaku comes for you. */
    static boolean sign(ServerPlayer player) {
        if (player.getHealth() <= 5.0F) {
            player.displayClientMessage(ModText.text("message.sage.contract.too_weak").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        player.hurt(player.damageSources().magic(), 4.0F);
        SageExtras.keepCurrent(player);
        Senjutsu.set(player, Senjutsu.Path.TOAD, 0);
        SageExtras.giveGuide(player);
        setStep(player, FEEL);
        data(player).putInt("Bond", 0);
        addBond(player, 1);
        SageRealm.Data.get(player.server).sign(SageRealm.Land.TOAD, player.getGameProfile().getName());
        player.sendSystemMessage(ModText.text("message.sage.contract.signed").withStyle(ChatFormatting.GOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.FROG_AMBIENT, SoundSource.PLAYERS, 1.0F, 0.8F);
        SageBeastEntity guide = beast(player.serverLevel(), SageBeastEntity.Kind.FUKASAKU, player.blockPosition().offset(2, 0, 1));
        if (guide != null) guide.summon(player, 2400);
        return true;
    }

    /** Toad Summoning (the contract in hand, a student or a sage): Gamakichi, as big as your bond with him, for two minutes. */
    static void summonToad(ServerPlayer player) {
        if (!PlayerSkillData.consumeChakra(player, 100)) {
            player.displayClientMessage(ModText.text("message.sage.summon.no_chakra").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        for (SageBeastEntity old : player.serverLevel().getEntitiesOfClass(SageBeastEntity.class, player.getBoundingBox().inflate(64),
                b -> b.kind() == SageBeastEntity.Kind.GAMAKICHI && player.getUUID().equals(b.owner()))) old.discard();
        SageBeastEntity kichi = beast(player.serverLevel(), SageBeastEntity.Kind.GAMAKICHI, player.blockPosition().offset(2, 0, 0));
        if (kichi == null) return;
        kichi.summon(player, 2400);
        kichi.setGrowth(kichiGrowth(kichiBond(player)));
        player.level().playSound(null, kichi.blockPosition(), SoundEvents.FROG_AMBIENT, SoundSource.NEUTRAL, 1.2F, 1.1F);
        player.displayClientMessage(ModText.text(kichiBond(player) == 0 ? "message.sage.kichi.first" : "message.sage.kichi.hello").withStyle(ChatFormatting.GOLD), true);
    }

    /** Palm-sized at first (0.35 of the model), half a Gamabunta at 10 hearts. */
    static float kichiGrowth(int bond) {
        return 0.35F + bond * 0.12F;
    }

    static SageBeastEntity beast(ServerLevel level, SageBeastEntity.Kind kind, BlockPos near) {
        SageBeastEntity beast = (SageBeastEntity) ModEntities.SAGE_BEASTS.get(kind).get().create(level);
        if (beast == null) return null;
        BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near);
        beast.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        level.addFreshEntity(beast);
        return beast;
    }

    static final Item[] SWEETS = {Items.COOKIE, Items.SUGAR, Items.HONEY_BOTTLE, Items.CAKE, Items.PUMPKIN_PIE, Items.SWEET_BERRIES};

    // ---------------------------------------------------------------- who talks

    static boolean isMaster(Entity entity) {
        return entity instanceof SageBeastEntity b && (b.kind() == SageBeastEntity.Kind.FUKASAKU || b.kind() == SageBeastEntity.Kind.SHIMA);
    }

    /** The dialogue screen's answers come back here for Jiraiya and the toads (AlchemyMentor.Choice). */
    public static boolean talks(Entity entity) {
        return isMaster(entity) || SnakePath.speaks(entity) || SlugPath.talks(entity) || entity instanceof NarutoNpcEntity npc && npc.getVariant() == NarutoNpcVariant.JIRAIYA;
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) return;
        Entity target = event.getTarget();
        boolean handled = false;
        if (SnakePath.speaks(target) && !player.isShiftKeyDown()) {
            handled = SnakePath.talk(player, target);
        } else if (target instanceof NarutoNpcEntity npc && npc.getVariant() == NarutoNpcVariant.JIRAIYA && sparringWith(player, npc)) {
            // mid-spar he counts as a foe: a right click must not fall through to the village's mission screen
            player.displayClientMessage(ModText.text("message.sage.spar.start", SPAR_HITS).withStyle(ChatFormatting.GOLD), true);
            handled = true;
        } else if (target instanceof NarutoNpcEntity npc && npc.getVariant() == NarutoNpcVariant.JIRAIYA && !npc.isHostileTo(player) && !player.isShiftKeyDown()) {
            npc.holdTalk(player, 600);
            talkJiraiya(player, npc);
            handled = true;
        } else if (target instanceof SageBeastEntity beast) {
            if (beast.kind() == SageBeastEntity.Kind.GAMAKICHI && player.getUUID().equals(beast.owner())) handled = feedKichi(player, beast, event.getItemStack());
            else if (beast.kind() == SageBeastEntity.Kind.FUKASAKU) handled = talkFukasaku(player, beast);
            else if (beast.kind() == SageBeastEntity.Kind.SHIMA) handled = talkShima(player, beast);
            else if (beast.kind() == SageBeastEntity.Kind.OGAMA) handled = talkOgama(player, beast);
        }
        if (handled) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    static void send(ServerPlayer player, Entity speaker, List<String> pages, List<String> choices) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new AlchemyMentor.Dialogue(speaker.getId(), speaker.getDisplayName().getString(), "toad", pages, choices));
    }

    static void talkJiraiya(ServerPlayer player, NarutoNpcEntity jiraiya) {
        String name = player.getGameProfile().getName();
        Senjutsu.Path path = Senjutsu.path(player);
        if (SageExtras.canStart(player, Senjutsu.Path.TOAD)) {   // a newcomer, or a finished sage of another path
            send(player, jiraiya, List.of("sage.jiraiya.meet.1|" + name, "sage.jiraiya.meet.2", "sage.jiraiya.meet.3"), List.of("toad_accept", "toad_later"));
        } else if (path != Senjutsu.Path.TOAD) {
            send(player, jiraiya, List.of("sage.jiraiya.other"), List.of());
        } else if (step(player) >= DONE) {
            send(player, jiraiya, List.of("sage.jiraiya.proud|" + name), List.of());
        } else {
            send(player, jiraiya, List.of("sage.jiraiya.student|" + name), List.of());
        }
    }

    static boolean talkFukasaku(ServerPlayer player, SageBeastEntity fukasaku) {
        String name = player.getGameProfile().getName();
        if (Senjutsu.path(player) != Senjutsu.Path.TOAD) {
            send(player, fukasaku, List.of("sage.fukasaku.stranger"), List.of());
            return true;
        }
        if (player.level().dimension() != SageRealm.REALM) {   // the one who came for you after the contract
            send(player, fukasaku, List.of("sage.fukasaku.meet.1|" + name, "sage.fukasaku.meet.2"), List.of("go_myoboku"));
            return true;
        }
        if (daily(player, "TalkDay")) addBond(player, 1);
        List<String> pages = new ArrayList<>(), choices = new ArrayList<>();
        int step = step(player), bond = bond(player);
        switch (step) {
            case FEEL -> {
                pages.add("sage.fukasaku.feel.1|" + name);
                pages.add("sage.fukasaku.feel.2");
            }
            case BALANCE -> {
                if (bond < 3) pages.add("sage.fukasaku.wait_bond|3|" + bond);
                else pages.add("sage.fukasaku.balance|" + data(player).getInt("Balance") + "|" + BALANCE_NEEDED);
            }
            case KATA -> {
                if (bond < 5) pages.add("sage.fukasaku.wait_bond|5|" + bond);
                else {
                    pages.add("sage.fukasaku.kata");
                    choices.add("kata_start");
                }
            }
            case APPROVE -> {
                pages.add("sage.fukasaku.approve.1|" + name);
                pages.add("sage.fukasaku.prophecy");
                pages.add("sage.fukasaku.approve.2");
                approve(player);
            }
            case PERFECT_TRIAL -> {
                int skill = PlayerSkillData.get(player, SkillType.SENJUTSU);
                if (skill < PERFECT_SKILL || bond < PERFECT_BOND) pages.add("sage.fukasaku.perfect_wait|" + skill + "|" + PERFECT_SKILL + "|" + bond + "|" + PERFECT_BOND);
                else {
                    pages.add("sage.fukasaku.bunta");
                    choices.add("bunta_start");
                }
            }
            default -> pages.add("sage.fukasaku.done|" + name);
        }
        send(player, fukasaku, pages, choices);
        return true;
    }

    static boolean talkShima(ServerPlayer player, SageBeastEntity shima) {
        if (Senjutsu.path(player) != Senjutsu.Path.TOAD) {
            send(player, shima, List.of("sage.shima.stranger"), List.of());
        } else if (data(player).contains("StewDay") && data(player).getLong("StewDay") == day(player.level())) {
            send(player, shima, List.of("sage.shima.later"), List.of());
        } else {
            send(player, shima, List.of("sage.shima.stew"), List.of("stew_eat", "stew_refuse"));
        }
        return true;
    }

    static boolean feedKichi(ServerPlayer player, SageBeastEntity kichi, ItemStack held) {
        boolean sweet = false;
        for (Item item : SWEETS) sweet |= held.is(item);
        if (!sweet) {
            player.displayClientMessage(ModText.text("message.sage.kichi.hungry").withStyle(ChatFormatting.GOLD), true);
            return true;
        }
        if (!daily(player, "KichiDay")) {
            player.displayClientMessage(ModText.text("message.sage.kichi.full").withStyle(ChatFormatting.GOLD), true);
            return true;
        }
        if (!player.getAbilities().instabuild) held.shrink(1);
        int bond = Math.min(10, kichiBond(player) + 1);
        data(player).putInt("KichiBond", bond);
        kichi.setGrowth(kichiGrowth(bond));
        player.level().playSound(null, kichi.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 1.2F);
        player.displayClientMessage(ModText.text("message.sage.kichi.fed", "❤".repeat(bond) + "♡".repeat(10 - bond)).withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    /** An answer from the dialogue screen. */
    public static void choose(ServerPlayer player, Entity speaker, String choice) {
        if (SnakePath.choose(player, speaker, choice) || SlugPath.choose(player, speaker, choice)) return;
        switch (choice) {
            case "toad_accept" -> {
                if (!SageExtras.canStart(player, Senjutsu.Path.TOAD)) return;
                if (Senjutsu.path(player) == Senjutsu.Path.NONE && !data(player).getBoolean("SparWon")) {   // a newcomer first shows Jiraiya what they have
                    send(player, speaker, List.of("sage.jiraiya.spar.ask"), List.of("spar_start", "toad_later"));
                    return;
                }
                ItemStack contract = new ItemStack(SageRealm.TOAD_CONTRACT.get());
                if (!player.getInventory().add(contract)) player.drop(contract, false);
                send(player, speaker, List.of("sage.jiraiya.contract"), List.of());
            }
            case "spar_start" -> {
                if (speaker instanceof NarutoNpcEntity jiraiya && SageExtras.canStart(player, Senjutsu.Path.TOAD) && !data(player).contains("SparUntil")) startSpar(player, jiraiya);
            }
            case "go_myoboku" -> {
                if (Senjutsu.path(player) != Senjutsu.Path.TOAD) return;
                if (speaker instanceof SageBeastEntity guide && player.getUUID().equals(guide.owner())) guide.discard();
                SageRealm.enter(player, SageRealm.Land.TOAD);
            }
            case "kata_start" -> {
                if (step(player) == KATA && bond(player) >= 5) startTrial(player, speaker, KATA_TICKS, "message.sage.kata.start");
            }
            case "bunta_start" -> {
                if (step(player) != PERFECT_TRIAL) return;
                SageBeastEntity bunta = beast(player.serverLevel(), SageBeastEntity.Kind.GAMABUNTA, player.blockPosition().offset(0, 0, -12));
                if (bunta == null) return;
                bunta.summon(player, BUNTA_TICKS + 200);
                startTrial(player, bunta, BUNTA_TICKS, "message.sage.bunta.start");
            }
            case "stew_eat" -> {
                if (Senjutsu.path(player) != Senjutsu.Path.TOAD || !daily(player, "StewDay")) return;
                player.getFoodData().eat(8, 0.8F);
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
                player.sendSystemMessage(ModText.text("message.sage.stew.eaten").withStyle(ChatFormatting.GREEN));
                addBond(player, 1);
            }
            case "stew_refuse" -> {
                if (Senjutsu.path(player) != Senjutsu.Path.TOAD || !daily(player, "StewDay")) return;
                player.sendSystemMessage(ModText.text("message.sage.stew.refused").withStyle(ChatFormatting.GRAY));
                addBond(player, -1);
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- the steps

    /** The bar filled while standing in Sacred Oil: the first step, feeling nature, is done (Senjutsu.tick). */
    static void onFull(ServerPlayer player) {
        if (Senjutsu.path(player) != Senjutsu.Path.TOAD || step(player) != FEEL || !onOil(player)) return;
        setStep(player, BALANCE);
        data(player).putInt("Balance", 0);
        Senjutsu.setEnergy(player, 0);
        player.sendSystemMessage(ModText.text("message.sage.train.felt").withStyle(ChatFormatting.GOLD));
        addBond(player, 1);
    }

    /** Let go of a full bar before it turns you to stone: one balance (Senjutsu.press STOP). Three of them: the second step. */
    static void onRelease(ServerPlayer player) {
        if (Senjutsu.path(player) != Senjutsu.Path.TOAD || step(player) != BALANCE || Senjutsu.energy(player) < Senjutsu.MAX_ENERGY) return;
        if (bond(player) < 3) {
            player.displayClientMessage(ModText.text("message.sage.train.need_bond", 3, SageTraining.bond(player)).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        int n = data(player).getInt("Balance") + 1;
        data(player).putInt("Balance", n);
        Senjutsu.setEnergy(player, 0);
        player.displayClientMessage(ModText.text("message.sage.train.balance", n, BALANCE_NEEDED).withStyle(ChatFormatting.GOLD), true);
        if (n >= BALANCE_NEEDED) {
            setStep(player, KATA);
            player.sendSystemMessage(ModText.text("message.sage.train.balanced").withStyle(ChatFormatting.GOLD));
            addBond(player, 1);
        }
    }

    /** Turned to stone while training: Fukasaku's stick cracks it off sooner (Senjutsu.petrify). Returns the ticks of stone. */
    static int stoneTicks(ServerPlayer player, int normal) {
        if (Senjutsu.path(player) != Senjutsu.Path.TOAD || step(player) > BALANCE) return normal;
        boolean near = !player.serverLevel().getEntitiesOfClass(SageBeastEntity.class, player.getBoundingBox().inflate(16),
                b -> b.kind() == SageBeastEntity.Kind.FUKASAKU).isEmpty();
        if (!near) {
            player.hurt(player.damageSources().magic(), 2.0F);
            return normal;
        }
        player.sendSystemMessage(ModText.text("message.sage.train.stick").withStyle(ChatFormatting.GREEN));
        return 40;
    }

    static boolean onOil(ServerPlayer player) {
        BlockPos feet = player.blockPosition();
        var oil = SageRealm.block(SageRealm.Kind.SACRED_OIL);
        return player.level().getBlockState(feet).is(oil) || player.level().getBlockState(feet.below()).is(oil);
    }

    static void approve(ServerPlayer player) {
        Senjutsu.set(player, Senjutsu.Path.TOAD, Senjutsu.IMPERFECT);
        Senjutsu.setEnergy(player, Senjutsu.MAX_ENERGY);
        setStep(player, PERFECT_TRIAL);
        player.sendSystemMessage(ModText.text("message.sage.train.imperfect").withStyle(ChatFormatting.GOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
        addBond(player, 1);
    }

    static void startTrial(ServerPlayer player, Entity target, int ticks, String message) {
        CompoundTag mark = target.getPersistentData();
        mark.putUUID("NsnTrialOf", player.getUUID());
        mark.putInt("NsnTrialHits", 0);
        data(player).putLong("TrialUntil", player.level().getGameTime() + ticks);
        data(player).putUUID("TrialTarget", target.getUUID());
        player.sendSystemMessage(ModText.text(message).withStyle(ChatFormatting.GOLD));
    }

    /** A trial beast is never hurt: Fukasaku hops away after each touch, Gamabunta counts the sage's blows. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof SageBeastEntity beast) || beast.level().isClientSide) return;
        CompoundTag mark = beast.getPersistentData();
        boolean trial = event.getSource().getEntity() instanceof ServerPlayer p && mark.hasUUID("NsnTrialOf") && mark.getUUID("NsnTrialOf").equals(p.getUUID());
        if (isMaster(beast) && beast.level().dimension() == SageRealm.REALM || trial || beast.owner() != null && event.getSource().getEntity() instanceof Player pl
                && pl.getUUID().equals(beast.owner())) event.setCanceled(true);
        if (!trial) return;
        ServerPlayer player = (ServerPlayer) event.getSource().getEntity();
        if (player.level().getGameTime() > data(player).getLong("TrialUntil")) {
            failTrial(player);
            return;
        }
        boolean bunta = beast.kind() == SageBeastEntity.Kind.GAMABUNTA;
        if (bunta && !Senjutsu.active(player)) {
            player.displayClientMessage(ModText.text("message.sage.bunta.need_mode").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        int hits = mark.getInt("NsnTrialHits") + 1;
        mark.putInt("NsnTrialHits", hits);
        int needed = bunta ? BUNTA_HITS : KATA_HITS * SageExtras.hardness(player);   // an extra path's trial is twice as long
        player.displayClientMessage(ModText.text("message.sage.trial.hit", hits, needed).withStyle(ChatFormatting.GOLD), true);
        if (!bunta) hop(beast);
        if (hits < needed) return;
        mark.remove("NsnTrialOf");
        data(player).remove("TrialUntil");
        if (bunta) {
            Senjutsu.set(player, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
            setStep(player, DONE);
            player.sendSystemMessage(ModText.text("message.sage.bunta.won").withStyle(ChatFormatting.GOLD));
            ItemStack letter = jiraiyaLetter(player);
            if (!player.getInventory().add(letter)) player.drop(letter, false);
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 0.8F);
            beast.discard();
        } else {
            setStep(player, APPROVE);
            player.sendSystemMessage(ModText.text("message.sage.kata.done").withStyle(ChatFormatting.GOLD));
        }
        addBond(player, 1);
    }

    /** Fukasaku springs 4-7 blocks away, as an old toad does. */
    static void hop(SageBeastEntity beast) {
        var random = beast.getRandom();
        for (int tries = 0; tries < 12; tries++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = 4 + random.nextDouble() * 3;
            int x = (int) Math.floor(beast.getX() + Math.cos(angle) * distance), z = (int) Math.floor(beast.getZ() + Math.sin(angle) * distance);
            int y = beast.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - beast.getY()) > 2) continue;   // never onto a pillar or a roof the sage cannot reach
            beast.teleportTo(x + 0.5, y, z + 0.5);
            break;
        }
        beast.level().playSound(null, beast.blockPosition(), SoundEvents.FROG_LONG_JUMP, SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    static void failTrial(ServerPlayer player) {
        data(player).remove("TrialUntil");
        if (data(player).hasUUID("TrialTarget") && player.serverLevel().getEntity(data(player).getUUID("TrialTarget")) instanceof SageBeastEntity beast) {
            beast.getPersistentData().remove("NsnTrialOf");
            if (beast.kind() == SageBeastEntity.Kind.GAMABUNTA) beast.discard();
        }
        player.sendSystemMessage(ModText.text("message.sage.trial.failed").withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        long until = data(player).getLong("TrialUntil");
        if (until > 0 && player.level().getGameTime() > until) failTrial(player);
        long spar = data(player).getLong("SparUntil");
        if (spar > 0 && player.level().getGameTime() > spar) endSpar(player, false);
    }

    /** Jiraiya's letter, a written book in the player's own language. */
    static ItemStack jiraiyaLetter(ServerPlayer player) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "Jiraiya");
        tag.putString("author", "Jiraiya");
        ListTag pages = new ListTag();
        for (int i = 1; i <= 3; i++) {
            pages.add(StringTag.valueOf(Component.Serializer.toJson(ModText.text("sage.letter." + i, player.getGameProfile().getName()))));
        }
        tag.put("pages", pages);
        tag.putBoolean("resolved", false);
        return book;
    }

    // ---------------------------------------------------------------- the masters of Myoboku

    // ---------------------------------------------------------------- Jiraiya's spar (PLAN_SENJUTSU.md 2a, 10a)

    static final int SPAR_HITS = 6, SPAR_TICKS = 1200;

    /** "Show me what you have": Jiraiya fights the newcomer for a minute. Six clean blows win the contract; he never kills. */
    static void startSpar(ServerPlayer player, NarutoNpcEntity jiraiya) {
        jiraiya.getPersistentData().remove("NsnTalkTo");
        jiraiya.getPersistentData().putUUID("NsnSpar", player.getUUID());
        jiraiya.getPersistentData().putInt("NsnSparHits", 0);
        data(player).putLong("SparUntil", player.level().getGameTime() + SPAR_TICKS);
        data(player).putUUID("SparWith", jiraiya.getUUID());
        jiraiya.setTarget(player);
        player.sendSystemMessage(ModText.text("message.sage.spar.start", SPAR_HITS).withStyle(ChatFormatting.GOLD));
    }

    static boolean sparringWith(ServerPlayer player, NarutoNpcEntity jiraiya) {
        return data(player).hasUUID("SparWith") && data(player).getUUID("SparWith").equals(jiraiya.getUUID());
    }

    static void endSpar(ServerPlayer player, boolean won) {
        CompoundTag d = data(player);
        endSpar(player, d.hasUUID("SparWith") && player.serverLevel().getEntity(d.getUUID("SparWith")) instanceof NarutoNpcEntity n ? n : null, won);
    }

    static void endSpar(ServerPlayer player, NarutoNpcEntity jiraiya, boolean won) {
        CompoundTag d = data(player);
        d.remove("SparUntil");
        d.remove("SparWith");
        if (jiraiya != null) {
            jiraiya.getPersistentData().remove("NsnSpar");
            jiraiya.setTarget(null);
            jiraiya.setHealth(jiraiya.getMaxHealth());
        }
        if (!won) {
            player.sendSystemMessage(ModText.text("message.sage.spar.lost").withStyle(ChatFormatting.GRAY));
            return;
        }
        d.putBoolean("SparWon", true);
        ItemStack contract = new ItemStack(SageRealm.TOAD_CONTRACT.get());
        if (!player.getInventory().add(contract)) player.drop(contract, false);
        if (jiraiya != null) {
            jiraiya.holdTalk(player, 400);
            send(player, jiraiya, List.of("sage.jiraiya.spar.won|" + player.getGameProfile().getName(), "sage.jiraiya.contract"), List.of());
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /**
     * A blow on Jiraiya in a spar counts (one each half second) and neither hurts him nor angers his village: called first
     * thing in NarutoNpcEntity.hurt, before its ally check (a Konoha ninja may spar too) and its alarm to the village.
     */
    public static boolean sparHit(NarutoNpcEntity jiraiya, net.minecraft.world.damagesource.DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return false;
        CompoundTag mark = jiraiya.getPersistentData();
        if (!mark.hasUUID("NsnSpar") || !mark.getUUID("NsnSpar").equals(player.getUUID())) return false;
        long now = player.level().getGameTime();
        if (now - mark.getLong("NsnSparLast") < 10) return true;
        mark.putLong("NsnSparLast", now);
        int hits = mark.getInt("NsnSparHits") + 1;
        mark.putInt("NsnSparHits", hits);
        player.displayClientMessage(ModText.text("message.sage.trial.hit", hits, SPAR_HITS).withStyle(ChatFormatting.GOLD), true);
        if (hits >= SPAR_HITS) endSpar(player, jiraiya, true);
        return true;
    }

    /** Jiraiya stops before the newcomer falls: a blow that would leave under 3 hearts ends the spar instead. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSparHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !data(player).hasUUID("SparWith")) return;
        if (event.getSource().getEntity() == null || !data(player).getUUID("SparWith").equals(event.getSource().getEntity().getUUID())) return;
        if (player.getHealth() - event.getAmount() <= 6.0F) {
            event.setCanceled(true);
            endSpar(player, event.getSource().getEntity() instanceof NarutoNpcEntity j ? j : null, false);
        }
    }

    // ---------------------------------------------------------------- the Great Toad Sage (PLAN_SENJUTSU.md 9a)

    static final int PROPHECIES = 8;

    /** He dozes in his hall; to a toad sage he wakes, says the day's prophecy and, once a sage is finished, blesses them. */
    static boolean talkOgama(ServerPlayer player, SageBeastEntity ogama) {
        boolean toad = Senjutsu.path(player) == Senjutsu.Path.TOAD || SageExtras.learned(player).contains("toad");
        if (!toad) {
            send(player, ogama, List.of("sage.ogama.asleep"), List.of());
            return true;
        }
        List<String> pages = new ArrayList<>();
        pages.add("sage.ogama.wake|" + player.getGameProfile().getName());
        pages.add("sage.ogama.prophecy." + Math.floorMod(day(player.level()) * 31 + player.getUUID().hashCode(), PROPHECIES));
        if (daily(player, "OgamaDay")) addBond(player, 1);
        if (step(player) >= DONE && !data(player).getBoolean("OgamaBlessed")) {
            data(player).putBoolean("OgamaBlessed", true);
            pages.add("sage.ogama.blessing");
            ItemStack oil = new ItemStack(SageRealm.TOAD_OIL.get(), 4);
            if (!player.getInventory().add(oil)) player.drop(oil, false);
        }
        send(player, ogama, pages, List.of());
        player.level().playSound(null, ogama.blockPosition(), SoundEvents.FROG_AMBIENT, SoundSource.NEUTRAL, 2.0F, 0.4F);
        return true;
    }

    /** The Great Toad Sage's hall, north of the shrine: a raised court, four tall pillars with lanterns, a roof frame. */
    static void buildOgamaHall(ServerLevel realm, BlockPos c) {
        var floor = SageRealm.block(SageRealm.Kind.TOAD_STONE_BRICKS).defaultBlockState();
        var pillar = SageRealm.block(SageRealm.Kind.TOAD_STONE).defaultBlockState();
        var lantern = SageRealm.block(SageRealm.Kind.TOAD_LANTERN).defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-6, -6, -6), c.offset(6, 10, 6))) {
            int dy = p.getY() - c.getY();
            if (dy == -1 || dy < -1 && !realm.getBlockState(p).isSolid()) realm.setBlock(p, floor, 2);
            else if (dy >= 0) realm.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
        for (int[] k : new int[][]{{-6, -6}, {6, -6}, {-6, 6}, {6, 6}}) {
            for (int dy = 0; dy < 8; dy++) realm.setBlock(c.offset(k[0], dy, k[1]), pillar, 2);
            realm.setBlock(c.offset(k[0], 8, k[1]), lantern, 2);
        }
        for (int i = -6; i <= 6; i++) {   // the roof frame: beams joining the pillar tops
            for (BlockPos p : new BlockPos[]{c.offset(i, 7, -6), c.offset(i, 7, 6), c.offset(-6, 7, i), c.offset(6, 7, i)}) realm.setBlock(p, floor, 2);
        }
    }

    /** Fukasaku and Shima stand by the Myoboku shrine (spawned once; again if they are gone), the Great Toad Sage in his hall. */
    static void ensureMasters(ServerLevel realm, BlockPos shrine) {
        SageRealm.Data data = SageRealm.Data.get(realm.getServer());
        BlockPos hall = shrine.offset(0, 0, -17);
        if (!data.shrines.contains("ogama_hall")) {
            buildOgamaHall(realm, hall);
            data.shrines.putLong("ogama_hall", hall.asLong());
            data.setDirty();
        }
        if (!SageRealm.ready(realm, shrine, 20) || !SageRealm.ready(realm, hall, 20)) return;   // not loaded yet: SageRealm.mastersTick looks again
        if (realm.getEntitiesOfClass(SageBeastEntity.class, new net.minecraft.world.phys.AABB(hall).inflate(30), b -> b.kind() == SageBeastEntity.Kind.OGAMA).isEmpty()) {
            SageBeastEntity ogama = beast(realm, SageBeastEntity.Kind.OGAMA, hall.offset(0, 0, -3));   // at the back, room before him
            if (ogama != null) {
                ogama.setNoAi(true);
                ogama.setYRot(0);
                ogama.setYHeadRot(0);
                ogama.yBodyRot = 0;   // facing the shrine
            }
        }
        for (SageBeastEntity.Kind kind : new SageBeastEntity.Kind[]{SageBeastEntity.Kind.FUKASAKU, SageBeastEntity.Kind.SHIMA}) {
            boolean there = !realm.getEntitiesOfClass(SageBeastEntity.class, new net.minecraft.world.phys.AABB(shrine).inflate(24), b -> b.kind() == kind).isEmpty();
            if (there) continue;
            SageBeastEntity master = beast(realm, kind, shrine.offset(kind == SageBeastEntity.Kind.FUKASAKU ? -3 : 3, 0, -2));
            if (master != null) master.setNoAi(true);   // they keep to the shrine
        }
    }
}
