package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.NpcCombatMove.Geometry;
import org.narutoshinobinations.mod.NpcCombatMove.Result;
import org.narutoshinobinations.mod.NpcCombatMove.Visual;

public final class NpcMoveController {
    public enum Stage { IDLE, WINDUP, ACTIVE, RECOVERY, COUGH }

    private static final Map<ServerLevel, Set<NpcMoveController>> ENCOUNTERS = new IdentityHashMap<>();
    private static final int RETRY = 40;
    private static final int MAX_SAVED_TICKS = 72_000;

    private final NarutoNpcEntity owner;
    private final NpcMoveSet set;
    private final Object state;
    private final Map<String, Long> movesReady = new HashMap<>();
    private final Map<String, Long> groupsReady = new HashMap<>();
    private final List<RosterJutsuFxEntity> visuals = new ArrayList<>();
    private final NpcCloneArmy army = new NpcCloneArmy(this);
    private UUID primary;
    private LivingEntity primaryEntity;
    private long encounter;
    private long nextCast;
    private Cast cast;
    private Link link;
    private Stage stage = Stage.IDLE;
    private long stageStart;
    private long stageEnd;
    private long recoveryUntil;

    private static final class Cast {
        final long id;
        final NpcCombatMove move;
        final Geometry preview;
        final ComboToken token;
        final Set<UUID> hits = new HashSet<>();
        final List<RosterJutsuFxEntity> visuals = new ArrayList<>();
        Geometry locked;
        Result result = Result.CONTINUE;
        boolean ended;
        Object executionState;
        RosterJutsuFxEntity visual;

        Cast(long id, NpcCombatMove move, Geometry preview, ComboToken token) {
            this.id = id;
            this.move = move;
            this.preview = preview;
            this.token = token;
        }
    }

    private record Link(NpcCombatMove.FollowUp followUp, long expires, ComboToken token) {}
    private record Choice(NpcCombatMove move, Geometry geometry, int score) {}

    public static final class ComboToken {
        private float remainingTotal;
        private final float perTarget;
        private final Map<UUID, Float> spent = new HashMap<>();
        private final Map<UUID, Long> control = new HashMap<>();

        ComboToken(NpcMoveSet.ComboPolicy policy) {
            remainingTotal = policy.total();
            perTarget = policy.perTarget();
        }

        float reserve(UUID target, float requested) {
            float amount = Math.max(0, Math.min(requested, Math.min(remainingTotal, perTarget - spent.getOrDefault(target, 0F))));
            remainingTotal -= amount;
            spent.merge(target, amount, Float::sum);
            return amount;
        }

        void release(UUID target, float amount) {
            remainingTotal += amount;
            spent.merge(target, -amount, Float::sum);
        }

        long nextControl(UUID target) { return control.getOrDefault(target, 0L); }
        void controlUntil(UUID target, long until) { control.put(target, until); }
        float remainingTotal() { return remainingTotal; }
    }

    NpcMoveController(NarutoNpcEntity owner, NpcMoveSet set) {
        this.owner = owner;
        this.set = set;
        this.state = set.policy().createState();
    }

    public NarutoNpcEntity owner() { return owner; }
    public ServerLevel level() { return (ServerLevel) owner.level(); }
    public long now() { return level().getGameTime(); }
    public LivingEntity target() { return primaryEntity; }
    public long encounterId() { return encounter; }
    public Object characterState() { return state; }
    public Object executionState() { return cast.executionState; }
    public void executionState(Object state) { cast.executionState = state; }
    public Geometry geometry() { return cast.locked == null ? cast.preview : cast.locked; }
    public ComboToken token() { return cast.token; }
    public NpcCloneArmy army() { return army; }
    public boolean firstHit(LivingEntity victim) { return cast.hits.add(victim.getUUID()); }
    Stage stage() { return stage; }
    int stageAge() { return (int) (now() - stageStart); }
    boolean locked() { return stage != Stage.IDLE; }
    String moveId() { return cast == null ? owner.combatMoveId() : cast.move.id(); }
    long readyAt(String id) { return movesReady.getOrDefault(id, 0L); }
    long recoveryUntil() { return recoveryUntil; }
    long castId() { return cast == null ? 0 : cast.id; }

    static NpcMoveController resolve(ServerLevel level, UUID ownerId, long encounterId) {
        if (!(level.getEntity(ownerId) instanceof NarutoNpcEntity npc)) return null;
        NpcMoveController controller = npc.moveController();
        return controller != null && controller.encounter == encounterId && controller.validEncounter() ? controller : null;
    }

    static void clearLevel(ServerLevel level) {
        Set<NpcMoveController> controllers = ENCOUNTERS.remove(level);
        if (controllers != null) List.copyOf(controllers).forEach(NpcMoveController::close);
    }

    boolean validEncounter() {
        return primaryEntity != null && level().getEntity(owner.getUUID()) == owner
                && owner.getTarget() == primaryEntity && level().getEntity(primary) == primaryEntity
                && owner.canUseMoveSetAgainst(primaryEntity);
    }

    void tick() {
        if (primary != null && !validEncounter()) close();
        visuals.removeIf(Entity::isRemoved);
        army.tick();
        if (cast != null) {
            hold();
            if (stage == Stage.WINDUP) {
                if (now() >= stageEnd) owner.finishCast(target());
                else cast.move.executor().windup(this, stageAge());
            } else if (now() >= stageEnd) {
                complete(cast.result == Result.CONTINUE ? Result.MISS : cast.result);
            } else {
                activeTick();
            }
        }
        if (cast == null && locked()) {
            if (now() >= recoveryUntil) publish("", Stage.IDLE, 0);
            else {
                hold();
                set.policy().recovery(this, stageAge(), stage == Stage.COUGH);
            }
        }
    }

    void begin(LivingEntity target) { begin(target, null); }

    private boolean begin(LivingEntity target, String requested) {
        if (locked() || !owner.canUseMoveSetAgainst(target) || level().getEntity(owner.getUUID()) != owner
                || level().getEntity(target.getUUID()) != target) return false;
        if (primaryEntity != target) {
            close();
            primary = target.getUUID();
            primaryEntity = target;
            encounter++;
            ENCOUNTERS.computeIfAbsent(level(), ignored -> new HashSet<>()).add(this);
        }
        if (link != null && now() >= link.expires) link = null;
        NpcMoveSet.OneShot oneShot = requested == null ? set.policy().oneShot(this) : null;
        Choice choice = oneShot == null ? null : eligible(move(oneShot.moveId()), oneShot.maxRange(), true, 0);
        boolean special = choice != null;
        boolean linked = false;
        if (choice == null && requested == null && link != null) {
            NpcCombatMove next = move(link.followUp.moveId());
            choice = eligible(next, next.maxRange(), false, 0);
            linked = choice != null;
        }
        if (choice == null && requested != null) {
            NpcCombatMove next = move(requested);
            choice = eligible(next, next.maxRange(), false, 0);
        }
        if (choice == null && requested == null) {
            int phase = owner.combatPhase();
            for (NpcCombatMove move : set.moves()) {
                int score = set.policy().score(this, move, phase);
                if (score < 0 || choice != null && score <= choice.score) continue;
                Choice candidate = eligible(move, move.maxRange(), false, score);
                if (candidate != null) choice = candidate;
            }
        }
        if (choice == null) return false;
        cast = new Cast(++nextCast, choice.move, choice.geometry, linked ? link.token : new ComboToken(set.combo()));
        link = null;
        if (special) set.policy().spendOneShot(this);
        publish(cast.move.id(), Stage.WINDUP, cast.move.windupTicks());
        hold();
        setCastVisual(cue(cast.move.telegraph().charge(), geometry(), cast.move.windupTicks(), true));
        cast.move.executor().start(this);
        return true;
    }

    boolean requestForTest(String id) { return begin(owner.getTarget(), id); }

    private NpcCombatMove move(String id) {
        return set.moves().stream().filter(move -> move.id().equals(id)).findFirst().orElseThrow();
    }

    private Choice eligible(NpcCombatMove move, double maxRange, boolean bypassCooldown, int score) {
        double distance = owner.distanceTo(target());
        if (distance < move.minRange() || distance > maxRange
                || !bypassCooldown && (now() < readyAt(move.id()) || move.cooldownGroup() != null
                && now() < groupsReady.getOrDefault(move.cooldownGroup(), 0L))) return null;
        Geometry preview = move.executor().prepare(this, maxRange);
        return preview != null && sight(move, preview) ? new Choice(move, preview, score) : null;
    }

    private boolean sight(NpcCombatMove move, Geometry geometry) {
        return switch (move.sight()) {
            case NONE -> true;
            case EYES -> NpcCombatHit.eyes(owner, target());
            case POINT -> NpcCombatHit.pointRay(owner, owner.getEyePosition(), geometry.point());
        };
    }

    void finish() {
        if (cast == null || stage != Stage.WINDUP) return;
        if (!validEncounter()) {
            close();
            return;
        }
        clearCastVisuals(cast);
        cast.locked = sight(cast.move, cast.preview) ? cast.move.executor().lock(this, cast.preview) : null;
        publish(cast.move.id(), Stage.ACTIVE, cast.move.activeTicks());
        if (cast.locked == null) {
            terminal(Result.MISS);
            return;
        }
        setCastVisual(cue(cast.move.telegraph().active(), geometry(), cast.move.activeTicks(), true));
        activeTick();
    }

    private void activeTick() {
        Cast executing = cast;
        Result result = executing.move.executor().tickActive(this, stageAge());
        // A hurt hook can close the encounter synchronously.
        if (cast != executing) return;
        if (result != Result.CONTINUE) terminal(result);
    }

    private void terminal(Result result) {
        cast.result = result;
        stageEnd = now() + 1;
    }

    private void complete(Result result) {
        Cast done = cast;
        int normal = normalRecovery(done.move, result);
        cooldown(done.move, now() + done.move.cooldownTicks());
        NpcMoveSet.Recovery recovery = set.policy().completed(this, done.move, result, normal);
        recoveryUntil = now() + recovery.ticks();
        if (recovery.cough() || result == Result.MISS && done.move.breaksComboOnMiss()) link = null;
        else {
            done.move.followUps().stream().filter(followUp -> followUp.result() == result)
                    .max(Comparator.comparingInt(NpcCombatMove.FollowUp::priority))
                    .ifPresent(followUp -> link = new Link(followUp, recoveryUntil + followUp.openingTicks(), done.token));
        }
        end(done, result);
        if (cast != done) return;
        clearCastVisuals(done);
        cast = null;
        publish(done.move.id(), recovery.cough() ? Stage.COUGH : Stage.RECOVERY, recovery.ticks());
    }

    private void end(Cast current, Result result) {
        if (current.ended) return;
        current.ended = true;
        current.move.executor().end(this, result);
    }

    private static int normalRecovery(NpcCombatMove move, Result result) {
        return result == Result.MISS || result == Result.CONTINUE ? move.missRecoverTicks() : move.recoverTicks();
    }

    void close() {
        Cast cancelled = cast;
        if (cancelled != null) {
            cooldown(cancelled.move, now() + (stage == Stage.WINDUP ? RETRY : cancelled.move.cooldownTicks()));
            end(cancelled, Result.MISS);
            clearCastVisuals(cancelled);
            cast = null;
        }
        if (primary != null) {
            JutsuEffectManager.clearNpcEncounter(level(), owner.getUUID(), encounter);
            Set<NpcMoveController> controllers = ENCOUNTERS.get(level());
            if (controllers != null) {
                controllers.remove(this);
                if (controllers.isEmpty()) ENCOUNTERS.remove(level());
            }
        }
        primary = null;
        primaryEntity = null;
        link = null;
        army.clear();
        visuals.forEach(Entity::discard);
        visuals.clear();
        recoveryUntil = 0;
        if (locked()) publish("", Stage.IDLE, 0);
    }

    private void cooldown(NpcCombatMove move, long ready) {
        movesReady.merge(move.id(), ready, Math::max);
        if (move.cooldownGroup() != null) groupsReady.merge(move.cooldownGroup(), ready, Math::max);
    }

    private void publish(String move, Stage next, int ticks) {
        stage = next;
        stageStart = now();
        stageEnd = stageStart + ticks;
        owner.publishCombatMove(move, next, stageStart, ticks);
    }

    private void hold() {
        owner.holdMoveAction();
        if (cast != null) owner.faceMove(geometry().direction());
    }

    public RosterJutsuFxEntity castVisual() { return cast.visual; }
    public void setCastVisual(RosterJutsuFxEntity visual) { cast.visual = visual; }

    private void clearCastVisuals(Cast current) {
        current.visuals.forEach(Entity::discard);
        current.visuals.clear();
        current.visual = null;
    }

    private RosterJutsuFxEntity cue(Visual spec, Geometry geometry, int duration, boolean castOwned) {
        if (spec == null) return null;
        Vec3 where = spec.anchor() == NpcCombatMove.Anchor.POINT ? geometry.point() : geometry.origin();
        sound(where, spec.sound(), spec.volume(), spec.pitch());
        return visual(spec.profile(), spec.shape(), where, geometry.direction(), spec.dimensions(), duration, castOwned);
    }

    RosterJutsuFxEntity visual(int profile, NpcCombatMove.Shape shape, Vec3 where, Vec3 direction,
                              Vec3 dimensions, int duration, boolean castOwned) {
        RosterJutsuFxEntity fx = NpcJutsuVisualCatalog.spawnCombat(level(), profile, shape, where, direction, dimensions, duration);
        if (fx != null) {
            visuals.add(fx);
            if (castOwned) cast.visuals.add(fx);
        }
        return fx;
    }

    void sound(Vec3 where, SoundEvent sound, float volume, float pitch) {
        if (sound != null) level().playSound(null, where.x, where.y, where.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    float guard(net.minecraft.world.damagesource.DamageSource source, float amount) { return set.policy().guard(this, source, amount); }
    void pressured(Entity attacker) { set.policy().pressured(this, attacker); }

    void phase(int phase) { set.policy().phase(this, phase); }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Version", 1);
        tag.putString("Set", set.variant().key());
        Map<String, Long> savedMoves = new HashMap<>(movesReady);
        Map<String, Long> savedGroups = new HashMap<>(groupsReady);
        long recovery = recoveryUntil;
        if (cast != null) {
            boolean windup = stage == Stage.WINDUP;
            long ready = now() + (windup ? RETRY : cast.move.cooldownTicks());
            savedMoves.merge(cast.move.id(), ready, Math::max);
            if (cast.move.cooldownGroup() != null) savedGroups.merge(cast.move.cooldownGroup(), ready, Math::max);
            recovery = now() + (windup ? RETRY : set.policy().savedRecovery(this, cast.move, normalRecovery(cast.move, cast.result)));
        }
        tag.put("Moves", saveTimes(savedMoves));
        tag.put("Groups", saveTimes(savedGroups));
        tag.putInt("Recovery", remaining(recovery));
        set.policy().save(this, tag);
        return tag;
    }

    private CompoundTag saveTimes(Map<String, Long> times) {
        CompoundTag tag = new CompoundTag();
        times.forEach((key, ready) -> tag.putInt(key, remaining(ready)));
        return tag;
    }

    private int remaining(long ready) { return (int) Math.max(0, Math.min(MAX_SAVED_TICKS, ready - now())); }

    void load(CompoundTag tag) {
        if (tag.getInt("Version") != 1 || !set.variant().key().equals(tag.getString("Set"))) {
            if (owner.combatPhase() >= 2) phase(2);
            return;
        }
        for (NpcCombatMove move : set.moves()) {
            movesReady.put(move.id(), now() + bounded(tag.getCompound("Moves").getInt(move.id())));
            if (move.cooldownGroup() != null) {
                groupsReady.put(move.cooldownGroup(), now() + bounded(tag.getCompound("Groups").getInt(move.cooldownGroup())));
            }
        }
        int recovery = bounded(tag.getInt("Recovery"));
        recoveryUntil = now() + recovery;
        if (recovery > 0) publish("", Stage.RECOVERY, recovery);
        set.policy().load(this, tag);
    }

    private static int bounded(int ticks) { return Math.max(0, Math.min(MAX_SAVED_TICKS, ticks)); }
}
