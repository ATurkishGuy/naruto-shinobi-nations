package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/**
 * Nuibari thrown: the long needle flies straight, goes through everyone in its way and strings them all on its
 * thread, then sticks where it strikes stone (or hangs at the end of its reach). Those it has sewn stay on the
 * thread, which runs from the wielder's left hand through each of them to the needle: they are slowed, and pulled
 * back toward their neighbours on the thread whenever they stray too far, so a crowd ends up sewn into a knot.
 * <ul>
 * <li>The wielder's right-click pulls it back: it flies home along the thread, through each of them again.</li>
 * <li>Shift + right-click yanks the thread first: everyone on it is dragged to the wielder, then it comes home.</li>
 * <li>Someone sewn can hold right-click to work the thread out of themselves (about three seconds); it tears
 * through them on the way out (ServerboundNuibariStrugglePacket).</li>
 * </ul>
 * It comes home by itself after fifteen seconds, or if the wielder dies, leaves or goes far.
 */
public final class NuibariNeedleEntity extends Entity {
    public static final String THROWN = "NuibariThrown";
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(NuibariNeedleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> SEWN = SynchedEntityData.defineId(NuibariNeedleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(NuibariNeedleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(NuibariNeedleEntity.class, EntityDataSerializers.ITEM_STACK);
    public static final int FLYING = 0, STUCK = 1, RETURNING = 2;
    private static final double SPEED = 2.4, RANGE = 28, SLACK = 3.0;
    private static final int MAX_SEWN = 8, STRUGGLE_TICKS = 60, LIFETIME = 300;
    private static final DustParticleOptions THREAD = new DustParticleOptions(new Vector3f(0.95F, 0.95F, 1.0F), 0.6F);

    private UUID ownerId;
    private final List<UUID> sewn = new ArrayList<>();
    private final Map<UUID, Integer> struggle = new HashMap<>();
    private Vec3 direction = Vec3.ZERO;
    private double travelled;
    private int stuckFor;
    private boolean yank;

    public NuibariNeedleEntity(EntityType<? extends NuibariNeedleEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Throws the wielder's Nuibari; the sword in the hand is marked thrown until it comes home. */
    static void launch(ServerLevel level, ServerPlayer owner, ItemStack stack) {
        NuibariNeedleEntity needle = ModEntities.NUIBARI_NEEDLE.get().create(level);
        if (needle == null) return;
        Vec3 look = owner.getLookAngle();
        needle.ownerId = owner.getUUID();
        needle.entityData.set(OWNER, owner.getId());
        needle.entityData.set(STACK, stack.copyWithCount(1));
        needle.direction = look;
        needle.setPos(owner.getEyePosition().add(look.scale(0.8)).add(0, -0.15, 0));
        needle.face(look);
        level.addFreshEntity(needle);
        stack.getOrCreateTag().putUUID(THROWN, needle.getUUID());
        level.playSound(null, owner.blockPosition(), ModSounds.THREAD.get(), SoundSource.PLAYERS, 1.1F, 1.2F);
    }

    /** The needle the wielder threw with this sword, if it is still out. */
    static NuibariNeedleEntity of(ServerLevel level, ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().hasUUID(THROWN)) return null;
        return level.getEntity(stack.getTag().getUUID(THROWN)) instanceof NuibariNeedleEntity needle && needle.isAlive() ? needle : null;
    }

    public static boolean isThrown(ItemStack stack) {
        return stack.hasTag() && stack.getTag().hasUUID(THROWN);
    }

    /** The wielder pulls the thread: the needle comes home (yanking everyone on it first, if asked). */
    void recall(boolean yankFirst) {
        if (entityData.get(STATE) == RETURNING) return;
        yank = yankFirst;
        if (yank && level() instanceof ServerLevel server && owner() instanceof LivingEntity owner) {
            Vec3 to = owner.position().add(owner.getLookAngle().multiply(1, 0, 1).normalize().scale(1.5));
            for (LivingEntity foe : sewnEntities(server)) {
                Vec3 pull = to.subtract(foe.position()).scale(0.32);
                foe.setDeltaMovement(pull.x, 0.35 + pull.y * 0.1, pull.z);
                foe.hurtMarked = true;
                hurt(server, owner, foe, 6.0F);
            }
            server.playSound(null, owner.blockPosition(), ModSounds.THREAD.get(), SoundSource.PLAYERS, 1.4F, 0.7F);
        }
        entityData.set(STATE, RETURNING);
    }

    /** One tick of someone sewn working the thread out of themselves (they hold right-click). */
    public static void struggle(ServerPlayer player) {
        for (NuibariNeedleEntity needle : player.serverLevel().getEntitiesOfClass(NuibariNeedleEntity.class, player.getBoundingBox().inflate(64))) {
            if (!needle.sewn.contains(player.getUUID())) continue;
            int done = needle.struggle.merge(player.getUUID(), 1, Integer::sum);
            if (done % 10 == 1) {
                player.displayClientMessage(Component.translatable("text.naruto_shinobi_nations.message.nuibari.struggle",
                        Math.min(100, done * 100 / STRUGGLE_TICKS)).withStyle(ChatFormatting.GRAY), true);
                player.serverLevel().sendParticles(THREAD, player.getX(), player.getY() + 1, player.getZ(), 6, 0.3, 0.4, 0.3, 0);
            }
            if (done >= STRUGGLE_TICKS) {
                // the thread tears out through them, and they are free
                needle.sewn.remove(player.getUUID());
                needle.struggle.remove(player.getUUID());
                needle.syncSewn();
                LivingEntity owner = needle.owner() instanceof LivingEntity o ? o : player;
                needle.hurt(player.serverLevel(), owner, player, 4.0F);
                player.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1, player.getZ(), 6, 0.3, 0.4, 0.3, 0.1);
                player.serverLevel().playSound(null, player.blockPosition(), ModSounds.THREAD.get(), SoundSource.PLAYERS, 1.0F, 1.5F);
                player.displayClientMessage(Component.translatable("text.naruto_shinobi_nations.message.nuibari.free").withStyle(ChatFormatting.GREEN), true);
            }
            return;
        }
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        LivingEntity owner = owner() instanceof LivingEntity o && o.isAlive() ? o : null;
        if (owner == null || owner.level() != level() || owner.distanceTo(this) > 48) {
            finish(server);
            return;
        }
        switch (entityData.get(STATE)) {
            case FLYING -> fly(server, owner);
            case STUCK -> hold(server, owner);
            default -> comeHome(server, owner);
        }
    }

    private void fly(ServerLevel server, LivingEntity owner) {
        Vec3 from = position(), to = from.add(direction.scale(SPEED));
        HitResult block = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();
        for (LivingEntity foe : server.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), e -> canSew(owner, e))) {
            if (sewn.size() >= MAX_SEWN) break;
            if (foe.getBoundingBox().inflate(0.4).clip(from, to).isEmpty() && !foe.getBoundingBox().inflate(0.4).contains(from)) continue;
            sewn.add(foe.getUUID());
            hurt(server, owner, foe, 12.0F);
            Vec3 c = foe.getBoundingBox().getCenter();
            server.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 12, 0.2, 0.3, 0.2, 0.3);
            server.playSound(null, foe.blockPosition(), ModSounds.SWORD_HIT.get(), SoundSource.PLAYERS, 0.9F, 1.4F);
            syncSewn();
        }
        setPos(to);
        travelled += from.distanceTo(to);
        if (block.getType() != HitResult.Type.MISS) {
            entityData.set(STATE, STUCK);
            server.playSound(null, blockPosition(), ModSounds.SWORD_CLANG.get(), SoundSource.PLAYERS, 0.8F, 1.6F);
        } else if (travelled >= RANGE) {
            entityData.set(STATE, sewn.isEmpty() ? RETURNING : STUCK);   // hangs at the end of the thread
        }
    }

    private void hold(ServerLevel server, LivingEntity owner) {
        stuckFor++;
        List<LivingEntity> on = sewnEntities(server);
        if (on.isEmpty() && stuckFor > 20 || stuckFor > LIFETIME) {
            recall(false);
            return;
        }
        // the thread: hand, each of them in turn, the needle. Anyone too far from a neighbour is pulled back in.
        List<Vec3> chain = new ArrayList<>();
        chain.add(owner.position().add(0, 1.1, 0));
        for (LivingEntity foe : on) chain.add(foe.position().add(0, foe.getBbHeight() * 0.5, 0));
        chain.add(position());
        for (int i = 0; i < on.size(); i++) {
            LivingEntity foe = on.get(i);
            Vec3 at = chain.get(i + 1), prev = chain.get(i), next = chain.get(i + 2);
            Vec3 pull = Vec3.ZERO;
            if (at.distanceTo(prev) > SLACK && i > 0) pull = pull.add(prev.subtract(at).normalize().scale(0.18));
            if (at.distanceTo(next) > SLACK) pull = pull.add(next.subtract(at).normalize().scale(0.22));
            if (pull.lengthSqr() > 0) {
                foe.setDeltaMovement(foe.getDeltaMovement().scale(0.5).add(pull.x, Math.max(0, pull.y) * 0.5, pull.z));
                foe.hurtMarked = true;
            }
            if (stuckFor % 20 == 1) {
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3), owner);
                foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1), owner);
                if (foe instanceof ServerPlayer p) {
                    p.displayClientMessage(Component.translatable("text.naruto_shinobi_nations.message.nuibari.sewn").withStyle(ChatFormatting.RED), true);
                }
            }
        }
        if (stuckFor % 10 == 0) {   // a glint now and then along the thread (the renderer draws the thread itself)
            for (int i = 1; i < chain.size(); i++) {
                Vec3 p = chain.get(i - 1).lerp(chain.get(i), random.nextDouble());
                server.sendParticles(THREAD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private void comeHome(ServerLevel server, LivingEntity owner) {
        // back along the thread: through the last one sewn, then the one before, ... then into the hand
        List<LivingEntity> on = sewnEntities(server);
        Vec3 target = on.isEmpty() ? owner.getEyePosition().add(0, -0.3, 0) : on.get(on.size() - 1).getBoundingBox().getCenter();
        Vec3 to = target.subtract(position());
        double step = SPEED * 1.1;
        if (to.length() <= step) {
            setPos(target);
            if (on.isEmpty()) {
                finish(server);
                return;
            }
            LivingEntity foe = on.get(on.size() - 1);   // it tears out through them on the way home
            hurt(server, owner, foe, 8.0F);
            Vec3 c = foe.getBoundingBox().getCenter();
            server.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 12, 0.2, 0.3, 0.2, 0.3);
            server.playSound(null, foe.blockPosition(), ModSounds.SWORD_HIT.get(), SoundSource.PLAYERS, 0.8F, 1.6F);
            sewn.remove(foe.getUUID());
            syncSewn();
            return;
        }
        direction = to.normalize();
        face(direction);
        setPos(position().add(direction.scale(step)));
    }

    /** Back in the hand: the sword is no longer thrown, and its technique cools down. */
    private void finish(ServerLevel server) {
        if (owner() instanceof Player owner) {
            for (ItemStack stack : owner.getInventory().items) {
                if (stack.hasTag() && stack.getTag().hasUUID(THROWN) && stack.getTag().getUUID(THROWN).equals(getUUID())) {
                    stack.getTag().remove(THROWN);
                    if (stack.getItem() instanceof LegendaryMistSwordItem item) owner.getCooldowns().addCooldown(item, LegendaryMistSwordItem.cooldown(60));
                }
            }
            server.playSound(null, owner.blockPosition(), ModSounds.SWORD_DRAW.get(), SoundSource.PLAYERS, 0.7F, 1.3F);
        }
        discard();
    }

    // ---------------------------------------------------------------- helpers

    private boolean canSew(LivingEntity owner, LivingEntity e) {
        return e.isAlive() && e != owner && !owner.isAlliedTo(e) && !sewn.contains(e.getUUID()) && !e.isSpectator()
                && !(e instanceof NarutoNpcEntity npc && (npc.isWorker() || owner instanceof Player p && npc.isOwnedBy(p)));
    }

    private void hurt(ServerLevel server, LivingEntity owner, LivingEntity foe, float damage) {
        foe.invulnerableTime = 0;
        NinjutsuPower.plain(() -> foe.hurt(owner instanceof Player p ? server.damageSources().playerAttack(p) : server.damageSources().mobAttack(owner), damage));
    }

    private List<LivingEntity> sewnEntities(ServerLevel server) {
        List<LivingEntity> out = new ArrayList<>();
        boolean changed = sewn.removeIf(id -> !(server.getEntity(id) instanceof LivingEntity e && e.isAlive() && e.level() == server));
        for (UUID id : sewn) out.add((LivingEntity) server.getEntity(id));
        if (changed) syncSewn();
        return out;
    }

    private void syncSewn() {
        if (!(level() instanceof ServerLevel server)) return;
        StringBuilder ids = new StringBuilder();
        for (UUID id : sewn) {
            Entity e = server.getEntity(id);
            if (e != null) ids.append(ids.length() > 0 ? "," : "").append(e.getId());
        }
        entityData.set(SEWN, ids.toString());
    }

    private void face(Vec3 d) {
        setYRot((float) (Mth.atan2(d.x, d.z) * Mth.RAD_TO_DEG));
        setXRot((float) (-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG));
        yRotO = getYRot();
        xRotO = getXRot();
    }

    // ---------------------------------------------------------------- what the client draws

    public Entity owner() {
        if (level() instanceof ServerLevel server && ownerId != null) return server.getEntity(ownerId);
        return level().getEntity(entityData.get(OWNER));
    }

    /** Entity ids of those sewn, in order along the thread. */
    public int[] sewnIds() {
        String s = entityData.get(SEWN);
        if (s.isEmpty()) return new int[0];
        String[] parts = s.split(",");
        int[] ids = new int[parts.length];
        for (int i = 0; i < parts.length; i++) ids[i] = Integer.parseInt(parts[i]);
        return ids;
    }

    public ItemStack stack() { return entityData.get(STACK); }
    public int state() { return entityData.get(STATE); }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER, -1);
        entityData.define(SEWN, "");
        entityData.define(STATE, FLYING);
        entityData.define(STACK, ItemStack.EMPTY);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128.0D * 128.0D; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
