package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The Seven Swords of the Mist, each doing what it does in the story:
 * Samehada eats chakra and fuses with its wielder, Kubikiribocho is the executioner's cleaver of the Hidden Mist,
 * the Kiba twins carry lightning, Hiramekarei stores chakra and lets it out as a blade or a hammer,
 * Kabutowari's axe and hammer split any guard, Nuibari sews its enemies together, Shibuki blows up with every blow.
 * Left-click: a three-blow combo (the third lands hardest). Right-click: the sword's technique.
 * Shift + right-click: its great art. Unbreakable; one of each in a world.
 */
public class LegendaryMistSwordItem extends SwordItem {
    public static final int REQUIRED_TAIJUTSU = 200;
    private static final Tier LEGENDARY_TIER = new LegendarySwordTier();
    private static final String CHARGE = "SwordCharge", COMBO = "SwordCombo", COMBO_TIME = "SwordComboTime",
            SILENT_UNTIL = "SilentKillUntil", TAG_TIME = "SwordTagTime", HAMMER_TIME = "KabutoHammer", AXE_TIME = "KabutoAxe",
            FORM = "HiramekareiForm", RELEASED_UNTIL = "HiramekareiUntil", STORE_TIME = "HiramekareiStore";
    /** Hiramekarei's forms: wrapped in its bandages, split into two swords, or released (bandages gone, chakra out). */
    public static final int WRAPPED = 0, SPLIT = 1, RELEASED = 2;
    /** Kabutowari: the hammer and the axe landing within this many ticks of each other is the true helmet-splitter. */
    private static final int BOTH_WINDOW = 7;

    /** How the wielder moves with it (the client picks swings from this). */
    public enum Style { HEAVY, TWIN, THRUST, MEDIUM }

    public enum Sword {
        //            key             dmg  speed  style         charge max  skill chakra/cd   art chakra/cd
        SAMEHADA("samehada", 12, -3.0F, Style.HEAVY, 100, 0, 100, 0, 600),
        KUBIKIRIBOCHO("kubikiribocho", 14, -3.1F, Style.HEAVY, 0, 60, 300, 120, 500),
        KIBA("kiba_blades", 9, -2.0F, Style.TWIN, 0, 70, 160, 150, 600),
        HIRAMEKAREI("hiramekarei", 11, -2.7F, Style.MEDIUM, 10, 0, 40, 60, 400),
        KABUTOWARI("kabutowari", 13, -3.0F, Style.HEAVY, 0, 0, 16, 120, 500),
        NUIBARI("nuibari", 9, -2.2F, Style.THRUST, 0, 30, 60, 120, 500),
        SHIBUKI("shibuki", 10, -2.6F, Style.MEDIUM, 10, 40, 120, 100, 500);

        private final String key;
        private final int damage, maxCharge, skillChakra, skillCooldown, artChakra, artCooldown;
        private final float speed;
        private final Style style;

        Sword(String key, int damage, float speed, Style style, int maxCharge, int skillChakra, int skillCooldown, int artChakra, int artCooldown) {
            this.key = key;
            this.damage = damage;
            this.speed = speed;
            this.style = style;
            this.maxCharge = maxCharge;
            this.skillChakra = skillChakra;
            this.skillCooldown = skillCooldown;
            this.artChakra = artChakra;
            this.artCooldown = artCooldown;
        }

        public String key() { return key; }
        public Style style() { return style; }
        public int maxCharge() { return maxCharge; }
    }

    private final Sword sword;

    public LegendaryMistSwordItem(Sword sword) {
        super(LEGENDARY_TIER, sword.damage, sword.speed, new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
        this.sword = sword;
    }

    public Sword sword() { return sword; }

    /** Right-click cooldowns (plain and shift): a quarter shorter than the table (11-12), a quarter of that (11-13), then halved (11-20). */
    static int cooldown(int ticks) {
        return Math.max(1, ticks * 3 / 32);
    }

    public static int form(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(FORM) : WRAPPED;
    }

    private static void setForm(ItemStack stack, int form) {
        stack.getOrCreateTag().putInt(FORM, form);
    }

    // ---------------------------------------------------------------- client: model, arm poses and swings live in SwordClient

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        // called from Item's constructor, before this.sword is set: the client reads it later
        consumer.accept(org.narutoshinobinations.mod.client.SwordClient.extensions(this));
    }

    /** Charge, combo and tags change the stack's data every blow: that must not lower and raise the sword again. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    // ---------------------------------------------------------------- the charge (Samehada's stolen chakra, Hiramekarei's store, Shibuki's tags)

    public static int charge(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(CHARGE) : 0;
    }

    private void setCharge(ItemStack stack, int value) {
        stack.getOrCreateTag().putInt(CHARGE, Mth.clamp(value, 0, sword.maxCharge));
    }

    @Override public boolean isBarVisible(ItemStack stack) { return sword.maxCharge > 0 && charge(stack) > 0; }
    @Override public int getBarWidth(ItemStack stack) { return Math.round(13.0F * charge(stack) / Math.max(1, sword.maxCharge)); }
    @Override public int getBarColor(ItemStack stack) {
        return switch (sword) {
            case SAMEHADA -> 0x4F7FD0;
            case HIRAMEKAREI -> 0x3CC8F0;
            default -> 0xE0503C;
        };
    }

    /**
     * While carried: Shibuki's scroll makes a new tag every five seconds; Hiramekarei, held, drinks 20 of its
     * wielder's chakra every two seconds into its store, and its release runs out; a Nuibari whose needle is
     * gone (the world was left, the needle unloaded) is back in the hand.
     */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (level.isClientSide || !(level instanceof ServerLevel server)) return;
        long now = level.getGameTime();
        CompoundTag tag = stack.getOrCreateTag();
        switch (sword) {
            case SHIBUKI -> {
                if (charge(stack) < sword.maxCharge && now - tag.getLong(TAG_TIME) >= 100) {
                    tag.putLong(TAG_TIME, now);
                    setCharge(stack, charge(stack) + 1);
                }
            }
            case HIRAMEKAREI -> {
                if (form(stack) == RELEASED && now > tag.getLong(RELEASED_UNTIL)) {
                    setForm(stack, WRAPPED);
                    sound(server, holder.position(), ModSounds.MIST.get(), 0.6F, 1.6F);   // the bandages close again
                }
                if (selected && holder instanceof ServerPlayer p && form(stack) != RELEASED && charge(stack) < sword.maxCharge
                        && now - tag.getLong(STORE_TIME) >= 40 && PlayerSkillData.consumeChakra(p, 20)) {
                    tag.putLong(STORE_TIME, now);
                    setCharge(stack, charge(stack) + 1);
                    server.sendParticles(dust(0.3F, 0.8F, 1.0F, 0.8F), p.getX(), p.getY() + 1.0, p.getZ(), 4, 0.3, 0.3, 0.3, 0);
                }
            }
            case NUIBARI -> {
                if (NuibariNeedleEntity.isThrown(stack) && NuibariNeedleEntity.of(server, stack) == null) tag.remove(NuibariNeedleEntity.THROWN);
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- left-click: every blow, and the combo

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (NuibariNeedleEntity.isThrown(stack)) return true;   // the sword is out on its thread
        if (player instanceof ServerPlayer server && !worthy(server)) return true;
        return false;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!(attacker.level() instanceof ServerLevel level)) return true;
        CompoundTag tag = stack.getOrCreateTag();
        long now = level.getGameTime();
        int blow = now - tag.getLong(COMBO_TIME) <= 40 ? tag.getInt(COMBO) % 3 + 1 : 1;
        tag.putInt(COMBO, blow);
        tag.putLong(COMBO_TIME, now);
        boolean finisher = blow == 3;

        Vec3 at = target.getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, finisher ? 3 : 1, 0.3, 0.2, 0.3, 0);
        sound(level, at, ModSounds.SWORD_HIT.get(), 0.9F, finisher ? 0.8F : 1.0F + level.random.nextFloat() * 0.15F);

        switch (sword) {
            case SAMEHADA -> {   // the scales shave chakra off whatever they touch, and Samehada keeps some
                // every living thing holds 10 Chakra per heart (EntityChakra): a blow shaves a tenth of it
                int drained = EntityChakra.drain(target, Math.max(10, EntityChakra.max(target) / 10));
                if (attacker instanceof ServerPlayer player) {
                    PlayerSkillData.absorbChakra(player, drained / 2);
                    stolen(player, target, drained / 2);
                }
                setCharge(stack, charge(stack) + 8 + drained / 10);
                line(level, ParticleTypes.SOUL, at, attacker.getBoundingBox().getCenter(), 10);
                sound(level, at, ModSounds.SAMEHADA_BITE.get(), 0.7F, 1.0F);
            }
            case KUBIKIRIBOCHO -> {   // it mends itself with the iron in its victims' blood; so does its wielder, a little
                attacker.heal(1.0F);
                if (tag.getLong(SILENT_UNTIL) >= now) {   // the Silent Killing: the first blow out of the mist
                    tag.putLong(SILENT_UNTIL, 0);
                    attacker.removeEffect(MobEffects.INVISIBILITY);
                    extra(level, target, attacker, 10.0F);
                    level.sendParticles(new DustParticleOptions(new Vector3f(0.6F, 0.0F, 0.0F), 1.6F), at.x, at.y, at.z, 30, 0.4, 0.5, 0.4, 0);
                }
                if (finisher && target.getHealth() < target.getMaxHealth() * 0.4F) {   // the executioner's stroke
                    extra(level, target, attacker, 12.0F);
                    sound(level, at, ModSounds.SWORD_CLANG.get(), 1.0F, 0.6F);
                }
            }
            case KIBA -> {   // lightning runs from the blades into the wound
                extra(level, target, attacker, 3.0F);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2), attacker);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 24, 0.4, 0.6, 0.4, 0.15);
                sound(level, at, ModSounds.KIBA_CRACKLE.get(), 0.6F, 1.2F);
            }
            case HIRAMEKAREI -> {
                if (form(stack) == RELEASED) {   // released: the chakra blade reaches far past the steel
                    double reach = 3.5 + charge(stack) * 0.5;
                    Vec3 look = attacker.getLookAngle(), eye = attacker.getEyePosition();
                    for (LivingEntity foe : foes(level, attacker, attacker.getBoundingBox().inflate(reach))) {
                        Vec3 to = foe.getBoundingBox().getCenter().subtract(eye);
                        if (foe != target && to.length() <= reach && to.normalize().dot(look) > 0.6) extra(level, foe, attacker, 4.0F + charge(stack));
                    }
                    extra(level, target, attacker, 2.0F + charge(stack) * 0.6F);
                    sweep(level, attacker, reach, dust(0.3F, 0.85F, 1.0F, 1.4F), 0.6);
                } else {   // every blow pours chakra into the blade
                    setCharge(stack, charge(stack) + 1);
                    level.sendParticles(dust(0.25F, 0.75F, 1.0F, 1.2F), at.x, at.y, at.z, 10, 0.3, 0.4, 0.3, 0);
                }
            }
            case KABUTOWARI -> {   // left-click is the hammer: it caves in armour and breaks shields
                extra(level, target, attacker, 2.0F + target.getArmorValue() * 0.5F);
                if (target instanceof Player player && player.isBlocking()) player.disableShield(true);
                sound(level, at, ModSounds.SWORD_CLANG.get(), 0.5F, 0.8F);
                tag.putLong(HAMMER_TIME, now);
                if (now - tag.getLong(AXE_TIME) <= BOTH_WINDOW) kabutoWari(level, attacker, target, tag);
            }
            case NUIBARI -> {   // the needle goes through and on into whoever stands behind
                Vec3 dir = flat(attacker);
                for (LivingEntity behind : foes(level, attacker, new AABB(at, at).inflate(3.5))) {
                    Vec3 to = behind.getBoundingBox().getCenter().subtract(at);
                    if (behind != target && to.length() < 3.5 && to.normalize().dot(dir) > 0.7) {
                        extra(level, behind, attacker, damageOf(attacker) * 0.6F);
                        line(level, dust(0.95F, 0.95F, 1.0F, 0.6F), at, behind.getBoundingBox().getCenter(), 8);
                    }
                }
            }
            case SHIBUKI -> {   // a tag goes off with every blow
                if (charge(stack) > 0) {
                    setCharge(stack, charge(stack) - 1);
                    blast(level, attacker, at, 2.5, 6.0F, 0.6F);
                }
            }
        }

        if (finisher) {   // the third blow: harder, and it throws the enemy back
            extra(level, target, attacker, 4.0F + sword.damage * 0.3F);
            Vec3 push = flat(attacker).scale(0.9);
            target.push(push.x, 0.3, push.z);
            target.hurtMarked = true;
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y + 0.2, at.z, 5, 0.8, 0.4, 0.8, 0);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 20, 0.4, 0.5, 0.4, 0.4);
        }
        return true;   // unbreakable: SwordItem#hurtEnemy (which wears the blade down) is skipped
    }

    /** The swing sound plays for every swing, hit or miss: a big blade sounds big. */
    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        if (!entity.level().isClientSide && entity.level() instanceof ServerLevel level) {
            boolean heavy = sword.style == Style.HEAVY;
            sound(level, entity.position().add(0, 1, 0), heavy ? ModSounds.SWORD_SWING_HEAVY.get() : ModSounds.SWORD_SWING_LIGHT.get(),
                    heavy ? 0.9F : 0.7F, 0.9F + level.random.nextFloat() * 0.2F);
        }
        return false;
    }

    // ---------------------------------------------------------------- right-click: the technique; shift: the great art

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer wielder)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (!worthy(wielder)) return InteractionResultHolder.fail(stack);
        boolean art = wielder.isShiftKeyDown();
        if (sword == Sword.NUIBARI && NuibariNeedleEntity.isThrown(stack)) {   // pull the thread: it comes home
            NuibariNeedleEntity needle = NuibariNeedleEntity.of(server, stack);
            if (needle != null) needle.recall(art);
            else stack.getTag().remove(NuibariNeedleEntity.THROWN);
            wielder.swing(InteractionHand.OFF_HAND, true);
            return InteractionResultHolder.success(stack);
        }
        String missing = art ? artMissing(stack) : skillMissing(stack);
        if (missing != null) {
            wielder.displayClientMessage(Component.translatable("text.naruto_shinobi_nations.message.seven_swords." + missing), true);
            return InteractionResultHolder.fail(stack);
        }
        int chakra = art ? artChakra(stack) : skillChakra(stack);
        if (chakra > 0 && !PlayerSkillData.consumeChakra(wielder, chakra)) {
            wielder.displayClientMessage(Component.translatable("text.naruto_shinobi_nations.message.seven_swords.no_chakra", chakra), true);
            return InteractionResultHolder.fail(stack);
        }
        if (art) {
            sound(server, wielder.position(), ModSounds.SWORD_DRAW.get(), 1.0F, 0.9F);
            greatArt(server, wielder, stack);
        } else {
            technique(server, wielder, stack);
        }
        // Kabutowari's right-click is the axe: the other arm swings (the client tells the blows apart by arm)
        wielder.swing(sword == Sword.KABUTOWARI && !art ? InteractionHand.OFF_HAND : hand, true);
        int ticks = art ? sword.artCooldown : sword.skillCooldown;
        if (sword == Sword.HIRAMEKAREI && art && form(stack) != RELEASED) ticks = 10;   // splitting or joining it
        if (sword == Sword.HIRAMEKAREI && !art && form(stack) == RELEASED) ticks = 16;  // crystals, while released
        if (sword != Sword.NUIBARI || art) wielder.getCooldowns().addCooldown(this, cooldown(ticks));   // a thrown Nuibari cools down when it is back
        return InteractionResultHolder.success(stack);
    }

    private int skillChakra(ItemStack stack) {
        if (sword == Sword.HIRAMEKAREI) return form(stack) == RELEASED ? 15 : 0;   // crystals cost chakra; the release spends the store
        return sword.skillChakra;
    }

    private int artChakra(ItemStack stack) {
        if (sword == Sword.HIRAMEKAREI) return form(stack) == RELEASED ? sword.artChakra : 0;   // splitting is free
        return sword.artChakra;
    }

    /** What the technique still lacks (a message key), or null. */
    private String skillMissing(ItemStack stack) {
        return switch (sword) {
            case HIRAMEKAREI -> charge(stack) < (form(stack) == RELEASED ? 1 : 2) ? "no_charge.hiramekarei" : null;
            case SHIBUKI -> charge(stack) < 3 ? "no_charge.shibuki" : null;
            default -> null;
        };
    }

    private String artMissing(ItemStack stack) {
        return switch (sword) {
            case SAMEHADA -> charge(stack) < 60 ? "no_charge.samehada" : null;
            case HIRAMEKAREI -> null;
            case SHIBUKI -> charge(stack) < 6 ? "no_charge.shibuki_art" : null;
            default -> null;
        };
    }

    private void technique(ServerLevel level, ServerPlayer player, ItemStack stack) {
        Vec3 look = player.getLookAngle(), flat = flat(player), eye = player.getEyePosition();
        switch (sword) {
            case SAMEHADA -> {   // Chakra Devour: Samehada lunges and bites
                player.setDeltaMovement(flat.x * 1.3, 0.2, flat.z * 1.3);
                player.hurtMarked = true;
                LivingEntity bitten = aimed(level, player, 6.0, 0.8);
                sound(level, player.position(), ModSounds.SAMEHADA_GROWL.get(), 0.9F, 1.1F);
                if (bitten != null) {
                    hit(level, player, bitten, 10.0F);
                    int drained = EntityChakra.drain(bitten, Math.max(30, EntityChakra.max(bitten) * 3 / 10));
                    PlayerSkillData.absorbChakra(player, drained);
                    stolen(player, bitten, drained);
                    setCharge(stack, charge(stack) + 25 + drained / 10);
                    bitten.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1), player);
                    Vec3 at = bitten.getBoundingBox().getCenter();
                    line(level, ParticleTypes.SOUL, at, player.getBoundingBox().getCenter(), 20);
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 20, 0.4, 0.6, 0.4, 0.05);
                    sound(level, at, ModSounds.SAMEHADA_BITE.get(), 1.2F, 0.8F);
                }
            }
            case KUBIKIRIBOCHO -> {   // Hidden Mist: a thick fog blinds them; Zabuza's Silent Killing waits inside it
                Vec3 c = player.position();
                for (int wave = 0; wave < 6; wave++) {
                    SwordTasks.later(level, wave * 10, () -> level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 1, c.z, 140, 4.5, 1.2, 4.5, 0.01));
                }
                level.sendParticles(ParticleTypes.POOF, c.x, c.y + 1, c.z, 80, 3, 1, 3, 0.05);
                for (LivingEntity foe : foes(level, player, player.getBoundingBox().inflate(9))) {
                    foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0), player);
                }
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 120, 0, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1, false, false));
                stack.getOrCreateTag().putLong(SILENT_UNTIL, level.getGameTime() + 120);
                sound(level, c, ModSounds.MIST.get(), 1.2F, 1.0F);
            }
            case KIBA -> {   // Thunder Fang: a lightning dash, cutting through all in the way
                Vec3 start = player.position();
                Vec3 want = start.add(flat.scale(9));
                Vec3 end = level.clip(new ClipContext(start.add(0, 0.5, 0), want.add(0, 0.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                        .getLocation().subtract(flat.scale(0.6)).add(0, -0.5, 0);
                for (LivingEntity foe : foes(level, player, new AABB(start, end).inflate(1.6))) {
                    if (distanceToSegment(foe.getBoundingBox().getCenter(), start.add(0, 1, 0), end.add(0, 1, 0)) < 1.8) {
                        hit(level, player, foe, 12.0F);
                        foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3), player);
                    }
                }
                line(level, ParticleTypes.ELECTRIC_SPARK, start.add(0, 1, 0), end.add(0, 1, 0), 40);
                line(level, dust(0.6F, 0.8F, 1.0F, 1.4F), start.add(0, 1, 0), end.add(0, 1, 0), 24);
                player.teleportTo(end.x, end.y, end.z);
                player.resetFallDistance();
                sound(level, end, ModSounds.KIBA_CRACKLE.get(), 1.2F, 1.0F);
                sound(level, end, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6F, 1.6F);
            }
            case HIRAMEKAREI -> {
                if (form(stack) != RELEASED) {
                    // Hiramekarei Kaiho: the stored chakra bursts out of the two holes at the tip, the bandages come
                    // away and the blade grows; the more chakra stored, the longer the release
                    int c = charge(stack);
                    setForm(stack, RELEASED);
                    stack.getOrCreateTag().putLong(RELEASED_UNTIL, level.getGameTime() + 80 + c * 20L);
                    Vec3 at = player.getBoundingBox().getCenter();
                    level.sendParticles(dust(0.3F, 0.85F, 1.0F, 1.8F), at.x, at.y, at.z, 40 + c * 6, 0.6, 0.9, 0.6, 0);
                    level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.5, at.z, 20, 0.4, 0.6, 0.4, 0.06);
                    sound(level, at, ModSounds.CHAKRA_RELEASE.get(), 1.2F, 0.9F + c * 0.04F);
                } else if (charge(stack) > 0) {
                    // released: the chakra hardens into pale blue crystals like fish bones, flung at the foe;
                    // they cut, and they pin whoever they strike where they stand
                    setCharge(stack, charge(stack) - 1);
                    for (int i = -1; i <= 1; i++) {
                        Vec3 dir = look.yRot(i * 0.12F).add(0, i == 0 ? 0 : 0.03, 0);
                        level.addFreshEntity(new ClanProjectileEntity(level, player, dir, "hira_crystal", 1.9, 7.0F + charge(stack), 0.15, null, false));
                    }
                    sound(level, player.position(), SoundEvents.AMETHYST_BLOCK_BREAK, 1.2F, 1.4F);
                    sound(level, player.position(), ModSounds.CHAKRA_RELEASE.get(), 0.6F, 1.8F);
                }
            }
            case KABUTOWARI -> {   // right-click is the axe; landed with the hammer it is the helmet-splitter
                LivingEntity split = aimed(level, player, 4.5, 0.7);
                CompoundTag tag = stack.getOrCreateTag();
                long now = level.getGameTime();
                tag.putLong(AXE_TIME, now);
                if (split != null) {
                    hit(level, player, split, 13.0F);
                    extra(level, split, player, 2.0F + split.getArmorValue() * 0.5F);
                    Vec3 at = split.getBoundingBox().getCenter();
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                    sound(level, at, ModSounds.SWORD_HIT.get(), 1.0F, 0.75F);
                    if (now - tag.getLong(HAMMER_TIME) <= BOTH_WINDOW) kabutoWari(level, player, split, tag);
                }
                sound(level, player.position(), ModSounds.SWORD_SWING_HEAVY.get(), 1.0F, 0.8F);
            }
            case NUIBARI -> NuibariNeedleEntity.launch(level, player, stack);   // thrown, threading everyone it passes through
            case SHIBUKI -> {   // Tag Barrage: three tags fly out and go off one after another along the aim
                setCharge(stack, charge(stack) - 3);
                Vec3 end = level.clip(new ClipContext(eye, eye.add(look.scale(15)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
                double length = end.distanceTo(eye);
                for (int i = 1; i <= 5; i++) {
                    Vec3 at = eye.add(look.scale(Math.min(length, i * 3.0)));
                    SwordTasks.later(level, i * 3, () -> blast(level, player, at, 2.8, 10.0F, 0.8F));
                }
                sound(level, player.position(), ModSounds.FUSE.get(), 1.0F, 1.0F);
            }
        }
    }

    private void greatArt(ServerLevel level, ServerPlayer player, ItemStack stack) {
        Vec3 flat = flat(player), eye = player.getEyePosition();
        switch (sword) {
            case SAMEHADA -> {   // Fusion: Samehada merges with its wielder, fed by the chakra it ate
                int seconds = 10 + charge(stack) / 5;
                setCharge(stack, 0);
                int t = seconds * 20;
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, t, 1));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t, 1));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, t, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, t, 0));
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, t, 0));
                Vec3 c = player.position();
                for (int i = 0; i < 20; i++) {
                    double a = i / 20.0 * Math.PI * 2;
                    level.sendParticles(ParticleTypes.SPLASH, c.x + Math.cos(a) * 1.2, c.y + 0.2 + i * 0.1, c.z + Math.sin(a) * 1.2, 6, 0.1, 0.1, 0.1, 0.1);
                }
                level.sendParticles(dust(0.25F, 0.4F, 0.75F, 2.0F), c.x, c.y + 1, c.z, 80, 0.5, 1.0, 0.5, 0);
                level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, c.x, c.y + 1, c.z, 60, 0.6, 1.0, 0.6, 0.1);
                sound(level, c, ModSounds.SAMEHADA_GROWL.get(), 1.5F, 0.7F);
                sound(level, c, SoundEvents.ELDER_GUARDIAN_CURSE, 0.5F, 1.4F);
            }
            case KUBIKIRIBOCHO -> {   // Executioner's Spin: the great cleaver swung all the way round
                for (LivingEntity foe : foes(level, player, player.getBoundingBox().inflate(4.8, 1.5, 4.8))) {
                    if (foe.distanceTo(player) > 5.0) continue;
                    float damage = foe.getHealth() < foe.getMaxHealth() * 0.4F ? 32.0F : 18.0F;
                    hit(level, player, foe, damage);
                    foe.knockback(1.2, player.getX() - foe.getX(), player.getZ() - foe.getZ());
                    player.heal(2.0F);
                }
                for (int i = 0; i < 3; i++) {
                    SwordTasks.later(level, i * 3, () -> {
                        sweep(level, player, 3.8, ParticleTypes.SWEEP_ATTACK, -1.0);
                        sound(level, player.position(), ModSounds.SWORD_SWING_HEAVY.get(), 1.2F, 0.7F);
                    });
                }
                sound(level, player.position(), ModSounds.SWORD_CLANG.get(), 1.0F, 0.5F);
            }
            case KIBA -> {   // Lightning Burial: lightning drops on every enemy the blades can reach
                List<LivingEntity> marked = foes(level, player, player.getBoundingBox().inflate(14, 6, 14));
                marked.sort(Comparator.comparingDouble(player::distanceToSqr));
                if (marked.isEmpty()) {
                    Vec3 spot = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(20)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
                    bolt(level, spot);
                }
                for (int i = 0; i < Math.min(6, marked.size()); i++) {
                    LivingEntity foe = marked.get(i);
                    SwordTasks.later(level, i * 4, () -> {
                        if (!foe.isAlive()) return;
                        bolt(level, foe.position());
                        hit(level, player, foe, 16.0F);
                        foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3), player);
                    });
                }
                Vec3 c = player.getBoundingBox().getCenter();
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 60, 0.6, 1.0, 0.6, 0.3);
                sound(level, c, ModSounds.KIBA_CRACKLE.get(), 1.4F, 0.8F);
            }
            case HIRAMEKAREI -> {
                if (form(stack) != RELEASED) {
                    // the blade parts down its middle into two swords, one in each hand (or goes back together)
                    setForm(stack, form(stack) == SPLIT ? WRAPPED : SPLIT);
                    sound(level, player.position(), ModSounds.SWORD_DRAW.get(), 1.0F, form(stack) == SPLIT ? 1.3F : 0.9F);
                    sound(level, player.position(), ModSounds.SWORD_CLANG.get(), 0.5F, 1.6F);
                    return;
                }
                // the chakra takes the shape of a great hammer and falls where you look: as big and as hard as
                // the chakra stored; the release ends with it
                int c = charge(stack);
                setCharge(stack, 0);
                setForm(stack, WRAPPED);
                double radius = 3.0 + c * 0.45;
                Vec3 spot = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(16)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
                Vec3 ground = groundBelow(level, spot);
                ParticleOptions blue = dust(0.3F, 0.8F, 1.0F, 2.4F);
                double head = 1.6 + c * 0.18;
                for (int y = 0; y < 10; y++) {   // the hammer's head high above, falling
                    for (double x = -head; x <= head; x += 0.5) {
                        level.sendParticles(blue, ground.x + x, ground.y + 7 + y * 0.3, ground.z, 1, 0.05, 0.05, head * 0.4, 0);
                    }
                }
                SwordTasks.later(level, 8, () -> {
                    for (LivingEntity foe : foes(level, player, new AABB(ground, ground).inflate(radius, 2.5, radius))) {
                        hit(level, player, foe, 14.0F + 4.0F * c);
                        foe.setDeltaMovement(foe.getDeltaMovement().add(0, 0.6 + c * 0.05, 0));
                        foe.hurtMarked = true;
                    }
                    ring(level, ground.add(0, 0.2, 0), radius, blue, 64);
                    ring(level, ground.add(0, 0.2, 0), radius * 0.6, blue, 40);
                    level.sendParticles(ParticleTypes.EXPLOSION, ground.x, ground.y + 0.5, ground.z, 4 + c, radius * 0.3, 0.2, radius * 0.3, 0);
                    quakeDust(level, ground, radius);
                    sound(level, ground, ModSounds.SWORD_CLANG.get(), 1.4F, 0.5F);
                    sound(level, ground, SoundEvents.GENERIC_EXPLODE, 1.0F, 0.7F);
                });
                sound(level, player.position(), ModSounds.CHAKRA_RELEASE.get(), 1.3F, 0.7F);
            }
            case KABUTOWARI -> {   // the ground splits in a line ahead, throwing up all who stand on it
                for (int i = 1; i <= 6; i++) {
                    Vec3 at = groundBelow(level, player.position().add(flat.scale(i * 2.0)).add(0, 1, 0));
                    SwordTasks.later(level, i * 2, () -> {
                        for (LivingEntity foe : foes(level, player, new AABB(at, at).inflate(2.0, 2.0, 2.0))) {
                            foe.invulnerableTime = 0;
                            hit(level, player, foe, 16.0F);
                            foe.setDeltaMovement(foe.getDeltaMovement().add(0, 0.7, 0));
                            foe.hurtMarked = true;
                        }
                        quakeDust(level, at, 1.6);
                        sound(level, at, SoundEvents.GENERIC_EXPLODE, 0.5F, 0.6F);
                    });
                }
                sound(level, player.position(), SoundEvents.ANVIL_LAND, 1.0F, 0.5F);
                sound(level, player.position(), ModSounds.SWORD_CLANG.get(), 1.2F, 0.6F);
            }
            case NUIBARI -> {   // Great Stitch: everyone near is sewn on one thread and dragged to the wielder
                List<LivingEntity> sewn = foes(level, player, player.getBoundingBox().inflate(10));
                sewn.sort(Comparator.comparingDouble(player::distanceToSqr));
                Vec3 front = player.position().add(flat.scale(1.5));
                Vec3 prev = player.getBoundingBox().getCenter();
                for (int i = 0; i < Math.min(8, sewn.size()); i++) {
                    LivingEntity foe = sewn.get(i);
                    line(level, dust(0.95F, 0.95F, 1.0F, 0.7F), prev, foe.getBoundingBox().getCenter(), 16);
                    prev = foe.getBoundingBox().getCenter();
                    hit(level, player, foe, 12.0F);
                    bind(foe, player, 100);
                    Vec3 pull = front.subtract(foe.position()).scale(0.3);
                    foe.setDeltaMovement(pull.x, 0.3, pull.z);
                    foe.hurtMarked = true;
                }
                sound(level, player.position(), ModSounds.THREAD.get(), 1.3F, 0.8F);
            }
            case SHIBUKI -> {   // the whole scroll unrolls: tags rain down ahead, and the blast throws the wielder back
                int tags = charge(stack);
                setCharge(stack, 0);
                Vec3 spot = groundBelow(level, player.position().add(flat.scale(6)).add(0, 1, 0));
                for (int i = 0; i < tags; i++) {
                    Vec3 at = spot.add((level.random.nextDouble() - 0.5) * 8, 0.5, (level.random.nextDouble() - 0.5) * 8);
                    SwordTasks.later(level, 6 + i * 2, () -> blast(level, player, at, 2.8, 9.0F, 0.7F));
                    level.sendParticles(dust(0.95F, 0.9F, 0.75F, 1.2F), at.x, at.y + 4, at.z, 6, 0.2, 0.3, 0.2, 0);
                }
                player.setDeltaMovement(-flat.x * 1.2, 0.55, -flat.z * 1.2);
                player.hurtMarked = true;
                player.resetFallDistance();
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
                sound(level, player.position(), ModSounds.FUSE.get(), 1.4F, 0.8F);
            }
        }
    }

    /**
     * Both together: the axe set against the helmet and the hammer brought down on its back. Straight through any
     * armour, half the helmet gone, the shield broken, and the ground shaken round the one it lands on.
     */
    private static void kabutoWari(ServerLevel level, LivingEntity wielder, LivingEntity split, CompoundTag tag) {
        tag.putLong(HAMMER_TIME, 0);
        tag.putLong(AXE_TIME, 0);
        if (!split.isAlive()) return;
        split.invulnerableTime = 0;
        split.hurt(level.damageSources().magic(), 24.0F);
        split.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1), wielder);
        split.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2), wielder);
        ItemStack helmet = split.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.isDamageableItem()) helmet.hurtAndBreak(helmet.getMaxDamage() / 2, split, e -> e.broadcastBreakEvent(EquipmentSlot.HEAD));
        if (split instanceof Player p) p.disableShield(true);
        for (LivingEntity foe : foes(level, wielder, split.getBoundingBox().inflate(3))) {
            if (foe != split) hit(level, wielder, foe, 6.0F);
        }
        Vec3 at = split.getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.6, at.z, 40, 0.3, 0.3, 0.3, 0.6);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 0.6, at.z, 1, 0, 0, 0, 0);
        quakeDust(level, split.position(), 2.4);
        sound(level, at, ModSounds.SWORD_CLANG.get(), 1.5F, 0.6F);
        sound(level, at, SoundEvents.ANVIL_LAND, 1.0F, 0.55F);
    }

    // ---------------------------------------------------------------- tooltip

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        String k = "text.naruto_shinobi_nations.tooltip.seven_swords.";
        tooltip.add(Component.translatable(k + "legendary").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(k + "lore." + sword.key).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable(k + "passive." + sword.key).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(k + "skill." + sword.key, skillChakra(stack), cooldown(sword.skillCooldown) / 20.0F).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(k + "art." + sword.key, artChakra(stack), cooldown(sword.artCooldown) / 20.0F).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable(k + "combo").withStyle(ChatFormatting.YELLOW));
        if (sword.maxCharge > 0) tooltip.add(Component.translatable(k + "charge." + sword.key, charge(stack), sword.maxCharge).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable(k + "requirement", REQUIRED_TAIJUTSU).withStyle(ChatFormatting.RED));
    }

    // ---------------------------------------------------------------- helpers

    /** Samehada's feeding shows above the hotbar: what you took, and what the victim has left. */
    private static void stolen(ServerPlayer player, LivingEntity victim, int amount) {
        player.displayClientMessage(Component.translatable("text.naruto_shinobi_nations.message.seven_swords.samehada_stole",
                amount, victim.getDisplayName(), EntityChakra.get(victim), EntityChakra.max(victim)).withStyle(ChatFormatting.AQUA), true);
    }

    private static boolean worthy(ServerPlayer player) {
        if (PlayerSkillData.get(player, SkillType.TAIJUTSU) >= REQUIRED_TAIJUTSU) return true;
        player.displayClientMessage(Component.translatable("text.naruto_shinobi_nations.message.seven_swords.requirement", REQUIRED_TAIJUTSU), true);
        return false;
    }

    /** Living things the wielder may hurt: not itself, its allies, its own shinobi or workers. */
    private static List<LivingEntity> foes(ServerLevel level, LivingEntity wielder, AABB area) {
        return new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, area, e -> e.isAlive() && e != wielder && !wielder.isAlliedTo(e)
                && !(e instanceof NarutoNpcEntity npc && (npc.isWorker() || wielder instanceof Player p && npc.isOwnedBy(p)))));
    }

    private static LivingEntity aimed(ServerLevel level, LivingEntity wielder, double range, double dot) {
        Vec3 eye = wielder.getEyePosition(), look = wielder.getLookAngle();
        return foes(level, wielder, wielder.getBoundingBox().expandTowards(look.scale(range)).inflate(1.5)).stream()
                .filter(e -> {
                    Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                    return to.length() <= range && to.normalize().dot(look) >= dot && wielder.hasLineOfSight(e);
                })
                .min(Comparator.comparingDouble(wielder::distanceToSqr)).orElse(null);
    }

    private static void hit(ServerLevel level, LivingEntity wielder, LivingEntity foe, float damage) {
        foe.invulnerableTime = 0;
        NinjutsuPower.plain(() -> foe.hurt(wielder instanceof Player p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack(wielder), damage));
    }

    /** Damage on top of the blow itself (the blow has just set the target's hurt cooldown). */
    private static void extra(ServerLevel level, LivingEntity target, LivingEntity attacker, float damage) {
        if (!target.isAlive()) return;
        target.invulnerableTime = 0;
        target.hurt(level.damageSources().magic(), damage);
    }

    private static float damageOf(LivingEntity attacker) {
        return (float) attacker.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
    }

    private static void bind(LivingEntity foe, LivingEntity by, int ticks) {
        foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6), by);
        foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1), by);
    }

    /**
     * An explosive tag going off. Foes near it are hurt the harder the nearer they stand (half again at the heart,
     * a third at the edge) and thrown; the wielder never. The ground round it is torn up too (not the hardest
     * blocks, and not where the mobGriefing rule or a claim forbids it). Drawn by ShibukiBlastEntity.
     */
    private static void blast(ServerLevel level, LivingEntity wielder, Vec3 at, double radius, float damage, float volume) {
        for (LivingEntity foe : foes(level, wielder, new AABB(at, at).inflate(radius))) {
            double d = foe.getBoundingBox().getCenter().distanceTo(at);
            if (d > radius + 0.5) continue;
            hit(level, wielder, foe, damage * (float) Mth.clamp(1.5 - d / radius * 1.15, 0.35, 1.5));
            foe.knockback(0.5 + 0.8 * (1 - Math.min(1, d / radius)), at.x - foe.getX(), at.z - foe.getZ());
        }
        breakAround(level, wielder, at, radius * 0.55);
        ShibukiBlastEntity.spawn(level, at, (float) radius);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, radius * 0.25, radius * 0.2, radius * 0.25, 0);
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 30, radius * 0.3, radius * 0.25, radius * 0.3, 0.12);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 8, radius * 0.2, 0.2, radius * 0.2, 0);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.5, at.z, 8, radius * 0.25, 0.3, radius * 0.25, 0.03);
        level.sendParticles(dust(0.95F, 0.9F, 0.75F, 1.0F), at.x, at.y + 0.5, at.z, 12, radius * 0.35, 0.5, radius * 0.35, 0);   // shreds of the tag
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, volume, 1.0F + level.random.nextFloat() * 0.2F);
    }

    private static void breakAround(ServerLevel level, LivingEntity wielder, Vec3 at, double r) {
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) return;
        BlockPos c = BlockPos.containing(at);
        int n = Mth.ceil(r);
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-n, -n, -n), c.offset(n, n, n))) {
            if (pos.distToCenterSqr(at) > r * r) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || state.getBlock().getExplosionResistance() > 9.0F) continue;
            if (wielder instanceof ServerPlayer p && (!level.mayInteract(p, pos)
                    || net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(level, p.gameMode.getGameModeForPlayer(), p, pos) == -1)) continue;
            level.destroyBlock(pos.immutable(), level.random.nextFloat() < 0.3F, wielder);
        }
    }

    private static void bolt(ServerLevel level, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(at.x, at.y, at.z);
        bolt.setVisualOnly(true);   // the light and thunder only: the sword does the damage, nothing burns
        level.addFreshEntity(bolt);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.5, at.z, 40, 0.8, 0.6, 0.8, 0.3);
    }

    /** An arc of particles in front of the wielder at the given reach; dot -1 makes it a full circle. */
    private static void sweep(ServerLevel level, LivingEntity wielder, double reach, ParticleOptions particle, double dot) {
        Vec3 c = wielder.position().add(0, 1.1, 0);
        float yaw = wielder.getYRot() * Mth.DEG_TO_RAD;
        double half = Math.acos(Mth.clamp(dot, -1, 1));
        for (int i = 0; i <= 24; i++) {
            double a = -half + 2 * half * i / 24.0;
            double x = -Math.sin(yaw + a), z = Math.cos(yaw + a);
            for (double r = reach * 0.4; r <= reach; r += reach * 0.3) {
                level.sendParticles(particle, c.x + x * r, c.y, c.z + z * r, 1, 0.05, 0.05, 0.05, 0);
            }
        }
    }

    private static void ring(ServerLevel level, Vec3 c, double radius, ParticleOptions particle, int points) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            level.sendParticles(particle, c.x + Math.cos(a) * radius, c.y, c.z + Math.sin(a) * radius, 1, 0, 0.05, 0, 0);
        }
    }

    /** Broken ground flying up: pieces of whatever block is there. */
    private static void quakeDust(ServerLevel level, Vec3 at, double spread) {
        BlockState under = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
        if (under.isAir()) under = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + 0.3, at.z, 50, spread * 0.5, 0.3, spread * 0.5, 0.25);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.3, at.z, 10, spread * 0.4, 0.2, spread * 0.4, 0.05);
    }

    private static Vec3 groundBelow(ServerLevel level, Vec3 from) {
        return level.clip(new ClipContext(from, from.add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null)).getLocation();
    }

    private static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, int points) {
        Vec3 d = to.subtract(from);
        for (int i = 0; i <= points; i++) {
            Vec3 p = from.add(d.scale(i / (double) points));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = ab.lengthSqr() < 1e-6 ? 0 : Mth.clamp(p.subtract(a).dot(ab) / ab.lengthSqr(), 0, 1);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    private static Vec3 flat(LivingEntity e) {
        Vec3 look = e.getLookAngle().multiply(1, 0, 1);
        return look.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : look.normalize();
    }

    private static DustParticleOptions dust(float r, float g, float b, float size) {
        return new DustParticleOptions(new Vector3f(r, g, b), size);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static final class LegendarySwordTier implements Tier {
        @Override public int getUses() { return 0; }
        @Override public float getSpeed() { return 9.0F; }
        @Override public float getAttackDamageBonus() { return 0.0F; }
        @Override public int getLevel() { return 4; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    }

    /** A few ticks' delay for the parts of a technique that come one after another (blasts down a line, falling bolts). */
    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID)
    public static final class SwordTasks {
        private record Task(ServerLevel level, long at, Runnable run) {}
        private static final List<Task> TASKS = new ArrayList<>();

        static void later(ServerLevel level, int ticks, Runnable run) {
            if (ticks <= 0) run.run(); else TASKS.add(new Task(level, level.getGameTime() + ticks, run));
        }

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void tick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
            if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || TASKS.isEmpty()) return;
            List<Task> due = new ArrayList<>();
            TASKS.removeIf(t -> (t.level.getGameTime() >= t.at || !t.level.getServer().isRunning()) && due.add(t));
            due.forEach(t -> t.run.run());
        }

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void stopping(net.minecraftforge.event.server.ServerStoppingEvent event) {
            TASKS.clear();
        }
    }
}
