package org.narutoshinobinations.mod;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.saveddata.SavedData;

/** Server-wide, save-local land ownership. Transactions run only on the server thread. */
public final class VillageLandData extends SavedData {
    private static final String NAME="naruto_shinobi_nations_village_land";
    public static final int[] COLORS={0x56B870,0xE3B34B,0x52B9DA,0xA084DF,0xD96758,0xD977B9,0x66CCCC,0xB9BECA};
    private static final Map<String,Set<Long>> BASE=new LinkedHashMap<>();
    static {
        BASE.put("leaf",rectangle(ShinobiMapZones.Zone.KONOHA));
        BASE.put("sand",rectangle(ShinobiMapZones.Zone.SUNAGAKURE));
        BASE.put("mist",rectangle(ShinobiMapZones.Zone.KIRIGAKURE));
        BASE.put("cloud",rectangle(ShinobiMapZones.Zone.KUMOGAKURE));
        BASE.put("stone",rectangle(ShinobiMapZones.Zone.IWAGAKURE));
    }
    private static final class Land {
        final Set<Long> purchased=new LinkedHashSet<>();
        Long center;
        int color=COLORS[0];
    }
    private final Map<String,Land> lands=new LinkedHashMap<>();
    private final Map<Long,String> owners=new HashMap<>();
    public static VillageLandData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(VillageLandData::load,VillageLandData::new,NAME);
    }
    private static Set<Long> rectangle(ShinobiMapZones.Zone zone) {
        Set<Long> result=new LinkedHashSet<>();
        for(int x=Math.floorDiv(zone.minX(),16);x<=Math.floorDiv(zone.maxX(),16);x++)
            for(int z=Math.floorDiv(zone.minZ(),16);z<=Math.floorDiv(zone.maxZ(),16);z++) result.add(VillageLandRules.pack(x,z));
        return Collections.unmodifiableSet(result);
    }
    public static Set<Long> base(String key) { return BASE.getOrDefault(key,Set.of()); }
    public Set<Long> all(String key) {
        Set<Long> result=new HashSet<>(base(key));
        Land land=lands.get(key); if(land!=null) result.addAll(land.purchased);
        return result;
    }
    public Set<Long> claimedChunks() {
        Set<Long> result=new HashSet<>(owners.keySet());
        for(var initial:BASE.values()) result.addAll(initial);
        return result;
    }
    public Set<Long> releasable(String key) {
        Land land=lands.get(key);if(land==null) return Set.of();
        Set<Long> result=new HashSet<>(land.purchased);result.remove(center(key));return result;
    }
    public int count(String key) { return all(key).size(); }
    public int color(String key) {
        Land land=lands.get(key); if(land!=null) return land.color;
        return switch(key) {
            case "leaf" -> 0xE53935;
            case "sand" -> 0xE0B53B;
            case "mist" -> 0x55C9EA;
            case "cloud" -> 0xF1D04B;
            case "stone" -> 0x9B6A4A;
            default -> COLORS[0];
        };
    }
    private Land createLand(String key) {
        Land land=new Land();land.color=color(key);return land;
    }
    public String owner(long chunk) {
        String purchased=owners.get(chunk); if(purchased!=null) return purchased;
        for(var entry:BASE.entrySet()) if(entry.getValue().contains(chunk)) return entry.getKey();
        return null;
    }
    public String ownerAt(BlockPos pos) { return owner(VillageLandRules.pack(Math.floorDiv(pos.getX(),16),Math.floorDiv(pos.getZ(),16))); }
    public int distanceTo(String key,BlockPos pos) {
        int best=Integer.MAX_VALUE;
        for(long chunk:all(key)) {
            int minX=VillageLandRules.x(chunk)*16,minZ=VillageLandRules.z(chunk)*16;
            int dx=Math.max(0,Math.max(minX-pos.getX(),pos.getX()-(minX+15)));
            int dz=Math.max(0,Math.max(minZ-pos.getZ(),pos.getZ()-(minZ+15)));
            best=Math.min(best,Math.max(dx,dz));if(best==0) break;
        }
        return best;
    }
    public void remove(String key) {
        Land removed=lands.remove(key);
        if(removed!=null) { for(long p:removed.purchased) owners.remove(p,key);setDirty(); }
    }
    public static boolean reserved(long p) {
        for(var zone:ShinobiMapZones.Zone.values()) {
            if(VillageLandRules.x(p)>=Math.floorDiv(zone.minX(),16) && VillageLandRules.x(p)<=Math.floorDiv(zone.maxX(),16)
                    && VillageLandRules.z(p)>=Math.floorDiv(zone.minZ(),16) && VillageLandRules.z(p)<=Math.floorDiv(zone.maxZ(),16)) return true;
        }
        return false;
    }
    /** The chunk a village's land is centred on (packed), or null. */
    public Long centerChunk(String key) {
        return center(key);
    }

    private Long center(String key) {
        Land land=lands.get(key);if(land!=null && land.center!=null) return land.center;
        Set<Long> initial=base(key);return initial.isEmpty()?null:initial.iterator().next();
    }
    /** Pure validation result is used before any payment or ownership mutation. */
    public String validatePurchase(String key,Set<Long> selected) {
        return VillageLandRules.purchaseProblem(all(key),selected,center(key),p->reserved(p) || owner(p)!=null);
    }
    public String validateRelease(String key,Set<Long> selected) {
        if(selected.isEmpty()) return "selection";
        selected=new LinkedHashSet<>(selected);selected.retainAll(all(key));
        if(selected.isEmpty()) return "nothing_owned";
        Land land=lands.get(key);
        if(land==null || selected.isEmpty() || !land.purchased.containsAll(selected)) return "base_locked";
        Long center=center(key);
        if(center==null || selected.contains(center)) return "base_locked";
        Set<Long> remaining=all(key);remaining.removeAll(selected);
        return VillageLandRules.connected(remaining,Set.of(),center)?"ok":"disconnected";
    }
    private static DiplomacyVillageRef authorized(ServerPlayer p) {
        if(!ShinobiDimensions.isShinobiWorld(p.serverLevel())) return null;
        DiplomacyVillageRef ref=DiplomacyVillageRef.forPlayer(p);
        return ref!=null && ref.isActiveKage(p)?ref:null;
    }
    public record Outcome(String code,int changed,int skipped) {}
    /** Land is bought with ryo only (32 a chunk). */
    public String buy(ServerPlayer p,Set<Long> selected) {return buyResult(p,selected).code();}
    public Outcome buyResult(ServerPlayer p,Set<Long> selected) {
        var ref=authorized(p);if(ref==null) return new Outcome("permission",0,0);
        String result=validatePurchase(ref.key(),selected);
        int total=selected.size();selected=new LinkedHashSet<>(selected);selected.removeAll(all(ref.key()));
        int skipped=total-selected.size();
        if(!result.equals("ok")) return new Outcome(result,0,skipped);
        Item currency=ModItems.RYO.get();int cost=selected.size()*32;
        int balance=0;for(ItemStack stack:p.getInventory().items) if(stack.is(currency)) balance+=stack.getCount();
        if(balance<cost) return new Outcome("funds",0,skipped);
        int remaining=cost;
        for(ItemStack stack:p.getInventory().items) if(stack.is(currency)) {
            int taken=Math.min(remaining,stack.getCount());stack.shrink(taken);remaining-=taken;if(remaining==0) break;
        }
        Land land=lands.computeIfAbsent(ref.key(),this::createLand);
        if(center(ref.key())==null) land.center=selected.iterator().next();
        for(long chunk:selected) { land.purchased.add(chunk);owners.put(chunk,ref.key()); }
        setDirty();p.getInventory().setChanged();p.inventoryMenu.broadcastChanges();return new Outcome("ok",selected.size(),skipped);
    }
    public String release(ServerPlayer p,Set<Long> selected) {
        return releaseResult(p,selected).code();
    }
    public Outcome releaseResult(ServerPlayer p,Set<Long> selected) {
        var ref=authorized(p);if(ref==null) return new Outcome("permission",0,0);
        String result=validateRelease(ref.key(),selected);
        int total=selected.size();selected=new LinkedHashSet<>(selected);selected.retainAll(all(ref.key()));
        int skipped=total-selected.size();
        if(!result.equals("ok")) return new Outcome(result,0,skipped);
        Land land=lands.get(ref.key());for(long chunk:selected) {land.purchased.remove(chunk);owners.remove(chunk,ref.key());}
        setDirty();return new Outcome("ok",selected.size(),skipped);
    }
    public String setColor(ServerPlayer p,int value) {
        var ref=DiplomacyVillageRef.forPlayer(p);
        if(ref==null || !ref.isActiveKage(p)) return "permission";
        if(value<0 || value>0xffffff) return "selection";
        lands.computeIfAbsent(ref.key(),this::createLand).color=value;setDirty();return "ok";
    }
    public List<ClientboundVillageLandPacket.Entry> snapshot(ServerLevel level) {
        // Groups deleted by administrative/legacy paths must not leave phantom territory.
        for(String key:new ArrayList<>(lands.keySet())) if(!BASE.containsKey(key) && DiplomacyVillageRef.resolve(level,key)==null) remove(key);
        List<ClientboundVillageLandPacket.Entry> entries=new ArrayList<>();
        for(var ref:DiplomacyVillageRef.targets(level,null)) {
            entries.add(new ClientboundVillageLandPacket.Entry(ref.key(),ref.name(),color(ref.key()),List.copyOf(all(ref.key())),List.copyOf(releasable(ref.key()))));
        }
        return entries;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag entries=new ListTag();
        for(var entry:lands.entrySet()) {
            CompoundTag t=new CompoundTag();Land land=entry.getValue();
            t.putString("Key",entry.getKey());t.putInt("Color",land.color);
            if(land.center!=null) t.putLong("Center",land.center);
            t.putLongArray("Purchased",land.purchased.stream().mapToLong(Long::longValue).toArray());entries.add(t);
        }
        tag.put("Lands",entries);return tag;
    }
    public static VillageLandData load(CompoundTag tag) {
        VillageLandData data=new VillageLandData();
        for(Tag raw:tag.getList("Lands",Tag.TAG_COMPOUND)) {
            CompoundTag t=(CompoundTag)raw;String key=t.getString("Key");Land land=new Land();
            land.color=t.getInt("Color")&0xffffff;if(t.contains("Center")) land.center=t.getLong("Center");
            for(long p:t.getLongArray("Purchased")) if(VillageLandRules.withinMap(p) && !reserved(p) && !data.owners.containsKey(p)) {
                land.purchased.add(p);data.owners.put(p,key);
            }
            data.lands.put(key,land);
        }
        return data;
    }
}
