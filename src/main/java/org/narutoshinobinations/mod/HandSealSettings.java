package org.narutoshinobinations.mod;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.saveddata.SavedData;

/** Per-save settings. Personal preferences are keyed by UUID and survive player respawn. */
public final class HandSealSettings extends SavedData {
    public static final String DATA_NAME="naruto_hand_seals";
    private boolean enabled, personalAllowed;
    private int revision;
    private final Map<String,HandSealCatalog.Rule> rules=new LinkedHashMap<>();
    private final Map<UUID,CompoundTag> personal=new HashMap<>();
    public HandSealSettings() {}
    public static HandSealSettings get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(HandSealSettings::load,HandSealSettings::new,DATA_NAME);
    }
    public int revision(){return revision;}
    public boolean personalAllowed(){return personalAllowed;}
    public boolean enabled(){return enabled;}
    private CompoundTag preferences(UUID id){return personal.getOrDefault(id,new CompoundTag());}
    public boolean narutoRun(UUID id){var p=preferences(id);return !p.contains("narutoRun")||p.getBoolean("narutoRun");}
    public HandSealCatalog.Rule rule(UUID id,JutsuType j) {
        var base=rules.getOrDefault(j.key(),HandSealCatalog.defaultRule(j));
        if(!enabled)return new HandSealCatalog.Rule(false,base.adapted(),base.steps());
        if(personalAllowed){
            var pref=preferences(id);
            if(pref.contains("personalEnabled")&&!pref.getBoolean("personalEnabled"))return new HandSealCatalog.Rule(false,base.adapted(),base.steps());
            var pr=pref.getCompound("rules");
            if(pr.contains(j.key()))return HandSealCatalog.Rule.load(pr.getCompound(j.key()),base.adapted());
        }
        return base;
    }
    public CompoundTag snapshot(UUID id) {
        var t=new CompoundTag();t.putBoolean("enabled",enabled);t.putBoolean("personalAllowed",personalAllowed);t.putInt("revision",revision);
        var pref=preferences(id);t.putBoolean("personalEnabled",!pref.contains("personalEnabled")||pref.getBoolean("personalEnabled"));t.putBoolean("narutoRun",narutoRun(id));
        var all=new ListTag();var own=new ListTag();
        for(var j:JutsuType.values()){
            var rule=rules.getOrDefault(j.key(),HandSealCatalog.defaultRule(j)).save();rule.putString("key",j.key());all.add(rule);
            if(pref.getCompound("rules").contains(j.key())){var r=pref.getCompound("rules").getCompound(j.key()).copy();r.putString("key",j.key());own.add(r);}
        }
        t.put("rules",all);t.put("personalRules",own);return t;
    }
    public boolean change(ServerPlayer player,boolean operator,CompoundTag patch,int expectedRevision){
        if(expectedRevision!=revision||operator&&!player.hasPermissions(2))return false;
        if(!operator&&(patch.contains("enabled")||patch.contains("personalAllowed")))return false;
        if(operator&&(patch.contains("personalEnabled")||patch.contains("narutoRun")))return false;
        boolean editing=patch.contains("key")||patch.contains("rules")||patch.contains("personalEnabled");
        if(!operator&&editing&&(!enabled||!personalAllowed))return false;
        var updates=new LinkedHashMap<String,HandSealCatalog.Rule>();
        try{
            if(patch.contains("key"))parseRule(patch.getString("key"),patch.getCompound("rule"),updates);
            if(patch.contains("rules")){
                if(!patch.contains("rules",Tag.TAG_LIST))return false;
                var raw=(ListTag)patch.get("rules");
                if(!raw.isEmpty()&&raw.getElementType()!=Tag.TAG_COMPOUND)return false;
                ListTag list=patch.getList("rules",Tag.TAG_COMPOUND);
                if(list.size()>JutsuType.values().length)return false;
                for(int i=0;i<list.size();i++){var r=list.getCompound(i);parseRule(r.getString("key"),r,updates);}
            }
        }catch(IllegalArgumentException e){return false;}
        if(operator){
            if(patch.contains("enabled"))enabled=patch.getBoolean("enabled");
            if(patch.contains("personalAllowed"))personalAllowed=patch.getBoolean("personalAllowed");
            rules.putAll(updates);
        }else{
            var p=preferences(player.getUUID()).copy();var pr=p.getCompound("rules").copy();
            updates.forEach((key,rule)->pr.put(key,rule.save()));p.put("rules",pr);
            if(patch.contains("personalEnabled"))p.putBoolean("personalEnabled",patch.getBoolean("personalEnabled"));
            if(patch.contains("narutoRun"))p.putBoolean("narutoRun",patch.getBoolean("narutoRun"));
            personal.put(player.getUUID(),p);
        }
        revision++;setDirty();return true;
    }
    private static void parseRule(String key,CompoundTag t,Map<String,HandSealCatalog.Rule> into){
        var j=JutsuType.fromKey(key);if(j==null)throw new IllegalArgumentException("Unknown jutsu");
        into.put(key,HandSealCatalog.Rule.load(t,HandSealCatalog.defaultRule(j).adapted()));
    }
    @Override public CompoundTag save(CompoundTag t){
        t.putBoolean("enabled",enabled);t.putBoolean("personalAllowed",personalAllowed);t.putInt("revision",revision);
        var r=new CompoundTag();rules.forEach((key,v)->r.put(key,v.save()));t.put("rules",r);
        var p=new CompoundTag();personal.forEach((key,v)->p.put(key.toString(),v.copy()));t.put("personal",p);return t;
    }
    public static HandSealSettings load(CompoundTag t){
        var s=new HandSealSettings();s.enabled=t.getBoolean("enabled");s.personalAllowed=t.getBoolean("personalAllowed");s.revision=Math.max(0,t.getInt("revision"));
        var rules=t.getCompound("rules");for(String key:rules.getAllKeys())try{parseRule(key,rules.getCompound(key),s.rules);}catch(IllegalArgumentException ignored){}
        var personal=t.getCompound("personal");for(String id:personal.getAllKeys())try{
            UUID uuid=UUID.fromString(id);var p=personal.getCompound(id).copy();var clean=new CompoundTag();var saved=p.getCompound("rules");
            for(String key:saved.getAllKeys())try{var temp=new LinkedHashMap<String,HandSealCatalog.Rule>();parseRule(key,saved.getCompound(key),temp);clean.put(key,temp.get(key).save());}catch(IllegalArgumentException ignored){}
            p.put("rules",clean);s.personal.put(uuid,p);
        }catch(IllegalArgumentException ignored){}
        return s;
    }
}
