package org.narutoshinobinations.mod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Shinobi armor sets, the land wands' repair areas and the work block on a wand-marked area. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShinobiArmorGameTests {
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "armor_sets")
    public static void everySetIsWholeAndStrong(GameTestHelper h) {
        for (ShinobiArmorSet set : ShinobiArmorSet.values()) {
            for (String kind : new String[] {"geo/armor/%s.geo.json", "textures/armor/%s.png"}) {
                String path = "/assets/naruto_shinobi_nations/" + kind.formatted(set.key());
                h.assertTrue(ShinobiArmorSet.class.getResource(path) != null, "Missing " + path);
            }
            for (ArmorItem.Type type : ShinobiArmorSet.TYPES) {
                ArmorItem item = (ArmorItem) set.item(type);
                h.assertTrue(item.getType() == type && item.getDefense() >= ArmorMaterials.NETHERITE.getDefenseForType(type),
                        set.key() + " " + type + " protects at least like netherite");
                h.assertTrue(item.getMaxDamage(new ItemStack(item)) >= 2 * ArmorMaterials.NETHERITE.getDurabilityForType(type)
                        && item.getToughness() > ArmorMaterials.NETHERITE.getToughness()
                        && set.tier().getKnockbackResistance() >= 2 * ArmorMaterials.NETHERITE.getKnockbackResistance(),
                        set.key() + " " + type + " lasts twice as long as netherite and is tougher");
            }
        }
        h.assertTrue(ShinobiArmorSet.Tier.LEGENDARY.getDefenseForType(ArmorItem.Type.CHESTPLATE) == 11
                && ShinobiArmorSet.Tier.CHARACTER.getDefenseForType(ArmorItem.Type.HELMET) == 5, "Tier values by piece");
        // a full set lets through at most half of what reaches netherite; a torn piece stops nothing
        NarutoNpcEntity wearer = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        h.assertTrue(ShinobiArmorSet.damageFactor(wearer) == 1.0F, "No armor: the whole blow");
        for (ArmorItem.Type type : ShinobiArmorSet.TYPES) wearer.setItemSlot(type.getSlot(), new ItemStack(ShinobiArmorSet.LEAF_GENIN.item(type)));
        h.assertTrue(Math.abs(ShinobiArmorSet.damageFactor(wearer) - 0.5F) < 0.001F, "Rank set: half");
        ItemStack tornChest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        tornChest.setDamageValue(tornChest.getMaxDamage() - 1);
        h.assertTrue(Math.abs(ShinobiArmorSet.damageFactor(wearer) - 0.7F) < 0.001F, "A torn chestplate stops nothing");
        for (ArmorItem.Type type : ShinobiArmorSet.TYPES) wearer.setItemSlot(type.getSlot(), new ItemStack(ShinobiArmorSet.MADARA.item(type)));
        h.assertTrue(Math.abs(ShinobiArmorSet.damageFactor(wearer) - 0.4F) < 0.001F, "Legendary set: 60% stopped");
        wearer.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "armor_torn")
    public static void wornOutArmorIsTornNotBroken(GameTestHelper h) {
        ItemStack chest = new ItemStack(ShinobiArmorSet.AKATSUKI.item(ArmorItem.Type.CHESTPLATE));
        h.assertTrue(chest.getAttributeModifiers(EquipmentSlot.CHEST).containsKey(Attributes.ARMOR), "Whole: it protects");
        int allowed = ((ShinobiArmorItem) chest.getItem()).damageItem(chest, 1_000_000, null, broken -> { });
        h.assertTrue(allowed == chest.getMaxDamage() - 1, "Damage stops one short of breaking");
        chest.setDamageValue(allowed);
        h.assertTrue(ShinobiArmorItem.torn(chest) && !chest.getAttributeModifiers(EquipmentSlot.CHEST).containsKey(Attributes.ARMOR),
                "Torn: no protection");
        h.assertTrue(((ShinobiArmorItem) chest.getItem()).damageItem(chest, 5, null, broken -> { }) == 0, "Torn takes no more damage");
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "armor_npc_sets")
    public static void shinobiWearTheirOwnSet(GameTestHelper h) {
        h.assertTrue(ShinobiArmorSet.forNpc(NarutoNpcVariant.KAKASHI) == ShinobiArmorSet.KAKASHI, "Kakashi");
        h.assertTrue(ShinobiArmorSet.forNpc(NarutoNpcVariant.DEIDARA) == ShinobiArmorSet.AKATSUKI, "Akatsuki members");
        h.assertTrue(ShinobiArmorSet.forNpc(NarutoNpcVariant.LEAF_GENIN) == ShinobiArmorSet.LEAF_GENIN, "Rank gear");
        h.assertTrue(ShinobiArmorSet.forNpc(NarutoNpcVariant.SAND_JONIN) == ShinobiArmorSet.SAND_JONIN, "Village vest");
        h.assertTrue(ShinobiArmorSet.forNpc(NarutoNpcVariant.ZABUZA) == ShinobiArmorSet.ZABUZA
                && ShinobiArmorSet.forNpc(NarutoNpcVariant.KISAME) == ShinobiArmorSet.KISAME
                && ShinobiArmorSet.forNpc(NarutoNpcVariant.OROCHIMARU) == ShinobiArmorSet.OROCHIMARU,
                "Character sets take precedence over organization sets");
        h.assertTrue(ShinobiArmorSet.forNpc(NarutoNpcVariant.CHOJURO) == ShinobiArmorSet.MIST_JONIN,
                "Swordsmen without a character set use Mist rank armor");
        h.assertTrue(ShinobiArmorSet.forNpc(NarutoNpcVariant.GOZU) == ShinobiArmorSet.SOUND_JONIN,
                "Sound members without a character set use Sound rank armor");
        h.assertTrue(ShinobiArmorSet.forNpc(NarutoNpcVariant.MIFUNE) == ShinobiArmorSet.SAMURAI, "Samurai");
        h.assertTrue(ShinobiArmorSet.forNpc(NarutoNpcVariant.SHINOBI_WORKER) == null, "Workers have none");
        for (NarutoNpcVariant variant : NarutoNpcVariant.values()) ShinobiArmorSet.forNpc(variant); // never throws
        NarutoNpcEntity npc = ModEntities.NARUTO_NPC.get().create(h.getLevel());
        npc.setVariant(NarutoNpcVariant.ITACHI);
        npc.dressInOwnSet();
        h.assertTrue(npc.getItemBySlot(EquipmentSlot.CHEST).is(ShinobiArmorSet.ITACHI.item(ArmorItem.Type.CHESTPLATE))
                && npc.displayArmor(EquipmentSlot.CHEST).is(ShinobiArmorSet.ITACHI.item(ArmorItem.Type.CHESTPLATE)), "Its set is worn for real");
        npc.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        npc.dressInOwnSet();
        h.assertTrue(npc.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && npc.displayArmor(EquipmentSlot.CHEST).isEmpty(),
                "Taken off, it stays off and is not drawn");
        npc.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        h.assertTrue(npc.displayArmor(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "What it wears shows");
        npc.discard();
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 60, batch = "armor_repair_areas")
    public static void repairSkipsUntouchableColumns(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "AreaBoss"));
        WorkZoneData data = WorkZoneData.get(level.getServer());
        String village = "test:" + UUID.randomUUID();
        WorkZoneData.Zone zone = data.create("test", WorkZoneData.Job.REPAIR, village, player.getUUID(), level.dimension());
        zone.box = BoundingBox.fromCorners(h.absolutePos(new BlockPos(1, 1, 1)), h.absolutePos(new BlockPos(3, 2, 3)));
        h.setBlock(new BlockPos(1, 1, 1), Blocks.STONE_BRICKS);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE_BRICKS);
        h.assertTrue(RepairJob.save(level, zone, "current") == null, "Saved");
        // a broken block in an untouchable column is left alone
        h.setBlock(new BlockPos(3, 1, 3), Blocks.AIR);
        BlockPos broken = h.absolutePos(new BlockPos(3, 1, 3));
        RepairJob.Snapshot snapshot = RepairJob.load(level, zone, "current");
        h.assertTrue(RepairJob.wrong(level, zone, snapshot, broken), "Broken: to be repaired");
        data.untouchableAreas(village).add(new int[] {broken.getX(), broken.getZ(), broken.getX(), broken.getZ()});
        h.assertTrue(!RepairJob.wrong(level, zone, snapshot, broken) && data.untouchableColumn(village, broken.getX(), broken.getZ()),
                "Untouchable at any height");
        data.untouchableAreas(village).clear();
        data.setRepairOff(village, true);
        h.assertTrue(data.repairOff(village), "Repair can be switched off");
        data.setRepairOff(village, false);
        RepairJob.delete(level, zone, "current");
        data.remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "armor_walk_to_store")
    public static void aToolIsTakenOnlyBesideTheChest(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "WalkBoss"));
        h.setBlock(new BlockPos(1, 2, 1), Blocks.CHEST);
        BlockPos chestPos = h.absolutePos(new BlockPos(1, 2, 1));
        net.minecraft.world.Container chest = (net.minecraft.world.Container) level.getBlockEntity(chestPos);
        chest.setItem(0, new ItemStack(Items.IRON_HOE));
        NarutoNpcEntity npc = ShinobiWorkerContractItem.hire(level, player, h.absolutePos(new BlockPos(5, 2, 1)));
        npc.setNoAi(true);
        WorkZoneData data = WorkZoneData.get(level.getServer());
        WorkZoneData.Zone zone = data.create("test", WorkZoneData.Job.FARM, "test:" + UUID.randomUUID(), player.getUUID(), level.dimension());
        zone.outputChest = chestPos;
        boolean far = WorkerJobs.take(level, npc, zone, npc.workState(), WorkerJobs::isHoe, 1, "message.work.need_hoe");
        h.assertTrue(!far && chest.getItem(0).is(Items.IRON_HOE), "Four blocks away: it has to walk, the hoe stays in the chest");
        npc.moveTo(chestPos.getX() + 1.5D, chestPos.getY(), chestPos.getZ() + 0.5D);
        boolean beside = WorkerJobs.take(level, npc, zone, npc.workState(), WorkerJobs::isHoe, 1, "message.work.need_hoe");
        h.assertTrue(beside && chest.getItem(0).isEmpty() && WorkerJobs.has(npc, WorkerJobs::isHoe), "Beside the chest: it takes the hoe");
        h.assertTrue(VillageStorageData.TIER_COUNT == 16 && VillageStorageData.unlockCost(1) == 512
                && VillageStorageData.unlockCost(16) == 512 && VillageStorageData.unlockCost(17) == Integer.MAX_VALUE, "Sixteen tiers, one price");
        npc.discard();
        data.remove(zone.id);
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "fx_assets")
    public static void sageBeastsHaveTheirModels(GameTestHelper h) {
        for (SageBeastEntity.Kind kind : SageBeastEntity.Kind.values()) {
            h.assertTrue(ShinobiArmorSet.class.getResource("/assets/naruto_shinobi_nations/geo/summon/" + kind.key() + ".geo.json") != null
                    && ModItems.SAGE_BEAST_EGGS.get(kind).get() != null, "Sage beast model and egg: " + kind.key());
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "armor_wand_site")
    public static void workBlockTakesTheWandArea(GameTestHelper h) {
        BoundingBox marked = new BoundingBox(10, 64, 20, 40, 64, 31);
        BoundingBox box = WorkZones.wandSiteBox(WorkZoneData.Job.FARM, new BlockPos(12, 64, 22), marked);
        h.assertTrue(box.minX() == 10 && box.maxX() == 40 && box.minZ() == 20 && box.maxZ() == 31, "The marked area, wherever the block stands");
        BoundingBox usual = WorkZones.siteBox(WorkZoneData.Job.FARM, new BlockPos(12, 64, 22), 0);
        h.assertTrue(box.minY() == usual.minY() && box.maxY() == usual.maxY(), "With the usual floor and ceiling");
        h.succeed();
    }
}
