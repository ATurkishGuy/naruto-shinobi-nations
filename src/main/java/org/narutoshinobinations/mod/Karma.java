package org.narutoshinobinations.mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * The Karma (KARMA_TASARIM.md; user, 24 Dec 2026): the clan's roll gives the line's mark, not the god. Open, it spreads
 * over the arm, lends strength and drinks the jutsu that come at the palm; fighting with it open fills it. At 1, 30, 60 and
 * 100 % it gives the line's arts for nothing, at 60 the neck, an eye and a horn, at 100 the form itself.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
public final class Karma {
    static final String ACTION = NarutoShinobiNationsMod.MOD_ID + ":karma";
    private static final String KEY = "NsnKarma", GRANTED = "NsnKarmaGranted";
    /** By step (closed, arm, chest, neck): what a blow does, what is left of one taken, chakra a second. The form: x3 and 0.4. */
    static final float[] DAMAGE = {1, 1.2F, 1.5F, 2}, TAKEN = {1, 0.9F, 0.75F, 0.6F};
    static final int[] DRAIN = {0, 5, 10, 20};
    static final int AWAKE_TICKS = 200, ABSORB_EVERY = 30;
    static final float DEATH = 10, HIT = 0.05F, ABSORBED = 0.5F, AWAKENED = 1;

    private static final class State {
        boolean open, resonates;
        int awake, nextAbsorb, nextHit;
        float drunk;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    /** Client side: entity id -> what is seen of that player's mark. */
    private static final Map<Integer, Sync> CLIENT = new ConcurrentHashMap<>();

    private Karma() {}

    // ------------------------------------------------------------------ how far it is
    /** 0-100; -1 without the mark. */
    public static float percent(ServerPlayer p) {
        CompoundTag data = PlayerShinobiData.data(p);
        return OtsutsukiLineage.of(p) == null || !data.contains(KEY) ? -1 : data.getFloat(KEY);
    }

    /** The mark's step while open: 1 arm, 2 shoulder and chest, 3 neck, face and horn. */
    public static int step(float percent) {
        return percent >= 60 ? 3 : percent >= 30 ? 2 : 1;
    }

    public static boolean open(Player p) {
        if (p.level().isClientSide) {
            Sync s = CLIENT.get(p.getId());
            return s != null && s.open;
        }
        State s = STATES.get(p.getUUID());
        return s != null && s.open;
    }

    /** Whose arts this player can use now: the form he is in, or the line of an open Karma. */
    public static int kind(Player p) {
        int form = KinshikiForm.kind(p);
        if (form != KinshikiForm.NONE || !open(p)) return form;
        OtsutsukiLineage line = p instanceof ServerPlayer sp ? OtsutsukiLineage.of(sp) : CLIENT.get(p.getId()).line();
        for (int k = KinshikiForm.KINSHIKI; k <= KinshikiForm.ASURA; k++) if (KinshikiForm.line(k) == line) return k;
        return KinshikiForm.NONE;
    }

    /** What percent the line's art comes at. */
    static int at(OtsutsukiLineage line, String action) {
        if (action.equals(KinshikiFormItem.PORTAL_ACTION) || action.equals(OtsutsukiTechniques.Art.KAGUYA_FISTS.action())) return 30;
        if (action.equals(KinshikiFormItem.HAIR_ACTION)) return 1;
        if (action.equals(KinshikiFormItem.ASH_ACTION)) return 60;
        int i = 0;
        for (OtsutsukiTechniques.Art a : OtsutsukiTechniques.Art.values()) if (a.line == line) {
            if (a.action().equals(action)) return new int[]{1, 30, 60, 100}[Math.min(i, 3)];
            i++;
        }
        return 100;   // a form, the Dimension Seal
    }

    /** A line just rolled: the mark, empty. */
    static void begin(ServerPlayer p) {
        PlayerShinobiData.data(p).putFloat(KEY, 0);
        PlayerShinobiData.data(p).remove(GRANTED);
    }

    /** One who was an Ōtsutsuki before the Karma came to the mod stays one (user). */
    static void old(ServerPlayer p) {
        if (!PlayerShinobiData.data(p).contains(KEY)) PlayerShinobiData.data(p).putFloat(KEY, 100);
    }

    /** The clan is gone, the mark with it. */
    static void lose(ServerPlayer p) {
        PlayerShinobiData.data(p).remove(KEY);
        PlayerShinobiData.data(p).remove(GRANTED);
        State s = STATES.remove(p.getUUID());
        if (s != null && s.open) broadcast(p);
    }

    /** Sets it outright; quiet: without handing out the arts (admin's "unlock all" and the self-tests do that themselves). */
    public static void set(ServerPlayer p, float percent, boolean quiet) {
        if (OtsutsukiLineage.of(p) == null) return;
        PlayerShinobiData.data(p).putFloat(KEY, Math.max(0, Math.min(100, percent)));
        if (quiet) PlayerShinobiData.data(p).putInt(GRANTED, 100);
        else grant(p);
        broadcast(p);
    }

    /** More of him in the blood. */
    static void gain(ServerPlayer p, float amount) {
        float was = percent(p);
        if (was < 0 || was >= 100) return;
        float now = Math.min(100, was + amount);
        PlayerShinobiData.data(p).putFloat(KEY, now);
        if ((int) now != (int) was) {
            grant(p);
            broadcast(p);
        }
    }

    /** The mark itself and every art whose percent is reached, each once: a step lost at death takes no art back. */
    static void grant(ServerPlayer p) {
        CompoundTag data = PlayerShinobiData.data(p);
        OtsutsukiLineage line = OtsutsukiLineage.of(p);
        int now = (int) percent(p), before = data.contains(GRANTED) ? data.getInt(GRANTED) : -1;
        if (line == null) return;
        data.putInt(GRANTED, Math.max(now, before));
        if (before < 0) {
            give(p, ModItems.KARMA.get());
            p.sendSystemMessage(ModText.text("message.karma.given", line.shortName()).withStyle(ChatFormatting.LIGHT_PURPLE));
            p.serverLevel().playSound(null, p.blockPosition(), ModSounds.EYE_ACTIVATION.get(), SoundSource.PLAYERS, 1, 0.6F);
        }
        for (String art : OtsutsukiArts.line(line)) {
            int at = at(line, art);
            if (at > now || !OtsutsukiArts.learn(p, art)) continue;
            Item item = OtsutsukiArts.ARTS.get(art).item().get();
            give(p, item);
            p.sendSystemMessage(ModText.text("message.karma.art", at, new ItemStack(item).getHoverName()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (now >= 100 && before >= 0 && before < 100) {
            p.sendSystemMessage(ModText.text("message.karma.complete", line.shortName()).withStyle(ChatFormatting.GOLD));
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.8F, 1.4F);
        }
    }

    private static void give(ServerPlayer p, Item item) {
        ItemStack stack = new ItemStack(item);
        if (p.getInventory().contains(stack)) return;
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    // ------------------------------------------------------------------ opening it
    static boolean toggle(ServerPlayer p) {
        if (percent(p) < 0) {
            p.displayClientMessage(ModText.text("message.karma.none").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (open(p)) {
            close(p);
            return true;
        }
        if (KinshikiForm.kind(p) != KinshikiForm.NONE || Senjutsu.active(p)) {
            p.displayClientMessage(ModText.text("message.karma.other_form").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        int step = step(percent(p));
        if (PlayerSkillData.getChakra(p) < DRAIN[step] * 5 || spent(p)) {
            p.displayClientMessage(ModText.text("message.kaguya.no_chakra").withStyle(ChatFormatting.RED), true);
            return false;
        }
        CurseMark.close(p);   // one mark at a time
        STATES.computeIfAbsent(p.getUUID(), id -> new State()).open = true;
        p.serverLevel().playSound(null, p.blockPosition(), ModSounds.EYE_ACTIVATION.get(), SoundSource.PLAYERS, 1, 0.8F);
        if (percent(p) < 1) gain(p, 1);   // the first opening is the first step
        p.displayClientMessage(ModText.text("message.karma.open", (int) percent(p)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        broadcast(p);
        return true;
    }

    static void close(ServerPlayer p) {
        State s = STATES.remove(p.getUUID());
        if (s == null || !s.open) return;
        p.displayClientMessage(ModText.text("message.karma.closed").withStyle(ChatFormatting.GRAY), true);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.6F, 1.4F);
        broadcast(p);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 40 == 0 && percent(p) >= 0) grant(p);   // the mark of a line that has just come, or of an old save
        State s = STATES.get(p.getUUID());
        if (s == null || !s.open) return;
        if (!p.isAlive() || percent(p) < 0 || Senjutsu.active(p) || CurseMark.level(p) > 0 || KinshikiForm.kind(p) != KinshikiForm.NONE) {
            close(p);
            return;
        }
        if (s.nextAbsorb > 0) s.nextAbsorb--;
        if (s.nextHit > 0) s.nextHit--;
        if (s.nextAbsorb == 0) p.serverLevel().getEntities(p, p.getBoundingBox().inflate(4), e -> drinks(p, e)).stream().findFirst().ifPresent(e -> drink(p, s, e));
        if (s.awake > 0) {
            if (--s.awake == 0) {
                gain(p, AWAKENED);
                close(p);
                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 0));
                p.displayClientMessage(ModText.text("message.karma.slept").withStyle(ChatFormatting.GRAY), true);
                return;
            }
        }
        if (s.awake == 0 && spent(p)) awaken(p, s);
        if (p.tickCount % 20 != 0) return;
        int step = step(percent(p));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, step - 1, true, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, step - 1, true, false, false));
        boolean near = p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(16), o -> o != p && open(o)).size() > 0;
        if (near && !s.resonates) p.displayClientMessage(ModText.text("message.karma.resonance").withStyle(ChatFormatting.AQUA), true);
        s.resonates = near;
        if (s.awake > 0) {   // he lives on the body itself; never to death
            if (p.getHealth() > 4) p.setHealth(Math.max(4, p.getHealth() - Math.max(1, p.getMaxHealth() * 0.03F)));
        } else if (!PlayerSkillData.consumeChakra(p, DRAIN[step])) close(p);
    }

    /** Past 60 % and down to a fiftieth of the chakra: a strong ninja's comes back faster than the mark drinks, so it is never quite zero. */
    private static boolean spent(ServerPlayer p) {
        return percent(p) >= 60 && percent(p) < 100 && PlayerSkillData.getChakra(p) < Math.max(DRAIN[3], PlayerSkillData.getMaxChakra(p) / 50);
    }

    /** Out of chakra past 60 %: for ten seconds the one inside has the body. */
    private static void awaken(ServerPlayer p, State s) {
        s.awake = AWAKE_TICKS;
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, AWAKE_TICKS, 0, false, false));
        p.sendSystemMessage(ModText.text("message.karma.awake", OtsutsukiLineage.of(p).shortName()).withStyle(ChatFormatting.DARK_RED));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 1, 0.6F);
        broadcast(p);
    }

    // ------------------------------------------------------------------ the palm that drinks jutsu
    private static boolean drinks(ServerPlayer p, Entity e) {
        return OtsutsukiTechniques.ninjutsu(e) && OtsutsukiTechniques.shooter(e) != p && OtsutsukiTechniques.incoming(p, e) && ahead(p, e.position());
    }

    /** Only what he faces: the mark is in his palm. */
    private static boolean ahead(ServerPlayer p, Vec3 from) {
        Vec3 to = from.subtract(p.getEyePosition());
        return to.lengthSqr() < 1 || to.normalize().dot(p.getLookAngle()) > 0.4;
    }

    private static void drink(ServerPlayer p, State s, Entity e) {
        s.nextAbsorb = ABSORB_EVERY;
        boolean foe = OtsutsukiTechniques.shooter(e) instanceof LivingEntity shooter && counts(p, shooter);
        JutsuModelEntity.at(p.serverLevel(), OtsutsukiLineage.of(p) == OtsutsukiLineage.ISSHIKI ? "ots_shrink_gold" : OtsutsukiLineage.of(p) == OtsutsukiLineage.MOMOSHIKI
                ? "ots_shrink_blue" : "ots_shrink_crimson", e.position(), 1.2F, 12);
        OtsutsukiTechniques.sound(p, e.position(), SoundEvents.ENDERMAN_TELEPORT, 0.7F, 1.6F);
        PlayerSkillData.restoreChakra(p, Math.round(OtsutsukiTechniques.power(e) * 20));
        s.drunk = Math.min(300, s.drunk + OtsutsukiTechniques.power(e) * 4);
        p.swing(InteractionHand.MAIN_HAND, true);
        e.discard();
        if (foe) gain(p, ABSORBED);
        p.displayClientMessage(ModText.text("message.karma.drank", String.format(java.util.Locale.ROOT, "%.1f", percent(p))).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    /** What the open mark drank since the last time (0-300 damage), taken for Kinshiki's spear. */
    static float spend(ServerPlayer p) {
        State s = STATES.get(p.getUUID());
        if (s == null) return 0;
        float drunk = s.drunk;
        s.drunk = 0;
        return drunk;
    }

    // ------------------------------------------------------------------ fighting with it
    /** A real fight, not a cow or one's own comrade. */
    private static boolean counts(ServerPlayer p, LivingEntity e) {
        return e != p && (e instanceof ServerPlayer || e instanceof NarutoNpcEntity || e instanceof Enemy) && OtsutsukiTechniques.foe(p, e);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void hurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getSource().getEntity() instanceof ServerPlayer p && p != event.getEntity() && open(p)) {
            State s = STATES.get(p.getUUID());
            event.setAmount(event.getAmount() * DAMAGE[step(percent(p))] * (s.awake > 0 ? 2 : 1) * (s.resonates ? 1.1F : 1));
            if (s.nextHit == 0 && counts(p, event.getEntity())) {
                s.nextHit = 10;
                gain(p, HIT);
            }
        }
        if (!(event.getEntity() instanceof ServerPlayer p) || !open(p) || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        State s = STATES.get(p.getUUID());
        Entity direct = event.getSource().getDirectEntity();
        if (s.nextAbsorb == 0 && direct != null && drinks(p, direct)) {
            event.setCanceled(true);
            drink(p, s, direct);
            return;
        }
        event.setAmount(event.getAmount() * TAKEN[step(percent(p))]);
    }

    /** One he fells gives by its strength; his own death takes ten points, until he has become an Ōtsutsuki. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getSource().getEntity() instanceof ServerPlayer p && open(p) && counts(p, event.getEntity()))
            gain(p, Math.max(0.2F, Math.min(2, event.getEntity().getMaxHealth() / 250)));
        if (event.getEntity() instanceof ServerPlayer p && percent(p) >= 0) {
            STATES.remove(p.getUUID());
            if (percent(p) < 100) PlayerShinobiData.data(p).putFloat(KEY, Math.max(0, percent(p) - DEATH));
            broadcast(p);
        }
    }

    // ------------------------------------------------------------------ what others see
    /** What a client draws of a player's mark: the line (null: none), how far, open, the other one awake. */
    public record Sync(int entity, OtsutsukiLineage line, float percent, boolean open, boolean awake) {
        public static void encode(Sync p, FriendlyByteBuf b) {
            b.writeVarInt(p.entity);
            b.writeByte(p.line == null ? -1 : p.line.ordinal());
            b.writeFloat(p.percent);
            b.writeBoolean(p.open);
            b.writeBoolean(p.awake);
        }

        public static Sync decode(FriendlyByteBuf b) {
            int id = b.readVarInt(), line = b.readByte();
            return new Sync(id, line < 0 || line >= OtsutsukiLineage.values().length ? null : OtsutsukiLineage.values()[line], b.readFloat(), b.readBoolean(), b.readBoolean());
        }

        public static void handle(Sync p, Supplier<NetworkEvent.Context> c) {
            if (p.line == null) CLIENT.remove(p.entity);
            else CLIENT.put(p.entity, p);
            c.get().setPacketHandled(true);
        }
    }

    public static Sync seen(int entity) {
        return CLIENT.get(entity);
    }

    public static void clearClient() {
        CLIENT.clear();
    }

    private static Sync look(ServerPlayer p) {
        State s = STATES.get(p.getUUID());
        float percent = percent(p);
        return new Sync(p.getId(), percent < 0 ? null : OtsutsukiLineage.of(p), percent, s != null && s.open, s != null && s.awake > 0);
    }

    static void broadcast(ServerPlayer p) {
        if (p.connection == null || p instanceof net.minecraftforge.common.util.FakePlayer) return;
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), look(p));
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && percent(seen) >= 0 && event.getEntity() instanceof ServerPlayer viewer && viewer.connection != null)
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), look(seen));
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) broadcast(p);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) broadcast(p);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) broadcast(p);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        STATES.clear();
    }

    /** The self-test and GameTests. */
    public static boolean testToggle(ServerPlayer p) {
        return toggle(p);
    }

    public static float testPercent(ServerPlayer p) {
        return percent(p);
    }

    /** Right click: onto the jutsu bar (again: off it); Shift + right click: open or close at once. */
    public static final class MarkItem extends Item {
        public MarkItem() {
            super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer sp) {
                if (sp.isShiftKeyDown()) toggle(sp);
                else if (percent(sp) < 0 && !ACTION.equals(PlayerJutsuData.getSelectedSlotKey(sp)))
                    sp.displayClientMessage(ModText.text("message.karma.none").withStyle(ChatFormatting.RED), true);
                else PlayerJutsuData.assignSelectedAction(sp, ACTION, stack.getHoverName());
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(ModText.text("tooltip.karma.1").withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(ModText.text("tooltip.karma.2").withStyle(ChatFormatting.GRAY));
            tooltip.add(ModText.text("tooltip.karma.3").withStyle(ChatFormatting.GRAY));
            tooltip.add(ModText.text("tooltip.karma.controls").withStyle(ChatFormatting.AQUA));
        }
    }
}
