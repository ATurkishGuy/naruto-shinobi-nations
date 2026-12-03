package org.narutoshinobinations.mod;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * A work block, one for each job: placed on the village's land by the Kage (or those who run the workers), it makes
 * a work zone of that job around itself (a gatherer's or courier's needs no area). Right-click: its screen (the
 * zone's name and size, who works there and how many, the workers' names). Broken: the zone is gone.
 */
public final class WorkSiteBlock extends BaseEntityBlock {
    static final int RADIUS = 8;
    private final WorkZoneData.Job job;

    public WorkSiteBlock(WorkZoneData.Job job, Properties properties) {
        super(properties);
        this.job = job;
    }

    public WorkZoneData.Job job() {
        return job;
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.BlockGetter level,
            java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(ModText.text("tooltip.work_site." + job.key()).withStyle(net.minecraft.ChatFormatting.AQUA));
        tooltip.add(ModText.text("tooltip.work_site").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!(level instanceof ServerLevel server) || !(level.getBlockEntity(pos) instanceof Entity site)) return;
        String problem = null;
        if (!(placer instanceof ServerPlayer player)) {
            problem = "not_allowed";
        } else if (!WorkZones.canManageWork(player)) {
            problem = "not_allowed";
        } else if (job == WorkZoneData.Job.REPAIR) {
            // repair has no area of its own (it is always the whole village land): this block opens it
            player.displayClientMessage(ModText.text("message.work_site.repair_block"), true);
        } else {
            String village = ShinobiWorkforceData.villageKey(player);
            // inside the area marked with the work wand: that area is the zone; else the usual square around the block
            BoundingBox marked = job.roaming() ? null : WorkWandItem.box(player);
            boolean fromWand = marked != null && pos.getX() >= marked.minX() && pos.getX() <= marked.maxX()
                    && pos.getZ() >= marked.minZ() && pos.getZ() <= marked.maxZ();
            BoundingBox box = job.roaming() ? null : fromWand ? WorkZones.wandSiteBox(job, pos, marked) : WorkZones.siteBox(job, pos, RADIUS);
            java.util.Set<Long> area = box == null ? java.util.Set.of() : WorkZones.chunksOf(box);
            if (!job.roaming() && !player.hasPermissions(2)) problem = WorkZones.landProblem(server, village, area);
            if (job.roaming() && !player.hasPermissions(2) && !village.equals(VillageLandData.get(server).ownerAt(pos))) problem = "not_village_land";
            if (problem == null) {
                WorkZoneData data = WorkZoneData.get(server.getServer());
                WorkZoneData.Zone zone = data.create("", job, village, player.getUUID(), server.dimension());
                zone.name = ModText.text("work.job." + job.key()).getString() + " #" + zone.id;
                zone.site = pos.immutable();
                zone.box = box;
                zone.chunks.addAll(area);
                zone.buildFarm = job == WorkZoneData.Job.FARM; // a farm block means "make me a farm here"
                data.changed();
                site.zone = zone.id;
                site.setChanged();
                if (fromWand) {
                    ItemStack wand = WorkWandItem.find(player); // the marked area is used up
                    if (wand.hasTag()) {
                        wand.getTag().remove("Box");
                        wand.getTag().remove("CornerA");
                    }
                    player.displayClientMessage(ModText.text("message.work_site.made_wand", zone.name, box.getXSpan(), box.getZSpan()), true);
                } else {
                    player.displayClientMessage(ModText.text("message.work_site.made", zone.name), true);
                }
            }
        }
        if (problem != null) {
            if (placer instanceof Player player) {
                player.displayClientMessage(ModText.text("message.work_zone." + problem), true);
                if (!player.getAbilities().instabuild) {
                    ItemStack back = new ItemStack(asItem());
                    if (!player.getInventory().add(back)) player.drop(back, false);
                }
            }
            level.removeBlock(pos, false);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer server) || !(level.getBlockEntity(pos) instanceof Entity site)) return InteractionResult.PASS;
        if (job == WorkZoneData.Job.REPAIR) {   // the village's repair, on the N screen's repair tab
            if (!WorkZones.canManageWork(server)) {
                server.displayClientMessage(ModText.text("message.work_zone.not_allowed"), true);
                return InteractionResult.CONSUME;
            }
            WorkZones.sync(server);
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> server), new OpenPacket(-1));
            return InteractionResult.CONSUME;
        }
        WorkZoneData.Zone zone = WorkZoneData.get(server.getServer()).zone(site.zone);
        if (zone == null) {
            server.displayClientMessage(ModText.text("message.work_zone.no_zone"), true);
            return InteractionResult.CONSUME;
        }
        if (!WorkZones.canManage(server, zone)) {
            server.displayClientMessage(ModText.text("message.work_zone.not_allowed"), true);
            return InteractionResult.CONSUME;
        }
        WorkZones.sync(server);
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> server), new OpenPacket(zone.id));
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof Entity site) {
            WorkZones.deleteZone(server, site.zone);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    /** Remembers the zone it made. */
    public static final class Entity extends BlockEntity {
        int zone;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlockEntities.WORK_SITE.get(), pos, state);
        }

        public int zone() {
            return zone;
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.putInt("Zone", zone);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            zone = tag.getInt("Zone");
        }
    }

    /** Server → client: open the work block's screen for this zone. */
    public record OpenPacket(int zone) {
        public static void encode(OpenPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.zone);
        }

        public static OpenPacket decode(FriendlyByteBuf buffer) {
            return new OpenPacket(buffer.readVarInt());
        }

        public static void handle(OpenPacket packet, Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> ClientHandler.open(packet.zone));
            context.get().setPacketHandled(true);
        }
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientHandler {
        static void open(int zone) {
            org.narutoshinobinations.mod.client.WorkforceScreen.openZone(zone);   // one screen: N, on this job's tab
        }
    }
}
