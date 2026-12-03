package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** Self-test mode "toad" (client/HerbCheckClient.toadStep): the Toad Path played through with a fresh character. */
public final class ToadPathCheck {
    private ToadPathCheck() {
    }

    private static NarutoNpcEntity jiraiya;
    private static SageBeastEntity fukasaku;

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    public static void meetJiraiya(MinecraftServer server) {
        HerbCheck.passed = HerbCheck.failed = 0;
        ServerPlayer p = player(server);
        p.setGameMode(GameType.SURVIVAL);
        p.serverLevel().setDayTime(6000);
        jiraiya = ModEntities.NARUTO_NPC.get().create(p.serverLevel());
        jiraiya.moveTo(p.getX() + 2, p.getY(), p.getZ() + 2, 135, 0);
        jiraiya.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.COMMAND, null, null);
        jiraiya.setVariant(NarutoNpcVariant.JIRAIYA);
        p.serverLevel().addFreshEntity(jiraiya);
        jiraiya.holdTalk(p, 600);
        SageTraining.talkJiraiya(p, jiraiya);
        HerbCheck.check("toad_jiraiya_talks", Senjutsu.path(p) == Senjutsu.Path.NONE, "path " + Senjutsu.path(p));
    }

    public static void accept(MinecraftServer server) {
        ServerPlayer p = player(server);
        SageTraining.data(p).putBoolean("SparWon", true);   // the spar has its own test (mode "s7")
        SageTraining.choose(p, jiraiya, "toad_accept");
        ItemStack contract = null;
        for (ItemStack s : p.getInventory().items) if (s.is(SageRealm.TOAD_CONTRACT.get())) contract = s;
        HerbCheck.check("toad_contract_given", contract != null, "a Toad Contract in the bag");
        p.setHealth(p.getMaxHealth());
        p.setItemInHand(InteractionHand.MAIN_HAND, contract == null ? ItemStack.EMPTY : contract.copy());
        p.getMainHandItem().getItem().use(p.level(), p, InteractionHand.MAIN_HAND);   // signed in blood, as by hand
        List<SageBeastEntity> guides = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(8),
                b -> b.kind() == SageBeastEntity.Kind.FUKASAKU && p.getUUID().equals(b.owner()));
        fukasaku = guides.isEmpty() ? null : guides.get(0);
        HerbCheck.check("toad_signed_fukasaku_comes", Senjutsu.path(p) == Senjutsu.Path.TOAD && fukasaku != null,
                "step " + SageTraining.step(p) + ", bond " + SageTraining.bond(p));
        if (fukasaku != null) SageTraining.talkFukasaku(p, fukasaku);
    }

    public static void toMyoboku(MinecraftServer server) {
        ServerPlayer p = player(server);
        if (fukasaku != null) SageTraining.choose(p, fukasaku, "go_myoboku");
        BlockPos shrine = BlockPos.of(SageRealm.Data.get(server).shrines.getLong("toad"));
        List<SageBeastEntity> masters = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(24), SageTraining::isMaster);
        HerbCheck.check("toad_at_myoboku_with_masters", p.level().dimension() == SageRealm.REALM && masters.size() >= 2, masters.size() + " masters at " + shrine);
        fukasaku = masters.stream().filter(b -> b.kind() == SageBeastEntity.Kind.FUKASAKU).findFirst().orElse(null);
        BlockPos oil = shrine.offset(0, 0, 3);   // Sacred Oil beside the court, the student standing in it, gathering
        p.serverLevel().setBlock(oil, SageRealm.block(SageRealm.Kind.SACRED_OIL).defaultBlockState(), 3);
        p.teleportTo(p.serverLevel(), oil.getX() + 0.5, oil.getY() + 0.6, oil.getZ() + 0.5, 0, 10);
        if (fukasaku != null) SageTraining.talkFukasaku(p, fukasaku);
        Senjutsu.press(p, Senjutsu.GATHER);
    }

    public static void felt(MinecraftServer server) {
        ServerPlayer p = player(server);
        HerbCheck.check("toad_step1_felt_nature_in_oil", SageTraining.step(p) == SageTraining.BALANCE, "step " + SageTraining.step(p) + ", energy " + Senjutsu.energy(p));
        Senjutsu.press(p, Senjutsu.STOP);
        SageTraining.data(p).putInt("Bond", 5);
        for (int i = 0; i < 3; i++) {
            Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
            Senjutsu.press(p, Senjutsu.GATHER);
            Senjutsu.press(p, Senjutsu.STOP);
        }
        HerbCheck.check("toad_step2_balanced", SageTraining.step(p) == SageTraining.KATA, "step " + SageTraining.step(p));
        p.setGameMode(GameType.CREATIVE);
        if (fukasaku != null) SageTraining.choose(p, fukasaku, "kata_start");
    }

    public static void touch(MinecraftServer server) {
        ServerPlayer p = player(server);
        if (fukasaku == null) return;
        p.teleportTo(p.serverLevel(), fukasaku.getX() + 1.5, fukasaku.getY(), fukasaku.getZ(), 90, 20);
        p.attack(fukasaku);   // a real blow
    }

    public static void approved(MinecraftServer server) {
        ServerPlayer p = player(server);
        HerbCheck.check("toad_step3_kata", SageTraining.step(p) == SageTraining.APPROVE,
                "step " + SageTraining.step(p) + ", Fukasaku alive " + (fukasaku != null && fukasaku.isAlive()));
        if (fukasaku != null) SageTraining.talkFukasaku(p, fukasaku);
        boolean open = Senjutsu.open(p);
        HerbCheck.check("toad_imperfect_sage_agile", Senjutsu.stage(p) == Senjutsu.IMPERFECT && open && p.getBbWidth() < 0.5F,
                "hitbox " + p.getBbWidth() + " x " + p.getBbHeight() + ", reach " + p.getAttributeValue(net.minecraftforge.common.ForgeMod.ENTITY_REACH.get()));
        SageTraining.summonToad(p);
    }

    public static void feed(MinecraftServer server) {
        ServerPlayer p = player(server);
        List<SageBeastEntity> kichi = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(16),
                b -> b.kind() == SageBeastEntity.Kind.GAMAKICHI && p.getUUID().equals(b.owner()));
        float before = kichi.isEmpty() ? 0 : kichi.get(0).growth();
        if (!kichi.isEmpty()) SageTraining.feedKichi(p, kichi.get(0), new ItemStack(Items.COOKIE));
        HerbCheck.check("toad_gamakichi_grows", !kichi.isEmpty() && kichi.get(0).growth() > before,
                "growth " + before + " -> " + (kichi.isEmpty() ? 0 : kichi.get(0).growth()));
        DevSelfTest.say("toad: " + HerbCheck.passed + " passed, " + HerbCheck.failed + " failed");
    }
}
