package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** Server-wide identity/ownership index for wild, sealed, carried and reserved Bijuu. */
public final class BijuuWorldData extends SavedData {
    private static final String DATA_NAME = "naruto_shinobi_nations_bijuu_world";
    private final Map<UUID, Entry> entries = new HashMap<>();
    private boolean unlimited;
    private boolean releaseJuubiOnDeath = true;

    public static BijuuWorldData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(BijuuWorldData::load, BijuuWorldData::new, DATA_NAME);
    }

    public boolean unlimited() { return unlimited; }
    public boolean releaseJuubiOnDeath() { return releaseJuubiOnDeath; }
    public void setReleaseJuubiOnDeath(boolean value) {
        if (releaseJuubiOnDeath != value) {
            releaseJuubiOnDeath = value;
            setDirty();
        }
    }

    public void setUnlimited(boolean value) {
        if (unlimited == value) return;
        unlimited = value;
        setDirty();
    }

    public boolean mayCreate(BijuuType type, UUID lineage) {
        if (type == null) return false;
        if (unlimited) return true;
        return entries.values().stream().noneMatch(entry -> entry.type == type && !entry.lineage.equals(lineage));
    }

    public Collection<Entry> entries() { return java.util.List.copyOf(entries.values()); }
    public Optional<Entry> entry(UUID lineage) { return Optional.ofNullable(entries.get(lineage)); }

    public Optional<Entry> first(BijuuType type) {
        return entries.values().stream().filter(entry -> entry.type == type).findFirst();
    }

    public void bind(UUID lineage, BijuuType type, HolderKind kind, UUID holder, ServerLevel level, BlockPos pos) {
        if (lineage == null || type == null || level == null || pos == null) return;
        entries.put(lineage, new Entry(lineage, type, kind, holder,
                level.dimension().location().toString(), pos.immutable()));
        setDirty();
    }

    public void update(UUID lineage, ServerLevel level, BlockPos pos) {
        Entry old = entries.get(lineage);
        if (old == null || level == null || pos == null) return;
        if (old.position.distManhattan(pos) < 2 && old.dimension.equals(level.dimension().location().toString())) return;
        entries.put(lineage, new Entry(old.lineage, old.type, old.kind, old.holder,
                level.dimension().location().toString(), pos.immutable()));
        setDirty();
    }

    public void remove(UUID lineage) {
        if (entries.remove(lineage) != null) setDirty();
    }

    public Resolved resolve(MinecraftServer server, UUID lineage) {
        Entry entry = entries.get(lineage);
        if (entry == null) return null;
        if (entry.holder != null) {
            if (entry.kind == HolderKind.PLAYER) {
                Entity player = server.getPlayerList().getPlayer(entry.holder);
                if (player != null) return new Resolved(entry, player.level().dimension(), player.blockPosition());
            } else {
                for (ServerLevel level : server.getAllLevels()) {
                    Entity entity = level.getEntity(entry.holder);
                    if (entity != null && entity.isAlive()) {
                        return new Resolved(entry, level.dimension(), entity.blockPosition());
                    }
                }
            }
        }
        ResourceLocation id = ResourceLocation.tryParse(entry.dimension);
        ResourceKey<Level> dimension = id == null ? Level.OVERWORLD
                : ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id);
        return new Resolved(entry, dimension, entry.position);
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Unlimited", unlimited);
        tag.putBoolean("ReleaseJuubiOnDeath", releaseJuubiOnDeath);
        ListTag list = new ListTag();
        for (Entry entry : entries.values()) {
            CompoundTag item = new CompoundTag();
            item.putUUID("Lineage", entry.lineage);
            item.putString("Type", entry.type.key());
            item.putString("Kind", entry.kind.name());
            if (entry.holder != null) item.putUUID("Holder", entry.holder);
            item.putString("Dimension", entry.dimension);
            item.putLong("Position", entry.position.asLong());
            list.add(item);
        }
        tag.put("Entries", list);
        return tag;
    }

    private static BijuuWorldData load(CompoundTag tag) {
        BijuuWorldData data = new BijuuWorldData();
        data.unlimited = tag.getBoolean("Unlimited");
        data.releaseJuubiOnDeath = !tag.contains("ReleaseJuubiOnDeath") || tag.getBoolean("ReleaseJuubiOnDeath");
        for (Tag raw : tag.getList("Entries", Tag.TAG_COMPOUND)) {
            CompoundTag item = (CompoundTag) raw;
            BijuuType type = BijuuType.byKey(item.getString("Type"));
            if (type == null || !item.hasUUID("Lineage")) continue;
            HolderKind kind;
            try { kind = HolderKind.valueOf(item.getString("Kind")); }
            catch (IllegalArgumentException ignored) { kind = HolderKind.RESERVED; }
            UUID holder = item.hasUUID("Holder") ? item.getUUID("Holder") : null;
            UUID lineage = item.getUUID("Lineage");
            data.entries.put(lineage, new Entry(lineage, type, kind, holder,
                    item.getString("Dimension"), BlockPos.of(item.getLong("Position"))));
        }
        return data;
    }

    public enum HolderKind { RESERVED, WILD, PLAYER, ENTITY, TOKEN }
    public record Entry(UUID lineage, BijuuType type, HolderKind kind, UUID holder,
                        String dimension, BlockPos position) {}
    public record Resolved(Entry entry, ResourceKey<Level> dimension, BlockPos position) {}
}
