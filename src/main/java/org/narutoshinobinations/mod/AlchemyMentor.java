package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * The alchemy apprenticeship (PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md, part 1): a mentor in each of the five villages
 * takes a newcomer in, sets the seven apprentice tasks and holds the journeyman and master exams, all told in a
 * paged dialogue. Pages are lang keys ("key|arg|arg"), each village's mentors speaking with its own voice.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class AlchemyMentor {
    /** What a mentor asks of one not of their village (or of none). */
    public static final int FEE = 64;
    public static final int JOURNEYMAN_XP = 25, MASTER_XP = 100, JOURNEYMAN_PURITY = 75, MASTER_PURITY = 88;
    private static final Map<NarutoNpcVariant, ShinobiVillage> MENTORS = new EnumMap<>(NarutoNpcVariant.class);

    static {
        for (NarutoNpcVariant v : List.of(NarutoNpcVariant.TSUNADE, NarutoNpcVariant.SHIZUNE, NarutoNpcVariant.SAKURA)) MENTORS.put(v, ShinobiVillage.LEAF);
        for (NarutoNpcVariant v : List.of(NarutoNpcVariant.CHIYO, NarutoNpcVariant.EBIZO)) MENTORS.put(v, ShinobiVillage.SAND);
        for (NarutoNpcVariant v : List.of(NarutoNpcVariant.AO, NarutoNpcVariant.MEI)) MENTORS.put(v, ShinobiVillage.MIST);
        for (NarutoNpcVariant v : List.of(NarutoNpcVariant.MABUI, NarutoNpcVariant.C)) MENTORS.put(v, ShinobiVillage.CLOUD);
        for (NarutoNpcVariant v : List.of(NarutoNpcVariant.KITSUCHI, NarutoNpcVariant.AKATSUCHI)) MENTORS.put(v, ShinobiVillage.STONE);
    }

    private AlchemyMentor() {
    }

    public static ShinobiVillage villageOf(NarutoNpcVariant variant) {
        return MENTORS.get(variant);
    }

    public static boolean isMentor(NarutoNpcEntity npc) {
        return MENTORS.containsKey(npc.getVariant()) && !npc.isShadowClone();
    }

    // ---------------------------------------------------------------- the seven apprentice tasks

    public record Quest(String key, Predicate<List<String>> done, Supplier<ItemStack> reward) {
    }

    public static final List<Quest> QUESTS = List.of(
            new Quest("blood", k -> k.stream().anyMatch(s -> s.startsWith("seen:")), () -> new ItemStack(ModItems.EMPTY_SYRINGE.get(), 2)),
            new Quest("salt", k -> k.contains("made:separating_salt"), () -> new ItemStack(ModItems.SEPARATING_SALT.get())),
            new Quest("corpse", k -> k.contains("done:corpse"), () -> new ItemStack(ModItems.RYO.get(), 8)),
            new Quest("catalyst", k -> k.stream().anyMatch(s -> s.startsWith("catalyst:")), () -> new ItemStack(ModItems.ALCHEMY_SCROLL.get())),
            new Quest("essence", k -> k.contains("made:clan_essence"), () -> new ItemStack(Items.HONEY_BOTTLE, 2)),
            new Quest("serum", k -> k.contains("made:clan_serum"), () -> new ItemStack(ModItems.RYO.get(), 16)),
            new Quest("inject", k -> k.contains("done:inject"), () -> AlchemyItems.DnaSerumItem.of(AlchemyItems.SerumKind.CLEANSE, null, 100)));

    /** The first task not yet done, or -1. */
    public static int nextQuest(List<String> known) {
        for (int i = 0; i < QUESTS.size(); i++) if (!QUESTS.get(i).done().test(known)) return i;
        return -1;
    }

    /** Pays each task done since the last look (an apprentice and up): its reward and two points of mastery. */
    public static void check(ServerPlayer player) {
        if (GeneticData.title(player) < 1) return;
        for (Quest quest : QUESTS) {
            List<String> known = GeneticData.known(player);
            if (!quest.done().test(known) || known.contains("reward:" + quest.key())) continue;
            GeneticData.learn(player, "reward:" + quest.key());
            GeneticData.addXp(player, 2);
            ItemStack reward = quest.reward().get();
            if (quest.key().equals("essence")) give(player, new ItemStack(Items.NETHER_WART, 2));
            give(player, reward);
            player.sendSystemMessage(ModText.text("message.alchemy.quest_done", ModText.text("mentor.quest." + quest.key() + ".title"),
                    reward.getHoverName()).withStyle(ChatFormatting.GOLD));
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.4F);
        }
    }

    static boolean allQuestsRewarded(ServerPlayer player) {
        List<String> known = GeneticData.known(player);
        return QUESTS.stream().allMatch(q -> known.contains("reward:" + q.key()));
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    // ---------------------------------------------------------------- talking to a mentor

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || event.getEntity().isShiftKeyDown()) return;
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof NarutoNpcEntity npc) || !isMentor(npc)) return;
        // one of the village talks through its mission screen's "Alchemy" button, unless an alchemy thing is in hand
        ItemStack held = event.getItemStack();
        boolean alchemyThing = held.getItem() instanceof AlchemyItems.BloodSampleItem || held.getItem() instanceof AlchemyItems.DnaEssenceItem
                || held.getItem() instanceof AlchemyItems.AlchemyBookItem || held.is(ModItems.FORBIDDEN_SCROLL.get());
        if (!alchemyThing && PlayerNinjaProgressData.village(player) == villageOf(npc.getVariant())) return;
        if (npc.getCommanderUuid() != null || npc.isHostileTo(player)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        open(player, npc);
    }

    public static void open(ServerPlayer player, NarutoNpcEntity npc) {
        ShinobiVillage home = villageOf(npc.getVariant());
        if (home == null) return;
        npc.holdTalk(player, 600);   // the mentor stands and faces the player while they talk
        String v = "mentor." + home.key() + ".";
        ShinobiVillage own = PlayerNinjaProgressData.village(player);
        boolean outsider = own != home;
        List<String> pages = new ArrayList<>(), choices = new ArrayList<>();
        int title = GeneticData.title(player), xp = GeneticData.xp(player);
        List<String> known = GeneticData.known(player);
        if (atWar(player, home)) {
            pages.add(v + "war");
        } else if (title == 0 && !known.contains("mentor:asked")) {
            pages.add(v + "intro.1");
            pages.add(v + "intro.2");
            pages.add(v + "intro.3");
            if (outsider) pages.add("mentor.common.fee|" + FEE);
            choices.add(outsider ? "learn_paid" : "learn");
        } else if (title == 0) {
            pages.add(v + "waiting");
            if (find(player, s -> s.getItem() instanceof AlchemyItems.BloodSampleItem) != null) choices.add("give_blood");
        } else if (title == 1) {
            int next = nextQuest(known);
            if (next >= 0) {
                pages.add(v + "apprentice");
                pages.add("mentor.quest." + QUESTS.get(next).key() + ".hint");
            } else if (xp < JOURNEYMAN_XP) {
                pages.add("mentor.common.need_xp|" + xp + "|" + JOURNEYMAN_XP);
            } else {
                pages.add(v + "journeyman_exam");
                pages.add("mentor.common.journeyman_exam|" + JOURNEYMAN_PURITY);
                choices.add("journeyman_exam");
            }
        } else if (title == 2) {
            pages.add(v + "journeyman");
            if (xp < MASTER_XP) {
                pages.add("mentor.common.need_xp|" + xp + "|" + MASTER_XP);
            } else {
                pages.add("mentor.common.master_exam|" + MASTER_PURITY);
                choices.add("master_exam");
            }
        } else {
            pages.add(v + "master");
        }
        send(player, npc, pages, choices);
    }

    static void choose(ServerPlayer player, NarutoNpcEntity npc, String choice) {
        ShinobiVillage home = villageOf(npc.getVariant());
        if (home == null || atWar(player, home)) return;
        String v = "mentor." + home.key() + ".";
        boolean outsider = PlayerNinjaProgressData.village(player) != home;
        int title = GeneticData.title(player), xp = GeneticData.xp(player);
        switch (choice) {
            case "learn", "learn_paid" -> {
                if (title > 0 || GeneticData.knows(player, "mentor:asked")) break;
                if (outsider && !NarutoNpcEntity.payRyo(player, FEE)) {
                    send(player, npc, List.of("mentor.common.no_ryo|" + FEE), List.of());
                    return;
                }
                GeneticData.learn(player, "mentor:asked");
                give(player, new ItemStack(ModItems.EMPTY_SYRINGE.get(), 2));
                send(player, npc, List.of(v + "first_task", "mentor.common.first_task"), List.of());
                return;
            }
            case "give_blood" -> {
                ItemStack blood = find(player, s -> s.getItem() instanceof AlchemyItems.BloodSampleItem);
                if (title > 0 || blood == null) break;
                blood.shrink(1);
                becomeApprentice(player);
                send(player, npc, List.of(v + "welcome", "mentor.common.welcome"), List.of());
                return;
            }
            case "journeyman_exam" -> {
                if (title != 1 || nextQuest(GeneticData.known(player)) >= 0 || xp < JOURNEYMAN_XP) break;
                ItemStack essence = essence(player, JOURNEYMAN_PURITY);
                if (essence == null) {
                    send(player, npc, List.of("mentor.common.need_essence|" + JOURNEYMAN_PURITY), List.of());
                    return;
                }
                essence.shrink(1);
                GeneticData.setTitle(player, 2);
                celebrate(player, "journeyman");
                send(player, npc, List.of(v + "journeyman_pass", "mentor.common.journeyman_pass"), List.of());
                return;
            }
            case "master_exam" -> {
                if (title != 2 || xp < MASTER_XP) break;
                ItemStack scroll = find(player, s -> s.is(ModItems.FORBIDDEN_SCROLL.get()));
                if (scroll == null) {
                    send(player, npc, List.of("mentor.common.need_scroll"), List.of());
                    return;
                }
                ItemStack essence = essence(player, MASTER_PURITY);
                if (essence == null) {
                    send(player, npc, List.of("mentor.common.need_essence|" + MASTER_PURITY), List.of());
                    return;
                }
                scroll.shrink(1);
                essence.shrink(1);
                GeneticData.setTitle(player, 3);
                celebrate(player, "master");
                send(player, npc, List.of(v + "master_pass", "mentor.common.master_pass"), List.of());
                return;
            }
            default -> {
            }
        }
        open(player, npc);
    }

    /** An apprentice now: the table works, a notebook (if none) and the first recipe. Also the wanderer's notes. */
    static void becomeApprentice(ServerPlayer player) {
        GeneticData.setTitle(player, 1);
        GeneticData.learn(player, "separating_salt");
        if (!player.getInventory().contains(new ItemStack(ModItems.ALCHEMY_NOTEBOOK.get()))) give(player, new ItemStack(ModItems.ALCHEMY_NOTEBOOK.get()));
        celebrate(player, "apprentice");
        check(player);   // a tube already drawn counts for the first task
    }

    private static void celebrate(ServerPlayer player, String title) {
        player.sendSystemMessage(ModText.text("message.alchemy.title_" + title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.0F);
    }

    private static boolean atWar(ServerPlayer player, ShinobiVillage home) {
        ShinobiVillage own = PlayerNinjaProgressData.village(player);
        return own != null && own != home && VillageDiplomacyData.get(player.serverLevel()).relation(own, home) == VillageRelation.WAR;
    }

    private static ItemStack essence(ServerPlayer player, int purity) {
        return find(player, s -> s.getItem() instanceof AlchemyItems.DnaEssenceItem && AlchemyItems.purity(s) >= purity);
    }

    private static ItemStack find(ServerPlayer player, Predicate<ItemStack> test) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && test.test(stack)) return stack;
        }
        return null;
    }

    private static void send(ServerPlayer player, NarutoNpcEntity npc, List<String> pages, List<String> choices) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Dialogue(npc.getId(), npc.getDisplayName().getString(), villageOf(npc.getVariant()).key(), pages, choices));
    }

    // ---------------------------------------------------------------- what the old places hide

    /** Temples and dungeons: a wanderer's notes, an alchemy scroll, in a temple now and then the forbidden scroll. */
    @SubscribeEvent
    public static void loot(net.minecraftforge.event.LootTableLoadEvent event) {
        String name = event.getName().toString();
        boolean temple = name.equals("minecraft:chests/desert_pyramid") || name.equals("minecraft:chests/jungle_temple");
        boolean other = name.equals("minecraft:chests/simple_dungeon") || name.equals("minecraft:chests/abandoned_mineshaft")
                || name.equals("minecraft:chests/stronghold_library") || name.equals("minecraft:chests/ancient_city");
        if (!temple && !other) return;
        var pool = net.minecraft.world.level.storage.loot.LootPool.lootPool().name("naruto_shinobi_nations_alchemy")
                .setRolls(net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(1))
                .add(net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(ModItems.WANDERER_NOTES.get()).setWeight(temple ? 30 : 20))
                .add(net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(ModItems.ALCHEMY_SCROLL.get()).setWeight(temple ? 15 : 8))
                .add(net.minecraft.world.level.storage.loot.entries.EmptyLootItem.emptyItem().setWeight(temple ? 47 : 72));
        if (temple) pool.add(net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(ModItems.FORBIDDEN_SCROLL.get()).setWeight(8));
        event.getTable().addPool(pool.build());
    }

    // ---------------------------------------------------------------- packets

    /** A mentor's pages and, after the last, the player's choices ("bye" is always added by the screen). */
    public record Dialogue(int entity, String name, String village, List<String> pages, List<String> choices) {
        public static void encode(Dialogue p, FriendlyByteBuf b) {
            b.writeVarInt(p.entity);
            b.writeUtf(p.name, 96);
            b.writeUtf(p.village, 16);
            b.writeCollection(p.pages, (buf, s) -> buf.writeUtf(s, 128));
            b.writeCollection(p.choices, (buf, s) -> buf.writeUtf(s, 32));
        }

        public static Dialogue decode(FriendlyByteBuf b) {
            return new Dialogue(b.readVarInt(), b.readUtf(96), b.readUtf(16), b.readList(buf -> buf.readUtf(128)), b.readList(buf -> buf.readUtf(32)));
        }

        public static void handle(Dialogue p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> ClientHandler.open(p));
            c.get().setPacketHandled(true);
        }
    }

    public record Choice(int entity, String choice) {
        public static void encode(Choice p, FriendlyByteBuf b) {
            b.writeVarInt(p.entity);
            b.writeUtf(p.choice, 32);
        }

        public static Choice decode(FriendlyByteBuf b) {
            return new Choice(b.readVarInt(), b.readUtf(32));
        }

        public static void handle(Choice p, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                ServerPlayer player = c.get().getSender();
                if (player == null) return;
                Entity entity = player.level().getEntity(p.entity);
                if (entity instanceof NarutoNpcEntity npc && isMentor(npc) && player.distanceToSqr(npc) < 100.0D) {
                    if (!SlugPath.choose(player, npc, p.choice)) choose(player, npc, p.choice);   // Tsunade is a mentor too: her Slug Path invitation answers first
                }
                else if (entity != null && SageTraining.talks(entity) && player.distanceToSqr(entity) < 100.0D) SageTraining.choose(player, entity, p.choice);
            });
            c.get().setPacketHandled(true);
        }
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientHandler {
        static void open(Dialogue p) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new org.narutoshinobinations.mod.client.MentorDialogueScreen(p));
        }
    }
}
