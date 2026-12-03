package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Self-test mode "snake" (client/HerbCheckClient.snakeStep, third line "fresh"): the Snake Path with a ninja of no village. */
public final class SnakePathCheck {
    private SnakePathCheck() {
    }

    private static NarutoNpcEntity oro;
    private static int strikes;

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    public static void meetOrochimaru(MinecraftServer server) {
        HerbCheck.passed = HerbCheck.failed = 0;
        ServerPlayer p = player(server);
        p.setGameMode(GameType.SURVIVAL);
        p.serverLevel().setDayTime(6000);
        oro = ModEntities.NARUTO_NPC.get().create(p.serverLevel());
        oro.moveTo(p.getX() + 3, p.getY(), p.getZ() + 3, 135, 0);
        oro.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.COMMAND, null, null);
        oro.setVariant(NarutoNpcVariant.OROCHIMARU);
        p.serverLevel().addFreshEntity(oro);
        boolean talked = SnakePath.talk(p, oro);
        HerbCheck.check("snake_orochimaru_talks_to_villageless", talked && Senjutsu.spared(oro, p),
                "village " + PlayerNinjaProgressData.village(p) + ", spared " + Senjutsu.spared(oro, p));
    }

    public static void accept(MinecraftServer server) {
        ServerPlayer p = player(server);
        SnakePath.choose(p, oro, "oro_what");
        SnakePath.choose(p, oro, "oro_accept");
        p.setHealth(p.getMaxHealth());
        ItemStack contract = ItemStack.EMPTY;
        for (ItemStack s : p.getInventory().items) if (s.is(SageRealm.SNAKE_CONTRACT.get())) contract = s.copy();
        p.setItemInHand(InteractionHand.MAIN_HAND, contract);
        p.getMainHandItem().getItem().use(p.level(), p, InteractionHand.MAIN_HAND);   // signed in blood
        HerbCheck.check("snake_contract_signed", Senjutsu.path(p) == Senjutsu.Path.SNAKE && p.getHealth() < p.getMaxHealth(),
                "health " + p.getHealth() + ", step " + SageTraining.step(p));
        p.getMainHandItem().getItem().use(p.level(), p, InteractionHand.MAIN_HAND);   // and again: the White Snake calls
        List<SageBeastEntity> sage = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(32),
                b -> b.kind() == SageBeastEntity.Kind.WHITE_SNAKE_SAGE);
        HerbCheck.check("snake_at_ryuchi_with_white_snake", p.level().dimension() == SageRealm.REALM && !sage.isEmpty(), sage.size() + " white snake");
        if (!sage.isEmpty()) SnakePath.talk(p, sage.get(0));
        BlockPos shrine = BlockPos.of(SageRealm.Data.get(server).shrines.getLong("snake"));
        p.teleportTo(p.serverLevel(), shrine.getX() + 4.5, shrine.getY(), shrine.getZ() + 4.5, 0, 0);   // near a crystal-lit pillar
        Senjutsu.press(p, Senjutsu.GATHER);
    }

    public static void blind(MinecraftServer server) {
        ServerPlayer p = player(server);
        HerbCheck.check("snake_felt_under_crystals", SageTraining.step(p) == SnakePath.BLIND, "step " + SageTraining.step(p));
        Senjutsu.press(p, Senjutsu.STOP);
        SageTraining.data(p).putInt("Bond", 5);
        p.setGameMode(GameType.CREATIVE);
        SnakePath.choose(p, p, "blind_start");
        strikes = 0;
    }

    /** One felt attack, then the player turns to it (as a player would, from the white edge). */
    public static void strike(MinecraftServer server) {
        ServerPlayer p = player(server);
        float yaw = -160 + strikes * 75;
        SnakePath.strike(p, yaw);
        strikes++;
    }

    public static void face(MinecraftServer server) {
        ServerPlayer p = player(server);
        float yaw = SnakePath.data(p).getFloat("BlindYaw");
        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), yaw, 0);
    }

    public static void approved(MinecraftServer server) {
        ServerPlayer p = player(server);
        HerbCheck.check("snake_blind_trial_passed", SageTraining.step(p) == SageTraining.APPROVE, "step " + SageTraining.step(p));
        List<SageBeastEntity> sage = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(32),
                b -> b.kind() == SageBeastEntity.Kind.WHITE_SNAKE_SAGE);
        if (!sage.isEmpty()) SnakePath.talk(p, sage.get(0));
        HerbCheck.check("snake_imperfect_eye_grows", Senjutsu.stage(p) == Senjutsu.IMPERFECT
                && AlchemyMutations.stage(p, AlchemyMutations.Mutation.SNAKE_EYE) == 1, "eye " + AlchemyMutations.stage(p, AlchemyMutations.Mutation.SNAKE_EYE));
        Senjutsu.open(p);
        BlockPos ground = p.blockPosition().offset(0, -1, 5);   // a dirt patch ahead to tear loose
        for (BlockPos q : BlockPos.betweenClosed(ground.offset(-1, -1, -1), ground.offset(1, 0, 1))) p.serverLevel().setBlock(q, Blocks.DIRT.defaultBlockState(), 3);
        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 0, 40);
        int torn = SnakePath.rip(p);
        HerbCheck.check("snake_earth_rip_tears", torn > 0, torn + " blocks torn");
    }

    public static void hold(MinecraftServer server) {
        ServerPlayer p = player(server);
        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 0, 0);
        SnakePath.hold(p);
    }

    public static void fling(MinecraftServer server) {
        ServerPlayer p = player(server);
        int floating = p.serverLevel().getEntitiesOfClass(FallingBlockEntity.class, p.getBoundingBox().inflate(10)).size();
        HerbCheck.check("snake_earth_floats", floating > 0, floating + " floating in front");
        SnakePath.fling(p);
    }

    public static void price(MinecraftServer server) {
        ServerPlayer p = player(server);
        SageTraining.data(p).putInt("Bond", 8);
        PlayerSkillData.setLevel(p, SkillType.SENJUTSU, SageTraining.PERFECT_SKILL);
        oro.teleportTo(p.serverLevel(), p.getX() + 2, p.getY(), p.getZ() + 2, java.util.Set.of(), 0, 0);
        SnakePath.talk(p, oro);
        SnakePath.choose(p, oro, "oro_give");
        HerbCheck.check("snake_perfect_after_the_price", Senjutsu.stage(p) == Senjutsu.PERFECT && Senjutsu.spared(oro, p)
                        && AlchemyMutations.stage(p, AlchemyMutations.Mutation.SNAKE_EYE) == 2,
                "stage " + Senjutsu.stage(p) + ", spared " + Senjutsu.spared(oro, p));
        DevSelfTest.say("snake: " + HerbCheck.passed + " passed, " + HerbCheck.failed + " failed");
    }
}
