package org.narutoshinobinations.mod;

import java.io.IOException;
import java.nio.file.Files;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.registries.ForgeRegistries;

/** Per-save policy. All decisions and owner snapshots are made on the server thread. */
public final class AdminContentPolicy extends SavedData {
    private static final String NAME = "naruto_admin_content";
    private final Map<String, CompoundTag> rules = new LinkedHashMap<>();
    private int revision;
    private final Set<String> spentTokens = new HashSet<>();
    private final Map<String,Integer> mobPurges = new HashMap<>();

    public static AdminContentPolicy get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                AdminContentPolicy::load, AdminContentPolicy::new, NAME);
    }

    public int revision() { return revision; }
    public boolean tokenSpent(String token) { return spentTokens.contains(token); }
    public void spendToken(String token) { spentTokens.add(token); setDirty(); }
    public String mode(String category, String key) {
        CompoundTag rule = rules.get(category + "/" + key);
        return rule == null ? "enabled" : rule.getString("mode");
    }
    public boolean canAcquire(String category, String key) { return mode(category, key).equals("enabled"); }

    public boolean canUse(ServerPlayer player, String category, String key) {
        CompoundTag rule = rules.get(category + "/" + key);
        return rule == null || (rule.getString("mode").equals("preserve")
                && rule.getCompound("owners").contains(player.getStringUUID()));
    }

    public static boolean clanActive(ServerPlayer p, ShinobiClan clan) {
        return get(p.serverLevel()).canUse(p, "clan", clan.key());
    }

    public static boolean jutsuAllowed(ServerPlayer p, String key) {
        var policy = get(p.serverLevel());
        if (!policy.canUse(p, "jutsu", key)) return false;
        JutsuType type = JutsuType.fromKey(key);
        if (type != null) {
            ShinobiClan required=ClanJutsuManager.clanFor(type);
            if (required!=null && !policy.canUse(p,"clan",required.key())) return false;
            for (ShinobiClan clan : PlayerShinobiData.getOwnedClans(p)) {
                if (!clanActive(p, clan) && clanJutsus(clan).contains(type)) return false;
            }
        }
        return true;
    }

    public static boolean checkJutsu(ServerPlayer p, String key, boolean message) {
        boolean allowed = jutsuAllowed(p, key);
        if (!allowed && message) p.displayClientMessage(ModText.text("admin.content.blocked"), true);
        return allowed;
    }

    public static List<JutsuType> clanJutsus(ShinobiClan clan) {
        return switch (clan) {
            case UCHIHA -> PlayerJutsuUnlockData.UCHIHA_CLAN_JUTSUS;
            case HYUGA -> PlayerJutsuUnlockData.HYUGA_CLAN_JUTSUS;
            case UZUMAKI -> PlayerJutsuUnlockData.UZUMAKI_CLAN_JUTSUS;
            case OUTSUSUKI -> OtsutsukiLineage.allJutsus();
            case KURAMA -> PlayerJutsuUnlockData.KURAMA_CLAN_JUTSUS;
            case PALESTINE -> PlayerJutsuUnlockData.PALESTINE_CLAN_JUTSUS;
            case CHINA -> PlayerJutsuUnlockData.CHINA_CLAN_JUTSUS;
            case TURK -> PlayerJutsuUnlockData.TURK_CLAN_JUTSUS;
            case ENGLISH -> PlayerJutsuUnlockData.ENGLISH_CLAN_JUTSUS;
            case GERMANY -> PlayerJutsuUnlockData.GERMANY_CLAN_JUTSUS;
            case RUSSIA -> PlayerJutsuUnlockData.RUSSIA_CLAN_JUTSUS;
            case SPAIN -> PlayerJutsuUnlockData.SPAIN_CLAN_JUTSUS;
            case EGYPT -> PlayerJutsuUnlockData.EGYPT_CLAN_JUTSUS;
            case IRAN -> PlayerJutsuUnlockData.IRAN_CLAN_JUTSUS;
            case MEXICO -> PlayerJutsuUnlockData.MEXICO_CLAN_JUTSUS;
            case GREECE -> PlayerJutsuUnlockData.GREECE_CLAN_JUTSUS;
            case KOREA -> PlayerJutsuUnlockData.KOREA_CLAN_JUTSUS;
            case IRAQ -> PlayerJutsuUnlockData.IRAQ_CLAN_JUTSUS;
            case FINLAND -> PlayerJutsuUnlockData.FINLAND_CLAN_JUTSUS;
            case GHANA -> PlayerJutsuUnlockData.GHANA_CLAN_JUTSUS;
            case NARA -> PlayerJutsuUnlockData.NARA_CLAN_JUTSUS;
            case DEIDARA -> PlayerJutsuUnlockData.DEIDARA_CLAN_JUTSUS;
            case ABURAME -> PlayerJutsuUnlockData.ABURAME_CLAN_JUTSUS;
            case YAMANAKA -> PlayerJutsuUnlockData.YAMANAKA_CLAN_JUTSUS;
            case SEWISH_PARODY -> PlayerJutsuUnlockData.SEWISH_PARODY_CLAN_JUTSUS;
            case LEE -> PlayerJutsuUnlockData.LEE_TAIJUTSU_JUTSUS;
            default -> List.of();
        };
    }

    public CompoundTag snapshot() {
        CompoundTag data = new CompoundTag();
        data.putInt("revision", revision);
        ListTag rows = new ListTag();
        for (ShinobiClan c : ShinobiClan.values()) addRow(rows,"clan",c.key(),c.translationKey());
        for (JutsuType j : JutsuType.values()) addRow(rows,"jutsu",j.key(),j.translationKey());
        // Bijuu and named ninja share entity types; expose their variants separately.
        for (BijuuType b : BijuuType.values()) addRow(rows,"mob","bijuu:"+b.key(),"bijuu.naruto_shinobi_nations."+b.key());
        for (NarutoNpcVariant n : NarutoNpcVariant.values()) addRow(rows,"mob","npc:"+n.key(),"text.naruto_shinobi_nations.npc."+n.key());
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES) {
            if (controllableMob(type)) {
                var id = ForgeRegistries.ENTITY_TYPES.getKey(type);
                if (id != null) addRow(rows,"mob",id.toString(),type.getDescriptionId());
            }
        }
        data.put("rows",rows);
        return data;
    }
    private void addRow(ListTag rows,String category,String key,String name) {
        CompoundTag row = new CompoundTag();
        row.putString("category",category); row.putString("key",key); row.putString("name",name);
        row.putString("mode",mode(category,key)); rows.add(row);
    }
    private boolean validKey(String category,String key) {
        return switch (category) {
            case "clan" -> ShinobiClan.fromKey(key) != null;
            case "jutsu" -> JutsuType.fromKey(key) != null;
            case "mob" -> {
                if (key.startsWith("bijuu:")) yield BijuuType.byKey(key.substring(6)) != null;
                if (key.startsWith("npc:")) yield NarutoNpcVariant.fromKey(key.substring(4)) != null;
                var id = net.minecraft.resources.ResourceLocation.tryParse(key);
                EntityType<?> t = id == null ? null : ForgeRegistries.ENTITY_TYPES.getValue(id);
                yield t != null && controllableMob(t);
            }
            default -> false;
        };
    }

    private static boolean controllableMob(EntityType<?> type) {
        return type.getCategory()!=MobCategory.MISC || type==EntityType.VILLAGER
                || type==EntityType.WANDERING_TRADER || type==EntityType.IRON_GOLEM || type==EntityType.SNOW_GOLEM
                || type==ModEntities.ASENA_WOLF.get() || type==ModEntities.CHINA_CELESTIAL_DRAGON.get();
    }

    /** Returns false for unauthorized/stale/invalid requests, without performing side effects. */
    public boolean change(ServerPlayer operator,String category,String key,String next,int expectedRevision) {
        if (!operator.hasPermissions(2) || expectedRevision != revision || !validKey(category,key)
                || !Set.of("enabled","preserve","suspend","remove").contains(next)
                || (category.equals("mob") && next.equals("suspend"))) return false;
        if (mode(category,key).equals(next)) return false;
        if (next.equals("enabled")) {
            // Apply outstanding removals before discarding their rule, including offline players on next login.
            CompoundTag old = rules.get(category+"/"+key);
            if (old != null && old.getString("mode").equals("remove")) archiveRemoval(category,key,old);
            rules.remove(category+"/"+key);
        } else {
            CompoundTag rule = new CompoundTag();
            rule.putString("mode",next);
            if (!category.equals("mob")) {
                try { rule.put("owners",snapshotOwners(operator,category,key)); }
                catch (IOException ex) {
                    operator.sendSystemMessage(ModText.text("admin.content.snapshot_failed"));
                    return false;
                }
            }
            CompoundTag old = rules.get(category+"/"+key);
            if (old != null && old.getString("mode").equals("remove")) archiveRemoval(category,key,old);
            rules.put(category+"/"+key,rule);
        }
        revision++;
        if (category.equals("mob") && next.equals("remove")) mobPurges.put(key,revision);
        setDirty();
        for (ServerPlayer p : operator.server.getPlayerList().getPlayers()) {
            stopAffectedState(p,category,key,next);
            applyPending(p);
            PlayerSkillData.applyDerivedStats(p);
            ModNetworking.syncSkills(p);
            if (p.hasPermissions(2)) ClientboundAdminPanelPacket.send(p);
        }
        if (category.equals("mob") && next.equals("remove")) {
            for (ServerLevel level : operator.server.getAllLevels()) {
                List<Entity> remove = new ArrayList<>();
                for (Entity e : level.getAllEntities()) if (matches(e,key)) remove.add(e);
                remove.forEach(entity -> discardMobForPolicy(level,entity));
            }
        }
        return true;
    }

    private final ListTag removals = new ListTag();
    private void archiveRemoval(String category,String key,CompoundTag rule) {
        if (category.equals("mob") || rule.getCompound("owners").isEmpty()) return;
        CompoundTag archived = rule.copy();
        archived.putString("category",category); archived.putString("key",key);
        removals.add(archived);
    }

    private CompoundTag snapshotOwners(ServerPlayer operator,String category,String key) throws IOException {
        CompoundTag owners = new CompoundTag();
        var directory = operator.server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
        if (Files.isDirectory(directory)) {
            try (var paths = Files.list(directory)) {
                for (var path : paths.filter(p->p.getFileName().toString().endsWith(".dat")).toList()) {
                    String id = path.getFileName().toString().replace(".dat","");
                    try { UUID.fromString(id); } catch (IllegalArgumentException ex) { continue; }
                    // Online state supersedes its last disk save.
                    if (operator.server.getPlayerList().getPlayer(UUID.fromString(id)) != null) continue;
                    CompoundTag saved = NbtIo.readCompressed(path.toFile());
                    CompoundTag forge = saved.getCompound("ForgeData");
                    if (owns(forge,category,key)) owners.putBoolean(id,true);
                }
            }
        }
        for (ServerPlayer p : operator.server.getPlayerList().getPlayers())
            if (owns(p.getPersistentData(),category,key)) owners.putBoolean(p.getStringUUID(),true);
        return owners;
    }

    private static boolean owns(CompoundTag forge,String category,String key) {
        CompoundTag data = forge.getCompound(category.equals("clan") ? "NarutoShinobiNationsShinobi" : "NarutoShinobiNationsUnlockedJutsus");
        ListTag list = data.getList(category.equals("clan") ? "clans" : "jutsus",Tag.TAG_STRING);
        for (int i=0;i<list.size();i++) if (list.getString(i).equals(key)
                || category.equals("jutsu") && key.equals(JutsuType.UCHIHA_SUSANOO.key())
                && PlayerJutsuUnlockData.SUSANOO_STAGE_KEYS.contains(list.getString(i))) return true;
        return category.equals("clan") && data.getString("clan").equals(key);
    }

    public void applyPending(ServerPlayer p) {
        for (var entry : rules.entrySet()) {
            if (!entry.getValue().getString("mode").equals("remove")) continue;
            int slash = entry.getKey().indexOf('/');
            applyRemoval(p,entry.getKey().substring(0,slash),entry.getKey().substring(slash+1),entry.getValue());
        }
        for (int i=removals.size()-1;i>=0;i--) {
            CompoundTag archived = removals.getCompound(i);
            applyRemoval(p,archived.getString("category"),archived.getString("key"),archived);
            if (archived.getCompound("owners").isEmpty()) removals.remove(i);
        }
    }
    private void applyRemoval(ServerPlayer p,String category,String key,CompoundTag rule) {
        if (!rule.getCompound("owners").contains(p.getStringUUID())) return;
        if (category.equals("clan")) PlayerShinobiData.removeClanForPolicy(p,ShinobiClan.fromKey(key));
        if (category.equals("jutsu")) PlayerJutsuUnlockData.removeForPolicy(p,key);
        rule.getCompound("owners").remove(p.getStringUUID());
        setDirty();
    }

    private static void stopAffectedState(ServerPlayer p,String category,String key,String next) {
        if (next.equals("enabled") || next.equals("preserve")) return;
        boolean affected = category.equals("jutsu") && PlayerJutsuUnlockData.hasUnlockedKey(p,key)
                || category.equals("clan") && PlayerShinobiData.getOwnedClans(p).contains(ShinobiClan.fromKey(key));
        if (!affected) return;
        stopJutsus(p);
        if (!jutsuAllowed(p,JutsuType.UCHIHA_IZANAGI.key())) p.getPersistentData().putBoolean("NarutoShinobiNationsIzanagiActive",false);
    }

    /** Whatever jutsu they have running ends, whoever or whatever ends it. */
    static void stopJutsus(ServerPlayer p) {
        ClanJutsuManager.clearTransientState(p);
        HeritageClanJutsuManager.clearPlayer(p);
        LegacySkillJutsuManager.onPlayerDeath(p);
        SusanooManager.deactivate(p,false);
        WindReleaseManager.deactivate(p,false);
        WoodReleaseManager.clearPlayer(p);
        HyotonManager.clearPlayer(p);
        ReleaseManager.clearPlayer(p);
        KamuiJutsuManager.deactivate(p,false);
        for (ServerLevel level:p.server.getAllLevels()) {
            List<TrueSeveralThousandHandsEntity> handsToStop=new ArrayList<>();
            for (Entity e:level.getAllEntities()) if (e instanceof TrueSeveralThousandHandsEntity hands
                    && hands.isOwnedBy(p.getUUID())) handsToStop.add(hands);
            handsToStop.forEach(hands->hands.deactivate(true));
        }
    }

    public boolean allowEntity(Entity entity,boolean fromDisk) {
        CompoundTag stamp=entity.getPersistentData();
        boolean known=fromDisk || stamp.getBoolean("AdminKnownMob");
        for (String key : entityKeys(entity)) {
            // Historical purge remains effective for unloaded entities even if an OP reopens spawning.
            if (known && stamp.getInt("AdminMobRevision") < mobPurges.getOrDefault(key,0)) return false;
            String mode = mode("mob",key);
            if (mode.equals("enabled")) continue;
            if (!known || mode.equals("remove")) return false;
        }
        stamp.putBoolean("AdminKnownMob",true);
        stamp.putInt("AdminMobRevision",revision);
        return true;
    }

    public static void discardMobForPolicy(ServerLevel level,Entity entity) {
        if (entity instanceof BijuuEntity bijuu && !bijuu.isAvatar() && !bijuu.isBerserk()) {
            BijuuWorldData data=BijuuWorldData.get(level);
            data.entry(bijuu.lineageId()).filter(entry -> entity.getUUID().equals(entry.holder()))
                    .ifPresent(entry -> data.remove(entry.lineage()));
        }
        // NPC discard also invokes its existing population/unique-character cleanup.
        entity.discard();
    }
    private static List<String> entityKeys(Entity e) {
        List<String> keys = new ArrayList<>();
        // Transformation render bodies belong to sealed players, not wild-spawn policy.
        if (e instanceof BijuuEntity b && (b.isAvatar() || b.isBerserk())) return keys;
        var id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        if (id != null) keys.add(id.toString());
        if (e instanceof BijuuEntity b && !b.isAvatar()) keys.add("bijuu:"+b.bijuuType().key());
        if (e instanceof NarutoNpcEntity n) keys.add("npc:"+n.getVariant().key());
        return keys;
    }
    private static boolean matches(Entity e,String key) { return entityKeys(e).contains(key); }

    public static AdminContentPolicy load(CompoundTag tag) {
        AdminContentPolicy policy = new AdminContentPolicy();
        policy.revision = tag.getInt("revision");
        CompoundTag saved = tag.getCompound("rules");
        for (String key : saved.getAllKeys()) policy.rules.put(key,saved.getCompound(key).copy());
        policy.removals.addAll(tag.getList("removals",Tag.TAG_COMPOUND));
        ListTag tokens=tag.getList("spent_tokens",Tag.TAG_STRING);
        for(int i=0;i<tokens.size();i++) policy.spentTokens.add(tokens.getString(i));
        CompoundTag purges=tag.getCompound("mob_purges");
        for(String key:purges.getAllKeys()) policy.mobPurges.put(key,purges.getInt(key));
        return policy;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        tag.putInt("revision",revision);
        CompoundTag saved = new CompoundTag();
        rules.forEach((key,value)->saved.put(key,value.copy()));
        tag.put("rules",saved); tag.put("removals",removals.copy());
        ListTag tokens=new ListTag(); spentTokens.forEach(t->tokens.add(StringTag.valueOf(t))); tag.put("spent_tokens",tokens);
        CompoundTag purges=new CompoundTag(); mobPurges.forEach(purges::putInt); tag.put("mob_purges",purges);
        return tag;
    }
}
