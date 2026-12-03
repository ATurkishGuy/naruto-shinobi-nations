package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BuiltInOrganizationGameTests {
    private static final String BATCH = "built_in_organizations";

    private static FakePlayer player(GameTestHelper h, String name, NinjaRank rank) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        PlayerNinjaProgressData.missionPoints(player);
        player.getPersistentData().getCompound("NarutoShinobiNationsNinjaProgress")
                .putInt("mission_points", rank.requiredMissionPoints());
        return player;
    }

    private static NarutoNpcEntity npc(GameTestHelper h, NarutoNpcVariant variant) {
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        npc.setVariant(variant);
        npc.moveTo(h.absoluteVec(new Vec3(4.5, 2, 4.5)));
        return npc;
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = BATCH)
    public static void joinLeaveAndStorage(GameTestHelper h) {
        var sound = BuiltInOrganization.SOUND;
        FakePlayer jonin = player(h, "SoundJonin", NinjaRank.JONIN);
        FakePlayer half = player(h, "SoundHalf", NinjaRank.HALF_KAGE);
        FakePlayer kage = player(h, "SoundKage", NinjaRank.KAGE);
        h.assertFalse(AffiliationManager.applyOrganizationJoin(jonin, sound), "Jonin cannot join");
        PlayerNinjaProgressData.setVillage(kage, ShinobiVillage.LEAF);
        h.assertFalse(AffiliationManager.applyOrganizationJoin(kage, sound), "Village members cannot join");
        PlayerNinjaProgressData.clearVillage(kage);
        PlayerNinjaProgressData.setCustomGroup(kage, UUID.randomUUID());
        h.assertFalse(AffiliationManager.applyOrganizationJoin(kage, sound), "Custom group members cannot join");
        PlayerNinjaProgressData.setCustomGroup(kage, null);
        h.assertTrue(AffiliationManager.applyOrganizationJoin(half, sound)
                && AffiliationManager.applyOrganizationJoin(kage, sound), "Half Kage and Kage can join");
        h.assertFalse(AffiliationManager.applyOrganizationJoin(kage, BuiltInOrganization.AKATSUKI),
                "Existing organization members cannot join another");

        ServerLevel level = h.getLevel();
        VillageStorageData.Context context = VillageStorageData.context(kage);
        VillageStorageData original = VillageStorageData.get(level);
        h.assertTrue(context.key().equals("organization:sound"), "Join sets canonical storage key");
        h.assertTrue(VillageStorageData.isManager(kage, context) && !VillageStorageData.isManager(half, context),
                "Storage management requires Kage");
        h.assertTrue(VillageStorageData.contextByKey(level, "organization:SOUND").equals(context),
                "Context lookup canonicalizes known keys");
        VillageStorageData storage = new VillageStorageData();
        for (BuiltInOrganization organization : BuiltInOrganization.values()) {
            var orgContext = VillageStorageData.contextByKey(level, "organization:" + organization.key());
            h.assertTrue(storage.unlockedTier(orgContext) == 1 && storage.maximumTier(orgContext) == 8,
                    "Each built-in starts at tier one and caps at eight");
        }
        h.assertTrue(storage.deposit(context, 1, List.of(new ItemStack(Items.DIAMOND))), "Sound deposit");
        h.assertTrue(storage.inbox(VillageStorageData.contextByKey(level, "organization:akatsuki"), 1)
                        .stream().allMatch(ItemStack::isEmpty)
                && storage.inbox(VillageStorageData.contextByKey(level, "organization:seven_swordsmen"), 1)
                        .stream().allMatch(ItemStack::isEmpty), "The three storages are isolated");
        CompoundTag saved = storage.save(new CompoundTag());
        for (var raw : saved.getList("Storages", 10)) {
            CompoundTag entry = (CompoundTag) raw;
            if (!entry.getString("Key").equals(context.key())) continue;
            entry.putInt("UnlockedTier", 4);
            CompoundTag grant = new CompoundTag();
            grant.putUUID("Uuid", half.getUUID());
            grant.putInt("Tier", 3);
            ListTag grants = new ListTag();
            grants.add(grant);
            entry.put("Grants", grants);
        }
        VillageStorageData reloaded = VillageStorageData.load(saved);
        h.assertTrue(reloaded.unlockedTier(context) == 4 && reloaded.accessTier(half, context) == 3,
                "Saved tier and grant survive loading");
        var worldStorage = level.getServer().overworld().getDataStorage();
        worldStorage.set("naruto_shinobi_nations_village_storage", reloaded);
        try {
            h.assertTrue(AffiliationManager.applyOrganizationLeave(half), "Member can leave");
            h.assertTrue(PlayerNinjaProgressData.organization(half).isEmpty(), "Leaving clears affiliation");
            PlayerNinjaProgressData.setOrganization(half, sound.key());
            h.assertTrue(reloaded.accessTier(half, context) == 0, "Leaving removes the old grant");
        } finally {
            worldStorage.set("naruto_shinobi_nations_village_storage", original);
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = BATCH)
    public static void rostersAndCanonicalSummons(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        String[] expected = {
                "itachi kisame deidara sasori hidan kakuzu pain konan obito zetsu yahiko",
                "zabuza kisame mangetsu_hozuki fuguki_suikazan raiga_kurosuki ameyuri_ringo kushimaru_kuriarare jinin_akebino jinpachi_munashi chojuro suigetsu",
                "orochimaru kabuto kimimaro dosu_kinuta zaku_abumi kin_tsuchi yoroi_akado misumi_tsurugi guren gozu rinji yukimaru karin jugo suigetsu"
        };
        int index = 0;
        for (var organization : BuiltInOrganization.values()) {
            var context = VillageStorageData.contextByKey(level, "organization:" + organization.key());
            h.assertTrue(AffiliationRosterManager.variants(context).stream()
                    .map(NarutoNpcVariant::key).toList().equals(List.of(expected[index++].split(" "))), "Exact ordered roster");
        }
        h.assertTrue(BuiltInOrganization.fromKey("SoUnD") == BuiltInOrganization.SOUND
                && BuiltInOrganization.fromKey("fake_akatsuki") == null, "Built-in keys use exact case-insensitive matching");
        FakePlayer aki = player(h, "AkatsukiKage", NinjaRank.KAGE);
        FakePlayer swords = player(h, "SwordsmenKage", NinjaRank.KAGE);
        FakePlayer half = player(h, "SwordsmenHalf", NinjaRank.HALF_KAGE);
        PlayerNinjaProgressData.setOrganization(aki, "akatsuki");
        PlayerNinjaProgressData.setOrganization(swords, "seven_swordsmen");
        PlayerNinjaProgressData.setOrganization(half, "seven_swordsmen");
        UUID group = UUID.randomUUID();
        var custom = new VillageStorageData.Context("group:" + group, "Akatsuki",
                VillageStorageData.Kind.CUSTOM_GROUP, group, "organization");
        h.assertTrue(AffiliationRosterManager.variants(custom).isEmpty(), "Custom name does not confer a built-in roster");

        NarutoNpcEntity canonical = npc(h, NarutoNpcVariant.KISAME);
        NarutoNpcEntity manual = npc(h, NarutoNpcVariant.KISAME);
        manual.markManualSpawn();
        h.assertTrue(level.addFreshEntity(manual) && level.addFreshEntity(canonical), "Manual and canonical NPCs coexist");
        try {
            h.assertTrue(AffiliationRosterManager.findLoaded(level.getServer(), NarutoNpcVariant.KISAME) == canonical,
                    "A manual copy cannot take the canonical slot");
            call(half, NarutoNpcVariant.KISAME);
            call(swords, NarutoNpcVariant.ITACHI);
            h.assertTrue(canonical.getCommanderUuid() == null
                    && NarutoNpcPopulationData.get(level.getServer()).uniqueOwner(NarutoNpcVariant.ITACHI) == null,
                    "Non-Kage and out-of-roster summons fail");
            var population = NarutoNpcPopulationData.get(level.getServer());
            UUID reserved = UUID.randomUUID();
            population.register(reserved, NarutoNpcVariant.ITACHI, null);
            try {
                call(aki, NarutoNpcVariant.ITACHI);
                h.assertTrue(reserved.equals(population.uniqueOwner(NarutoNpcVariant.ITACHI))
                        && AffiliationRosterManager.findLoaded(level.getServer(), NarutoNpcVariant.ITACHI) == null,
                        "An unloaded reservation prevents fallback spawning");
            } finally {
                population.unregister(reserved);
            }
            h.assertFalse(SquadManager.recruit(half, canonical, false), "Half Kage cannot recruit a roster NPC");
            call(aki, NarutoNpcVariant.KISAME);
            h.assertTrue(aki.getUUID().equals(canonical.getCommanderUuid()), "Akatsuki summons the canonical NPC");
            call(swords, NarutoNpcVariant.KISAME);
            h.assertFalse(SquadManager.recruit(swords, canonical, false), "A second manager cannot recruit a shared NPC");
            h.assertTrue(aki.getUUID().equals(canonical.getCommanderUuid()) && manual.getCommanderUuid() == null,
                    "A second manager cannot overwrite the commander or summon a copy");
            canonical.clearOrder(aki);
            call(swords, NarutoNpcVariant.KISAME);
            h.assertTrue(swords.getUUID().equals(canonical.getCommanderUuid()), "Both rosters summon the same UUID");
        } finally {
            canonical.discard();
            manual.discard();
        }
        h.succeed();
    }

    private static void call(FakePlayer kage, NarutoNpcVariant variant) {
        AffiliationRosterManager.call(kage, new ServerboundAffiliationCallPacket(
                ServerboundAffiliationCallPacket.Type.NPC, variant.key()));
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = BATCH)
    public static void diplomacyAndTargeting(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer swords = player(h, "Swords", NinjaRank.KAGE), other = player(h, "OtherSwords", NinjaRank.KAGE);
        FakePlayer sound = player(h, "Sound", NinjaRank.KAGE), aki = player(h, "Akatsuki", NinjaRank.KAGE);
        FakePlayer neutral = player(h, "Neutral", NinjaRank.JONIN);
        PlayerNinjaProgressData.setOrganization(swords, "seven_swordsmen");
        PlayerNinjaProgressData.setOrganization(other, "seven_swordsmen");
        PlayerNinjaProgressData.setOrganization(sound, "sound");
        PlayerNinjaProgressData.setOrganization(aki, "akatsuki");
        NarutoNpcEntity kisame = npc(h, NarutoNpcVariant.KISAME), sui = npc(h, NarutoNpcVariant.SUIGETSU);
        NarutoNpcEntity sword = npc(h, NarutoNpcVariant.FUGUKI_SUIKAZAN);
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        arrow.setOwner(swords);
        h.assertTrue(VillageAffiliation.areProtectedAllies(level, swords, other)
                && VillageAffiliation.areProtectedAllies(level, arrow, other)
                && VillageAffiliation.areProtectedAllies(level, arrow, kisame), "Direct and projectile allies");
        LivingAttackEvent direct = new LivingAttackEvent(other, level.damageSources().playerAttack(swords), 2.0F);
        LivingAttackEvent projectile = new LivingAttackEvent(kisame, level.damageSources().arrow(arrow, swords), 2.0F);
        NarutoShinobiNationsEvents.onLivingAttack(direct);
        NarutoShinobiNationsEvents.onLivingAttack(projectile);
        h.assertTrue(direct.isCanceled() && projectile.isCanceled(), "Friendly fire is canceled by the damage handler");
        h.assertTrue(VillageAffiliation.areProtectedAllies(level, aki, kisame)
                && VillageAffiliation.areProtectedAllies(level, sound, sui)
                && VillageAffiliation.areProtectedAllies(level, swords, sui), "Both rosters protect shared NPCs");
        h.assertFalse(VillageAffiliation.areProtectedAllies(level, aki, sword)
                || VillageAffiliation.areProtectedAllies(level, swords, sound), "Shared members do not link organizations");
        h.assertTrue(NarutoNpcDiplomacy.areAllied(kisame.getVariant(), sword.getVariant())
                && NarutoNpcDiplomacy.areNaturalEnemies(NarutoNpcVariant.ITACHI, sword.getVariant()),
                "Pairwise allies and primary organization hostility");
        h.assertTrue(NarutoNpcDiplomacy.shareResponseGroup(NarutoNpcVariant.KISAME, NarutoNpcVariant.ITACHI)
                && !NarutoNpcDiplomacy.shareResponseGroup(NarutoNpcVariant.KISAME, sword.getVariant())
                && NarutoNpcDiplomacy.shareResponseGroup(NarutoNpcVariant.ZABUZA, NarutoNpcVariant.HAKU),
                "Backup follows primary alliance and the Zabuza/Haku pair");
        h.assertTrue(sword.grudgeGroup().equals("SEVEN_SWORDSMEN") && kisame.grudgeGroup().equals("AKATSUKI"),
                "Grudges follow primary alliance");
        h.assertFalse(sword.isHostileTo(neutral) || sword.isHostileTo(swords), "Ordinary NPCs spare neutrals and members");
        PlayerNinjaProgressData.setFormerVillage(neutral, ShinobiVillage.MIST);
        h.assertTrue(sword.isHostileTo(neutral), "A former villager is fair game");
        sword.setTarget(swords);
        h.assertTrue(sword.getTarget() == null, "Ordinary targeting honors roster protection");
        sword.getPersistentData().putUUID("NsnSpar", swords.getUUID());
        SageTraining.data(swords).putUUID("SparWith", sword.getUUID());
        h.assertTrue(sword.isHostileTo(swords), "The sage spar predicate takes precedence");
        sword.getPersistentData().remove("NsnSpar");
        sword.getPersistentData().putBoolean("NsnStoryFoe", true);
        h.assertTrue(sword.isHostileTo(swords) && !VillageAffiliation.areProtectedAllies(level, arrow, sword),
                "The story foe marker overrides roster membership");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = BATCH)
    public static void homesAndLegacyIndex(GameTestHelper h) {
        var home = ShinobiMapZones.Zone.SEVEN_SWORDSMEN_HIDEOUT;
        for (var zone : ShinobiMapZones.Zone.values()) {
            if (zone == home) continue;
            int buffer = zone.majorVillage() ? 100 : 0;
            h.assertTrue(home.maxX() < zone.minX() - buffer || home.minX() > zone.maxX() + buffer
                    || home.maxZ() < zone.minZ() - buffer || home.minZ() > zone.maxZ() + buffer, "Separated from " + zone);
        }
        h.assertTrue(ShinobiMapZones.insidePlayableMap(new BlockPos(home.minX(), 0, home.minZ()))
                && ShinobiMapZones.insidePlayableMap(new BlockPos(home.maxX(), 0, home.maxZ()))
                && !ShinobiMapZones.isWilderness(home.horizontalCenter()) && !home.majorVillage(), "Hideout bounds");
        h.assertTrue(BuiltInOrganization.SEVEN_SWORDSMEN.roster().stream()
                .filter(v -> NarutoNpcSpawnManager.uniqueHome(v) == home).count() == 9, "Nine primary Swordsmen");
        h.assertTrue(BuiltInOrganization.SOUND.roster().stream().allMatch(
                v -> NarutoNpcSpawnManager.uniqueHome(v) == ShinobiMapZones.Zone.SOUND_HIDEOUT), "Fifteen primary Sound members");
        h.assertTrue(NarutoNpcSpawnManager.uniqueHome(NarutoNpcVariant.KISAME) == ShinobiMapZones.Zone.AKATSUKI_HIDEOUT
                && NarutoNpcSpawnManager.uniqueHome(NarutoNpcVariant.PAIN) == ShinobiMapZones.Zone.AMEGAKURE
                && NarutoNpcSpawnManager.uniqueHome(NarutoNpcVariant.KONAN) == ShinobiMapZones.Zone.AMEGAKURE,
                "Akatsuki and Amegakure home exceptions");

        UUID uuid = UUID.randomUUID(), owned = UUID.randomUUID(), working = UUID.randomUUID();
        CompoundTag saved = new CompoundTag(), entry = new CompoundTag();
        ListTag members = new ListTag();
        entry.putUUID("Uuid", uuid);
        entry.putString("Variant", "chojuro");
        entry.putString("Village", ShinobiVillage.MIST.key());
        members.add(entry);
        saved.put("Members", members);
        NarutoNpcPopulationData population = NarutoNpcPopulationData.load(saved);
        h.assertTrue(uuid.equals(population.uniqueOwner(NarutoNpcVariant.CHOJURO))
                && population.population(ShinobiVillage.MIST) == 0, "Legacy index retains UUID and clears Mist charge");

        CompoundTag rosterTag = new CompoundTag();
        ListTag entries = new ListTag(), orders = new ListTag();
        for (UUID id : List.of(uuid, owned, working)) {
            CompoundTag row = new CompoundTag(), order = new CompoundTag();
            row.putUUID("Id", id);
            row.putString("Village", ShinobiVillage.MIST.key());
            row.putString("Dimension", "minecraft:overworld");
            row.putBoolean("Squad", id.equals(owned));
            if (id.equals(working)) row.putInt("Zone", 1);
            entries.add(row);
            order.putUUID("Id", id);
            orders.add(order);
        }
        rosterTag.put("Entries", entries);
        rosterTag.put("Orders", orders);
        VillageRosterData roster = VillageRosterData.load(rosterTag);
        roster.forgetIdleMist(uuid);
        roster.forgetIdleMist(owned);
        roster.forgetIdleMist(working);
        h.assertTrue(roster.entry(uuid) == null && roster.entry(owned) != null && roster.entry(working) != null
                && roster.save(new CompoundTag()).getList("Orders", 10).size() == 2, "Only idle Mist rows and orders are removed");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = BATCH)
    public static void migrationPreservesCanonicalEntity(GameTestHelper h) {
        ServerLevel level = h.getLevel().getServer().getLevel(ShinobiDimensions.SHINOBI_WORLD);
        h.assertTrue(level != null, "Shinobi World exists");
        var mist = ShinobiMapZones.Zone.KIRIGAKURE;
        var home = ShinobiMapZones.Zone.SEVEN_SWORDSMEN_HIDEOUT;
        BlockPos origin = new BlockPos(mist.horizontalCenter().getX(), 120, mist.horizontalCenter().getZ());
        NarutoNpcVariant variant = NarutoNpcVariant.JINPACHI_MUNASHI;
        NarutoNpcEntity original = ModEntities.NARUTO_NPC.get().create(level);
        original.setVariant(variant);
        original.moveTo(Vec3.atBottomCenterOf(origin));
        original.markNaturalShinobiSpawn();
        original.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
        original.setCustomName(Component.literal("Legacy swordsman"));
        original.setHealth(100);
        CompoundTag legacy = original.saveWithoutId(new CompoundTag());
        legacy.remove("OrganizationHomeMigrated");
        NarutoNpcEntity migrated = ModEntities.NARUTO_NPC.get().create(level);
        migrated.load(legacy.copy());
        NarutoWorldData data = NarutoWorldData.get(level);
        NarutoWorldData deaths = NarutoWorldData.get(level.getServer().overworld());
        NarutoNpcVariant unrelated = NarutoNpcVariant.AMEYURI_RINGO;
        boolean alreadyKilled = deaths.wasKilled(unrelated);
        deaths.markKilled(unrelated);
        int mistCount = data.naturalPopulation(mist), newCount = data.naturalPopulation(home);
        data.recordNaturalSpawn(mist);
        level.getChunkAt(origin);
        h.assertTrue(level.addFreshEntity(migrated), "Legacy NPC admitted");
        var border = level.getWorldBorder();
        double oldSize = border.getSize();
        double centerX = border.getCenterX(), centerZ = border.getCenterZ();
        // The bundled shoreline is north of the zone's open-water center.
        int chunkX = 116, chunkZ = -59;
        boolean forcing = false;
        try {
            border.setCenter(origin.getX(), origin.getZ());
            border.setSize(48);
            migrated.migrateOrganizationHome(level);
            h.assertTrue(migrated.blockPosition().equals(origin) && data.naturalPopulation(mist) == mistCount + 1,
                    "Unavailable destination leaves the entity and natural count intact");
            border.setCenter(centerX, centerZ);
            border.setSize(oldSize);
            forcing = level.setChunkForced(chunkX, chunkZ, true);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) level.getChunk(chunkX + dx, chunkZ + dz);
            }
            FakePlayer owner = player(h, "MistOwner", NinjaRank.KAGE);
            migrated.assignOrder(owner, NarutoNpcEntity.ShinobiOrder.NONE, null);
            migrated.migrateOrganizationHome(level);
            h.assertTrue(migrated.blockPosition().equals(origin), "An assigned canonical NPC stays in place");
            migrated.clearOrder(owner);
            NarutoNpcEntity manual = ModEntities.NARUTO_NPC.get().create(level);
            manual.load(legacy.copy());
            manual.setUUID(UUID.randomUUID());
            manual.markManualSpawn();
            manual.migrateOrganizationHome(level);
            h.assertTrue(manual.blockPosition().equals(origin), "Manual NPC stays in place");

            for (int i = 0; i < 128 && !home.contains(migrated.blockPosition()); i++) migrated.migrateOrganizationHome(level);
            h.assertTrue(home.contains(migrated.blockPosition()) && migrated.getUUID().equals(original.getUUID())
                    && migrated.getUUID().equals(data.uuid(variant)) && migrated.blockPosition().equals(data.position(variant)),
                    "Bundled hideout terrain supports the canonical NPC with tracked UUID and position intact");
            h.assertTrue(migrated.getMainHandItem().is(Items.GOLDEN_SWORD)
                    && migrated.getCustomName().getString().equals("Legacy swordsman") && migrated.getHealth() == 100,
                    "Migration preserves equipment, name and health");
            h.assertTrue(data.naturalPopulation(mist) == mistCount && data.naturalPopulation(home) == newCount + 1
                    && deaths.wasKilled(unrelated), "Natural counts transfer without changing death history");

            CompoundTag saved = migrated.saveWithoutId(new CompoundTag());
            NarutoNpcEntity reloaded = ModEntities.NARUTO_NPC.get().create(level);
            reloaded.load(saved);
            reloaded.moveTo(Vec3.atBottomCenterOf(origin));
            reloaded.migrateOrganizationHome(level);
            h.assertTrue(saved.getBoolean("OrganizationHomeMigrated") && reloaded.blockPosition().equals(origin)
                    && data.naturalPopulation(home) == newCount + 1, "Save/reload prevents a second migration");

            NarutoNpcEntity summoned = AffiliationRosterManager.moveNpc(migrated, h.getLevel(),
                    h.absolutePos(new BlockPos(3, 2, 3)));
            try {
                h.assertTrue(summoned != null && summoned.level() == h.getLevel()
                        && summoned.getUUID().equals(migrated.getUUID()), "Summons keeps the canonical UUID across dimensions");
                h.assertTrue(!data.wasSpawned(variant) && deaths.isAlive(variant)
                        && !deaths.wasKilled(variant), "Transferring the tracked position does not record a death");
            } finally {
                if (summoned != null && summoned != migrated) summoned.discard();
            }
        } finally {
            border.setCenter(centerX, centerZ);
            border.setSize(oldSize);
            if (forcing) level.setChunkForced(chunkX, chunkZ, false);
            if (!alreadyKilled) deaths.revived(unrelated);
            migrated.discard();
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = BATCH)
    public static void hireContractsAndCanonicalOccupancy(GameTestHelper h) {
        var aki = ShinobiHire.Org.AKATSUKI;
        var swords = ShinobiHire.Org.SWORDSMEN;
        var sound = ShinobiHire.Org.SOUND;
        h.assertTrue(aki.members.size() == 10 && !aki.members.contains(NarutoNpcVariant.YAHIKO)
                && ShinobiHire.price(aki, 1, 7) == 360 && ShinobiHire.price(aki, 10, 7) == 2700
                && ShinobiHire.price(aki, 10, 90) == 27772, "Akatsuki prices and hire roster are stable");
        h.assertTrue(swords.members.size() == 11 && ShinobiHire.price(swords, 11, 7) == 1980
                && sound.members.size() == 15 && ShinobiHire.price(sound, 15, 7) == 4050, "Expanded full-roster discounts");
        ShinobiHire.Data contracts = new ShinobiHire.Data();
        long until = 24000;
        contracts.contracts.add(new ShinobiHire.Contract("leaf", "swordsmen", List.of("kisame", "suigetsu"),
                UUID.randomUUID(), until));
        var reloaded = ShinobiHire.Data.load(contracts.save(new CompoundTag()));
        h.assertTrue(reloaded.contracts.equals(contracts.contracts) && ShinobiHire.Org.fromKey("swordsmen") == swords,
                "Legacy Swordsmen contract data survives reload");
        h.assertTrue(aki.members.contains(NarutoNpcVariant.KISAME) && sound.members.contains(NarutoNpcVariant.SUIGETSU)
                && ShinobiHire.Org.TAKA.members.contains(NarutoNpcVariant.SUIGETSU)
                && reloaded.busy(NarutoNpcVariant.KISAME, until) && reloaded.busy(NarutoNpcVariant.SUIGETSU, until)
                && !reloaded.busy(NarutoNpcVariant.SUIGETSU, until + 1), "Busy by variant across tabs until expiry");

        ServerLevel level = h.getLevel();
        NarutoNpcEntity hiredOnly = npc(h, NarutoNpcVariant.GOZU);
        hiredOnly.getPersistentData().putLong(ShinobiHire.UNTIL, until);
        h.assertTrue(level.addFreshEntity(hiredOnly), "Hire can arrive before the natural NPC");
        hiredOnly.die(level.damageSources().generic());
        hiredOnly.discard();
        h.assertFalse(NarutoWorldData.get(level).wasSpawned(NarutoNpcVariant.GOZU)
                || NarutoWorldData.get(level.getServer().overworld()).wasKilled(NarutoNpcVariant.GOZU),
                "A hire cannot create a canonical spawn or death record");
        NarutoNpcEntity canonical = npc(h, NarutoNpcVariant.RINJI), hire = npc(h, NarutoNpcVariant.RINJI);
        hire.getPersistentData().putLong(ShinobiHire.UNTIL, until);
        h.assertTrue(!ShinobiHire.expired(hire, until) && ShinobiHire.expired(hire, until + 1), "Hired entity expiry cutoff");
        h.assertTrue(level.addFreshEntity(canonical) && level.addFreshEntity(hire), "Contract NPC coexists with canonical");
        try {
            hire.die(level.damageSources().generic());
            NarutoWorldData world = NarutoWorldData.get(level);
            h.assertTrue(world.isAlive(NarutoNpcVariant.RINJI) && canonical.getUUID().equals(world.uuid(NarutoNpcVariant.RINJI))
                    && canonical.getUUID().equals(NarutoNpcPopulationData.get(level.getServer()).uniqueOwner(NarutoNpcVariant.RINJI))
                    && !NarutoWorldData.get(level.getServer().overworld()).wasKilled(NarutoNpcVariant.RINJI),
                    "Contract death leaves canonical occupancy and death state intact");
        } finally {
            hire.discard();
            canonical.discard();
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", batch = BATCH)
    public static void organizationPacketsRoundTrip(GameTestHelper h) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (var action : List.of(ServerboundAffiliationActionPacket.Action.JOIN_AKATSUKI,
                    ServerboundAffiliationActionPacket.Action.JOIN_SEVEN_SWORDSMEN,
                    ServerboundAffiliationActionPacket.Action.JOIN_SOUND)) {
                var request = new ServerboundAffiliationActionPacket(action, "");
                ServerboundAffiliationActionPacket.encode(request, buffer);
                h.assertTrue(request.equals(ServerboundAffiliationActionPacket.decode(buffer)), "Join action round-trip");
                buffer.clear();
            }
            for (String key : List.of("", "akatsuki", "seven_swordsmen", "sound")) {
                UUID uuid = UUID.randomUUID();
                var roster = new ClientboundAffiliationRosterPacket("Roster", !key.isEmpty(),
                        List.of(new ClientboundAffiliationRosterPacket.PlayerEntry(uuid, "Member")),
                        List.of(new ClientboundAffiliationRosterPacket.NpcEntry("kisame", true)), key);
                ClientboundAffiliationRosterPacket.encode(roster, buffer);
                h.assertTrue(roster.equals(ClientboundAffiliationRosterPacket.decode(buffer)), "Roster packet round-trip");
                buffer.clear();
                var access = new ClientboundVillageStorageAccessPacket("Storage", 8,
                        List.of(new VillageStorageData.AccessEntry(uuid, "Member", false, 3, true)), key);
                ClientboundVillageStorageAccessPacket.encode(access, buffer);
                h.assertTrue(access.equals(ClientboundVillageStorageAccessPacket.decode(buffer)), "Access packet round-trip");
                buffer.clear();
            }
        } finally {
            buffer.release();
        }
        h.succeed();
    }
}
