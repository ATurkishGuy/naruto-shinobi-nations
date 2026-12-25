package org.narutoshinobinations.mod;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The Greek clan (25 Dec 2026). Its own rule: the twelve labours of Heracles. They are read from the game's own statistics; each one
 * done gives a heart's half for good and makes every jutsu of the clan 4% stronger. The wings of Icarus, Medusa's look, the three
 * hundred, the horse of Troy, the labyrinth and Zeus. Models: assets-source/nations/nat_gr_kr.py.
 */
final class GreekClanManager {
    private static final UUID STRENGTH = UUID.fromString("7b0f7f0a-31f4-4a63-9b0c-6b1a4b7a12c1");

    private GreekClanManager() {
    }

    static boolean cast(ServerPlayer p, JutsuType type) {
        return switch (type) {
            case GREECE_TWELVE_LABOURS -> ClanWork.start(new LionSkin(p));
            case GREECE_ICARUS_WINGS -> ClanWork.start(new Wings(p));
            case GREECE_MEDUSA_GAZE -> ClanWork.start(new Medusa(p));
            case GREECE_THREE_HUNDRED -> ClanWork.start(new Phalanx(p));
            case GREECE_TROJAN_HORSE -> ClanWork.start(new Horse(p));
            case GREECE_LABYRINTH -> ClanWork.start(new Labyrinth(p));
            default -> ClanWork.start(new Zeus(p));
        };
    }

    /** Cast again: he folds the wings and lands safely. Free. */
    static boolean recast(ServerPlayer p, JutsuType type) {
        return type == JutsuType.GREECE_ICARUS_WINGS && ClanWork.stop(p.getUUID(), Wings.class);
    }

    // ------------------------------------------------------------------ the twelve labours

    /** What the world already counts, and how much of it makes a labour. */
    enum Labour {
        LION(Stats.ENTITY_KILLED.get(EntityType.RAVAGER), 1),
        HYDRA(Stats.ENTITY_KILLED.get(EntityType.CAVE_SPIDER), 9),
        HIND(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM), 500_000),
        BOAR(Stats.ENTITY_KILLED.get(EntityType.HOGLIN), 5),
        STABLES(Stats.ITEM_USED.get(Items.WATER_BUCKET), 12),
        BIRDS(Stats.ENTITY_KILLED.get(EntityType.PHANTOM), 6),
        BULL(Stats.ENTITY_KILLED.get(EntityType.PIGLIN_BRUTE), 1),
        MARES(Stats.CUSTOM.get(Stats.HORSE_ONE_CM), 200_000),
        BELT(Stats.ENTITY_KILLED.get(EntityType.VINDICATOR), 5),
        CATTLE(Stats.CUSTOM.get(Stats.ANIMALS_BRED), 20),
        APPLES(Stats.ITEM_USED.get(Items.GOLDEN_APPLE), 3),
        CERBERUS(Stats.ENTITY_KILLED.get(EntityType.WITHER), 1);

        final Stat<?> stat;
        final int need;

        Labour(Stat<?> stat, int need) {
            this.stat = stat;
            this.need = need;
        }

        boolean done(ServerPlayer p) {
            return p.getStats().getValue(stat) >= need;
        }
    }

    static int done(ServerPlayer p) {
        int done = 0;
        for (Labour labour : Labour.values()) if (labour.done(p)) done++;
        return done;
    }

    /** Every five seconds: one health for each labour done, kept exactly in step with them and with the clan. */
    static void tickPlayer(ServerPlayer p) {
        if (p.tickCount % 100 != 7) return;
        var health = p.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        int done = PlayerShinobiData.hasClan(p, ShinobiClan.GREECE) ? done(p) : 0;
        AttributeModifier now = health.getModifier(STRENGTH);
        int had = now == null ? 0 : (int) now.getAmount();
        if (had == done) return;
        health.removeModifier(STRENGTH);
        if (done > 0) health.addTransientModifier(new AttributeModifier(STRENGTH, "Labours of Heracles", done, AttributeModifier.Operation.ADDITION));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        if (now != null && done > had) ClanWork.tell(p, "greece.labour_done", ChatFormatting.GOLD, done);
    }

    private static void hit(ServerPlayer p, LivingEntity foe, float damage) {
        ClanWork.strike(p, foe, damage * (1 + 0.04F * done(p)));
    }

    /** He puts on the lion's skin and reads how far he has come. */
    private static final class LionSkin extends ClanWork {
        private final int done;

        private LionSkin(ServerPlayer p) {
            super(p);
            done = done(p);
            show(JutsuModelEntity.on(level, "nation_gr_lionskin", p, 0.33F, 605));
            sound(level, p.position(), SoundEvents.RAVAGER_ROAR, 1.2F, 1.2F);
            p.sendSystemMessage(ModText.text("message.greece.labours", done).withStyle(ChatFormatting.GOLD));
            for (Labour labour : Labour.values()) {
                int scale = labour.need >= 100_000 ? 100 : 1;   // distances: metres, not centimetres
                Component name = ModText.text("message.greece.labour_" + labour.name().toLowerCase(java.util.Locale.ROOT));
                p.sendSystemMessage(ModText.text("message.greece.labour_line", name, Math.min(labour.need, p.getStats().getValue(labour.stat)) / scale, labour.need / scale)
                        .withStyle(labour.done(p) ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            }
        }

        @Override
        boolean tick(ServerPlayer p) {
            return age < 600;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (event.getEntity() == p) event.setAmount(event.getAmount() * 0.8F);
            else if (ownBlow(p, event)) event.setAmount(event.getAmount() * (1.2F + 0.05F * done));
        }
    }

    // ------------------------------------------------------------------ Icarus

    /** Wings of wax: free flight, but high in the open sun they melt, and then nothing breaks the fall. */
    static final class Wings extends ClanWork {
        private static final int HIGH = 24, MELT = 120;
        private final boolean couldFly;
        private int heat;

        private Wings(ServerPlayer p) {
            super(p);
            couldFly = p.getAbilities().mayfly;
            show(JutsuModelEntity.on(level, "nation_gr_wings", p, 0.33F, 1205));
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            sound(level, p.position(), SoundEvents.PHANTOM_FLAP, 1.6F, 1.0F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            boolean sun = level.isDay() && !level.isRaining() && level.canSeeSky(p.blockPosition())
                    && p.getY() - level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()) > HIGH;
            heat = Math.max(0, heat + (sun ? 1 : -2));
            if (heat > 0 && heat % 20 == 0 && sun) {
                tell(p, "greece.melting", ChatFormatting.RED, 100 * heat / MELT);
                sound(level, p.position(), SoundEvents.CANDLE_EXTINGUISH, 1.0F, 0.6F);
            }
            if (age % 20 == 0 && p.getAbilities().flying) sound(level, p.position(), SoundEvents.PHANTOM_FLAP, 0.8F, 1.1F);
            return heat < MELT && age < 1200;
        }

        @Override
        void end() {
            if (couldFly || player.isCreative() || player.isSpectator()) return;
            player.getAbilities().flying = false;
            player.getAbilities().mayfly = false;
            player.onUpdateAbilities();
            if (heat >= MELT) tell(player, "greece.icarus", ChatFormatting.RED);
            else DeidaraClanJutsuManager.landed(player);
        }
    }

    // ------------------------------------------------------------------ Medusa

    /** He holds up the head for six seconds: whoever looks his way within sixteen blocks turns to stone. Look away and live. */
    private static final class Medusa extends ClanWork {
        private final Set<UUID> turned = new HashSet<>();

        private Medusa(ServerPlayer p) {
            super(p);
            show(JutsuModelEntity.on(level, "nation_gr_medusa", p, 0.22F, 125));
            sound(level, p.position(), SoundEvents.SPIDER_AMBIENT, 2.0F, 0.5F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age < 8 || age % 4 != 0) return age < 120;
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, p.position(), 16)) {
                Vec3 to = p.getEyePosition().subtract(foe.getEyePosition()).normalize();
                if (foe.getLookAngle().dot(to) < 0.75D || !foe.hasLineOfSight(p) || !turned.add(foe.getUUID())) continue;
                add(new Stone(p, foe));
            }
            return age < 120;
        }
    }

    /** Five seconds a statue: it cannot move and breaks more easily. */
    private static final class Stone extends ClanWork {
        private final LivingEntity foe;
        private final Vec3 at;

        private Stone(ServerPlayer p, LivingEntity foe) {
            super(p);
            this.foe = foe;
            at = foe.position();
            show(JutsuModelEntity.at(level, "nation_gr_stone", at, Math.max(foe.getBbHeight() / 5.4F, foe.getBbWidth() / 2.0F), 105));
            sound(level, at, SoundEvents.DEEPSLATE_BREAK, 1.6F, 0.6F);
            hit(p, foe, 10);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (!foe.isAlive() || foe.level() != level) return false;
            EgyptClanManager.hold(foe, at);
            return age < 100;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            if (event.getEntity() == foe) event.setAmount(event.getAmount() * 1.4F);
        }
    }

    // ------------------------------------------------------------------ the three hundred

    /** A wall of shields and spears that marches where he looks for fifteen seconds. */
    private static final class Phalanx extends ClanWork {
        private static final int MEN = 7;
        private final JutsuModelEntity[] men = new JutsuModelEntity[MEN];

        private Phalanx(ServerPlayer p) {
            super(p);
            for (int i = 0; i < MEN; i++) men[i] = show(JutsuModelEntity.facing(level, "nation_gr_hoplite", post(p, i), HeritageClanJutsuManager.horizontalLook(p), 0.33F, 305));
            sound(level, p.position(), SoundEvents.RAID_HORN.value(), 6.0F, 1.2F);
            tell(p, "greece.three_hundred", ChatFormatting.RED);
        }

        private Vec3 post(ServerPlayer p, int i) {
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p).yRot((i - (MEN - 1) / 2.0F) * 0.42F);
            return onGround(level, p.position().add(look.scale(2.8D)));
        }

        @Override
        boolean tick(ServerPlayer p) {
            Vec3 look = HeritageClanJutsuManager.horizontalLook(p);
            for (int i = 0; i < MEN; i++) put(men[i], post(p, i), look.yRot((i - (MEN - 1) / 2.0F) * 0.42F));
            if (age % 20 != 10) return age < 300;
            boolean any = false;
            for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, p.position(), 8)) {
                Vec3 to = foe.position().subtract(p.position()).multiply(1, 0, 1);
                if (to.length() > 8 || to.normalize().dot(look) < 0.2D) continue;
                hit(p, foe, 14);
                shove(foe, to.normalize().scale(0.6D).add(0, 0.12D, 0));
                any = true;
            }
            sound(level, p.position().add(look.scale(3)), any ? SoundEvents.TRIDENT_HIT : SoundEvents.ARMOR_EQUIP_IRON, 1.2F, 0.7F);
            return true;
        }

        @Override
        void struck(ServerPlayer p, LivingHurtEvent event) {
            Vec3 from = event.getSource().getSourcePosition();
            if (event.getEntity() != p || from == null) return;
            if (from.subtract(p.position()).multiply(1, 0, 1).normalize().dot(HeritageClanJutsuManager.horizontalLook(p)) < 0.2D) return;
            event.setAmount(event.getAmount() * 0.3F);
            sound(level, p.position(), SoundEvents.SHIELD_BLOCK, 1.2F, 0.7F);
        }
    }

    // ------------------------------------------------------------------ the horse

    /** A gift: it rolls to where he looks, his enemies come to stare at it, and at night's end the belly opens. */
    private static final class Horse extends ClanWork {
        private static final int ROLL = 40, OPEN = 98;
        private final Vec3 from, at;
        private final JutsuModelEntity horse;

        private Horse(ServerPlayer p) {
            super(p);
            from = p.position();
            at = onGround(level, HeritageClanJutsuManager.lookPosition(p, 20));
            Vec3 way = at.subtract(from).multiply(1, 0, 1);
            horse = show(JutsuModelEntity.facing(level, "nation_gr_trojan", from, way.lengthSqr() < 0.01D ? HeritageClanJutsuManager.horizontalLook(p) : way, 0.55F, 145));
            sound(level, from, SoundEvents.WOOD_PLACE, 2.0F, 0.5F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age <= ROLL) put(horse, onGround(level, from.lerp(at, age / (double) ROLL)), Vec3.ZERO);
            if (age < OPEN && age % 10 == 0) for (LivingEntity foe : HeritageClanJutsuManager.enemies(p, at, 20)) if (foe instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().moveTo(at.x, at.y, at.z, 1.2D);
            }
            if (age == OPEN) {
                sound(level, at, SoundEvents.CHEST_OPEN, 2.0F, 0.5F);
                sound(level, at, SoundEvents.RAID_HORN.value(), 6.0F, 1.4F);
                List<LivingEntity> near = HeritageClanJutsuManager.enemies(p, at, 12).stream().sorted(Comparator.comparingDouble(foe -> foe.distanceToSqr(at))).toList();
                for (int i = 0; i < near.size(); i++) {
                    LivingEntity foe = near.get(i);
                    Vec3 to = foe.position().subtract(at).multiply(1, 0, 1);
                    Vec3 way = to.lengthSqr() < 0.01D ? new Vec3(1, 0, 0) : to.normalize();
                    if (i < 8) show(JutsuModelEntity.facing(level, "nation_gr_hoplite", onGround(level, foe.position().subtract(way.scale(1.6D))), way, 0.33F, 40));
                    hit(p, foe, 55);
                    shove(foe, way.scale(0.5D).add(0, 0.25D, 0));
                }
            }
            return age < 140;
        }
    }

    // ------------------------------------------------------------------ the labyrinth

    /** Walls of Knossos for twelve seconds: whoever was inside stays inside, and the Minotaur hunts them one after another. */
    private static final class Labyrinth extends ClanWork {
        private static final float SIZE = 1.6F;
        private static final double INNER = 9;
        private final Vec3 at;
        private final JutsuModelEntity bull;
        private final Set<LivingEntity> inside = new HashSet<>();
        private int blow;

        private Labyrinth(ServerPlayer p) {
            super(p);
            at = onGround(level, HeritageClanJutsuManager.lookPosition(p, 24));
            show(JutsuModelEntity.facing(level, "nation_gr_labyrinth", at, HeritageClanJutsuManager.horizontalLook(p), SIZE, 245));
            bull = show(JutsuModelEntity.facing(level, "nation_gr_minotaur", at, p.position().subtract(at).multiply(1, 0, 1), 0.55F, 245));
            sound(level, at, SoundEvents.DEEPSLATE_TILES_PLACE, 3.0F, 0.4F);
            ClientboundClanVisualPacket.shake(level, at, 30, 20, 1.0F);
        }

        @Override
        boolean tick(ServerPlayer p) {
            if (age == 6) inside.addAll(HeritageClanJutsuManager.enemies(p, at, INNER));
            inside.removeIf(foe -> !foe.isAlive() || foe.level() != level);
            for (LivingEntity foe : inside) {
                Vec3 off = foe.position().subtract(at).multiply(1, 0, 1);
                if (off.length() > INNER) foe.teleportTo(at.x + off.normalize().x * (INNER - 0.5D), foe.getY(), at.z + off.normalize().z * (INNER - 0.5D));
            }
            if (age < 25) return true;
            LivingEntity prey = inside.stream().min(Comparator.comparingDouble(bull::distanceToSqr)).orElse(null);
            if (prey == null) return age < 60;
            Vec3 to = prey.position().subtract(bull.position()).multiply(1, 0, 1);
            double reach = 1.8D + prey.getBbWidth() / 2;
            if (to.length() > reach) put(bull, onGround(level, bull.position().add(to.normalize().scale(Math.min(0.5D, to.length() - reach)))), to);
            if (++blow % 20 == 11 && to.length() < reach + 0.6D) {   // the axe comes down at .55 s of the model's one-second swing
                hit(p, prey, 28);
                shove(prey, to.lengthSqr() < 0.01D ? new Vec3(0, 0.4D, 0) : to.normalize().scale(0.8D).add(0, 0.3D, 0));
                sound(level, prey.position(), SoundEvents.RAVAGER_ATTACK, 1.6F, 0.7F);
                ClientboundClanVisualPacket.shake(level, prey.position(), 12, 5, 0.5F);
            }
            return age < 240;
        }
    }

    // ------------------------------------------------------------------ Zeus

    /** Zeus rides his cloud behind him for eight seconds and throws a bolt a second; the last one falls on everyone. */
    private static final class Zeus extends ClanWork {
        private final JutsuModelEntity god;
        private final Map<UUID, Integer> bolts = new HashMap<>();

        private Zeus(ServerPlayer p) {
            super(p);
            god = show(JutsuModelEntity.facing(level, "nation_gr_zeus", above(p), HeritageClanJutsuManager.horizontalLook(p), 0.6F, 165));
            sound(level, p.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 4.0F, 0.7F);
            tell(p, "greece.zeus", ChatFormatting.AQUA);
        }

        private static Vec3 above(ServerPlayer p) {
            return p.position().subtract(HeritageClanJutsuManager.horizontalLook(p).scale(2.5D)).add(0, 3.2D, 0);
        }

        @Override
        boolean tick(ServerPlayer p) {
            put(god, above(p), HeritageClanJutsuManager.horizontalLook(p));
            List<LivingEntity> near = HeritageClanJutsuManager.enemies(p, p.position(), 32);
            if (age % 20 == 10 && age < 150) near.stream().filter(p::hasLineOfSight)   // the least struck first, then the nearest
                    .min(Comparator.<LivingEntity>comparingInt(foe -> bolts.getOrDefault(foe.getUUID(), 0)).thenComparingDouble(p::distanceToSqr)).ifPresent(foe -> {
                        bolts.merge(foe.getUUID(), 1, Integer::sum);
                        Vec3 hand = god.position().add(0, 3.4D, 0);
                        Vec3 way = foe.getBoundingBox().getCenter().subtract(hand);
                        JutsuModelEntity.flying(level, "nation_gr_bolt", hand, way.scale(0.25D), 0.9F, 4);
                        lightning(level, foe.position());
                        for (LivingEntity near2 : HeritageClanJutsuManager.enemies(p, foe.position(), 4)) hit(p, near2, near2 == foe ? 34 : 14);
                    });
            if (age < 160) return true;
            for (LivingEntity foe : near) if (foe.distanceToSqr(p) < 24 * 24) {
                lightning(level, foe.position());
                hit(p, foe, 70);
            }
            ClientboundClanVisualPacket.shake(level, p.position(), 50, 20, 2.0F);
            return false;
        }
    }

    /** Lightning to look at: the jutsu does the harm. */
    static void lightning(ServerLevel level, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(at);
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }
}
