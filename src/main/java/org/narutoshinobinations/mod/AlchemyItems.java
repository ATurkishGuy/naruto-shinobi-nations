package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/** The alchemy items (PLAN_SIMYA_DNA.md): syringe, blood, DNA essence, serum, and the two recipe books. */
public final class AlchemyItems {
    private AlchemyItems() {
    }

    private static ShinobiClan clan(ItemStack stack) {
        return stack.hasTag() ? ShinobiClan.fromKey(stack.getTag().getString("Clan")) : null;
    }

    public static int purity(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt("Purity") : 0;
    }

    private static Component clanName(ShinobiClan clan) {
        return clan == null ? Component.literal("?") : clan.displayComponent();
    }

    /** Right-click a clan shinobi (or their body) and hold still three seconds: the tube fills a third each second. */
    public static class EmptySyringeItem extends Item {
        public EmptySyringeItem(Properties properties) {
            super(properties);
        }

        public static int fill(ItemStack stack) {
            return stack.hasTag() ? stack.getTag().getInt("Fill") : 0;
        }

        public static void setFill(ItemStack stack, int fill) {
            if (fill <= 0) {
                if (stack.hasTag()) {
                    stack.getTag().remove("Fill");
                    if (stack.getTag().isEmpty()) stack.setTag(null);
                }
            } else {
                stack.getOrCreateTag().putInt("Fill", fill);
            }
        }

        /** Shift + use in the air: draw the donor's inborn clan, or the newest clan they got by injection (half as good). */
        public static boolean secondHand(ItemStack stack) {
            return stack.hasTag() && stack.getTag().getBoolean("SecondHand");
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!player.isShiftKeyDown()) {   // in the air: one's own blood, given freely
                if (player instanceof ServerPlayer self && !BloodDraw.drawing(self)) BloodDraw.start(self, hand, self);
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            if (!level.isClientSide) {
                boolean second = !secondHand(stack);
                if (second) stack.getOrCreateTag().putBoolean("SecondHand", true);
                else if (stack.hasTag()) stack.getTag().remove("SecondHand");
                player.displayClientMessage(ModText.text(second ? "message.alchemy.mode_second" : "message.alchemy.mode_inborn"), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text(secondHand(stack) ? "tooltip.alchemy.mode_second" : "tooltip.alchemy.mode_inborn").withStyle(ChatFormatting.YELLOW));
            tooltip.add(ModText.text("tooltip.alchemy.syringe").withStyle(ChatFormatting.GRAY));
            tooltip.add(ModText.text("tooltip.alchemy.syringe_self").withStyle(ChatFormatting.GRAY));
            tooltip.add(ModText.text("tooltip.alchemy.syringe_rules").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static class BloodSampleItem extends Item {
        public BloodSampleItem(Properties properties) {
            super(properties);
        }

        public static ItemStack of(ShinobiClan clan, String donor) {
            return of(clan, donor, 90, false);
        }

        /** Quality 0-100 (part 3): the essence's purity is the tubes' average. A legend's blood is named so. */
        public static ItemStack of(ShinobiClan clan, String donor, int quality, boolean legend) {
            ItemStack stack = new ItemStack(ModItems.BLOOD_SAMPLE.get());
            stack.getOrCreateTag().putString("Clan", clan.key());
            stack.getTag().putString("Donor", donor);
            stack.getTag().putInt("Quality", quality);
            if (legend) stack.getTag().putBoolean("Legend", true);
            return stack;
        }

        public static int quality(ItemStack stack) {
            return stack.hasTag() && stack.getTag().contains("Quality") ? stack.getTag().getInt("Quality") : 90;
        }

        /** Days a tube stays fresh; after that it loses ten a day (part 3.3). A sealed tube never goes off. */
        public static final int FRESH_DAYS = 3, DECAY_PER_DAY = 10;

        /** The quality now (game time {@code now}; 0 or less: as drawn). */
        public static int quality(ItemStack stack, long now) {
            int drawn = quality(stack);
            if (now <= 0 || !stack.hasTag() || stack.getTag().getBoolean("Sealed") || !stack.getTag().contains("DrawnAt")) return drawn;
            if (stack.getTag().contains("FrozenAt")) now = stack.getTag().getLong("FrozenAt");   // in a Cold Cabinet: time stood still
            long days = (now - stack.getTag().getLong("DrawnAt")) / 24000L;
            return (int) Math.max(0, drawn - Math.max(0, days - FRESH_DAYS) * DECAY_PER_DAY);
        }

        /** A legend's blood (Itachi, Hashirama...): the kekkei genkai serums want it. */
        public static boolean legend(ItemStack stack) {
            return stack.hasTag() && stack.getTag().getBoolean("Legend");
        }

        /** Into a Cold Cabinet (AlchemyLab): the clock stops at {@code now}. */
        public static void freeze(ItemStack stack, long now) {
            if (now <= 0 || !stack.hasTag() || !stack.getTag().contains("DrawnAt") || stack.getTag().contains("FrozenAt")) return;
            stack.getTag().putLong("FrozenAt", now);
        }

        /** Out of it: the drawing time moves on by as long as it lay in the cold. */
        public static void thaw(ItemStack stack, long now) {
            if (stack.isEmpty() || !stack.hasTag() || !stack.getTag().contains("FrozenAt")) return;
            long frozen = stack.getTag().getLong("FrozenAt");
            stack.getTag().putLong("DrawnAt", stack.getTag().getLong("DrawnAt") + Math.max(0, now - frozen));
            stack.getTag().remove("FrozenAt");
        }

        public static void stamp(ItemStack stack, long now) {
            stack.getOrCreateTag().putLong("DrawnAt", now);
        }

        /** Sealed: kept at the quality it has now, for good. */
        public static ItemStack sealed(ItemStack tube, long now) {
            ItemStack out = tube.copyWithCount(1);
            out.getOrCreateTag().putInt("Quality", quality(tube, now));
            out.getTag().remove("DrawnAt");
            out.getTag().putBoolean("Sealed", true);
            return out;
        }

        public static ShinobiClan clanOf(ItemStack stack) {
            return clan(stack);
        }

        @Override
        public Component getName(ItemStack stack) {
            ShinobiClan clan = clan(stack);
            if (clan == null) return super.getName(stack);
            boolean legend = stack.getTag().getBoolean("Legend");
            return Component.translatable(getDescriptionId() + (legend ? ".legend" : ".named"), clanName(clan))
                    .withStyle(legend ? ChatFormatting.GOLD : ChatFormatting.RESET);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return stack.hasTag() && stack.getTag().getBoolean("Legend");
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("tooltip.alchemy.quality", quality(stack, level == null ? 0 : level.getGameTime())).withStyle(ChatFormatting.RED));
            if (stack.hasTag() && stack.getTag().getBoolean("Sealed")) tooltip.add(ModText.text("tooltip.alchemy.sealed").withStyle(ChatFormatting.AQUA));
            if (stack.hasTag() && !stack.getTag().getString("Donor").isEmpty()) {
                tooltip.add(ModText.text("tooltip.alchemy.donor", stack.getTag().getString("Donor")).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    public static class DnaEssenceItem extends Item {
        public DnaEssenceItem(Properties properties) {
            super(properties);
        }

        public static ItemStack of(ShinobiClan clan, int purity) {
            ItemStack stack = new ItemStack(ModItems.DNA_ESSENCE.get());
            stack.getOrCreateTag().putString("Clan", clan.key());
            stack.getTag().putInt("Purity", purity);
            return stack;
        }

        public static ShinobiClan clanOf(ItemStack stack) {
            return clan(stack);
        }

        @Override
        public Component getName(ItemStack stack) {
            ShinobiClan clan = clan(stack);
            return clan == null ? super.getName(stack) : Component.translatable(getDescriptionId() + ".named", clanName(clan));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("tooltip.alchemy.purity", purity(stack)).withStyle(ChatFormatting.AQUA));
        }
    }

    /** What a serum grants, and how much of a body's genetic resistance it fills. */
    public enum SerumKind {
        CLAN("clan", 100), SHARINGAN("sharingan", 80), MOKUTON("mokuton", 150), RINNEGAN("rinnegan", 300),
        /** One more Mangekyou for a body that has the Sharingan, with its jutsu; made with a Mutagen, so it can mutate even when it takes. */
        MANGEKYOU("mangekyou", 200),
        /** Blood Cleansing: takes the newest injected clan out again (part 7); only into oneself. */
        CLEANSE("cleanse", 0);

        public final String key;
        private final int cost;

        SerumKind(String key, int cost) {
            this.key = key;
            this.cost = cost;
        }

        int cost(ShinobiClan clan) {
            return this == CLAN && clan != null ? GeneticData.transferCost(clan) : cost;
        }

        static SerumKind of(String key) {
            for (SerumKind kind : values()) if (kind.key.equals(key)) return kind;
            return null;
        }
    }

    /** Right-click a player to inject them, or use it in the air on yourself. */
    public static class DnaSerumItem extends Item {
        public DnaSerumItem(Properties properties) {
            super(properties);
        }

        public static ItemStack of(SerumKind kind, ShinobiClan clan, int purity) {
            ItemStack stack = new ItemStack(ModItems.DNA_SERUM.get());
            stack.getOrCreateTag().putString("Kind", kind.key);
            if (clan != null) stack.getTag().putString("Clan", clan.key());
            stack.getTag().putInt("Purity", purity);
            return stack;
        }

        static SerumKind kind(ItemStack stack) {
            return stack.hasTag() ? SerumKind.of(stack.getTag().getString("Kind")) : null;
        }

        @Override
        public Component getName(ItemStack stack) {
            SerumKind kind = kind(stack);
            return kind == null ? super.getName(stack) : Component.translatable(getDescriptionId() + "." + kind.key, clanName(clan(stack)));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            SerumKind kind = kind(stack);
            tooltip.add(ModText.text("tooltip.alchemy.purity", purity(stack)).withStyle(ChatFormatting.AQUA));
            if (kind != null) tooltip.add(ModText.text("tooltip.alchemy.cost", kind.cost(clan(stack))).withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(ModText.text("tooltip.alchemy.serum").withStyle(ChatFormatting.GRAY));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer self) inject(self, self, stack);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        /** The chance a body takes it: its purity, cut by how little room its genetic resistance has left. */
        public static double chance(ServerPlayer patient, SerumKind kind, ShinobiClan clan, int purity) {
            int room = Math.max(0, GeneticData.resistance(patient) - GeneticData.load(patient));
            int cost = kind == SerumKind.CLAN && clan != null ? GeneticData.cost(patient, clan) : kind.cost(clan);
            return Math.max(0.05D, purity / 100.0D * Math.min(1.0D, room / (double) Math.max(1, cost)));
        }

        /** Blood Cleansing: only into oneself (no one cleanses a clan out of an enemy), the newest transfer out. */
        private static boolean cleanse(ServerPlayer doctor, ServerPlayer patient, ItemStack stack) {
            if (doctor != patient) {
                doctor.displayClientMessage(ModText.text("message.alchemy.cleanse_self_only"), true);
                return false;
            }
            boolean mutationGone = AlchemyMutations.cleanseOne(patient);   // a mutation goes first (PLAN_SIMYA_FAZ4.md part 12)
            ShinobiClan gone = mutationGone ? null : GeneticData.cleanse(patient);
            if (gone == null && !mutationGone) {
                doctor.displayClientMessage(ModText.text("message.alchemy.cleanse_nothing"), true);
                return false;
            }
            if (!doctor.getAbilities().instabuild) stack.shrink(1);
            ItemStack syringe = new ItemStack(ModItems.EMPTY_SYRINGE.get());
            if (!doctor.getInventory().add(syringe)) doctor.drop(syringe, false);
            patient.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
            patient.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 0));
            if (gone != null) patient.sendSystemMessage(ModText.text("message.alchemy.cleansed", gone.displayComponent()).withStyle(ChatFormatting.AQUA));
            return true;
        }

        /** True when the serum was spent (taken or rejected); false when it could not be given at all. */
        public static boolean inject(ServerPlayer doctor, ServerPlayer patient, ItemStack stack) {
            SerumKind kind = kind(stack);
            ShinobiClan clan = clan(stack);
            if (!AlchemyRules.on(patient.level())) {
                doctor.displayClientMessage(ModText.text("message.alchemy.off"), true);
                return false;
            }
            if (kind == SerumKind.CLEANSE) return cleanse(doctor, patient, stack);
            if (kind == null || (kind == SerumKind.CLAN && clan == null)) return false;
            String already = switch (kind) {
                case CLAN -> PlayerShinobiData.getOwnedClans(patient).contains(clan) ? "already_clan" : null;
                case SHARINGAN -> PlayerShinobiData.hasKekkeiGenkai(patient, KekkeiGenkai.SHARINGAN) ? "already_kekkei" : null;
                case MOKUTON -> PlayerShinobiData.hasKekkeiGenkai(patient, KekkeiGenkai.MOKUTON) ? "already_kekkei" : null;
                case RINNEGAN -> PlayerShinobiData.hasKekkeiGenkai(patient, KekkeiGenkai.RINNEGAN) ? "already_kekkei" : null;
                case MANGEKYOU -> !PlayerShinobiData.hasKekkeiGenkai(patient, KekkeiGenkai.SHARINGAN) ? "needs_sharingan"
                        : PlayerMangekyouData.getOwnedTypes(patient).size() == MangekyouType.values().length ? "already_kekkei" : null;
                case CLEANSE -> null;   // handled above
            };
            if (already == null && kind == SerumKind.CLAN
                    && !AdminContentPolicy.get(patient.serverLevel()).canAcquire("clan", clan.key())) already = "blocked";
            if (already != null) {
                doctor.displayClientMessage(ModText.text("message.alchemy." + already), true);
                return false;
            }
            double chance = chance(patient, kind, clan, purity(stack));
            int cost = kind == SerumKind.CLAN ? GeneticData.cost(patient, clan) : kind.cost(clan);
            if (!doctor.getAbilities().instabuild) stack.shrink(1);
            ItemStack syringe = new ItemStack(ModItems.EMPTY_SYRINGE.get());
            if (!doctor.getInventory().add(syringe)) doctor.drop(syringe, false);
            GeneticData.learn(doctor, "done:inject");
            AlchemyMentor.check(doctor);
            boolean taken = patient.getRandom().nextDouble() < chance && switch (kind) {
                case CLAN -> PlayerShinobiData.addClan(patient, clan);
                case SHARINGAN -> PlayerShinobiData.addKekkeiGenkai(patient, KekkeiGenkai.SHARINGAN);
                case MOKUTON -> PlayerShinobiData.addKekkeiGenkai(patient, KekkeiGenkai.MOKUTON);
                case RINNEGAN -> PlayerShinobiData.addKekkeiGenkai(patient, KekkeiGenkai.RINNEGAN);
                case MANGEKYOU -> PlayerMangekyouData.awaken(patient) != null;
                case CLEANSE -> false;
            };
            int percent = (int) Math.round(chance * 100);
            Component what = Component.translatable(ModItems.DNA_SERUM.get().getDescriptionId() + "." + kind.key, clanName(clan));
            if (taken) {
                GeneticData.addLoad(patient, cost);
                // no Uchiha clan scroll opens a borrowed eye's stages, so the serum's eye comes whole
                if (kind == SerumKind.SHARINGAN) {
                    for (JutsuType stage : List.of(JutsuType.UCHIHA_SHARINGAN, JutsuType.UCHIHA_SHARINGAN_2_TOMOE, JutsuType.UCHIHA_SHARINGAN_3_TOMOE)) {
                        PlayerJutsuUnlockData.unlock(patient, stage);
                    }
                }
                if (kind == SerumKind.RINNEGAN) GeneticData.setBloodRinnegan(patient);
                if (kind == SerumKind.MANGEKYOU) {
                    MangekyouType eye = PlayerMangekyouData.getType(patient);
                    for (JutsuType jutsu : eye.mangekyouJutsus()) {
                        if (!PlayerJutsuUnlockData.unlock(patient, jutsu)) continue;
                        ItemStack item = new ItemStack(ModItems.itemFor(jutsu));
                        if (!patient.getInventory().add(item)) patient.drop(item, false);
                    }
                    patient.sendSystemMessage(ModText.text("message.alchemy.new_eye", eye.displayComponent()).withStyle(ChatFormatting.RED));
                    if (patient.getRandom().nextFloat() < AlchemyMutations.OVERLOAD_CHANCE) AlchemyMutations.mutate(patient);
                }
                if (kind == SerumKind.CLAN) GeneticData.recordTransfer(patient, clan);   // settles from 50% (part 6)
                patient.level().playSound(null, patient.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 0.6F);
                patient.sendSystemMessage(ModText.text("message.alchemy.taken", what, percent).withStyle(ChatFormatting.GREEN));
            } else {
                GeneticData.addLoad(patient, cost / 2);   // the rejected DNA still scars the body
                if (GeneticData.load(patient) > GeneticData.resistance(patient) && patient.getRandom().nextFloat() < AlchemyMutations.OVERLOAD_CHANCE) {
                    AlchemyMutations.mutate(patient);   // an overloaded body changes instead of throwing it out
                } else if (kind == SerumKind.CLAN) {
                    GeneticData.reject(patient, clan);   // each clan's DNA shows its own way
                } else {
                    patient.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                    patient.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
                    patient.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1200, 1));
                }
                patient.level().playSound(null, patient.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 0.5F, 0.6F);
                patient.sendSystemMessage(ModText.text("message.alchemy.rejected", what, percent).withStyle(ChatFormatting.DARK_RED));
            }
            if (doctor != patient) {
                doctor.sendSystemMessage(ModText.text(taken ? "message.alchemy.injected_taken" : "message.alchemy.injected_rejected",
                        patient.getDisplayName(), percent));
                patient.sendSystemMessage(ModText.text("message.alchemy.injected_by", doctor.getDisplayName()));
            }
            return true;
        }
    }

    /**
     * An alchemy scroll (Kabuto and Orochimaru carry one; other enemy shinobi sometimes): read, it teaches one recipe the
     * reader does not know yet, or else one bloodline's catalyst. A way to learn besides trying.
     */
    public static class AlchemyScrollItem extends Item {
        public AlchemyScrollItem(Properties properties) {
            super(properties.rarity(Rarity.UNCOMMON));
        }

        /** What it would teach this reader (a known-recipe key or "catalyst:<clan>"), or null when nothing is left. */
        public static String lesson(ServerPlayer reader) {
            List<String> left = new ArrayList<>();
            for (AlchemyRecipes.Recipe recipe : AlchemyRecipes.RECIPES) {
                if (!GeneticData.knows(reader, recipe.key()) && !AlchemyRecipes.isLegend(recipe)) left.add(recipe.key());   // Lost Recipes: fragments only
            }
            if (left.isEmpty()) {
                for (ShinobiClan clan : ShinobiClan.values()) if (!GeneticData.knows(reader, "catalyst:" + clan.key())) left.add("catalyst:" + clan.key());
            }
            return left.isEmpty() ? null : left.get(reader.getRandom().nextInt(left.size()));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer reader) {
                String lesson = lesson(reader);
                if (lesson == null) {
                    reader.displayClientMessage(ModText.text("message.alchemy.scroll_nothing"), true);
                    return InteractionResultHolder.fail(stack);
                }
                GeneticData.learn(reader, lesson);
                Component what = lesson.startsWith("catalyst:")
                        ? ModText.text("message.alchemy.scroll_catalyst", ShinobiClan.fromKey(lesson.substring(9)).displayComponent(),
                        GeneticData.catalyst(ShinobiClan.fromKey(lesson.substring(9))).getDescription())
                        : AlchemyRecipes.byKey(lesson).title();
                reader.sendSystemMessage(ModText.text("message.alchemy.scroll_learned", what).withStyle(ChatFormatting.GOLD));
                AlchemyMentor.check(reader);
                reader.level().playSound(null, reader.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
                if (!reader.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("tooltip.alchemy.scroll").withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * A wandering alchemist's notes (merchants, temple chests): the way in without a mentor. One with no title becomes
     * an apprentice; an apprentice and up gets a bloodline's riddle, or three points of mastery once all are known.
     */
    public static class WandererNotesItem extends Item {
        public WandererNotesItem(Properties properties) {
            super(properties.rarity(Rarity.UNCOMMON));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer reader) {
                if (GeneticData.title(reader) < 1) {
                    AlchemyMentor.becomeApprentice(reader);
                    reader.sendSystemMessage(ModText.text("message.alchemy.notes_apprentice").withStyle(ChatFormatting.GOLD));
                } else {
                    List<ShinobiClan> left = new ArrayList<>();
                    for (ShinobiClan clan : ShinobiClan.values()) {
                        if (!GeneticData.knows(reader, "hint:" + clan.key()) && !GeneticData.knows(reader, "catalyst:" + clan.key())) left.add(clan);
                    }
                    if (left.isEmpty()) {
                        GeneticData.addXp(reader, 3);
                        reader.sendSystemMessage(ModText.text("message.alchemy.notes_xp").withStyle(ChatFormatting.GOLD));
                    } else {
                        ShinobiClan clan = left.get(reader.getRandom().nextInt(left.size()));
                        GeneticData.learn(reader, "hint:" + clan.key());
                        reader.sendSystemMessage(ModText.text("message.alchemy.notes_hint", clan.displayComponent()).withStyle(ChatFormatting.GOLD));
                    }
                }
                reader.level().playSound(null, reader.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
                if (!reader.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("tooltip.alchemy.notes").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Kabuto's and Orochimaru's forbidden scroll: what a mentor asks of a journeyman to make them a master. */
    public static class ForbiddenScrollItem extends Item {
        public ForbiddenScrollItem(Properties properties) {
            super(properties.rarity(Rarity.EPIC));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("tooltip.alchemy.forbidden").withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** The survival notebook (known recipes, riddles for the rest) or the creative-only codex (every recipe). */
    public static class AlchemyBookItem extends Item {
        private final boolean codex;

        public AlchemyBookItem(Properties properties, boolean codex) {
            super(properties.stacksTo(1).rarity(codex ? Rarity.EPIC : Rarity.UNCOMMON));
            this.codex = codex;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer reader) {
                List<String> transfers = new ArrayList<>();
                for (ShinobiClan clan : GeneticData.transfers(reader)) transfers.add(clan.key() + ":" + GeneticData.adaptation(reader, clan));
                List<String> known = new ArrayList<>(GeneticData.known(reader));
                for (AlchemyMutations.Mutation m : AlchemyMutations.Mutation.values()) {   // the "My Body" page
                    int stage = AlchemyMutations.stage(reader, m);
                    if (stage > 0) known.add("mut:" + m.key + ":" + stage + ":" + (AlchemyMutations.locked(reader, m) ? 1 : 0));
                }
                ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> reader), new OpenBook(codex,
                        known, GeneticData.resistance(reader), GeneticData.load(reader), GeneticData.xp(reader), transfers));
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text(codex ? "tooltip.alchemy.codex" : "tooltip.alchemy.notebook").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Server → client: open the book with the recipes this player knows and their genes. */
    /** {@code transfers}: "clan_key:adaptation" for each clan got by injection, oldest first. */
    public record OpenBook(boolean codex, List<String> known, int resistance, int load, int xp, List<String> transfers) {
        public static void encode(OpenBook packet, FriendlyByteBuf buffer) {
            buffer.writeBoolean(packet.codex);
            buffer.writeVarInt(packet.known.size());
            packet.known.forEach(key -> buffer.writeUtf(key, 64));
            buffer.writeVarInt(packet.resistance);
            buffer.writeVarInt(packet.load);
            buffer.writeVarInt(packet.xp);
            buffer.writeVarInt(packet.transfers.size());
            packet.transfers.forEach(entry -> buffer.writeUtf(entry, 64));
        }

        public static OpenBook decode(FriendlyByteBuf buffer) {
            boolean codex = buffer.readBoolean();
            int count = Math.min(buffer.readVarInt(), 1024);
            List<String> known = new ArrayList<>(count);
            for (int i = 0; i < count; i++) known.add(buffer.readUtf(64));
            int resistance = buffer.readVarInt(), load = buffer.readVarInt(), xp = buffer.readVarInt();
            int transferCount = Math.min(buffer.readVarInt(), 64);
            List<String> transfers = new ArrayList<>(transferCount);
            for (int i = 0; i < transferCount; i++) transfers.add(buffer.readUtf(64));
            return new OpenBook(codex, known, resistance, load, xp, transfers);
        }

        public static void handle(OpenBook packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> ClientHandler.open(packet));
            context.get().setPacketHandled(true);
        }
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientHandler {
        static void open(OpenBook packet) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new org.narutoshinobinations.mod.client.AlchemyBookScreen(packet));
        }
    }
}
