package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.Map;

/**
 * What tells one user's Susanoo from another's: colour and weapons; the body is the same for all (assets-source/avatars/susanoo-v4).
 * ramp: dark to light, the last one the second colour of eyes, jewels and blades. right / left: weapon names of body.py, or "".
 */
public record SusanooLook(int[] ramp, Grip grip, String right, String left) {
    /** How far to each side a blow counts, how much further than the blade reaches, and how wide the fan in front of him is (degrees to a side). */
    public enum Shape {
        CHOP(.6, 1.25, 0), RISE(1, 1, 0), SWEEP(1.3, 1, 60), THRUST(.6, 1.4, 0), SPIN(1.3, 1, 180), CROSS(1.2, 1.1, 35), SMASH(1, 1.3, 0);
        final double wide, further, fan;
        Shape(double wide, double further, double fan) { this.wide = wide; this.further = further; this.fan = fan; }
    }

    /** Four ways to fight, each with its own clips (moves.py GRIPS): something else in the left hand, the left hand free, a sword in each, both hands on one. */
    public enum Grip {
        ITEM("", "RRRRR", Shape.CHOP, Shape.RISE, Shape.SWEEP, Shape.THRUST, Shape.SPIN), ONE("_one", "RRRRR", Shape.CHOP, Shape.RISE, Shape.SWEEP, Shape.THRUST, Shape.SPIN),
        TWO("_two", "RLRBB", Shape.CHOP, Shape.SWEEP, Shape.RISE, Shape.THRUST, Shape.CROSS), BOTH("_both", "RRRRR", Shape.SWEEP, Shape.RISE, Shape.CHOP, Shape.THRUST, Shape.SMASH);
        public final String suffix;
        private final String hands;
        private final Shape[] shapes;
        Grip(String suffix, String hands, Shape... shapes) { this.suffix = suffix; this.hands = hands; this.shapes = shapes; }

        /** The form of blow 1-5. */
        public Shape shape(int blow) { return shapes[blow - 1]; }

        /** Whether that hand's blade cuts in blow 1-5; 0 is the mountain cut. */
        public boolean cuts(int blow, boolean left) {
            char hand = blow == 0 ? this == TWO ? 'B' : 'R' : hands.charAt(blow - 1);
            return hand == 'B' || hand == (left ? 'L' : 'R');
        }
    }

    private static final Map<String, SusanooLook> ALL = new HashMap<>();
    static {
        put("itachi", Grip.ITEM, "totsuka", "mirror", 0x2A0508, 0x8E1810, 0xE2491A, 0xFF9A3C, 0xFFE9B0, 0xFFC24A);
        put("sasuke", Grip.ITEM, "straight", "bow", 0x120624, 0x43188C, 0x7D3FE0, 0xB98CFF, 0xF1E6FF, 0xE9D8FF);
        put("madara", Grip.TWO, "wave", "wave", 0x040B2A, 0x123A9A, 0x2F78EC, 0x7FC0FF, 0xE8F6FF, 0xC9ECFF);
        put("obito", Grip.ITEM, "katana", "shuriken", 0x04222A, 0x0E6E80, 0x2FC4D6, 0x93F0F4, 0xF0FFFF, 0xD8FFFF);
        put("shisui", Grip.BOTH, "lance", "", 0x03200F, 0x0C6A34, 0x26B85A, 0x7BEB96, 0xE9FFE6, 0xD8FFC0);
        put("izuna", Grip.BOTH, "long", "", 0x26041A, 0x7E1250, 0xD03084, 0xFF8CC0, 0xFFE8F4, 0xFFD0E8);
        put("fugaku", Grip.ONE, "katana", "", 0x240304, 0x7A0C12, 0xC8222A, 0xFF7A70, 0xFFE4DC, 0xFFD8C8);
        put("indra", Grip.ITEM, "straight", "bow", 0x0C0430, 0x2C1690, 0x5238E8, 0x9C90FF, 0xECEAFF, 0xC8F0FF);
        put("shin", Grip.TWO, "wave", "short", 0x14161A, 0x454B57, 0x8A94A4, 0xC8D0DC, 0xFFFFFF, 0xFF5A5A);
        put("sarada", Grip.ONE, "straight", "", 0x2A0612, 0x98183C, 0xF0486E, 0xFFA0B0, 0xFFF0F0, 0xFFD8DE);
        put("naori", Grip.BOTH, "glaive", "", 0x1C0A2C, 0x63309A, 0xAE74E0, 0xDCBCF8, 0xFBF2FF, 0xFFE6FF);
        put("naka", Grip.TWO, "short", "short", 0x03241E, 0x0C7060, 0x24BE9E, 0x86F0D6, 0xEAFFF8, 0xD8FFF0);
        put("rai", Grip.ONE, "bolt", "", 0x2A1E02, 0x8A6408, 0xE8B81C, 0xFFE578, 0xFFFCE0, 0xFFFFFF);
        put("baru", Grip.BOTH, "great", "", 0x1E0C04, 0x6A3010, 0xB8622A, 0xEDA468, 0xFFF0DC, 0xFFE0B8);
        put("hagoromo", Grip.BOTH, "staff", "", 0x2A2410, 0x8A7A3C, 0xD8C47C, 0xFBF0C0, 0xFFFFFF, 0xFFFFFF);
    }

    private static void put(String user, Grip grip, String right, String left, int... ramp) {
        ALL.put(user, new SusanooLook(ramp, grip, right, left));
    }

    public static SusanooLook of(String variant) {
        return ALL.getOrDefault(variant, ALL.get("sasuke"));
    }

    public static boolean known(String variant) {
        return ALL.containsKey(variant);
    }

    /** The weapon in that hand, "" for none; Madara's complete body draws two katanas. */
    public static String weapon(String variant, int stage, boolean left) {
        if (variant.equals("madara") && stage == 6) return "katana";
        SusanooLook look = of(variant);
        return left ? look.left : look.right;
    }

    /** Whether a weapon's bone ("w_katana_right") is this user's at this stage. */
    public static boolean holds(String variant, int stage, String bone) {
        boolean left = bone.contains("_left");
        String weapon = weapon(variant, stage, left);
        return !weapon.isEmpty() && bone.startsWith("w_" + weapon + (left ? "_left" : "_right"));
    }
}
