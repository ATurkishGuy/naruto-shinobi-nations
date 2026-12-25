package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The Spanish clan (24 Dec 2026): the fault line in broken azulejos, with the Tarasca under the great one; the twelve beats of
 * flamenco; the Levante wind, the rose window and the duel court as the user wished them; the Santa Compaña's procession of
 * souls; and El Cid, who rode out to one more battle after his death. Models: assets-source/nations.
 */
final class SpanishClanManager {
    static final int COMPANA_UPKEEP = 20, BEAT = 5;

    private SpanishClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return switch (type) {
            case SPAIN_AZULEJO_ART_FAULT_LINE -> ClanWork.add(new Fault(p, 1));
            case SPAIN_AZULEJO_ART_FAULT_LINE_2 -> ClanWork.add(new Fault(p, 10));
            case SPAIN_COMPAS_GUARD -> ClanWork.start(new Compas(p));
            case SPAIN_LEVANTE_SIDEWIND -> ClanWork.add(new Levante(p));
            case SPAIN_ROSE_WINDOW_REFRACTION -> ClanWork.start(new Rose(p));
            case SPAIN_MIRADOR_PRISM -> ClanWork.start(new Compana(p));
            case SPAIN_MASTER_ART_TWELVE_BEAT_COURT -> court(p);
            default -> ClanWork.start(new Cid(p));
        };
    }

    /** Cast again: the souls go home; a duel cannot be left. Free. */
    static boolean recast(ServerPlayer p, JutsuType type) {
        return type == JutsuType.SPAIN_MIRADOR_PRISM && ClanWork.stop(p.getUUID(), Compana.class)
                || type == JutsuType.SPAIN_MASTER_ART_TWELVE_BEAT_COURT && ClanWork.of(p, Court.class) != null
                || type == JutsuType.SPAIN_DUENDE_SEQUENCE && ClanWork.of(p, Cid.class) != null;
    }

    // ------------------------------------------------------------------ the fault line

    private static final class Fault extends ClanWork {
        private final Vec3 start, dir, side;
        private final int scale;
        private final Map<UUID, Integer> hits = new HashMap<>();
        private int step;
        private boolean risen;

        private Fault(ServerPlayer p, int scale) {
            super(p);
            this.scale = scale;
            start = p.position();
            dir = HeritageClanJutsuManager.horizontalLook(p);
            side = new Vec3(-dir.z, 0, dir.x);
            for (int i = 2; i <= 18; i += 4) tiles(i * scale);
            sound(level, start, SoundEvents.DEEPSLATE_TILES_BREAK, 1.6F, 0.6F);
        }

        /** The ground turns to glazed tiles and breaks. */
        private void tiles(int at) {
            JutsuModelEntity.at(level, "nation_es_tiles", onGround(level, point(at)).add(0, 0.05D, 0), 0.9F * scale, 22);
        }

        private Vec3 point(int at) {
            return start.add(dir.scale(at)).add(side.scale(at % 4 == 0 ? 0.55D : at % 4 == 2 ? -0.45D : 0));
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age < 14) return true;
            Vec3 at = point(++step);
            if (step % (4 * scale) == 0) tiles(step);
            carve(p, at);
            if (step % 4 == 0) sound(level, at, SoundEvents.DEEPSLATE_TILES_BREAK, 1.4F, 0.7F);
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 2.5D * scale)) {
                if (hits.merge(foe.getUUID(), 1, Integer::sum) > 2) continue;
                strike(p, foe, 7.0F * scale);
                shove(foe, new Vec3(0, 0.48D * scale, 0));
                if (scale > 1 && !risen) rise(p, foe.position());
            }
            if (step < 18 * scale) return true;
            if (scale > 1 && !risen) rise(p, at);
            return false;
        }

        private void rise(ServerPlayer p, Vec3 at) {
            risen = true;
            add(new Tarasca(p, onGround(level, at), dir));
        }

        private void carve(ServerPlayer p, Vec3 at) {
            BlockPos top = HeritageClanJutsuManager.findGround(level, BlockPos.containing(at));
            int half = (step % 4 == 0 ? 2 : 1) * scale;
            for (int depth = 0; depth < 5 * scale; depth++) {
                int wide = Math.max(0, half - depth / 2);
                for (int lateral = -wide; lateral <= wide; lateral++) {
                    BlockPos pos = BlockPos.containing(Vec3.atCenterOf(top.below(depth)).add(side.scale(lateral)));
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0 || !level.mayInteract(p, pos) || !ShinobiTerrainProtection.canDamage(level, pos)) continue;
                    level.destroyBlock(pos, false, p);
                }
            }
        }
    }

    /** The dragon of the Corpus procession comes up out of the great fault and snaps three times. */
    private static final class Tarasca extends ClanWork {
        private static final float SIZE = 1.8F;
        private final Vec3 at;

        private Tarasca(ServerPlayer p, Vec3 at, Vec3 dir) {
            super(p);
            this.at = at;
            show(JutsuModelEntity.facing(level, "nation_es_tarasca", at, dir, SIZE, 80));
            sound(level, at, SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.6F);
            ClientboundClanVisualPacket.shake(level, at, 60, 30, 2.0F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age == 35 || age == 44 || age == 52) {
                sound(level, at, SoundEvents.EVOKER_FANGS_ATTACK, 3.0F, 0.5F);
                ClientboundClanVisualPacket.shake(level, at, 40, 6, 1.4F);
                for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 14)) strike(p, foe, 35);
            }
            return age < 80;
        }
    }

    // ------------------------------------------------------------------ the twelve beats

    /** Ten seconds of compás: on the loud beats (12, 3, 6, 8, 10) your blows land harder and theirs softer, and each one caught raises the tempo. */
    static final class Compas extends ClanWork {
        private int tempo;

        private Compas(ServerPlayer p) {
            super(p);
            show(JutsuModelEntity.on(level, "nation_es_compas", p, 0.45F, 245));
        }

        /** The beat of this tick: 12 first, then 1 to 11. */
        private int beat() {
            return age / BEAT % 12;
        }

        boolean loud() {
            return switch (beat()) {
                case 0, 3, 6, 8, 10 -> true;
                default -> false;
            };
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % BEAT == 0) sound(level, p.position(), loud() ? SoundEvents.NOTE_BLOCK_SNARE.value() : SoundEvents.NOTE_BLOCK_HAT.value(), loud() ? 1.4F : 0.6F, loud() ? 0.8F : 1.2F);
            return age < 4 * 12 * BEAT;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (event.getEntity() == p && event.getSource().getDirectEntity() != null && event.getSource().getEntity() != p) {
                if (!loud()) return;
                event.setAmount(event.getAmount() * 0.3F);
            } else if (ownBlow(p, event)) {
                if (!loud()) {
                    tempo = 0;
                    return;
                }
                event.setAmount(event.getAmount() * (1.4F + 0.12F * tempo));
            } else return;
            tempo = Math.min(5, tempo + 1);
            sound(level, p.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2F, 0.9F + tempo * 0.15F);
            tell(p, "spain.tempo", ChatFormatting.GOLD, tempo);
        }
    }

    // ------------------------------------------------------------------ the wind and the window

    /** The wall of wind in front of him, where it was raised (user's own rule): no shot goes through, and foes are thrown up. */
    private static final class Levante extends ClanWork {
        private final Vec3 center, forward, right;

        private Levante(ServerPlayer p) {
            super(p);
            forward = HeritageClanJutsuManager.horizontalLook(p);
            right = new Vec3(-forward.z, 0, forward.x);
            center = p.position().add(forward.scale(5));
            show(JutsuModelEntity.facing(level, "nation_es_levante", center, forward, 1.0F, 105));
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 == 1) sound(level, center, SoundEvents.ELYTRA_FLYING, 0.8F, 1.3F);
            for (Entity e : level.getEntities(p, new AABB(center.add(-8, -1, -8), center.add(8, 9, 8)), e -> HeritageClanJutsuManager.isProjectile(e) || e instanceof LivingEntity)) {
                Vec3 off = e.position().subtract(center), m = e.getDeltaMovement();
                if (Math.abs(off.dot(right)) > 6 || Math.abs(off.dot(forward)) > 2 || off.y < 0 || off.y > 8) continue;
                if (HeritageClanJutsuManager.isProjectile(e)) e.setDeltaMovement(m.x * 0.35D, Math.max(0.425D, Math.abs(m.y) + 0.275D), m.z * 0.35D);
                else if (!HeritageClanJutsuManager.isAlly(p, (LivingEntity) e)) e.setDeltaMovement(m.x * 0.35D, Math.max(0.625D, m.y + 0.625D), m.z * 0.35D);
                e.hurtMarked = true;
            }
            return age < 100;
        }
    }

    /** Six blue rose windows round him: shots turn back, foes at the glass are thrown up. */
    private static final class Rose extends ClanWork {
        private final JutsuModelEntity[] windows = new JutsuModelEntity[6];

        private Rose(ServerPlayer p) {
            super(p);
            for (int i = 0; i < 6; i++) windows[i] = show(JutsuModelEntity.at(level, "nation_es_rose", p.position(), 0.75F, 125));
            sound(level, p.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6F, 0.8F);
            stand(p);
        }

        private void stand(ServerPlayer p) {
            for (int i = 0; i < 6; i++) {
                Vec3 at = around(p.position(), 4.9D, age * 0.02D + i * Math.PI / 3);
                put(windows[i], at, at.subtract(p.position()));
            }
        }

        @Override
        boolean tick(ServerPlayer p) {
            stand(p);
            for (Entity e : level.getEntities(p, p.getBoundingBox().inflate(5.5D), e -> HeritageClanJutsuManager.isProjectile(e) || e instanceof LivingEntity)) {
                double far = e.position().distanceTo(p.position());
                if (far < 4 || far > 5.7D) continue;
                Vec3 m = e.getDeltaMovement();
                if (HeritageClanJutsuManager.isProjectile(e)) e.setDeltaMovement(-m.x * 0.45D, Math.max(0.35D, Math.abs(m.y) + 0.175D), -m.z * 0.45D);
                else if (!HeritageClanJutsuManager.isAlly(p, (LivingEntity) e)) e.setDeltaMovement(m.x * 0.4D, m.y + 0.675D, m.z * 0.4D);
                e.hurtMarked = true;
            }
            return age < 120;
        }
    }

    // ------------------------------------------------------------------ the Santa Compaña

    /** Six dead with candles walk round him; whoever they touch grows cold and loses chakra to him. */
    private static final class Compana extends ClanWork {
        private final JutsuModelEntity[] souls = new JutsuModelEntity[6];

        private Compana(ServerPlayer p) {
            super(p);
            for (int i = 0; i < 6; i++) souls[i] = show(JutsuModelEntity.at(level, "nation_es_soul", p.position(), 0.29F, 45));
            sound(level, p.position(), SoundEvents.BELL_RESONATE, 1.4F, 0.6F);
            walk(p);
        }

        private void walk(ServerPlayer p) {
            for (int i = 0; i < 6; i++) {
                double a = age * 0.035D + i * Math.PI / 3;
                put(souls[i], onGround(level, around(p.position(), 3.4D, a)), new Vec3(-Math.sin(a), 0, Math.cos(a)));
                souls[i].keepAlive(45);
            }
        }

        @Override
        boolean tick(ServerPlayer p) {
            walk(p);
            if (age % 20 == 0 && !pay(p, COMPANA_UPKEEP)) return false;
            if (age % 60 == 1) sound(level, p.position(), SoundEvents.SOUL_ESCAPE, 2.0F, 0.6F);
            if (age % 10 != 0) return true;
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, p.position(), 5.5D)) {
                boolean touched = false;
                for (JutsuModelEntity soul : souls) touched |= soul.distanceToSqr(foe) < 2.6D;
                if (!touched) continue;
                strike(p, foe, 4);
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
                int taken = foe instanceof ServerPlayer other ? PlayerSkillData.drainChakra(other, Math.max(20, PlayerSkillData.getMaxChakra(other) / 25)) : 20;
                PlayerSkillData.restoreChakra(p, taken);
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ the duel court

    private static boolean court(ServerPlayer p) {
        LivingEntity foe = HeritageClanJutsuManager.findDuelTarget(p, 30);
        if (foe == null) {
            HeritageClanJutsuManager.noTarget(p);
            return false;
        }
        Court court = new Court(p, foe);
        return court.build(p, foe) && ClanWork.start(court);
    }

    /** The two of them alone in a bedrock court for a minute (user's own rule); then both go back. */
    private static final class Court extends ClanWork {
        private final UUID foe;
        private final Vec3 home;
        private final BlockPos middle;
        private final Map<BlockPos, BlockState> replaced = new HashMap<>();

        private Court(ServerPlayer p, LivingEntity foe) {
            super(p);
            this.foe = foe.getUUID();
            home = p.position();
            middle = new BlockPos(p.getBlockX(), Math.min(p.getBlockY() + 70, level.getMaxBuildHeight() - 6), p.getBlockZ());
        }

        private boolean build(ServerPlayer p, LivingEntity other) {
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-7, 0, -7), middle.offset(7, 4, 7))) {
                if (!level.hasChunkAt(pos) || level.getBlockEntity(pos) != null) return false;
                replaced.put(pos.immutable(), level.getBlockState(pos));
            }
            for (BlockPos pos : replaced.keySet()) {
                BlockPos off = pos.subtract(middle);
                boolean wall = Math.abs(off.getX()) == 7 || Math.abs(off.getZ()) == 7 || off.getY() == 0 || off.getY() == 4;
                level.setBlock(pos, (wall ? Blocks.BEDROCK : Blocks.AIR).defaultBlockState(), 3);
            }
            Vec3 floor = Vec3.atBottomCenterOf(middle.above());
            show(JutsuModelEntity.facing(level, "nation_es_court", floor, new Vec3(0, 0, 1), 1.0F, 1210));
            p.teleportTo(floor.x - 3, floor.y, floor.z);
            other.teleportTo(floor.x + 3, floor.y, floor.z);
            return true;
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!(level.getEntity(foe) instanceof LivingEntity other) || !other.isAlive() || age >= 1200) return false;
            keep(p);
            keep(other);
            return true;
        }

        private void keep(LivingEntity e) {
            if (e.blockPosition().distManhattan(middle) > 18) e.teleportTo(middle.getX() + 0.5D, middle.getY() + 1, middle.getZ() + 0.5D);
        }

        private void sendHome(Entity e) {
            if (e instanceof LivingEntity living && living.isAlive() && living.level() == level && living.blockPosition().distManhattan(middle) <= 18) living.teleportTo(home.x, home.y, home.z);
        }

        @Override
        void end() {
            sendHome(player);
            sendHome(level.getEntity(foe));
            replaced.forEach((pos, state) -> level.setBlock(pos, state, 3));
        }
    }

    // ------------------------------------------------------------------ El Cid

    /**
     * For a minute he has sworn to ride once more: the blow that would kill him sets him on Babieca, dead, for eight seconds
     * nothing can hurt him. If he brings down whoever slew him he lives; if not, he falls.
     */
    static final class Cid extends ClanWork {
        private static final int VOW = 1200, RIDE = 160;
        private int rode = -1;
        private UUID slayer;
        private boolean avenged, settled;

        private Cid(ServerPlayer p) {
            super(p);
            tell(p, "spain.cid_vow", ChatFormatting.GOLD, VOW / 20);
        }

        boolean riding() {
            return rode >= 0;
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!riding()) return age < VOW;
            if (age % 8 == 0) sound(level, p.position(), SoundEvents.HORSE_GALLOP, 0.8F, 1.0F);
            if (!avenged && age - rode < RIDE) return true;
            if (avenged) {
                settled = true;
                p.setHealth(p.getMaxHealth() * 0.25F);
                tell(p, "spain.cid_lives", ChatFormatting.GOLD);
            }
            return false;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (!riding()) return;
            if (event.getEntity() == p && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setCanceled(true);
            else if (event.getSource().getEntity() == p && event.getEntity() != p) event.setAmount(event.getAmount() * 1.5F);
        }

        @Override
        void died(ServerPlayer p, LivingDeathEvent event) {
            if (settled) return;
            if (riding() && event.getEntity().getUUID().equals(slayer)) avenged = true;
            if (event.getEntity() != p || riding() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
            event.setCanceled(true);
            p.setHealth(p.getMaxHealth());
            rode = age;
            slayer = event.getSource().getEntity() instanceof LivingEntity by ? by.getUUID() : null;
            show(JutsuModelEntity.on(level, "nation_es_cid", p, 0.2F, RIDE + 5));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, RIDE, 2, false, false, true));
            sound(level, p.position(), SoundEvents.RAID_HORN.value(), 3.0F, 1.1F);
            tell(p, "spain.cid_rides", ChatFormatting.GOLD, RIDE / 20);
        }

        @Override
        void end() {   // leaving the game or the world does not save a dead man
            if (!riding() || settled || player.getHealth() <= 0) return;
            player.setHealth(0);
            player.die(player.damageSources().genericKill());
        }
    }
}
