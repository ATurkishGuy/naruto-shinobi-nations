package org.narutoshinobinations.mod;

import java.util.*;
import net.minecraft.nbt.*;

/** Canonical examples are explicitly separated from mod-specific choreography. */
public final class HandSealCatalog {
    private HandSealCatalog() {}
    public record Rule(boolean enabled, boolean adapted, List<HandSealStep> steps) {
        public Rule { steps=List.copyOf(steps); if(steps.size()>64) throw new IllegalArgumentException("Too many seals"); }
        public int ticks() { return steps.stream().mapToInt(HandSealStep::ticks).sum(); }
        public CompoundTag save() {
            var t=new CompoundTag();t.putBoolean("enabled",enabled);t.putBoolean("adapted",adapted);
            var list=new ListTag();steps.forEach(s->list.add(s.save()));t.put("steps",list);return t;
        }
        public static Rule load(CompoundTag t, boolean adapted) {
            if(!t.contains("enabled",Tag.TAG_BYTE)||!t.contains("steps",Tag.TAG_LIST))throw new IllegalArgumentException("Incomplete rule");
            ListTag raw=(ListTag)t.get("steps");
            if(!raw.isEmpty()&&raw.getElementType()!=Tag.TAG_COMPOUND)throw new IllegalArgumentException("Invalid step list");
            ListTag list=t.getList("steps",Tag.TAG_COMPOUND);
            if(list.size()>64)throw new IllegalArgumentException("Too many seals");
            var steps=new ArrayList<HandSealStep>();for(int i=0;i<list.size();i++)steps.add(HandSealStep.load(list.getCompound(i)));
            return new Rule(t.getBoolean("enabled"),adapted,steps);
        }
    }
    private static Rule sequence(boolean adapted,String... ids) {
        return new Rule(ids.length>0,adapted,Arrays.stream(ids).map(id->new HandSealStep(id,150)).toList());
    }
    public static Rule defaultRule(JutsuType j) {
        if(j==JutsuType.WOOD_HUMAN)return sequence(false,"ox","horse","boar","snake");
        if(j.isKageBunshin())return sequence(false,"clone");
        if(j==JutsuType.UCHIHA_GREAT_FIREBALL)return sequence(false,"snake","ram","monkey","boar","horse","tiger");
        if(j==JutsuType.CHIDORI)return sequence(false,"ox","hare","monkey");
        if(j==JutsuType.TRANSFORMATION_TECHNIQUE)return sequence(false,"dog","boar","ram");
        String k=j.key();
        if(j==JutsuType.RASENGAN||j==JutsuType.CHAKRA_TEST||j==JutsuType.DEIDARA_BOMB_RAIN||j.isEyeAbility()
                ||j.requiredSkill()==SkillType.TAIJUTSU||j.requiredSkill()==SkillType.DOJUTSU
                ||k.startsWith("lee_")||k.startsWith("hyuuga_")||k.startsWith("hyuga_")
                ||k.startsWith("rinnegan_")||k.startsWith("uchiha_")||k.startsWith("otsutsuki_")
                ||k.contains("kamui")||k.equals("wood_walk"))return sequence(false);
        if(k.startsWith("wood_"))return sequence(true,"tiger","snake","palms");
        if(j.requiredKekkeiGenkai()==KekkeiGenkai.HYOTON)return sequence(true,"tiger","bird","palms");
        if(j.requiredKekkeiGenkai()!=null&&j.requiredKekkeiGenkai().isRelease())return sequence(true,"ram","snake","palms");
        if(j.requiredNature()==NatureRelease.FIRE)return sequence(true,"snake","ram","tiger");
        if(j.requiredNature()==NatureRelease.WATER)return sequence(true,"tiger","snake","dog");
        if(j.requiredNature()==NatureRelease.EARTH)return sequence(true,"ram","horse","snake");
        if(j.requiredNature()==NatureRelease.WIND)return sequence(true,"ram","bird");
        if(j.requiredNature()==NatureRelease.LIGHTNING)return sequence(true,"ox","hare","monkey");
        if(k.startsWith("medical_"))return sequence(true,"palms");
        if(j==JutsuType.YAMANAKA_SHINTENSHIN||j==JutsuType.YAMANAKA_SHINRANSHIN)return sequence(false,"mind_transfer");
        if(k.startsWith("yamanaka_"))return sequence(false);
        if(k.startsWith("uzumaki_"))return sequence(true,"rat","snake","tiger","palms");
        return sequence(true,"ram","tiger");
    }
    public static boolean requiresHold(JutsuType j) { return j==JutsuType.WOOD_NATIVITY_WORLD_TREES||j==JutsuType.NARA_KAGE_MANE; }
}
