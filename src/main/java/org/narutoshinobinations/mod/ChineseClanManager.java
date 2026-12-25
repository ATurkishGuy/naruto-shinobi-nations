package org.narutoshinobinations.mod;

import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The Chinese clan after the Monkey King (24 Dec 2026): the staff that grows, the hairs that become clones, the somersault
 * cloud and the seventy-two changes; then the four symbols of the sky. The Celestial Dragon form stays in
 * {@link HeritageClanJutsuManager}. Models: assets-source/nations.
 */
final class ChineseClanManager {
    static final int CLOUD_UPKEEP = 10;
    private static final UUID STONE_ID = UUID.fromString("5e0f9a34-6f0c-4b8d-9a3f-3f1c0f6f7a21");

    private ChineseClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return switch (type) {
            case CHINA_QI_BURST_PALM -> ClanWork.start(new Staff(p));
            case CHINA_JADE_MERIDIAN_NEEDLES -> hairs(p);
            case CHINA_EIGHT_DIRECTION_STEP -> mount(p, ClayMountEntity.CLOUD);
            case CHINA_CLOUD_SERPENT_COIL -> ClanWork.start(new Change(p));
            case CHINA_WHITE_TIGER_ROAR -> ClanWork.add(new Tiger(p));
            case CHINA_AZURE_DRAGON_DESCENT -> azure(p);
            default -> ClanWork.start(new Symbols(p));
        };
    }

    /** Cast again: the staff comes down now, the cloud is gone, he is himself again. Free. */
    static boolean recast(ServerPlayer p, JutsuType type) {
        switch (type) {
            case CHINA_QI_BURST_PALM -> {
                Staff staff = ClanWork.of(p, Staff.class);
                if (staff != null) staff.slam(p);
                return staff != null;
            }
            case CHINA_EIGHT_DIRECTION_STEP -> {
                return dismount(p, ClayMountEntity.CLOUD);
            }
            case CHINA_CLOUD_SERPENT_COIL -> {
                return ClanWork.stop(p.getUUID(), Change.class);
            }
            default -> {
                return false;
            }
        }
    }

    // ------------------------------------------------------------------ conjured mounts (the hut uses them too)

    static boolean mount(ServerPlayer p, String kind) {
        p.stopRiding();
        ClayMountEntity.mount(p.serverLevel(), kind, p);
        ClanWork.sound(p.serverLevel(), p.position(), kind.equals(ClayMountEntity.HUT) ? SoundEvents.CHICKEN_AMBIENT : SoundEvents.PHANTOM_FLAP, 1.6F, kind.equals(ClayMountEntity.HUT) ? 0.4F : 1.4F);
        return true;
    }

    static boolean dismount(ServerPlayer p, String kind) {
        if (!(p.getVehicle() instanceof ClayMountEntity mount) || !mount.kind().equals(kind)) return false;
        p.stopRiding();
        return true;
    }

    static void tickPlayer(ServerPlayer p) {
        if (p.tickCount % 20 != 0 || !(p.getVehicle() instanceof ClayMountEntity mount)) return;
        if ((mount.kind().equals(ClayMountEntity.CLOUD) || mount.kind().equals(ClayMountEntity.HUT) || mount.kind().equals(ClayMountEntity.BARQUE))
                && !ClanWork.pay(p, mount.kind().equals(ClayMountEntity.BARQUE) ? EgyptClanManager.BOAT_UPKEEP : CLOUD_UPKEEP)) p.stopRiding();
    }

    // ------------------------------------------------------------------ the staff

    /** Ruyi Jingu Bang: it grows from two to thirty blocks while he points it, then comes down on everyone under it. */
    static final class Staff extends ClanWork {
        private static final int GROW = 60;
        private final JutsuModelEntity staff;
        private int down = -1;

        private Staff(ServerPlayer p) {
            super(p);
            staff = show(JutsuModelEntity.on(level, JutsuModelEntity.STAFF, p, 2.0F, GROW + 20));
            sound(level, p.position(), SoundEvents.TRIDENT_RETURN, 1.0F, 0.7F);
        }

        float length() {
            return 2 + 28.0F * Math.min(age, GROW) / GROW;
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (down >= 0) return age - down < 8;
            staff.scale(length());
            if (age % 10 == 0) sound(level, p.position(), SoundEvents.PISTON_EXTEND, 0.8F, 0.6F + age / 100.0F);
            if (age >= GROW) slam(p);
            return true;
        }

        private void slam(ServerPlayer p) {
            if (down >= 0) return;
            down = age;
            float length = length(), wide = 0.5F + 0.03F * length;
            Vec3 eye = p.getEyePosition().add(0, -0.45D, 0), end = eye.add(p.getLookAngle().scale(length));
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, eye.lerp(end, 0.5D), length / 2 + 3)) {
                var body = foe.getBoundingBox().inflate(wide);
                if (!body.contains(eye) && body.clip(eye, end).isEmpty()) continue;
                strike(p, foe, 8 + 0.4F * length);
                shove(foe, p.getLookAngle().multiply(1, 0, 1).normalize().scale(0.3D + 0.03D * length).add(0, 0.3D, 0));
            }
            Vec3 at = onGround(level, HeritageClanJutsuManager.lookPosition(p, length));
            JutsuModelEntity.at(level, "nation_cn_slam", at, 0.3F + length / 25, 16);
            sound(level, at, SoundEvents.GENERIC_EXPLODE, 1.2F, 1.2F - length / 60);
            ClientboundClanVisualPacket.shake(level, at, 12 + length, 8, length / 20);
        }
    }

    // ------------------------------------------------------------------ hairs and changes

    /** He chews a tuft of hair and blows: five clones, through the mod's own shadow clones. */
    private static boolean hairs(ServerPlayer p) {
        if (!KageBunshinManager.cast(p, 5, 5)) return false;
        JutsuModelEntity.at(p.serverLevel(), "nation_cn_hair", p.position(), 0.8F, 20);
        return true;
    }

    /** Three of the seventy-two changes: the one he looks at, a stone while sneaking, a fly otherwise. */
    static final class Change extends ClanWork {
        private final boolean stone, fly, couldFly;

        private Change(ServerPlayer p) {
            super(p);
            LivingEntity like = p.isShiftKeyDown() ? null : HeritageClanJutsuManager.findDuelTarget(p, 16);
            stone = p.isShiftKeyDown();
            fly = !stone && like == null;
            couldFly = p.getAbilities().mayfly;
            JutsuModelEntity.at(level, "nation_cn_hair", p.position(), 0.5F, 20);
            if (like != null) PlayerDisguiseData.setEntity(p, like);
            else show(JutsuModelEntity.on(level, stone ? "nation_cn_stone" : "nation_cn_fly", p, stone ? 0.5F : 0.09F, 1205));
            if (stone) HeritageClanJutsuManager.setSpeedModifier(p, STONE_ID, "Seventy-two changes: stone", -1.0D);
            if (fly) {
                p.getAbilities().mayfly = true;
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
            }
            lost(p);
            sound(level, p.position(), SoundEvents.ILLUSIONER_CAST_SPELL, 1.0F, 1.3F);
        }

        boolean stone() {
            return stone;
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 10 == 0) lost(p);
            if (stone && age % 20 == 1) p.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 128, false, false, false));
            return age < 1200;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (stone && event.getEntity() == p) event.setAmount(event.getAmount() * 0.1F);
            else if (ownBlow(p, event)) finish();   // whoever strikes shows himself
        }

        @Override
        void end() {
            ServerPlayer p = player;
            if (!stone && !fly) PlayerDisguiseData.clear(p);
            if (stone) {
                HeritageClanJutsuManager.clearSpeedModifier(level, owner, STONE_ID);
                p.removeEffect(MobEffects.JUMP);
            }
            if (fly && !couldFly && !p.isCreative() && !p.isSpectator()) {
                p.getAbilities().flying = false;
                p.getAbilities().mayfly = false;
                p.onUpdateAbilities();
                DeidaraClanJutsuManager.landed(p);   // no fall out of the air as a man again
            }
            sound(level, p.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0F, 1.0F);
        }
    }

    // ------------------------------------------------------------------ the beasts of the four quarters

    private static final class Tiger extends ClanWork {
        private Tiger(ServerPlayer p) {
            super(p);
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            show(JutsuModelEntity.facing(level, "nation_cn_tiger", onGround(level, p.position().subtract(look.scale(2.5D))), look, 0.55F, 32));
            sound(level, p.position(), SoundEvents.RAVAGER_ROAR, 2.0F, 0.9F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age == 8) {
                Vec3 look = p.getLookAngle();
                JutsuModelEntity.flying(level, "nation_cn_roar", p.position().add(look.scale(1.5D)), look.scale(1.1D), 0.9F, 16);
                HeritageClanJutsuManager.coneDamage(p, 18, 0.58D, HeritageClanJutsuManager.scaledDamage(p, 20), 1.8D, MobEffects.WEAKNESS);
            }
            return age < 30;
        }
    }

    private static boolean azure(ServerPlayer p) {
        LivingEntity foe = HeritageClanJutsuManager.findTarget(p, 30);
        Vec3 way = foe == null ? p.getLookAngle() : foe.getEyePosition().subtract(p.getEyePosition());
        ClanProjectileEntity dragon = HeritageClanJutsuManager.spawnProjectile(p, way, "azure_dragon", 0.78D, HeritageClanJutsuManager.scaledDamage(p, 18), 0.75D, foe, false);
        JutsuModelEntity.on(p.serverLevel(), "nation_cn_azure", dragon, 0.32F, 200);
        ClanWork.sound(p.serverLevel(), p.position(), SoundEvents.ENDER_DRAGON_GROWL, 1.2F, 1.4F);
        return true;
    }

    /** Tortoise, tiger, bird and dragon stand behind him in turn, six seconds each; then all four strike at once. */
    private static final class Symbols extends ClanWork {
        private static final String[] KINDS = {"nation_cn_tortoise", "nation_cn_tiger", "nation_cn_bird", "nation_cn_azure"};
        private static final float[] SCALES = {0.6F, 0.6F, 0.5F, 0.3F};
        private JutsuModelEntity symbol;

        private Symbols(ServerPlayer p) {
            super(p);
        }

        private void call(ServerPlayer p, int stage) {
            if (symbol != null) symbol.discard();
            symbol = show(JutsuModelEntity.facing(level, KINDS[stage], behind(p, stage), HeritageClanJutsuManager.horizontalLook(p), SCALES[stage], 125));
            sound(level, p.position(), List.of(SoundEvents.SHIELD_BLOCK, SoundEvents.RAVAGER_ROAR, SoundEvents.BLAZE_SHOOT, SoundEvents.ENDER_DRAGON_GROWL).get(stage), 1.6F, 0.8F);
        }

        private static Vec3 behind(ServerPlayer p, int stage) {
            return p.position().subtract(HeritageClanJutsuManager.horizontalLook(p).scale(stage < 2 ? 3 : 1.5D)).add(0, stage == 2 ? 2 : stage == 3 ? 3.5D : 0, 0);
        }

        @Override
        boolean tick(ServerPlayer p) {
            int stage = (age - 1) / 120;
            if (stage >= 4) {
                finale(p);
                return false;
            }
            if ((age - 1) % 120 == 0) call(p, stage);
            put(symbol, behind(p, stage), HeritageClanJutsuManager.horizontalLook(p));
            if (stage == 0) HeritageClanJutsuManager.shield(p, 12, 0.6F, 0.0F);
            if (stage == 0 || age % 20 != 0) return true;
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, p.position(), 6 + 2 * stage)) {
                strike(p, foe, 4 + stage);
                if (stage == 1) shove(foe, foe.position().subtract(p.position()).normalize().scale(0.75D));
                else if (stage == 2) foe.setSecondsOnFire(3);
                else bolt(foe);
            }
            return true;
        }

        private void bolt(LivingEntity foe) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt == null) return;
            bolt.moveTo(foe.position());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }

        private void finale(ServerPlayer p) {
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, p.position(), 16)) {
                strike(p, foe, 32);
                shove(foe, foe.position().subtract(p.position()).normalize().scale(1.5D).add(0, 0.45D, 0));
            }
            for (int i = 0; i < 4; i++) {
                Vec3 way = around(Vec3.ZERO, 1, i * Math.PI / 2);
                JutsuModelEntity.flying(level, "nation_cn_roar", p.position().add(way.scale(2)), way.scale(0.9D), 1.0F, 16);
            }
            JutsuModelEntity.at(level, "nation_cn_slam", p.position(), 3.0F, 16);
            sound(level, p.position(), SoundEvents.GENERIC_EXPLODE, 3.0F, 0.6F);
            ClientboundClanVisualPacket.shake(level, p.position(), 40, 16, 2.0F);
            PlayerSkillData.drainChakra(p, PlayerSkillData.getChakra(p));
            HeritageClanJutsuManager.suppressRegen(p, 300);
        }
    }
}
