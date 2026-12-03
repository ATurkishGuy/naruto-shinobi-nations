package org.narutoshinobinations.mod;

import java.util.Set;
import net.minecraft.nbt.CompoundTag;

public record HandSealStep(String seal, int durationMs) {
    public static final Set<String> SEALS=Set.of("rat","ox","tiger","hare","dragon","snake","horse","ram","monkey","bird","dog","boar","clone","palms","one_hand","mind_transfer");
    public HandSealStep {
        if (!SEALS.contains(seal) || durationMs<0 || durationMs>10000) throw new IllegalArgumentException("Invalid hand seal step");
    }
    public int ticks() { return (durationMs+49)/50; }
    public CompoundTag save() { var t=new CompoundTag(); t.putString("seal",seal);t.putInt("ms",durationMs);return t; }
    public static HandSealStep load(CompoundTag t) {
        if(!t.contains("seal",net.minecraft.nbt.Tag.TAG_STRING)||!t.contains("ms",net.minecraft.nbt.Tag.TAG_INT))
            throw new IllegalArgumentException("Incomplete seal step");
        return new HandSealStep(t.getString("seal"),t.getInt("ms"));
    }
}
