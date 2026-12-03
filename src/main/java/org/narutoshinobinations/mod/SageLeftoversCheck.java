package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Self-test mode "s7" (client/HerbCheckClient.s7Step, third line "fresh"): the Senjutsu leftovers and what was never
 * tried in the game: the shoulder sages on the shoulders, Six Paths Sage Mode, the Senju Wood Release discount on the
 * real chakra path, the Great Toad Sage, the Gamabunta trial, Aoda, Ryuchi's guard snakes, the laboratory, the Curse
 * Mark, Orochimaru refused, Jiraiya's spar, the Natural Energy Pill from a real alchemy table menu.
 */
public final class SageLeftoversCheck {
    private SageLeftoversCheck() {
    }

    private static NarutoNpcEntity npc;
    private static SageBeastEntity bunta;

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void check(String name, boolean ok, String detail) {
        HerbCheck.check("s7_" + name, ok, detail);
    }

    private static NarutoNpcEntity spawn(ServerPlayer p, NarutoNpcVariant variant, double dx, double dz) {
        NarutoNpcEntity n = ModEntities.NARUTO_NPC.get().create(p.serverLevel());
        n.moveTo(p.getX() + dx, p.getY(), p.getZ() + dz, 0, 0);
        n.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.COMMAND, null, null);
        n.setVariant(variant);
        p.serverLevel().addFreshEntity(n);
        return n;
    }

    private static void floor(ServerLevel level, BlockPos c, int r) {
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -1, -r), c.offset(r, 4, r))) {
            level.setBlock(pos, pos.getY() < c.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static boolean holds(ServerPlayer p, net.minecraft.world.item.Item item) {
        for (ItemStack s : p.getInventory().items) if (s.is(item)) return true;
        return false;
    }

    /** A perfect toad sage on clear ground, mode open, the two great sages on the shoulders. */
    public static void shoulders(MinecraftServer server) {
        HerbCheck.passed = HerbCheck.failed = 0;
        ServerPlayer p = player(server);
        ServerLevel level = p.serverLevel();
        int x = (int) p.getX() + 2000, z = (int) p.getZ();
        level.getChunk(x >> 4, z >> 4);
        BlockPos c = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1, z);
        floor(level, c, 10);
        level.setDayTime(6000);
        p.setGameMode(GameType.SURVIVAL);
        p.teleportTo(level, x + 0.5, c.getY(), z + 0.5, 0, 0);
        PlayerSkillData.setLevel(p, SkillType.NINJUTSU, 100);   // a sage is no beginner: 600 chakra, not a new character's 100
        Senjutsu.set(p, Senjutsu.Path.TOAD, Senjutsu.PERFECT);
        SageTraining.setStep(p, SageTraining.DONE);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        SageExtras.toggleShoulders(p);
    }

    public static void shouldersSeat(MinecraftServer server) {
        ServerPlayer p = player(server);
        double best = 0;
        for (var e : p.getPassengers()) {
            double side = Math.hypot(e.getX() - p.getX(), e.getZ() - p.getZ());
            best = Math.max(best, side);
            check("shoulder_height_" + ((SageBeastEntity) e).kind().key(), e.getY() > p.getY() + 1.2 && e.getY() < p.getY() + 1.6, "y +" + (e.getY() - p.getY()));
        }
        check("shoulders_beside_the_head", best > 0.45 && best < 0.6, "sideways " + best);
    }

    /** The Ten-Tails inside and the mode opened again: Six Paths Sage Mode. */
    public static void sixPaths(MinecraftServer server) {
        ServerPlayer p = player(server);
        woodCost(server);
        SageExtras.dropShoulders(p, "message.sage.shoulders.down");
        Senjutsu.close(p, false);
        boolean sealed = PlayerBijuuData.seal(p, BijuuType.JUUBI);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        check("six_paths_sage", Senjutsu.stage(p) == Senjutsu.SIX_PATHS && Senjutsu.active(p), "sealed " + sealed + ", stage " + Senjutsu.stage(p));
    }

    /** The Senju discount through the real chakra path (PlayerSkillData.consumeChakra), mode open and closed. */
    static void woodCost(MinecraftServer server) {
        ServerPlayer p = player(server);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        PlayerShinobiData.addClan(p, ShinobiClan.SENJU);
        PlayerSkillData.restoreChakra(p, 100000);
        SageExtras.CASTING.put(p.getUUID(), JutsuType.WOOD_WORLD_OF_TREES_WALL);
        int before = PlayerSkillData.getChakra(p);
        PlayerSkillData.consumeChakra(p, 100);
        int inMode = before - PlayerSkillData.getChakra(p);
        Senjutsu.close(p, false);
        PlayerSkillData.restoreChakra(p, 100000);
        before = PlayerSkillData.getChakra(p);
        PlayerSkillData.consumeChakra(p, 100);
        int closed = before - PlayerSkillData.getChakra(p);
        SageExtras.CASTING.remove(p.getUUID());
        check("senju_wood_cost_in_mode", inMode == 70 && closed == 100, "100 asked: " + inMode + " spent in mode, " + closed + " with the mode closed");
    }

    /** Into Myoboku: the Great Toad Sage's hall built, the old toad there; the player set before him. */
    public static void ogama(MinecraftServer server) {
        ServerPlayer p = player(server);
        Senjutsu.close(p, false);
        PlayerBijuuData.unseal(p, BijuuType.JUUBI);   // its orbs would hold the chakra back in the later steps
        SageRealm.enter(p, SageRealm.Land.TOAD);
    }

    public static void ogamaCheck(MinecraftServer server) {
        ServerPlayer p = player(server);
        SageRealm.Data data = SageRealm.Data.get(server);
        BlockPos hall = BlockPos.of(data.shrines.getLong("ogama_hall"));
        ServerLevel realm = p.serverLevel();
        var found = realm.getEntitiesOfClass(SageBeastEntity.class, new net.minecraft.world.phys.AABB(hall).inflate(30), b -> b.kind() == SageBeastEntity.Kind.OGAMA);
        check("ogama_in_his_hall", data.shrines.contains("ogama_hall") && found.size() == 1, found.size() + " Great Toad Sages");
        if (found.isEmpty()) return;
        int oil = 0;
        boolean talked = SageTraining.talkOgama(p, found.get(0));
        for (ItemStack s : p.getInventory().items) if (s.is(SageRealm.TOAD_OIL.get())) oil += s.getCount();
        check("ogama_blesses_a_finished_sage", talked && oil >= 4 && SageTraining.data(p).getBoolean("OgamaBlessed"), "oil " + oil);
        check("ogama_cannot_be_hurt", !found.get(0).hurt(p.damageSources().playerAttack(p), 50) && found.get(0).getHealth() == found.get(0).getMaxHealth(), "health " + found.get(0).getHealth());
        p.teleportTo(realm, hall.getX() + 0.5, hall.getY(), hall.getZ() + 5.5, 180, 0);
    }

    /** The Gamabunta trial, for real: he comes, the sage strikes ten times in the mode. */
    public static void buntaStart(MinecraftServer server) {
        ServerPlayer p = player(server);
        Senjutsu.set(p, Senjutsu.Path.TOAD, Senjutsu.IMPERFECT);
        SageTraining.setStep(p, SageTraining.PERFECT_TRIAL);
        Senjutsu.setEnergy(p, Senjutsu.MAX_ENERGY);
        Senjutsu.open(p);
        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 180, 0);
        SageTraining.choose(p, p, "bunta_start");
        var found = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(30), b -> b.kind() == SageBeastEntity.Kind.GAMABUNTA);
        bunta = found.isEmpty() ? null : found.get(0);
        check("bunta_comes", bunta != null, found.size() + " Gamabunta");
    }

    public static void buntaHits(MinecraftServer server) {
        ServerPlayer p = player(server);
        if (bunta == null) return;
        for (int i = 0; i < SageTraining.BUNTA_HITS; i++) p.attack(bunta);
        check("bunta_trial_won", SageTraining.step(p) == SageTraining.DONE && Senjutsu.stage(p) == Senjutsu.PERFECT
                && holds(p, net.minecraft.world.item.Items.WRITTEN_BOOK), "step " + SageTraining.step(p) + ", stage " + Senjutsu.stage(p));
    }

    /** A finished snake sage calls Aoda with the contract. */
    public static void aoda(MinecraftServer server) {
        ServerPlayer p = player(server);
        Senjutsu.close(p, false);
        Senjutsu.set(p, Senjutsu.Path.SNAKE, Senjutsu.PERFECT);
        SageTraining.setStep(p, SageTraining.DONE);
        PlayerSkillData.restoreChakra(p, 100000);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(SageRealm.SNAKE_CONTRACT.get()));
        p.getMainHandItem().getItem().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        var found = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(16), b -> b.kind() == SageBeastEntity.Kind.AODA);
        check("aoda_summoned", found.size() == 1 && p.getUUID().equals(found.get(0).owner()), found.size() + " Aoda");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /** Ryuchi as a stranger (no snake path): the guards come, and bite. */
    public static void ryuchi(MinecraftServer server) {
        ServerPlayer p = player(server);
        SageRealm.enter(p, SageRealm.Land.SNAKE);
        SageRealm.Data data = SageRealm.Data.get(server);
        BlockPos shrine = BlockPos.of(data.shrines.getLong("snake"));
        Senjutsu.set(p, Senjutsu.Path.NONE, 0);
        Senjutsu.data(p).remove("Learned");
        check("lab_built", data.shrines.contains("lab"), "lab " + (data.shrines.contains("lab") ? BlockPos.of(data.shrines.getLong("lab")) : "none"));
        ServerLevel realm = p.serverLevel();
        int x = shrine.getX() - 30, z = shrine.getZ();
        realm.getChunk(x >> 4, z >> 4);
        BlockPos c = new BlockPos(x, realm.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        floor(realm, c, 30);
        p.teleportTo(realm, x + 0.5, c.getY(), z + 0.5, 90, 20);
        for (int i = 0; i < 6; i++) SnakeLands.guards(p);
        int k = 0;
        for (SageBeastEntity g : realm.getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(40), b -> b.kind() == SageBeastEntity.Kind.RYUCHI_SNAKE)) {
            g.teleportTo(p.getX() - 6 - 2 * k++, p.getY(), p.getZ() + 1.5 * k);   // in front of the player (facing west)   // in sight, inside their follow range
        }
        p.setHealth(p.getMaxHealth());
        check("ryuchi_guards_come", realm.getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(40),
                b -> b.kind() == SageBeastEntity.Kind.RYUCHI_SNAKE).size() >= 1, "guards near");
    }

    public static void ryuchiBite(MinecraftServer server) {
        ServerPlayer p = player(server);
        var guards = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(40), b -> b.kind() == SageBeastEntity.Kind.RYUCHI_SNAKE);
        long hunting = guards.stream().filter(g -> g.getTarget() == p).count();
        check("ryuchi_guards_hunt_a_stranger", hunting >= 1, hunting + " of " + guards.size() + " hunting, health " + p.getHealth());
        Senjutsu.set(p, Senjutsu.Path.SNAKE, Senjutsu.PERFECT);   // now one of theirs
    }

    public static void ryuchiCalm(MinecraftServer server) {
        ServerPlayer p = player(server);
        var guards = p.serverLevel().getEntitiesOfClass(SageBeastEntity.class, p.getBoundingBox().inflate(40), b -> b.kind() == SageBeastEntity.Kind.RYUCHI_SNAKE);
        long hunting = guards.stream().filter(g -> g.getTarget() == p).count();
        check("ryuchi_guards_leave_a_snake_sage", hunting == 0, hunting + " still hunting");
        guards.forEach(g -> g.discard());
        BlockPos room = BlockPos.of(SageRealm.Data.get(server).shrines.getLong("lab"));
        p.removeEffect(MobEffects.POISON);
        p.setHealth(p.getMaxHealth());
        p.teleportTo(p.serverLevel(), room.getX() + 0.5, room.getY(), room.getZ() + 3.5, 180, 10);
    }

    /** In the laboratory: found, the notes on the lectern; Orochimaru offers the mark; level 1 woken. */
    public static void lab(MinecraftServer server) {
        ServerPlayer p = player(server);
        BlockPos room = BlockPos.of(SageRealm.Data.get(server).shrines.getLong("lab"));
        boolean book = p.serverLevel().getBlockEntity(room.offset(0, 0, -4)) instanceof LecternBlockEntity l && l.hasBook();
        check("lab_found_notes_on_lectern", SnakePath.data(p).getBoolean("LabFound") && book, "found " + SnakePath.data(p).getBoolean("LabFound") + ", book " + book);
        npc = spawn(p, NarutoNpcVariant.OROCHIMARU, 2, -2);
        npc.setNoAi(true);
        check("orochimaru_offers_the_mark", CurseMark.offer(p, npc), "offer");
        SnakePath.choose(p, npc, "curse_accept");
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        PlayerSkillData.restoreChakra(p, 100000);
        BlockPos top = room.offset(0, 12, 0);   // out into the daylight to see the marks
        ServerLevel realm = p.serverLevel();
        p.teleportTo(realm, top.getX() + 0.5, realm.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, top.getX(), top.getZ() + 24), top.getZ() + 24.5, 180, 0);
        realm.setDayTime(6000);
        CurseMark.toggle(p, false);
        check("curse_level1", CurseMark.has(p) && CurseMark.level(p) == 1 && holds(p, SageRealm.CURSE_SEAL.get())
                && SageExtras.lookOf(p).path() == 9, "level " + CurseMark.level(p));
    }

    public static void curse2(MinecraftServer server) {
        ServerPlayer p = player(server);
        CurseMark.toggle(p, true);
        check("curse_level2", CurseMark.level(p) == 2 && SageExtras.lookOf(p).stage() == 2, "level " + CurseMark.level(p));
    }

    /** The mark recedes and the body pays; then Orochimaru turned down at the last trial: no mercy after. */
    public static void curseEndAndRefusal(MinecraftServer server) {
        ServerPlayer p = player(server);
        CurseMark.toggle(p, false);
        check("curse_closes_with_a_price", CurseMark.level(p) == 0 && p.hasEffect(MobEffects.WEAKNESS), "weakness " + p.hasEffect(MobEffects.WEAKNESS));
        Senjutsu.set(p, Senjutsu.Path.SNAKE, Senjutsu.IMPERFECT);
        SageTraining.setStep(p, SageTraining.PERFECT_TRIAL);
        PlayerSkillData.setLevel(p, SkillType.SENJUTSU, SageTraining.PERFECT_SKILL);
        SnakePath.data(p).putInt("Bond", SageTraining.PERFECT_BOND);
        SnakePath.choose(p, npc, "oro_refuse");
        check("snake_refusal_ends_mercy", SnakePath.data(p).getBoolean("OroRefused") && Senjutsu.stage(p) == Senjutsu.PERFECT
                && !Senjutsu.spared(npc, p), "refused " + SnakePath.data(p).getBoolean("OroRefused") + ", spared " + Senjutsu.spared(npc, p));
        npc.discard();
    }

    /** A newcomer asks Jiraiya: first the spar. */
    public static void spar(MinecraftServer server) {
        ServerPlayer p = player(server);
        Senjutsu.set(p, Senjutsu.Path.NONE, 0);
        Senjutsu.data(p).remove("Learned");
        SageTraining.setStep(p, SageTraining.NONE);
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        ServerLevel here = p.serverLevel();   // the Sage Realm: no village land, so no trespassing rule takes part
        BlockPos c = p.blockPosition().offset(40, 0, 0);
        here.getChunk(c.getX() >> 4, c.getZ() >> 4);
        c = new BlockPos(c.getX(), here.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ()) + 1, c.getZ());
        floor(here, c, 12);
        p.teleportTo(here, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 180, 0);
        npc = spawn(p, NarutoNpcVariant.JIRAIYA, 0, -4);
        DevSelfTest.say("s7 note: Jiraiya hostile before the spar: " + npc.isHostileTo(p) + ", village " + PlayerNinjaProgressData.village(p));
        SageTraining.choose(p, npc, "toad_accept");
        check("spar_asked_before_the_contract", !holds(p, SageRealm.TOAD_CONTRACT.get()), "no contract yet");
        SageTraining.choose(p, npc, "spar_start");
        check("spar_started", SageTraining.data(p).contains("SparUntil"), "spar");
    }

    public static void sparHits(MinecraftServer server) {
        ServerPlayer p = player(server);
        check("jiraiya_fights_back", npc.getTarget() == p, "target " + npc.getTarget());
        for (int i = 0; i < SageTraining.SPAR_HITS; i++) {
            npc.getPersistentData().putLong("NsnSparLast", -100);
            p.attack(npc);
        }
        check("spar_won_contract", SageTraining.data(p).getBoolean("SparWon") && holds(p, SageRealm.TOAD_CONTRACT.get()),
                "won " + SageTraining.data(p).getBoolean("SparWon") + ", contract " + holds(p, SageRealm.TOAD_CONTRACT.get()) + ", target " + npc.getTarget());
        SageTraining.data(p).putUUID("SparWith", npc.getUUID());   // a spar going badly: Jiraiya stops before the newcomer falls
        SageTraining.data(p).putLong("SparUntil", p.level().getGameTime() + 200);
        p.setHealth(8.0F);
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().mobAttack(npc), 6.0F);
        check("spar_never_kills", p.getHealth() == 8.0F && !SageTraining.data(p).contains("SparWith"), "health " + p.getHealth());
    }

    /** The Natural Energy Pill from a real alchemy table's menu: oil, skin and pearl in the cauldron, Mix. */
    public static void pill(MinecraftServer server) {
        ServerPlayer p = player(server);
        DevSelfTest.say("s7 note: trespass " + PlayerNinjaProgressData.trespassVillage(p) + ", former " + PlayerNinjaProgressData.formerVillage(p)
                + ", war " + VillageAffiliation.areAtWar(p.serverLevel(), npc, p) + ", spar tag " + npc.getPersistentData().hasUUID("NsnSpar"));
        check("jiraiya_calm_after_the_spar", npc.getTarget() == null, "target " + npc.getTarget() + ", hostile " + npc.isHostileTo(p) + ", hurt by " + npc.getLastHurtByMob());
        npc.discard();
        p.setHealth(p.getMaxHealth());
        BlockPos at = p.blockPosition().offset(2, 0, 0);
        p.serverLevel().setBlock(at, ModBlocks.ALCHEMY_TABLE.get().defaultBlockState(), 3);
        GeneticData.setTitle(p, 2);
        PlayerSkillData.restoreChakra(p, 100000);
        var menu = new AlchemyTableBlock.Menu(0, p.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(p.serverLevel(), at));
        List<ItemStack> in = List.of(new ItemStack(SageRealm.TOAD_OIL.get()), new ItemStack(SageRealm.SNAKE_SKIN.get()), new ItemStack(SageRealm.SLUG_PEARL.get()));
        for (int i = 0; i < in.size(); i++) menu.getSlot(i).set(in.get(i));
        menu.clickMenuButton(p, AlchemyTableBlock.Menu.MIX_BUTTON);
        ItemStack out = menu.getSlot(AlchemyTableBlock.Menu.OUTPUT).getItem();
        check("nature_pill_from_the_table", out.getItem() instanceof AlchemyPills.PillItem pill && pill.kind == AlchemyPills.Kind.NATURE_PILL, "out " + out);
        Senjutsu.set(p, Senjutsu.Path.TOAD, Senjutsu.IMPERFECT);
        Senjutsu.setEnergy(p, 0);
        if (out.getItem() instanceof AlchemyPills.PillItem) {
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, out.copy());
            out.getItem().finishUsingItem(p.getMainHandItem(), p.level(), p);
        }
        check("nature_pill_eaten_fills_the_bar", Senjutsu.energy(p) > 0, "energy " + Senjutsu.energy(p));
        DevSelfTest.say("s7: " + HerbCheck.passed + " passed, " + HerbCheck.failed + " failed");
    }
}
