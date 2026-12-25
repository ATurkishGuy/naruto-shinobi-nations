package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Turk clan, the mounted archer (24 Dec 2026): Mete Khan's whistling arrow turns every friend on the one it hits, the
 * bead takes one blow, Tulpar carries him, the wolves close the crescent, Ergenekon's iron mountain shelters him and melts,
 * and the Nine Standards grow with every foe that falls. Models: assets-source/nations/turk.py. The Nazar mark and Asena's
 * form stay in {@link HeritageClanJutsuManager}.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
final class TurkClanManager {
    static final int TULPAR_UPKEEP = 10, BEAD_TICKS = 600, MOUNTAIN_TICKS = 200, MELT_TICKS = 30, EMBER_TICKS = 200, PREY_TICKS = 160, MAX_TUG = 9;
    /** The iron ring's inner edge and outer foot, in blocks. */
    static final double RING = 6.2D, RING_OUT = 8.0D;
    private static final TagKey<net.minecraft.world.level.block.Block> BREAKABLE = TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            new net.minecraft.resources.ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "ergenekon_breakable"));

    private static final List<Work> WORKS = new ArrayList<>();
    private static final Map<UUID, Bead> BEADS = new HashMap<>();
    private static final Map<UUID, Prey> PREY = new HashMap<>();
    private static final Map<UUID, Long> EMBER = new HashMap<>();

    private TurkClanManager() {
    }

    private record Bead(int model, long expires) {
    }

    private record Prey(UUID target, long expires) {
    }

    // ------------------------------------------------------------------ the whistling arrow

    static boolean arrow(ServerPlayer p) {
        boolean mounted = riding(p);
        ClanProjectileEntity arrow = new ClanProjectileEntity(p.serverLevel(), p, p.getLookAngle(), "steppe_wind_fang", 2.4D,
                HeritageClanJutsuManager.scaledDamage(p, mounted ? 13.5F : 9.0F), 0.35D, null, false);
        p.serverLevel().addFreshEntity(arrow);
        JutsuModelEntity.on(p.serverLevel(), "turk_ok", arrow, 0.13F, 100);
        sound(p.serverLevel(), p.position(), SoundEvents.ARROW_SHOOT, 1.0F, 0.8F);
        return true;
    }

    /** Whom it hits, all his wolves, his ninja and his allies turn on: "whoever I shoot at, you shoot at" (Mete Khan). */
    static void arrowHit(ServerPlayer p, LivingEntity target) {
        ServerLevel level = p.serverLevel();
        PREY.put(p.getUUID(), new Prey(target.getUUID(), level.getGameTime() + PREY_TICKS));
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, PREY_TICKS, 0, false, false, true));
        int turned = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(32), m -> m != target && m.isAlive())) {
            boolean his = mob instanceof OwnableEntity pet && p.getUUID().equals(pet.getOwnerUUID())
                    || mob instanceof NarutoNpcEntity && HeritageClanJutsuManager.isAlly(p, mob) && !VillageAffiliation.areProtectedAllies(level, mob, target);
            if (!his || mob instanceof AsenaWolfEntity) continue;
            mob.setTarget(target);
            turned++;
        }
        for (Work work : WORKS) if (work instanceof Pack pack && pack.owner.equals(p.getUUID())) pack.target = target.getUUID();
        if (turned > 0) p.displayClientMessage(ModText.text("message.turk.arrow", turned, target.getDisplayName()).withStyle(ChatFormatting.AQUA), true);
    }

    private static LivingEntity prey(ServerPlayer p, double range) {
        Prey prey = PREY.get(p.getUUID());
        return prey != null && prey.expires > p.level().getGameTime() && p.serverLevel().getEntity(prey.target) instanceof LivingEntity living
                && HeritageClanJutsuManager.validEnemy(p, living) && living.distanceTo(p) < range ? living : null;
    }

    // ------------------------------------------------------------------ the bead

    static void bead(ServerPlayer p) {
        dropBead(p);
        JutsuModelEntity model = JutsuModelEntity.on(p.serverLevel(), "turk_nazar", p, 0.1F, BEAD_TICKS);
        BEADS.put(p.getUUID(), new Bead(model.getId(), p.level().getGameTime() + BEAD_TICKS));
        p.displayClientMessage(ModText.text("message.turk.bead").withStyle(ChatFormatting.AQUA), true);
    }

    private static void dropBead(ServerPlayer p) {
        Bead bead = BEADS.remove(p.getUUID());
        if (bead != null && p.level().getEntity(bead.model) instanceof JutsuModelEntity model) model.discard();
    }

    /** The evil eye falls on the bead instead: one blow of two hearts or more is gone, and the bead cracks. */
    private static boolean beadTakes(ServerPlayer p, LivingHurtEvent event) {
        Bead bead = BEADS.get(p.getUUID());
        if (bead == null || event.getAmount() < 4.0F || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        dropBead(p);
        if (bead.expires <= p.level().getGameTime()) return false;
        event.setCanceled(true);
        JutsuModelEntity.on(p.serverLevel(), "turk_nazar_catlak", p, 0.1F, 14);
        sound(p.serverLevel(), p.position(), SoundEvents.GLASS_BREAK, 1.3F, 0.8F);
        p.displayClientMessage(ModText.text("message.turk.bead_cracked").withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    // ------------------------------------------------------------------ Tulpar

    static boolean riding(ServerPlayer p) {
        return p.getVehicle() instanceof ClayMountEntity mount && mount.kind().equals(ClayMountEntity.TULPAR);
    }

    static boolean tulpar(ServerPlayer p) {
        p.stopRiding();
        ClayMountEntity.mount(p.serverLevel(), ClayMountEntity.TULPAR, p);
        sound(p.serverLevel(), p.position(), SoundEvents.HORSE_AMBIENT, 1.3F, 0.9F);
        return true;
    }

    /** Cast again: off the horse, or the mountain melts at once. Free. */
    static boolean recast(ServerPlayer p, JutsuType type) {
        if (type == JutsuType.TURK_TULPAR_STEP && riding(p)) {
            p.stopRiding();
            return true;
        }
        if (type == JutsuType.TURK_ERGENEKON_IRONBREAKING_CHARGE) {
            for (Work work : WORKS) if (work instanceof Mountain m && m.owner.equals(p.getUUID())) {
                m.meltNow();
                return true;
            }
        }
        return false;
    }

    static void tickPlayer(ServerPlayer p) {
        if (p.tickCount % 20 == 0 && riding(p) && !PlayerSkillData.consumeChakra(p, TULPAR_UPKEEP)) {
            p.stopRiding();
            p.displayClientMessage(ModText.text("message.not_enough_chakra"), true);
        }
    }

    // ------------------------------------------------------------------ the crescent

    /** The feigned retreat: he springs back while three wolves run round each side of the enemy, then all six close at once. */
    static boolean crescent(ServerPlayer p) {
        LivingEntity target = prey(p, 48);
        if (target == null) target = HeritageClanJutsuManager.findTarget(p, 32);
        if (target == null) return false;
        Vec3 ahead = target.position().subtract(p.position()).multiply(1, 0, 1);
        ahead = ahead.lengthSqr() < 0.01D ? HeritageClanJutsuManager.horizontalLook(p) : ahead.normalize();
        if (!p.isPassenger()) {
            p.setDeltaMovement(ahead.scale(-1.3D).add(0, 0.42D, 0));
            p.hurtMarked = true;
            p.fallDistance = 0;
        }
        WORKS.add(new Pack(p, target, ahead));
        sound(p.serverLevel(), p.position(), SoundEvents.WOLF_HOWL, 1.6F, 0.9F);
        return true;
    }

    private static final class Pack extends Work {
        private final Vec3 ahead;
        private final JutsuModelEntity[] wolves = new JutsuModelEntity[6];
        private UUID target;
        private int age, closing = -1, bites;
        private final int[] leaving = new int[6];

        private Pack(ServerPlayer p, LivingEntity target, Vec3 ahead) {
            super(p);
            this.ahead = ahead;
            this.target = target.getUUID();
            Vec3 side = ahead.yRot(Mth.HALF_PI);
            for (int i = 0; i < 6; i++) {
                Vec3 at = p.position().add(side.scale((i < 3 ? 1 : -1) * (1.5D + i % 3 * 1.3D)));
                wolves[i] = JutsuModelEntity.facing(level, "turk_kurt", new Vec3(at.x, ground(level, at), at.z), ahead, 0.17F, 200);
            }
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (++age > 160 || !(level.getEntity(target) instanceof LivingEntity foe) || !foe.isAlive()) return false;
            Vec3 side = ahead.yRot(Mth.HALF_PI);
            boolean ready = true, left = false;
            for (int i = 0; i < 6; i++) {
                JutsuModelEntity wolf = wolves[i];
                if (wolf.isRemoved()) continue;
                left = true;
                if (leaving[i] > 0) {   // it has bitten: past him and gone
                    if (--leaving[i] == 0) wolf.discard();
                    else run(wolf, wolf.position().add(wolf.getForward().multiply(1, 0, 1).normalize().scale(4)), 0.7D);
                    continue;
                }
                Vec3 horn = foe.position().add(side.scale((i < 3 ? 1 : -1) * 7.0D)).add(ahead.scale((i % 3 - 0.6D) * 3.0D));
                run(wolf, closing < 0 ? horn : foe.position(), closing < 0 ? 0.95D : 1.05D);
                if (closing < 0 && wolf.position().subtract(horn).horizontalDistanceSqr() > 9) ready = false;
                if (closing >= 0 && wolf.position().subtract(foe.position()).horizontalDistance() < 1.2D + foe.getBbWidth() / 2 && Math.abs(wolf.getY() - foe.getY()) < 4) {
                    foe.invulnerableTime = 0;   // six mouths, six bites
                    foe.hurt(p.damageSources().playerAttack(p), HeritageClanJutsuManager.scaledDamage(p, 7.0F));
                    if (++bites == 3) foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1, false, false, true));
                    sound(level, foe.position(), SoundEvents.WOLF_GROWL, 1.0F, 0.8F + i * 0.06F);
                    leaving[i] = 9;
                }
            }
            if (closing < 0 && (ready || age > 45)) {
                closing = age;
                sound(level, foe.position(), SoundEvents.WOLF_HOWL, 1.2F, 1.2F);
            }
            return left;
        }

        @Override
        void end() {
            for (JutsuModelEntity wolf : wolves) if (wolf != null) wolf.discard();
        }
    }

    /** One step along the ground towards a place. */
    private static void run(JutsuModelEntity wolf, Vec3 to, double speed) {
        Vec3 way = to.subtract(wolf.position()).multiply(1, 0, 1);
        if (way.lengthSqr() < 0.04D) return;
        Vec3 step = way.normalize().scale(Math.min(speed, way.length())), at = wolf.position().add(step);
        double y = Mth.clamp(ground((ServerLevel) wolf.level(), at), wolf.getY() - 0.8D, wolf.getY() + 0.8D);   // over a ledge in a bound, not a jump cut
        wolf.setPos(at.x, y, at.z);
        wolf.faceAlong(step);
    }

    /** The height of the ground at a place, a few blocks up or down; its own height where there is none. */
    static double ground(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = 3; dy >= -8; dy--) {
            pos.set(at.x, at.y + dy, at.z);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty() && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return at.y;
    }

    // ------------------------------------------------------------------ Ergenekon

    /** The iron mountain round him: ten seconds of shelter, then it melts, bursts, and the grey wolf leads the way out. */
    static boolean ergenekon(ServerPlayer p) {
        WORKS.add(new Mountain(p));
        sound(p.serverLevel(), p.position(), SoundEvents.ANVIL_LAND, 1.4F, 0.5F);
        sound(p.serverLevel(), p.position(), SoundEvents.WARDEN_EMERGE, 1.2F, 1.2F);
        ClientboundClanVisualPacket.shake(p.serverLevel(), p.position(), 24, 12, 1.0F);
        return true;
    }

    private static final class Mountain extends Work {
        private final Vec3 center;
        private JutsuModelEntity model;
        private int left = MOUNTAIN_TICKS;

        private Mountain(ServerPlayer p) {
            super(p);
            center = new Vec3(p.getX(), ground(level, p.position()), p.getZ());
            model = JutsuModelEntity.facing(level, "turk_demir_dag", center, new Vec3(0, 0, 1), 1.0F, MOUNTAIN_TICKS + 5);
        }

        private void meltNow() {
            left = Math.min(left, MELT_TICKS + 1);
        }

        private boolean holds(Entity e) {
            return e.level() == level && Math.abs(e.getY() - center.y) < 8 && e.position().subtract(center).horizontalDistance() < RING;
        }

        @Override
        boolean tick(ServerPlayer p) {
            left--;
            for (Entity e : level.getEntities((Entity) null, new AABB(center, center).inflate(RING_OUT + 1, 9, RING_OUT + 1))) {
                Vec3 out = e.position().subtract(center).multiply(1, 0, 1);
                double far = out.length();
                if (e instanceof LivingEntity foe && HeritageClanJutsuManager.validEnemy(p, foe) && far < RING_OUT) {
                    Vec3 push = (far < 0.1D ? HeritageClanJutsuManager.horizontalLook(p) : out.normalize()).scale(far < RING ? 0.9D : 0.4D);
                    foe.setDeltaMovement(push.x, Math.max(foe.getDeltaMovement().y, far < RING ? 0.25D : 0), push.z);
                    foe.hurtMarked = true;
                } else if (far > RING - 2 && (e instanceof Projectile || e instanceof AbstractJutsuProjectileEntity)) {
                    Entity by = e instanceof Projectile shot ? shot.getOwner() : ((AbstractJutsuProjectileEntity) e).getOwnerEntity();
                    if (by == null || by instanceof LivingEntity shooter && HeritageClanJutsuManager.validEnemy(p, shooter)) {
                        e.discard();
                        sound(level, e.position(), SoundEvents.ANVIL_HIT, 0.6F, 1.4F);
                    }
                }
            }
            if (left % 20 == 0) {
                for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RING), this::holds)) {
                    if (HeritageClanJutsuManager.isAlly(p, friend)) friend.heal(friend.getMaxHealth() * 0.05F);
                }
            }
            if (left == MELT_TICKS) {
                model.discard();
                model = JutsuModelEntity.facing(level, "turk_demir_dag_erimis", center, new Vec3(0, 0, 1), 1.0F, 44);
                sound(level, center, SoundEvents.LAVA_EXTINGUISH, 1.6F, 0.6F);
            }
            if (left > 0) return true;
            burst(p);
            model = null;   // it flies apart by itself
            return false;
        }

        private void burst(ServerPlayer p) {
            sound(level, center, SoundEvents.GENERIC_EXPLODE, 2.0F, 0.7F);
            ClientboundClanVisualPacket.shake(level, center, 32, 14, 1.8F);
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, center, 11)) {
                Vec3 out = foe.position().subtract(center).multiply(1, 0, 1).normalize();
                foe.hurt(p.damageSources().playerAttack(p), HeritageClanJutsuManager.scaledDamage(p, 24.0F));
                foe.setSecondsOnFire(5);
                foe.push(out.x * 1.1D, 0.45D, out.z * 1.1D);
                foe.hurtMarked = true;
            }
            EMBER.put(owner, level.getGameTime() + EMBER_TICKS);
            p.displayClientMessage(ModText.text("message.turk.ember", EMBER_TICKS / 20).withStyle(ChatFormatting.GOLD), true);
            PENDING.add(new Run(p, center, HeritageClanJutsuManager.horizontalLook(p)));
        }

        @Override
        void end() {
            if (model != null) model.discard();
        }
    }

    private static final List<Work> PENDING = new ArrayList<>();

    /** The grey wolf that shows the way: fifty blocks straight on, through weak ground and every enemy (user's own rule). */
    private static final class Run extends Work {
        private static final double STEP = 0.85D, FAR = 50.0D;
        private final Vec3 direction;
        private final JutsuModelEntity wolf;
        private final Set<UUID> struck = new HashSet<>();
        private double gone;

        private Run(ServerPlayer p, Vec3 from, Vec3 direction) {
            super(p);
            this.direction = direction;
            wolf = JutsuModelEntity.facing(level, "turk_kurt", from, direction, 0.34F, 80);
            sound(level, from, SoundEvents.WOLF_HOWL, 1.8F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            Vec3 next = wolf.position().add(direction.scale(STEP));
            AABB body = new AABB(next.x - 0.85D, next.y, next.z - 0.85D, next.x + 0.85D, next.y + 1.8D, next.z + 0.85D);
            breakBlocks(p, body);
            if (!level.noCollision(wolf, body)) {
                body = body.move(0, 1, 0);   // up a step
                breakBlocks(p, body);
                if (!level.noCollision(wolf, body)) return false;
                next = next.add(0, 1, 0);
            } else if (level.noCollision(wolf, body.move(0, -0.6D, 0))) next = next.add(0, -0.6D, 0);   // down a slope
            wolf.setPos(next.x, next.y, next.z);
            wolf.faceAlong(direction);
            for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, body.inflate(0.65D), l -> HeritageClanJutsuManager.validEnemy(p, l) && struck.add(l.getUUID()))) {
                foe.invulnerableTime = 0;
                foe.hurt(p.damageSources().playerAttack(p), HeritageClanJutsuManager.scaledDamage(p, 18.0F));
                foe.push(direction.x * 1.4D, 0.28D, direction.z * 1.4D);
                foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false, true));
                foe.hurtMarked = true;
            }
            return (gone += STEP) < FAR;
        }

        private void breakBlocks(ServerPlayer p, AABB box) {
            int broken = 0;
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
                if (broken >= 40) return;
                if (!level.hasChunkAt(pos) || !level.mayInteract(p, pos) || level.getBlockEntity(pos) != null) continue;
                BlockState state = level.getBlockState(pos);
                if (!state.is(BREAKABLE) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK) || !ShinobiTerrainProtection.canDamage(level, pos)) continue;
                level.destroyBlock(pos, true, p);
                broken++;
            }
        }

        @Override
        void end() {
            wolf.discard();
        }
    }

    // ------------------------------------------------------------------ the nine standards

    static boolean standards(ServerPlayer p) {
        WORKS.removeIf(work -> {   // one camp at a time
            if (!(work instanceof Camp) || !work.owner.equals(p.getUUID())) return false;
            work.end();
            return true;
        });
        Vec3 at = HeritageClanJutsuManager.lookPosition(p, 8.0D);
        WORKS.add(new Camp(p, new Vec3(at.x, ground(p.serverLevel(), at), at.z)));
        sound(p.serverLevel(), at, SoundEvents.RAID_HORN.value(), 3.0F, 1.0F);
        return true;
    }

    static boolean inCamp(ServerPlayer p) {
        for (Work work : WORKS) if (work instanceof Camp camp && camp.owner.equals(p.getUUID()) && camp.covers(p)) return true;
        return false;
    }

    /** For the tests: how many standards stand, 0 without a camp. */
    static int tugs(ServerPlayer p) {
        for (Work work : WORKS) if (work instanceof Camp camp && camp.owner.equals(p.getUUID())) return camp.poles.size();
        return 0;
    }

    private static final class Camp extends Work {
        private final Vec3 center;
        private final List<JutsuModelEntity> poles = new ArrayList<>();
        private int left = 300;

        private Camp(ServerPlayer p, Vec3 center) {
            super(p);
            this.center = center;
            plant();
        }

        private double radius() {
            return 11 + poles.size();
        }

        private boolean covers(Entity e) {
            return e.level() == level && e.distanceToSqr(center) <= radius() * radius();
        }

        /** The first in the middle, the other eight round it. */
        private void plant() {
            Vec3 at = center;
            if (!poles.isEmpty()) {
                double a = (poles.size() - 1) * Math.PI / 4;
                at = center.add(Math.cos(a) * 3, 0, Math.sin(a) * 3);
                at = new Vec3(at.x, ground(level, at), at.z);
            }
            poles.add(JutsuModelEntity.facing(level, "turk_tug", at, new Vec3(0, 0, 1), poles.isEmpty() ? 0.32F : 0.25F, left));
            sound(level, at, SoundEvents.TRIDENT_HIT_GROUND, 1.4F, 0.7F);
        }

        private void fell(ServerPlayer p) {
            left = Math.min(600, left + 60);
            if (poles.size() < MAX_TUG) plant();
            for (JutsuModelEntity pole : poles) pole.keepAlive(left);
            p.displayClientMessage(ModText.text("message.turk.tug", poles.size(), MAX_TUG).withStyle(ChatFormatting.GOLD), true);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (--left <= 0) return false;
            int n = poles.size();
            if (left % 10 == 0) {
                for (ServerPlayer friend : level.players()) {
                    if (covers(friend) && HeritageClanJutsuManager.isAlly(p, friend)) friend.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 25, n >= 5 ? 1 : 0, false, false, true));
                }
            }
            if (left % 60 == 0) {
                List<LivingEntity> foes = new ArrayList<>(HeritageClanJutsuManager.enemies(p, center, radius()));
                Collections.shuffle(foes);
                for (LivingEntity foe : foes.subList(0, Math.min(foes.size(), 1 + (n - 1) / 3))) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) {
                        bolt.moveTo(foe.position());
                        bolt.setVisualOnly(true);
                        level.addFreshEntity(bolt);
                    }
                    foe.hurt(p.damageSources().playerAttack(p), HeritageClanJutsuManager.scaledDamage(p, 9.2F * (0.9F + 0.1F * n)));
                }
            }
            return true;
        }

        @Override
        void end() {
            poles.forEach(Entity::discard);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel)) return;
        for (Work work : List.copyOf(WORKS)) {
            if (!(work instanceof Camp camp) || !camp.covers(event.getEntity())) continue;
            ServerPlayer p = camp.caster();
            if (p != null && event.getEntity() != p && !HeritageClanJutsuManager.isAlly(p, event.getEntity())
                    && event.getSource().getEntity() instanceof LivingEntity by && HeritageClanJutsuManager.isAlly(p, by)) camp.fell(p);
        }
    }

    // ------------------------------------------------------------------ blows, ticks, cleaning up

    /** True: the blow is gone. */
    static boolean hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        Entity by = event.getSource().getEntity();
        if (event.getSource().getDirectEntity() instanceof ServerPlayer p && by == p && victim != p && !NinjutsuPower.jutsu(event.getSource()) && EMBER.getOrDefault(p.getUUID(), 0L) > p.level().getGameTime()) {
            event.setAmount(event.getAmount() + HeritageClanJutsuManager.scaledDamage(p, 5.0F));   // the blade is still white-hot
            victim.setSecondsOnFire(4);
        }
        if (by != null) for (Work work : WORKS) {   // iron between them
            if (work instanceof Mountain m && m.holds(victim) && !m.holds(by) && m.caster() != null && HeritageClanJutsuManager.isAlly(m.caster(), victim)) {
                event.setAmount(event.getAmount() * 0.25F);
                break;
            }
        }
        return victim instanceof ServerPlayer p && beadTakes(p, event);
    }

    static void tick(ServerLevel level) {
        for (Work work : List.copyOf(WORKS)) {
            if (work.level != level) continue;
            ServerPlayer p = work.caster();
            if (p != null && p.isAlive() && p.level() == level && work.tick(p)) continue;
            work.end();
            WORKS.remove(work);
        }
        WORKS.addAll(PENDING);
        PENDING.clear();
        long now = level.getGameTime();
        if (now % 100 == 0) {
            EMBER.values().removeIf(t -> t <= now);
            PREY.values().removeIf(t -> t.expires <= now);
        }
    }

    static void clearPlayer(ServerPlayer p) {
        UUID id = p.getUUID();
        WORKS.removeIf(work -> {
            if (!work.owner.equals(id)) return false;
            work.end();
            return true;
        });
        dropBead(p);
        PREY.remove(id);
        EMBER.remove(id);
        if (riding(p)) p.stopRiding();
    }

    static void clear(ServerLevel level) {
        WORKS.removeIf(work -> {
            if (work.level != level) return false;
            work.end();
            return true;
        });
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private abstract static class Work {
        final ServerLevel level;
        final UUID owner;
        private final ServerPlayer player;

        Work(ServerPlayer p) {
            level = p.serverLevel();
            owner = p.getUUID();
            player = p;
        }

        ServerPlayer caster() {
            return player.isRemoved() ? null : player;
        }

        /** False: it is over. */
        abstract boolean tick(ServerPlayer p);

        void end() {
        }
    }
}
