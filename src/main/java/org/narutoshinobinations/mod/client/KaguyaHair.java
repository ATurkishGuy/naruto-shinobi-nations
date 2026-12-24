package org.narutoshinobinations.mod.client;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Kaguya's long hair as hanging chains (user, 20 Dec 2026: "when she looks up it goes into her; let it swing back like real
 * hair"). The roots sit on the head; from there each link falls, swings with her steps and turns, and lies over her back,
 * shoulders and the ground instead of passing through them. Units are the model's px, in her own frame (y up, front -z,
 * her right +x); the numbers match kaguya() in assets-source/romance/make_heroine_cubes.py.
 */
final class KaguyaHair {
    static final int MANE_LINKS = 14, LOCK_LINKS = 5;
    private static final float MANE_LENGTH = 2.2F, LOCK_LENGTH = 1.9F;
    /** The mane's first links lie on the back of the head and only bend away from it. */
    private static final int ON_HEAD = 3;
    private static final Vector3f MANE_ROOT = new Vector3f(0, 7.4F, 2.6F), LOCK_ROOT = new Vector3f(4.05F, 1.0F, -3.0F);
    private static final float NECK = 24, WAIST = 12;
    private static final float SIDEWAYS = 0.25F, BEND = 26 * Mth.DEG_TO_RAD;

    /** One chain: where its nodes were and are (nodes 0..first are set by the head). */
    static final class Chain {
        final Vector3f[] now, old;
        final float length;
        final int first;

        Chain(int links, float length, int first) {
            now = new Vector3f[links + 1];
            old = new Vector3f[links + 1];
            this.length = length;
            this.first = first;
        }
    }

    final Chain mane = new Chain(MANE_LINKS, MANE_LENGTH, ON_HEAD), right = new Chain(LOCK_LINKS, LOCK_LENGTH, 0), left = new Chain(LOCK_LINKS, LOCK_LENGTH, 0);
    private int tick = Integer.MIN_VALUE;
    private float yaw;

    /** The head and chest of one moment, as rotations in her frame. */
    record Body(Quaternionf head, float headYaw, Quaternionf torso) {
        Vector3f neck() {
            return torso.transform(new Vector3f(0, NECK - WAIST, 0)).add(0, WAIST, 0);
        }
    }

    /** Once per game tick (a frame that skipped ticks catches up a few). move: px she moved this tick, in her frame. */
    void tick(int now, float bodyYaw, Vector3f move, Body body) {
        boolean fresh = tick == Integer.MIN_VALUE || now < tick || now - tick > 20;
        if (!fresh && now == tick) return;
        float turn = fresh ? 0 : Mth.clamp(Mth.wrapDegrees(bodyYaw - yaw), -40, 40) * Mth.DEG_TO_RAD;
        int steps = fresh ? 30 : Math.min(4, now - tick);   // new: let it fall into place
        for (int s = 0; s < steps; s++) {
            step(mane, fresh, s, move, turn / steps, body, 0);
            step(right, fresh, s, move, turn / steps, body, 1);
            step(left, fresh, s, move, turn / steps, body, -1);
        }
        if (fresh) for (Chain c : new Chain[] {mane, right, left}) for (int i = 0; i < c.now.length; i++) c.old[i].set(c.now[i]);
        tick = now;
        yaw = bodyYaw;
    }

    private static void step(Chain c, boolean fresh, int s, Vector3f move, float turn, Body body, int side) {
        Vector3f[] held = held(c, body, side);
        if (fresh && s == 0) {
            for (int i = 0; i < c.now.length; i++) {
                c.now[i] = i < held.length ? new Vector3f(held[i]) : new Vector3f(c.now[i - 1]).add(0, -c.length, 0.2F);
                c.old[i] = new Vector3f(c.now[i]);
            }
        }
        for (int i = held.length; i < c.now.length; i++) {
            Vector3f p = c.now[i], v = new Vector3f(p).sub(c.old[i]).mul(0.72F);
            c.old[i].set(p);
            // falls; the air she moves through and the turn she makes leave it behind, the ends most
            float free = (i - c.first) / (float) (c.now.length - 1 - c.first);
            p.add(v).add(Mth.clamp(-move.x * 0.1F, -0.5F, 0.5F), -0.9F + Mth.clamp(-move.y * 0.1F, -0.5F, 1.4F), Mth.clamp(-move.z * 0.1F, -0.6F, 0.6F));
            p.x += p.z * turn * 0.7F * free;
        }
        for (int i = 0; i < held.length; i++) {
            c.old[i].set(c.now[i]);
            c.now[i].set(held[i]);
        }
        for (int pass = 0; pass < 8; pass++) {
            for (int i = held.length; i < c.now.length; i++) {
                float along = i / (float) (c.now.length - 1);
                keepOut(c.now[i], body, side, along);
                link(c, i, turned(body.headYaw, along));
            }
        }
    }

    /** Link i's end back at its length from the node above, leaning sideways a little at most and bent smoothly: the hair
     * is a broad sheet, it does not roll over or snap. */
    private static void link(Chain c, int i, float yaw) {
        Vector3f d = new Vector3f(c.now[i]).sub(c.now[i - 1]);
        if (d.lengthSquared() < 1.0E-4F) d.set(0, -1, 0);
        Vector3f across = new Vector3f(1, 0, 0).rotateY(yaw);
        float lean = d.normalize().dot(across);
        d.add(across.mul(Mth.clamp(lean, -SIDEWAYS, SIDEWAYS) - lean)).normalize();
        Vector3f above = i < 2 ? new Vector3f(0, -1, 0) : new Vector3f(c.now[i - 1]).sub(c.now[i - 2]).normalize();
        float bend = above.angle(d);
        if (i >= 2 && bend > BEND) d.set(new Quaternionf().slerp(new Quaternionf().rotationTo(above, d), BEND / bend).transform(above));
        c.now[i].set(d.normalize(c.length)).add(c.now[i - 1]);
    }

    /** Behind her back (the mane), in front of her chest (the face locks), above the ground. */
    private static void keepOut(Vector3f p, Body body, int side, float along) {
        if (p.y < 0.6F) {   // what is too long trails out behind her on the ground
            p.y = 0.6F;
            if (side == 0) p.add(new Vector3f(0, 0, 0.5F).rotateY(turned(body.headYaw, along)));
        }
        boolean trunk = p.y > WAIST;   // the chest leans with her, the skirt does not
        if (trunk) body.torso.transformInverse(p.sub(0, WAIST, 0)).add(0, WAIST, 0);
        if (side == 0) {
            // the sheet turned with the head stands clear of her back and shoulders on that side
            float yaw = turned(body.headYaw, along);
            Vector3f away = new Vector3f(Mth.sin(yaw), 0, Mth.cos(yaw));
            float short_ = 2.7F * Math.abs(away.z) + 4.6F * Math.abs(away.x) - p.x * away.x - p.z * away.z;
            if (p.y < NECK && short_ > 0) p.add(away.mul(short_));
        } else if (p.y < 23.4F) {
            p.z = Math.min(p.z, -3.9F);
            p.x = side * Mth.clamp(side * p.x, 2.2F, 5.5F);
        }
        if (trunk) body.torso.transform(p.sub(0, WAIST, 0)).add(0, WAIST, 0);
    }

    /** How far the hair at this place along it turns with the head. */
    private static float turned(float headYaw, float along) {
        return headYaw * Mth.lerp(along, 1.0F, 0.3F);
    }

    /** The nodes the head sets: the root, and for the mane the links lying on the back of the head. */
    private static Vector3f[] held(Chain c, Body body, int side) {
        Vector3f[] out = new Vector3f[c.first + 1];
        Vector3f root = side == 0 ? new Vector3f(MANE_ROOT) : new Vector3f(side * LOCK_ROOT.x, LOCK_ROOT.y, LOCK_ROOT.z);
        out[0] = body.head.transform(root).add(body.neck());
        for (int i = 0; i < c.first; i++) out[i + 1] = onHead(body, i).transform(new Vector3f(0, -c.length, 0)).add(out[i]);
        return out;
    }

    /** The mane's link i on the head: turned with it, letting go of its nod little by little. */
    private static Quaternionf onHead(Body body, int i) {
        return new Quaternionf(body.head).slerp(new Quaternionf().rotationY(body.headYaw), (i + 1) / (float) (ON_HEAD + 1));
    }

    /** This frame's turn of every link of a chain in her frame, root first. */
    static Quaternionf[] turns(Chain c, float partial, Body body, int side) {
        Quaternionf[] out = new Quaternionf[c.now.length - 1];
        Vector3f above = held(c, body, side)[c.first];
        for (int i = 0; i < out.length; i++) {
            if (i < c.first) {
                out[i] = onHead(body, i);
                continue;
            }
            Vector3f end = new Vector3f(c.old[i + 1]).lerp(c.now[i + 1], partial);
            Vector3f dir = new Vector3f(end).sub(above);
            if (dir.lengthSquared() < 1.0E-4F) dir.set(0, -1, 0);
            dir.normalize();
            out[i] = new Quaternionf().rotationTo(new Vector3f(0, -1, 0), dir).rotateY(turned(body.headYaw, (i + 1) / (float) out.length));
            above = new Vector3f(dir).mul(c.length).add(above);
        }
        return out;
    }
}
