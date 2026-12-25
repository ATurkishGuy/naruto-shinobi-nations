package org.narutoshinobinations.mod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The English clan at King Arthur's court (24 Dec 2026): Excalibur and its oath, the Green Knight who gives every blow back,
 * the Round Table where each friend strengthens all. The white hart, the mist, the longbow and the arrowfall (Morgan le Fay
 * now) stay in {@link HeritageClanJutsuManager}. Models: assets-source/nations.
 */
final class EnglishClanManager {
    private EnglishClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return ClanWork.start(switch (type) {
            case ENGLISH_GREYWIND_MIST_NEEDLES -> new Excalibur(p);
            case ENGLISH_OAKGUARD_COUNTER -> new GreenKnight(p);
            default -> new RoundTable(p);
        });
    }

    /** Half a minute beside him: each honest blow makes it stronger. One blow into a back and it is a sword in a stone again. */
    static final class Excalibur extends ClanWork {
        private final JutsuModelEntity sword;
        private int honour;

        private Excalibur(ServerPlayer p) {
            super(p);
            sword = show(JutsuModelEntity.facing(level, "nation_en_excalibur", side(p), HeritageClanJutsuManager.horizontalLook(p), 0.17F, 605));
            sound(level, p.position(), SoundEvents.TRIDENT_RETURN, 1.4F, 1.2F);
        }

        private Vec3 side(ServerPlayer p) {
            return p.position().add(HeritageClanJutsuManager.horizontalLook(p).yRot(-1.9F).scale(0.95D)).add(0, 0.55D + 0.08D * Math.sin(age * 0.12D), 0);
        }

        int honour() {
            return honour;
        }

        @Override
        boolean tick(ServerPlayer p) {
            put(sword, side(p), HeritageClanJutsuManager.horizontalLook(p));
            return age < 600;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (!ownBlow(p, event)) return;
            LivingEntity foe = event.getEntity();
            Vec3 from = p.position().subtract(foe.position()).multiply(1, 0, 1).normalize();
            if (from.dot(HeritageClanJutsuManager.horizontalLook(foe)) < -0.5D) {
                JutsuModelEntity.facing(level, "nation_en_excalibur_stone", onGround(level, p.position().add(HeritageClanJutsuManager.horizontalLook(p).scale(1.2D))), HeritageClanJutsuManager.horizontalLook(p), 0.25F, 60);
                sound(level, p.position(), SoundEvents.ANVIL_LAND, 1.0F, 0.5F);
                tell(p, "english.oath_broken", ChatFormatting.RED);
                finish();
                return;
            }
            event.setAmount(event.getAmount() + HeritageClanJutsuManager.scaledDamage(p, 5 + 2 * honour));
            honour = Math.min(5, honour + 1);
            sound(level, foe.position(), SoundEvents.TRIDENT_HIT, 0.8F, 1.3F);
        }
    }

    /** The Green Knight's game: half of the next heavy blow is his to bear, and three seconds later he gives the whole of it back twice over. */
    static final class GreenKnight extends ClanWork {
        private JutsuModelEntity knight;
        private float blow;
        private LivingEntity debtor;
        private int due = -1;

        private GreenKnight(ServerPlayer p) {
            super(p);
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            knight = show(JutsuModelEntity.facing(level, "nation_en_green_knight", onGround(level, p.position().add(look.yRot(1.4F).scale(1.6D))), look, 0.32F, 405));
            sound(level, p.position(), SoundEvents.ARMOR_EQUIP_NETHERITE, 1.6F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (due < 0) {
                Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
                put(knight, onGround(level, p.position().add(look.yRot(1.4F).scale(1.6D))), look);
                return age < 400;
            }
            if (!debtor.isAlive() || debtor.level() != level) return false;
            if (age == due - 12) {   // he stands before the one who struck
                knight.discard();
                Vec3 away = p.position().subtract(debtor.position()).multiply(1, 0, 1);
                away = away.lengthSqr() < 0.01D ? new Vec3(1, 0, 0) : away.normalize();
                knight = show(JutsuModelEntity.facing(level, "nation_en_green_knight", onGround(level, debtor.position().add(away.scale(1.6D + debtor.getBbWidth() / 2))), away.reverse(), 0.36F, 40));
                sound(level, debtor.position(), SoundEvents.BELL_BLOCK, 1.6F, 0.6F);
            }
            if (age == due) {
                debtor.invulnerableTime = 0;
                NinjutsuPower.plain(() -> debtor.hurt(p.damageSources().playerAttack(p), Math.max(2 * blow, 10)));
                shove(debtor, debtor.position().subtract(knight.position()).multiply(1, 0, 1).normalize().scale(0.9D).add(0, 0.3D, 0));
                sound(level, debtor.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.6F, 0.5F);
                tell(p, "english.knight_paid", ChatFormatting.GREEN, debtor.getDisplayName());
            }
            return age < due + 14;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (due >= 0 || event.getEntity() != p || event.getAmount() < 3 || !(event.getSource().getEntity() instanceof LivingEntity by) || by == p) return;
            blow = event.getAmount();
            debtor = by;
            due = age + 60;
            event.setAmount(blow * 0.5F);
            sound(level, p.position(), SoundEvents.SHIELD_BLOCK, 1.2F, 0.7F);
            tell(p, "english.knight_owes", ChatFormatting.GREEN, by.getDisplayName());
        }
    }

    /** Thirty seconds of the Round Table: every friend at it, up to twelve, makes all of them hit harder and suffer less. */
    static final class RoundTable extends ClanWork {
        private static final double REACH = 9;
        private final Vec3 at;
        private int seats = 1;

        private RoundTable(ServerPlayer p) {
            super(p);
            at = onGround(level, p.position());
            show(JutsuModelEntity.at(level, "nation_en_round_table", at.add(0, 0.03D, 0), 1.0F, 605));
            sound(level, at, SoundEvents.BELL_RESONATE, 1.6F, 1.0F);
        }

        int seats() {
            return seats;
        }

        private boolean seated(ServerPlayer p, Entity e) {
            return e instanceof LivingEntity living && living.isAlive() && e.level() == level && e.position().distanceToSqr(at) <= REACH * REACH && HeritageClanJutsuManager.isAlly(p, living);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 10 == 1) seats = Math.max(1, Math.min(12, company(p).size()));
            if (age % 40 == 0) for (LivingEntity friend : company(p)) friend.heal(1 + 0.004F * seats * friend.getMaxHealth());
            return age < 600;
        }

        private List<LivingEntity> company(ServerPlayer p) {
            return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(REACH), e -> seated(p, e));
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
            if (seated(p, event.getEntity())) event.setAmount(event.getAmount() * (1 - 0.04F * seats));
            else if (seated(p, event.getSource().getEntity())) event.setAmount(event.getAmount() * (1 + 0.06F * seats));
        }
    }
}
