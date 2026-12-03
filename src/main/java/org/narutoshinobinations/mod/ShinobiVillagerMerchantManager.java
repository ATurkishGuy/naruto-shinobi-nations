package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

public final class ShinobiVillagerMerchantManager {
    private static final String MERCHANT_KEY = "NarutoShinobiNationsShinobiMerchant";
    private static final String MERCHANT_ZONE_KEY = "NarutoShinobiNationsMerchantZone";
    private static final String REFRESH_TIME_KEY = "NarutoShinobiNationsMerchantRefresh";
    private static final int TRACKER_PRICE = 96;

    private ShinobiVillagerMerchantManager() {
    }

    static boolean isManagedMerchant(Entity entity) {
        return entity.getPersistentData().getBoolean(MERCHANT_KEY);
    }

    public static void tick(ServerLevel level) {
        purgeLegacyBrokers(level);

        for (ServerPlayer player : level.players()) {
            ShinobiMapZones.Zone zone = ShinobiMapZones.at(player.blockPosition());
            if (zone == null || !zone.majorVillage() || VillageRuinData.get(level.getServer()).open(player.blockPosition())) {
                continue;
            }

            AABB area = player.getBoundingBox().inflate(72.0D, 32.0D, 72.0D);
            List<Villager> merchants = level.getEntitiesOfClass(
                    Villager.class,
                    area,
                    villager -> villager.getPersistentData().getBoolean(MERCHANT_KEY)
                            && zone.name().equals(villager.getPersistentData().getString(MERCHANT_ZONE_KEY))
            );

            Villager merchant = merchants.isEmpty() ? spawnMerchant(level, player, zone) : merchants.get(0);
            if (merchant != null) {
                refreshOffers(level, merchant, zone, false);
            }
        }
    }

    private static Villager spawnMerchant(ServerLevel level, ServerPlayer player, ShinobiMapZones.Zone zone) {
        BlockPos position = findSurfaceNear(level, player, zone);
        Villager merchant = EntityType.VILLAGER.create(level);
        if (merchant == null) {
            return null;
        }

        merchant.moveTo(
                position.getX() + 0.5D,
                position.getY(),
                position.getZ() + 0.5D,
                level.random.nextFloat() * 360.0F,
                0.0F
        );
        merchant.setVillagerData(merchant.getVillagerData()
                .setProfession(VillagerProfession.LIBRARIAN)
                .setLevel(5));
        merchant.setCustomName(Component.translatable(
                zone == ShinobiMapZones.Zone.KONOHA
                        ? "text.naruto_shinobi_nations.merchant.konoha"
                        : "text.naruto_shinobi_nations.merchant.shinobi"
        ));
        merchant.setCustomNameVisible(true);
        merchant.setPersistenceRequired();
        merchant.restrictTo(position, 18);
        merchant.getPersistentData().putBoolean(MERCHANT_KEY, true);
        merchant.getPersistentData().putString(MERCHANT_ZONE_KEY, zone.name());
        refreshOffers(level, merchant, zone, true);

        return level.addFreshEntity(merchant) ? merchant : null;
    }

    private static void refreshOffers(ServerLevel level, Villager merchant, ShinobiMapZones.Zone zone, boolean force) {
        CompoundTag data = merchant.getPersistentData();
        long refreshAt = data.getLong(REFRESH_TIME_KEY);
        if (!force && (level.getGameTime() < refreshAt || merchant.isTrading())) {
            return;
        }

        merchant.getOffers().clear();
        addOffer(merchant, 1, new ItemStack(ModItems.KUNAI.get(), 4));
        addOffer(merchant, 1, new ItemStack(ModItems.EXPLOSIVE_KUNAI.get(), 2));
        // farm animals for those who play with natural mob spawns off (spawn eggs always work)
        addOffer(merchant, 6, new ItemStack(net.minecraft.world.item.Items.COW_SPAWN_EGG));
        addOffer(merchant, 6, new ItemStack(net.minecraft.world.item.Items.SHEEP_SPAWN_EGG));
        addOffer(merchant, 5, new ItemStack(net.minecraft.world.item.Items.PIG_SPAWN_EGG));
        addOffer(merchant, 3, new ItemStack(net.minecraft.world.item.Items.CHICKEN_SPAWN_EGG));

        // the way into alchemy for those without a mentor (PLAN_CIRAKLIK_KIRALAMA_ANLASMA.md)
        addOffer(merchant, 48, new ItemStack(ModItems.WANDERER_NOTES.get()));
        addOffer(merchant, 96, new ItemStack(ModItems.ALCHEMY_SCROLL.get()));
        // the Herb Way (PLAN_SIMYA_FAZ4.md part 7): a few rare herbs to start a garden, soil, a bottle to wonder at
        addOffer(merchant, 12, new ItemStack(ModItems.MYSTERY_BOTTLE.get()));
        addOffer(merchant, 6, new ItemStack(ModItems.ALCHEMY_SOIL.get(), 4));
        addOffer(merchant, 6, new ItemStack(ModItems.HERBS.get(AlchemyHerbs.Herb.MOONFLOWER).get()));
        addOffer(merchant, 10, new ItemStack(ModItems.HERBS.get(AlchemyHerbs.Herb.CHAKRA_CRYSTAL).get()));
        addOffer(merchant, 16, new ItemStack(ModItems.RASENGAN_JUTSU.get()));
        addOffer(merchant, 16, new ItemStack(ModItems.CHIDORI_JUTSU.get()));
        addOffer(merchant, 16, new ItemStack(ModItems.TRANSFORMATION_TECHNIQUE_JUTSU.get()));
        addOffer(merchant, 16, new ItemStack(ModItems.KAGE_BUNSHIN_LEVEL_1_JUTSU.get()));
        addOffer(merchant, 32, new ItemStack(ModItems.KAGE_BUNSHIN_LEVEL_2_JUTSU.get()));
        addOffer(merchant, 64, new ItemStack(ModItems.KAGE_BUNSHIN_LEVEL_3_JUTSU.get()));
        addOffer(merchant, 128, new ItemStack(ModItems.KAGE_BUNSHIN_LEVEL_4_JUTSU.get()));

        NarutoWorldData worldData = NarutoWorldData.get(level);
        for (NarutoNpcVariant variant : NarutoNpcVariant.uniqueCharacters()) {
            BlockPos target = worldData.position(variant);
            if (target == null || !worldData.isAlive(variant)) {
                continue;
            }
            addOffer(merchant, TRACKER_PRICE, trackerCompass(variant, target));
        }

        data.putLong(REFRESH_TIME_KEY, level.getGameTime() + 600L);
    }

    private static ItemStack trackerCompass(NarutoNpcVariant variant, BlockPos position) {
        ItemStack compass = new ItemStack(Items.COMPASS);
        CompoundTag tag = compass.getOrCreateTag();
        tag.put("LodestonePos", NbtUtils.writeBlockPos(position));
        tag.putString("LodestoneDimension", ShinobiDimensions.SHINOBI_WORLD.location().toString());
        tag.putBoolean("LodestoneTracked", false);
        tag.putString("NarutoShinobiNationsTrackerTarget", variant.key());
        compass.setHoverName(ModText.text("item.tracker_compass", variant.displayComponent()));
        return compass;
    }

    private static void addOffer(Villager merchant, int ryoPrice, ItemStack result) {
        ItemStack firstCost = new ItemStack(ModItems.RYO.get(), Math.min(64, ryoPrice));
        if (ryoPrice <= 64) {
            merchant.getOffers().add(new MerchantOffer(firstCost, result, 9999, 0, 0.0F));
            return;
        }

        ItemStack secondCost = new ItemStack(ModItems.RYO.get(), Math.min(64, ryoPrice - 64));
        merchant.getOffers().add(new MerchantOffer(firstCost, secondCost, result, 9999, 0, 0.0F));
    }

    private static BlockPos findSurfaceNear(ServerLevel level, ServerPlayer player, ShinobiMapZones.Zone zone) {
        List<BlockPos> candidates = new ArrayList<>();
        for (int radius = 8; radius <= 24; radius += 4) {
            for (int dx = -radius; dx <= radius; dx += radius) {
                for (int dz = -radius; dz <= radius; dz += radius) {
                    int x = player.getBlockX() + dx;
                    int z = player.getBlockZ() + dz;
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    BlockPos candidate = new BlockPos(x, y, z);
                    if (ShinobiMapZones.at(candidate) == zone
                            && level.getBlockState(candidate).isAir()
                            && level.getBlockState(candidate.above()).isAir()) {
                        candidates.add(candidate);
                    }
                }
            }
        }
        return candidates.isEmpty() ? player.blockPosition() : candidates.get(level.random.nextInt(candidates.size()));
    }

    private static void purgeLegacyBrokers(ServerLevel level) {
        List<NarutoNpcEntity> brokers = new ArrayList<>();
        level.getAllEntities().forEach(entity -> {
            if (entity instanceof NarutoNpcEntity npc && npc.getVariant() == NarutoNpcVariant.MISSION_BROKER) {
                brokers.add(npc);
            }
        });
        brokers.forEach(NarutoNpcEntity::discard);
    }
}
