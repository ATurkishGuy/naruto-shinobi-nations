package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The Finnish clan after the Kalevala (25 Dec 2026). Its own rule: magic is sung. Every jutsu is one syllable; three of them within
 * fifteen seconds and in the right order sing a fourth spell on top. The kantele, singing a rival into a swamp, the sauna and its
 * sisu, the Sampo, the fire fox and Väinämöinen. Models: assets-source/nations/nat_iq_fi_gh.py.
 */
final class FinnishClanManager {
    private static final int BREATH = 300;
    private static final Map<UUID, Song> SONGS = new HashMap<>();

    private record Song(String notes, long at) {
    }

    /** The songs, by the syllables that make them: K kantele, S swamp, L löyly (sauna), M Sampo, F fox. */
    enum Spell {
        LULLABY("KSK"), BIRTH("SKL"), IRON("KMS"), FIRE("FKS"), FROST("LSK");

        final String notes;

        Spell(String notes) {
            this.notes = notes;
        }
    }

    private FinnishClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        ClanWork.start(switch (type) {
            case FINLAND_KANTELE -> new Kantele(p);
            case FINLAND_SWAMP_SONG -> new Swamp(p, ClanWork.onGround(p.serverLevel(), HeritageClanJutsuManager.lookPosition(p, 20)), 1);
            case FINLAND_SAUNA -> new Sauna(p);
            case FINLAND_SAMPO -> new Sampo(p);
            case FINLAND_FIRE_FOX -> new Fox(p);
            default -> new Singer(p);
        });
        char note = switch (type) {
            case FINLAND_KANTELE -> 'K';
            case FINLAND_SWAMP_SONG -> 'S';
            case FINLAND_SAUNA -> 'L';
            case FINLAND_SAMPO -> 'M';
            case FINLAND_FIRE_FOX -> 'F';
            default -> 0;
        };
        if (note != 0) sung(p, note);
        return true;
    }

    // ------------------------------------------------------------------ the song

    /** What he has sung with one more note; only the last three count, and a long silence forgets them. */
    static String next(String before, char note) {
        String all = before + note;
        return all.length() > 3 ? all.substring(all.length() - 3) : all;
    }

    static Spell spell(String notes) {
        for (Spell spell : Spell.values()) if (spell.notes.equals(notes)) return spell;
        return null;
    }

    private static void sung(ServerPlayer p, char note) {
        long now = p.level().getGameTime();
        Song before = SONGS.get(p.getUUID());
        boolean fresh = before != null && now >= before.at && now - before.at <= BREATH;
        String notes = next(fresh ? before.notes : "", note);
        Spell spell = spell(notes);
        if (spell == null) {
            SONGS.put(p.getUUID(), new Song(notes, now));
            ClanWork.tell(p, "finland.song", ChatFormatting.AQUA, syllables(notes));
            return;
        }
        SONGS.remove(p.getUUID());
        sing(p, spell, 1);
    }

    private static String syllables(String notes) {
        return notes.chars().mapToObj(c -> switch (c) {
            case 'K' -> "soi";
            case 'S' -> "suo";
            case 'L' -> "löy";
            case 'M' -> "sam";
            default -> "tuli";
        }).collect(Collectors.joining(" - "));
    }

    private static void sing(ServerPlayer p, Spell spell, float power) {
        ServerLevel level = p.serverLevel();
        ClanWork.tell(p, "finland.spell_" + spell.name().toLowerCase(java.util.Locale.ROOT), ChatFormatting.LIGHT_PURPLE);
        ClanWork.sound(level, p.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 2.0F, 0.7F);
        JutsuModelEntity.at(level, "nation_fi_note", p.position(), 1.0F, 16);
        List<LivingEntity> near = HeritageClanJutsuManager.enemies(p, p.position(), 14);
        switch (spell) {
            case LULLABY -> near.forEach(foe -> ClanWork.add(new Asleep(p, foe, (int) (80 * power))));
            case BIRTH -> {
                for (LivingEntity friend : friends(p, p.position(), 12)) friend.heal(friend.getMaxHealth() * 0.25F * power);
            }
            case IRON -> {
                for (LivingEntity friend : friends(p, p.position(), 12)) friend.addEffect(HeritageClanJutsuManager.hidden(MobEffects.DAMAGE_RESISTANCE, (int) (200 * power), 1));
            }
            case FIRE -> near.forEach(foe -> {
                ClanWork.strike(p, foe, 40 * power);
                foe.setSecondsOnFire(6);
            });
            case FROST -> near.forEach(foe -> {
                ClanWork.strike(p, foe, 20 * power);
                foe.setTicksFrozen(foe.getTicksRequiredToFreeze() + 200);
                foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
            });
        }
    }

    private static List<LivingEntity> friends(ServerPlayer p, Vec3 at, double radius) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> e.isAlive() && HeritageClanJutsuManager.isAlly(p, e));
    }

    /** Sung to sleep: it stands still until the song ends or someone hits it. */
    private static final class Asleep extends ClanWork {
        private final LivingEntity foe;
        private final Vec3 at;
        private final int long_;

        private Asleep(ServerPlayer p, LivingEntity foe, int long_) {
            super(p);
            this.foe = foe;
            this.long_ = long_;
            at = foe.position();
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!foe.isAlive() || foe.level() != level) return false;
            EgyptClanManager.hold(foe, at);
            if (foe instanceof Mob mob) mob.setTarget(null);
            if (age % 20 == 1) foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.BLINDNESS, 40, 0));
            return age < long_;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (event.getEntity() == foe && age > 1) finish();
        }
    }

    // ------------------------------------------------------------------ the syllables

    /** Four waves of sound from the pike's jaw. */
    private static final class Kantele extends ClanWork {
        private Kantele(ServerPlayer p) {
            super(p);
            show(JutsuModelEntity.on(level, "nation_fi_kantele", p, 0.3F, 50));
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 10 == 5) {
                Vec3 look = p.getLookAngle();
                sound(level, p.position(), SoundEvents.NOTE_BLOCK_HARP.value(), 2.0F, 0.6F + 0.15F * age / 10);
                JutsuModelEntity.flying(level, "nation_fi_note", p.position().add(look.scale(1.5D)), look.scale(0.9D), 0.5F, 16);
                HeritageClanJutsuManager.coneDamage(p, 15, 0.7D, HeritageClanJutsuManager.scaledDamage(p, 7), 0.4D, MobEffects.MOVEMENT_SLOWDOWN);
            }
            return age < 45;
        }
    }

    /** As he sang Joukahainen into the mire: whoever stands in it goes under and cannot climb out. */
    private static final class Swamp extends ClanWork {
        private final Vec3 at;
        private final float power;

        private Swamp(ServerPlayer p, Vec3 at, float power) {
            super(p);
            this.at = at;
            this.power = power;
            show(JutsuModelEntity.at(level, "nation_fi_swamp", at.add(0, 0.02D, 0), 1.2F * power, 165));
            sound(level, at, SoundEvents.MUD_PLACE, 2.0F, 0.5F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 4.0D * power)) {
                Vec3 in = at.subtract(foe.position()).multiply(1, 0, 1);
                foe.setDeltaMovement(in.x * 0.06D, Math.min(0, foe.getDeltaMovement().y), in.z * 0.06D);
                foe.hurtMarked = true;
                if (age % 20 != 0) continue;
                strike(p, foe, 7 * power);
                foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.MOVEMENT_SLOWDOWN, 30, 5));
                sound(level, foe.position(), SoundEvents.MUD_STEP, 1.4F, 0.5F);
            }
            return age < 160;
        }
    }

    /** Fifteen seconds of steam for him and his own; whoever sat five of them through walks out with sisu. */
    private static final class Sauna extends ClanWork {
        private final Vec3 at;
        private final Map<UUID, Integer> sat = new HashMap<>();

        private Sauna(ServerPlayer p) {
            super(p);
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            at = onGround(level, p.position().add(look.scale(3)));
            show(JutsuModelEntity.facing(level, "nation_fi_sauna", at, look.reverse(), 0.5F, 305));
            sound(level, at, SoundEvents.FIRE_EXTINGUISH, 1.6F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 != 0) return true;
            if (age % 60 == 0) sound(level, at, SoundEvents.FIRE_EXTINGUISH, 1.2F, 0.6F);
            for (LivingEntity friend : friends(p, at, 6)) {
                friend.heal(friend.getMaxHealth() * 0.04F);
                friend.setTicksFrozen(0);
                friend.getActiveEffects().stream().map(effect -> effect.getEffect()).filter(effect -> effect.getCategory() == MobEffectCategory.HARMFUL).toList().forEach(friend::removeEffect);
                if (friend instanceof ServerPlayer guest && sat.merge(guest.getUUID(), 1, Integer::sum) == 5) start(new Sisu(guest));
            }
            return age < 300;
        }
    }

    /** A minute of sisu: the blow that should have killed does not, once. */
    private static final class Sisu extends ClanWork {
        private Sisu(ServerPlayer p) {
            super(p);
            tell(p, "finland.sisu", ChatFormatting.AQUA);
        }

        @Override
        boolean tick(ServerPlayer p) {
            return age < 1200;
        }

        @Override
        void died(ServerPlayer p, LivingDeathEvent event) {
            if (event.getEntity() != p) return;
            event.setCanceled(true);
            p.setHealth(Math.max(1, p.getMaxHealth() * 0.2F));
            p.invulnerableTime = 40;
            sound(level, p.position(), SoundEvents.TOTEM_USE, 1.0F, 0.7F);
            tell(p, "finland.sisu_held", ChatFormatting.AQUA);
            finish();
        }
    }

    /** The mill of plenty: half a minute of bread, iron and gold in turn, and his own hit harder beside it. */
    private static final class Sampo extends ClanWork {
        private final Vec3 at;

        private Sampo(ServerPlayer p) {
            super(p);
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            at = onGround(level, p.position().add(look.scale(3)));
            show(JutsuModelEntity.facing(level, "nation_fi_sampo", at, look.reverse(), 0.45F, 605));
            sound(level, at, SoundEvents.ANVIL_USE, 1.4F, 0.6F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age % 20 == 0) sound(level, at, SoundEvents.GRINDSTONE_USE, 0.6F, 0.7F);
            if (age % 60 == 0) {
                int turn = age / 60 % 3;
                ItemStack ground = turn == 1 ? new ItemStack(Items.BREAD) : turn == 2 ? new ItemStack(Items.IRON_NUGGET, 3) : new ItemStack(Items.GOLD_NUGGET, 3);
                Vec3 spout = around(at, 1.4D, turn * 2.094D);
                level.addFreshEntity(new ItemEntity(level, spout.x, spout.y + 0.8D, spout.z, ground));
            }
            return age < 600;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (event.getSource().getEntity() instanceof LivingEntity by && by != event.getEntity() && by.position().distanceToSqr(at) < 100 && HeritageClanJutsuManager.isAlly(p, by)) event.setAmount(event.getAmount() * 1.2F);
        }
    }

    /** The fire fox runs rings round him for ten seconds, her tail alight with the northern lights. */
    private static final class Fox extends ClanWork {
        private static final int LAP = 40;
        private final JutsuModelEntity fox;
        private final Set<UUID> swept = new HashSet<>();

        private Fox(ServerPlayer p) {
            super(p);
            fox = show(JutsuModelEntity.facing(level, "nation_fi_firefox", onGround(level, around(p.position(), 7, 0)), new Vec3(0, 0, 1), 0.38F, 205));
            sound(level, p.position(), SoundEvents.FOX_SCREECH, 2.0F, 0.8F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            double turn = age * 2 * Math.PI / LAP;
            Vec3 at = onGround(level, around(p.position(), 7, turn));
            put(fox, at, new Vec3(-Math.sin(turn), 0, Math.cos(turn)));
            if (age % LAP == 0) swept.clear();
            if (age % 20 == 0) sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.6F);
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 3.5D)) if (swept.add(foe.getUUID())) {
                strike(p, foe, 24);
                foe.setTicksFrozen(foe.getTicksRequiredToFreeze() + 100);
                foe.addEffect(HeritageClanJutsuManager.hidden(MobEffects.GLOWING, 100, 0));
                shove(foe, foe.position().subtract(p.position()).normalize().scale(0.6D).add(0, 0.2D, 0));
            }
            return age < 5 * LAP;
        }
    }

    /** Old Väinämöinen sits down behind him and sings every song there is, one after another, half as strong again. */
    private static final class Singer extends ClanWork {
        private final JutsuModelEntity man;

        private Singer(ServerPlayer p) {
            super(p);
            man = show(JutsuModelEntity.facing(level, "nation_fi_singer", behind(p), HeritageClanJutsuManager.horizontalLook(p), 0.7F, 265));
            tell(p, "finland.anthem", ChatFormatting.BLUE);
        }

        private Vec3 behind(ServerPlayer p) {
            return onGround(level, p.position().subtract(HeritageClanJutsuManager.horizontalLook(p).scale(3.2D)));
        }

        @Override
        boolean tick(ServerPlayer p) {
            put(man, behind(p), HeritageClanJutsuManager.horizontalLook(p));
            if (age % 10 == 0) sound(level, man.position(), SoundEvents.NOTE_BLOCK_HARP.value(), 1.6F, 0.6F + 0.1F * (age / 10 * 3 % 8));
            Spell[] all = {Spell.BIRTH, Spell.IRON, Spell.FROST, Spell.FIRE, Spell.LULLABY};
            if (age % 40 == 39 && age / 40 < all.length) sing(p, all[age / 40], 1.5F);
            if (age < 240) return true;
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, p.position(), 20)) strike(p, foe, 75);
            start(new Swamp(p, onGround(level, p.position()), 2));
            sound(level, p.position(), SoundEvents.BELL_RESONATE, 3.0F, 0.6F);
            ClientboundClanVisualPacket.shake(level, p.position(), 40, 18, 1.4F);
            return false;
        }
    }
}
