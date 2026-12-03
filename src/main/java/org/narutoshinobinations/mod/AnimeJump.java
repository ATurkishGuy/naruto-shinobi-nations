package org.narutoshinobinations.mod;

import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class AnimeJump {
    private record Request(long expires, boolean wood) {}
    private static final Map<ServerPlayer, Request> REQUESTS = new WeakHashMap<>();

    private AnimeJump() {}

    public static boolean canLaunch(Player player) {
        var jump = player.getEffect(MobEffects.JUMP);
        return player.isAlive() && player.onGround() && !player.isInWaterOrBubble()
                && !player.isInLava() && !player.isPassenger() && !player.isSpectator()
                && !player.getAbilities().flying && !player.isFallFlying() && !player.onClimbable()
                && ChakraWalkPhysics.attachedDirection(player) == null
                && (jump == null || jump.getAmplifier() >= 0);
    }

    public static void boost(Player player) {
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, HyotonChill.velocityForHeight(motion.y, 1.5), motion.z);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !canLaunch(player)
                || player.getDeltaMovement().y <= 0 || !consume(player, false)) return;
        boost(player);
        impact(player, player.position(), false);
    }

    static void woodTakeoff(ServerPlayer player, WoodHumanEntity wood) {
        if (consume(player, true)) impact(player, wood.position(), true);
    }

    private static boolean consume(ServerPlayer player, boolean wood) {
        Request request = REQUESTS.remove(player);
        return request != null && request.wood() == wood && request.expires() >= player.level().getGameTime();
    }

    private static void impact(ServerPlayer player, Vec3 origin, boolean wood) {
        int susanoo = SusanooManager.stage(player);
        int bijuu = BijuuManager.isControlledForm(player) ? PlayerBijuuData.activeStage(player) : 0;
        int training = PlayerSkillData.get(player, SkillType.JUMP);
        if (wood || susanoo > 0 || bijuu > 0) {
            training = Math.max(training, PlayerSkillData.get(player, SkillType.TRANSFORMATION_JUMP));
        }
        var strength = JumpImpact.strength(training, susanoo, bijuu, PlayerBijuuData.type(player) == BijuuType.JUUBI,
                wood, LegacySkillJutsuManager.gateStage(player), Senjutsu.active(player) ? Senjutsu.stage(player) : 0);
        var damage = JumpImpact.damageSurface(player, origin, strength);
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new Visual(player.getId(), origin, strength.wind(), damage.radius(), !wood, damage.fragments()));
    }

    public record Start() {
        public static void encode(Start packet, FriendlyByteBuf buffer) {}

        public static Start decode(FriendlyByteBuf buffer) {
            return new Start();
        }

        public static void handle(Start packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) {
                boolean wood = player.getVehicle() instanceof WoodHumanEntity mount && mount.isOwnedBy(player)
                        && mount.onGround() && !mount.isInWaterOrBubble();
                if (wood || canLaunch(player)) {
                    long now = player.level().getGameTime();
                    Request existing = REQUESTS.get(player);
                    if (existing == null || existing.expires() < now) {
                        REQUESTS.put(player, new Request(now + (wood ? 8 : 5), wood));
                    }
                }
            }
            context.setPacketHandled(true);
        }
    }

    public record Fragment(BlockPos position, int stateId) {}

    public record Visual(int entityId, Vec3 origin, float wind, float radius, boolean playerPose,
                         List<Fragment> fragments) {
        static final int MAX_FRAGMENTS = 42;
        public static void encode(Visual packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.entityId());
            buffer.writeDouble(packet.origin().x);
            buffer.writeDouble(packet.origin().y);
            buffer.writeDouble(packet.origin().z);
            buffer.writeFloat(packet.wind());
            buffer.writeFloat(packet.radius());
            buffer.writeBoolean(packet.playerPose());
            buffer.writeVarInt(packet.fragments().size());
            for (Fragment fragment : packet.fragments()) {
                buffer.writeBlockPos(fragment.position());
                buffer.writeVarInt(fragment.stateId());
            }
        }

        public static Visual decode(FriendlyByteBuf buffer) {
            int id = buffer.readVarInt();
            Vec3 origin = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
            float wind = buffer.readFloat(), radius = buffer.readFloat();
            boolean playerPose = buffer.readBoolean();
            int size = buffer.readVarInt();
            if (size < 0 || size > MAX_FRAGMENTS) throw new DecoderException("Invalid jump fragment count");
            var fragments = new ArrayList<Fragment>(size);
            for (int i = 0; i < size; i++) {
                fragments.add(new Fragment(buffer.readBlockPos(), buffer.readVarInt()));
            }
            return new Visual(id, origin, wind, radius, playerPose, List.copyOf(fragments));
        }

        public static void handle(Visual packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            org.narutoshinobinations.mod.client.ClientAnimeJump.play(packet);
            context.setPacketHandled(true);
        }
    }
}
