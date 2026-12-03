package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** Self-test mode "slug" (client/HerbCheckClient.slugStep, third line "fresh"): the Slug Path, Tsunade to the Thousand Pieces. */
public final class SlugPathCheck {
    private SlugPathCheck() {
    }

    private static NarutoNpcEntity tsunade;

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    public static void meetTsunade(MinecraftServer server) {
        HerbCheck.passed = HerbCheck.failed = 0;
        ServerPlayer p = player(server);
        p.setGameMode(GameType.SURVIVAL);
        p.serverLevel().setDayTime(6000);
        GeneticData.setTitle(p, 3);   // a Master Alchemist
        tsunade = ModEntities.NARUTO_NPC.get().create(p.serverLevel());
        tsunade.moveTo(p.getX() + 2, p.getY(), p.getZ() + 2, 135, 0);
        tsunade.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.COMMAND, null, null);
        tsunade.setVariant(NarutoNpcVariant.TSUNADE);
        p.serverLevel().addFreshEntity(tsunade);
        var event = new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(p, InteractionHand.MAIN_HAND, tsunade);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);   // a real right-click, so the alchemy mentor's own talk is tried too
        HerbCheck.check("slug_tsunade_invites_master", event.isCanceled(), "title " + GeneticData.title(p));
    }

    public static void accept(MinecraftServer server) {
        ServerPlayer p = player(server);
        SlugPath.choose(p, tsunade, "slug_accept");
        p.setHealth(p.getMaxHealth());
        ItemStack contract = ItemStack.EMPTY;
        for (ItemStack s : p.getInventory().items) if (s.is(SageRealm.SLUG_CONTRACT.get())) contract = s.copy();
        p.setItemInHand(InteractionHand.MAIN_HAND, contract);
        p.getMainHandItem().getItem().use(p.level(), p, InteractionHand.MAIN_HAND);
        HerbCheck.check("slug_contract_signed", Senjutsu.path(p) == Senjutsu.Path.SLUG, "health " + p.getHealth());
        p.getMainHandItem().getItem().use(p.level(), p, InteractionHand.MAIN_HAND);   // Katsuyu calls
        List<SageBeastEntity> katsuyu = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(32), SlugPath::isKatsuyu);
        HerbCheck.check("slug_at_shikkotsu_with_katsuyu", p.level().dimension() == SageRealm.REALM && !katsuyu.isEmpty(), katsuyu.size() + " Katsuyu");
        if (!katsuyu.isEmpty()) SlugPath.talkKatsuyu(p, katsuyu.get(0), ItemStack.EMPTY);
        BlockPos shrine = BlockPos.of(SageRealm.Data.get(server).shrines.getLong("slug"));
        BlockPos spring = shrine.offset(0, 0, 3);
        p.serverLevel().setBlock(spring, SageRealm.block(SageRealm.Kind.HEALING_SPRING).defaultBlockState(), 3);
        p.teleportTo(p.serverLevel(), spring.getX() + 0.5, spring.getY() + 0.6, spring.getZ() + 0.5, 0, 10);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Senjutsu.press(p, Senjutsu.GATHER);
    }

    public static void heal(MinecraftServer server) {
        ServerPlayer p = player(server);
        HerbCheck.check("slug_felt_in_spring", SageTraining.step(p) == SlugPath.HEAL, "step " + SageTraining.step(p));
        Senjutsu.press(p, Senjutsu.STOP);
        SageTraining.data(p).putInt("Bond", 5);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        int healed = 0;
        for (int i = 0; i < 3; i++) {
            Villager hurt = EntityType.VILLAGER.create(p.serverLevel());
            hurt.moveTo(p.getX() + i - 1, p.getY(), p.getZ() + 2);
            p.serverLevel().addFreshEntity(hurt);
            hurt.setHealth(5);
            var touch = new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(p, InteractionHand.MAIN_HAND, hurt);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(touch);   // an empty hand on the wounded
            if (hurt.getHealth() > 5) healed++;
        }
        HerbCheck.check("slug_healed_three", healed == 3 && SageTraining.step(p) == SageTraining.APPROVE, healed + " healed, step " + SageTraining.step(p));
        List<SageBeastEntity> katsuyu = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(32), SlugPath::isKatsuyu);
        if (!katsuyu.isEmpty()) SlugPath.talkKatsuyu(p, katsuyu.get(0), ItemStack.EMPTY);
        SageTraining.data(p).putInt("Bond", 8);
        PlayerSkillData.setLevel(p, SkillType.SENJUTSU, 750);
        if (!katsuyu.isEmpty()) SlugPath.talkKatsuyu(p, katsuyu.get(0), ItemStack.EMPTY);
        HerbCheck.check("slug_perfect_and_the_art", Senjutsu.stage(p) == Senjutsu.PERFECT, "stage " + Senjutsu.stage(p));
    }

    public static void split(MinecraftServer server) {
        ServerPlayer p = player(server);
        p.setGameMode(GameType.SURVIVAL);
        BlockPos shrine = BlockPos.of(SageRealm.Data.get(server).shrines.getLong("slug"));
        p.teleportTo(p.serverLevel(), shrine.getX() + 3.5, shrine.getY(), shrine.getZ() + 0.5, -90, 0);   // open court, facing east
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        boolean split = SlugPath.split(p);
        SlugPath.Bond bond = SlugPath.BONDS.get(p.getUUID());
        HerbCheck.check("slug_thousand_pieces_50", split && bond != null && bond.pieces.get(p.getUUID()) == 50 && !p.getPassengers().isEmpty(),
                "pieces " + (bond == null ? 0 : bond.pieces.get(p.getUUID())) + ", riders " + p.getPassengers().size());
    }

    public static void blow(MinecraftServer server) {
        ServerPlayer p = player(server);
        float before = p.getHealth();
        p.hurt(p.damageSources().generic(), 10F);
        SlugPath.Bond bond = SlugPath.BONDS.get(p.getUUID());
        HerbCheck.check("slug_pieces_soak_blows", before - p.getHealth() <= 4.1F, "lost " + (before - p.getHealth()) + " of 10, pieces " + (bond == null ? 0 : bond.pieces.get(p.getUUID())));
        p.setGameMode(GameType.CREATIVE);
        DevSelfTest.say("slug: " + HerbCheck.passed + " passed, " + HerbCheck.failed + " failed");
    }
}
