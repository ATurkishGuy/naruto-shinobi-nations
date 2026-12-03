package org.narutoshinobinations.mod.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public final class ClientPhantomInvasion {
    private static final List<PhantomMob> PHANTOMS = new ArrayList<>();
    private static int nextEntityId = -900_000;

    private ClientPhantomInvasion() {
    }

    public static void spawn(int duration) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        clear(minecraft.level);
        ClientLevel level = minecraft.level;
        Vec3 center = minecraft.player.position();
        int index = 0;
        index = spawnGroup(level, center, EntityType.CREEPER, 2, index, duration);
        index = spawnGroup(level, center, EntityType.ZOMBIE, 4, index, duration);
        index = spawnGroup(level, center, EntityType.SKELETON, 4, index, duration);
        index = spawnGroup(level, center, EntityType.PILLAGER, 2, index, duration);
        spawnGroup(level, center, EntityType.VEX, 1, index, duration);
    }

    private static int spawnGroup(ClientLevel level, Vec3 center, EntityType<? extends Mob> type,
                                  int count, int index, int duration) {
        for (int i = 0; i < count; i++, index++) {
            Mob mob = type.create(level);

            if (mob == null) {
                continue;
            }

            double angle = Math.PI * 2.0D * index / 13.0D;
            double radius = 3.6D + (index % 3) * 1.25D;
            double y = type == EntityType.VEX ? center.y + 1.7D : center.y;
            mob.setPos(center.x + Math.cos(angle) * radius, y, center.z + Math.sin(angle) * radius);
            mob.setYRot((float)Math.toDegrees(angle + Math.PI));
            mob.setYHeadRot(mob.getYRot());
            mob.setNoAi(true);
            int id = nextEntityId--;
            level.putNonPlayerEntity(id, mob);
            PHANTOMS.add(new PhantomMob(id, mob, level.getGameTime() + duration));
        }

        return index;
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.level == null || minecraft.player == null) {
            PHANTOMS.clear();
            return;
        }

        ClientLevel level = minecraft.level;
        Iterator<PhantomMob> iterator = PHANTOMS.iterator();

        while (iterator.hasNext()) {
            PhantomMob phantom = iterator.next();

            if (phantom.mob.level() != level || level.getGameTime() >= phantom.expiresAt) {
                level.removeEntity(phantom.id, Entity.RemovalReason.DISCARDED);
                iterator.remove();
                continue;
            }

            Vec3 direction = minecraft.player.getEyePosition().subtract(phantom.mob.getEyePosition());
            phantom.mob.setYRot((float)(MthCompat.atan2Degrees(direction.z, direction.x) - 90.0D));
            phantom.mob.setYHeadRot(phantom.mob.getYRot());
        }
    }

    private static void clear(ClientLevel level) {
        for (PhantomMob phantom : PHANTOMS) {
            if (phantom.mob.level() == level) {
                level.removeEntity(phantom.id, Entity.RemovalReason.DISCARDED);
            }
        }
        PHANTOMS.clear();
    }

    private record PhantomMob(int id, Mob mob, long expiresAt) {
    }

    private static final class MthCompat {
        private static double atan2Degrees(double z, double x) {
            return Math.toDegrees(Math.atan2(z, x));
        }
    }
}
