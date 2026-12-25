package org.narutoshinobinations.mod;

import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

/**
 * Ninjutsu makes every jutsu of a player hit harder: x1 at 0, x10 at the limit of 200,000 (user, 24 Dec 2026).
 * It is laid on once, where the blow lands (NarutoShinobiNationsEvents.onLivingHurt); Sage Mode's own bonus comes on top.
 * Weapons, thrown tools, arrows and the bijuu bomb (balanced in hearts by the user) stay as they are.
 */
public final class NinjutsuPower {
    private NinjutsuPower() {
    }

    static final int LIMIT = 200_000;
    static final double MOST = 10;
    /** Server thread: inside a swing of the hand (PlayerAttackMixin) or a weapon's own blow. */
    private static int plain;

    /** Fast at first, so training is felt early: 1,000 is x1.6, 10,000 x3, 50,000 x5.5. */
    static float of(int ninjutsu) {
        return (float) (1 + (MOST - 1) * Math.sqrt(Mth.clamp(ninjutsu, 0, LIMIT) / (double) LIMIT));
    }

    static float of(ServerPlayer player) {
        return of(PlayerSkillData.get(player, SkillType.NINJUTSU));
    }

    /** The older clans' own growth with ninjutsu (up to x3): whatever part of it this one does not give yet, so nobody lost strength. */
    static double older(ServerPlayer player, double own) {
        return own <= 1 ? own : Math.max(1, own / of(player));
    }

    /** A blow that is no jutsu. */
    static boolean plain(BooleanSupplier hurt) {
        plain++;
        try {
            return hurt.getAsBoolean();
        } finally {
            plain--;
        }
    }

    public static void swing(Player player, boolean begins) {
        if (!player.level().isClientSide) plain = Math.max(0, plain + (begins ? 1 : -1));
    }

    static boolean jutsu(DamageSource source) {
        if (plain > 0 || source.is(DamageTypes.THORNS)) return false;
        Entity direct = source.getDirectEntity();
        // arrows, tridents, TNT, potions
        return !(direct instanceof FlyingRaijinKunaiEntity) && (direct == null || direct == source.getEntity()
                || !EntityType.getKey(direct.getType()).getNamespace().equals("minecraft"));
    }
}
