package org.narutoshinobinations.mod;

import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.TickTask;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.common.ForgeMod;

public final class BijuuManager {
    private static final UUID SPEED_ID = UUID.fromString("6a5213de-541f-4fef-b5a1-e8e1f42e1c4c");
    private static final UUID STEP_ID = UUID.fromString("d143cc0e-7e29-4c91-86bb-5a0ef5cc2401");
    private static final UUID STAGE_ARMOR_ID = UUID.fromString("75e94bde-4d23-4a92-b844-090be37e5671");
    private static final UUID STAGE_TOUGHNESS_ID = UUID.fromString("9a93d709-e401-4c95-a7b7-c72b9424219e");
    private static final UUID STAGE_KNOCKBACK_ID = UUID.fromString("ce123d36-8aa3-4efe-94cf-abf38399c456");
    private static final UUID ISOBU_ARMOR_ID = UUID.fromString("246087d0-44d2-4c55-8553-ec58d2145848");
    private static final UUID ISOBU_TOUGHNESS_ID = UUID.fromString("99327683-e854-4788-86f1-b783e445aa7a");
    private static final UUID ISOBU_KNOCKBACK_ID = UUID.fromString("bb760adc-b71f-43e0-8f62-173535306bf0");
    private static final String CHOMEI_FLIGHT = "NarutoShinobiNationsBijuuFlight";
    private static final int[] LEGACY_STAGE_COSTS = {20, 30, 40, 50};
    private static final int[] LEGACY_NINJUTSU_REWARDS = {50, 150, 300, 500};
    private static final String ATTACK_VARIANT = "NarutoShinobiNationsBijuuAttackVariant";
    private static final String STRIKE_TICK = "NarutoShinobiNationsBijuuStrikeTick";
    private static final String ATTACK_EFFECT_TICK = "NarutoShinobiNationsBijuuAttackEffectTick";
    private static final String FORM_STARTED = "NarutoShinobiNationsBijuuFormStarted";
    private static final String FORM_CONTROLLED = "NarutoShinobiNationsBijuuFormControlled";
    private static final String OBSERVER_ACTIVE = "NarutoShinobiNationsBijuuObserverActive";
    private static final String OBSERVER_INVULNERABLE = "NarutoShinobiNationsBijuuObserverInvulnerable";
    private static final String OBSERVER_NO_PHYSICS = "NarutoShinobiNationsBijuuObserverNoPhysics";
    private static final String OBSERVER_INVISIBLE = "NarutoShinobiNationsBijuuObserverInvisible";
    private static final int CONTROL_NINJUTSU = 1250;
    private static final int CONTROL_FUINJUTSU = 750;

    private BijuuManager() {}

    public static void activate(ServerPlayer player, int stage) {
        if (WoodHumanManager.active(player) != null || SusanooManager.entity(player) != null || player.isPassenger()) return;
        BijuuType type = PlayerBijuuData.type(player);
        int maximum = type == BijuuType.JUUBI && PlayerBijuuData.unlockedStage(player) >= 4
                ? 5 : PlayerBijuuData.unlockedStage(player);
        if (type == null || stage < 1 || stage > maximum
                || type == BijuuType.JUUBI && stage != 4 && stage != 5) return;
        int previousStage = PlayerBijuuData.activeStage(player);
        PlayerBijuuData.setActiveStage(player, stage);
        if (previousStage <= 0 || !player.getPersistentData().contains(FORM_STARTED)) {
            player.getPersistentData().putLong(FORM_STARTED, player.level().getGameTime());
        }
        boolean bonded = PlayerBijuuData.unlockedStage(player, type) >= 4;
        boolean controlled = stage == 1 || bonded || (PlayerSkillData.get(player, SkillType.NINJUTSU) >= CONTROL_NINJUTSU
                && PlayerSkillData.get(player, SkillType.FUINJUTSU) >= CONTROL_FUINJUTSU);
        player.getPersistentData().putBoolean(FORM_CONTROLLED, controlled);
        sync(player);
        player.refreshDimensions();
        applyStage(player);
        removeAvatar(player);
        if (!controlled && stage <= 3) ensureBerserk(player, stage);
        else if (stage >= 2 && stage <= 4) {
            triggerAvatarAction(player, "transform");
            if (stage == 4) triggerAvatarAction(player, "roar");
        }
        transformationBurst(player, type, stage);
        player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.stage_active", stage).withStyle(ChatFormatting.GOLD));
    }

    public static void deactivate(ServerPlayer player) {
        applyTransformationCost(player, false);
        PlayerBijuuData.setActiveStage(player, 0);
        player.refreshDimensions();
        removeStageEffects(player);
        removeAvatar(player);
        restoreObserver(player);
        player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.deactivated").withStyle(ChatFormatting.GOLD));
    }

    private static void applyTransformationCost(ServerPlayer player, boolean forced) {
        int stage = PlayerBijuuData.activeStage(player);
        if (stage < 1 || stage > 3 || !player.getPersistentData().contains(FORM_STARTED)) return;
        BijuuType type = PlayerBijuuData.type(player);
        if (type != null && PlayerBijuuData.unlockedStage(player, type) >= 4) {
            player.getPersistentData().remove(FORM_STARTED);
            player.getPersistentData().remove(FORM_CONTROLLED);
            return;
        }
        if (!player.isAlive()) {
            player.getPersistentData().remove(FORM_STARTED);
            player.getPersistentData().remove(FORM_CONTROLLED);
            return;
        }
        boolean controlled = player.getPersistentData().getBoolean(FORM_CONTROLLED);
        if (!forced && !controlled) return;
        float ratio = switch (stage) { case 1 -> 0.20F; case 2 -> 0.50F; default -> 0.80F; };
        if (controlled) ratio *= 0.5F;
        player.setHealth(Math.max(1.0F, player.getHealth() - player.getMaxHealth() * ratio));
        player.getPersistentData().remove(FORM_STARTED);
        player.getPersistentData().remove(FORM_CONTROLLED);
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % 20 == 0 && player.level() instanceof ServerLevel level) {
            BijuuWorldData worldData = BijuuWorldData.get(level);
            for (BijuuType sealed : PlayerBijuuData.sealedTypes(player)) {
                worldData.bind(PlayerBijuuData.lineage(player, sealed), sealed,
                        BijuuWorldData.HolderKind.PLAYER, player.getUUID(), level, player.blockPosition());
            }
        }
        BijuuType type = PlayerBijuuData.type(player);
        if (type == null) {
            removeStageEffects(player);
            restoreObserver(player);
            return;
        }

        BijuuBondDialogueManager.tick(player);
        if (player.getHealth() <= 10.0F && player.tickCount % 100 == 0) {
            float chance = PlayerBijuuData.bond(player) >= 50.0F ? 0.08F : 0.02F;
            if (player.getRandom().nextFloat() < chance) {
                PlayerSkillData.restoreChakra(player, 50);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, false));
                player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.assistance",
                        Component.translatable("bijuu.naruto_shinobi_nations." + type.key())).withStyle(ChatFormatting.GOLD));
            }
        }

        int stage = PlayerBijuuData.activeStage(player);
        if (stage >= 1 && stage <= 3 && !player.getPersistentData().getBoolean(FORM_CONTROLLED)) {
            tickUncontrolledForm(player, stage);
            if (player.level().getGameTime() - player.getPersistentData().getLong(FORM_STARTED) >= 2400L) {
                applyTransformationCost(player, true);
                PlayerBijuuData.setActiveStage(player, 0);
                player.refreshDimensions();
                removeStageEffects(player);
                removeAvatar(player);
                restoreObserver(player);
                player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.control_lost_end")
                        .withStyle(ChatFormatting.RED));
                return;
            }
        }
        EntityDimensions expectedDimensions = playerDimensions(type, stage);
        if (stage >= 2 && (Math.abs(player.getBbWidth() - expectedDimensions.width) > 0.01F
                || Math.abs(player.getBbHeight() - expectedDimensions.height) > 0.01F)) {
            player.refreshDimensions();
        }
        if (stage <= 0) {
            removeStageEffects(player);
            return;
        }
        applyStage(player);
        boolean controlled = player.getPersistentData().getBoolean(FORM_CONTROLLED);
        if (!controlled && stage <= 3) ensureBerserk(player, stage);
    }

    private static void tickUncontrolledForm(ServerPlayer player, int stage) {
        if (!(player.level() instanceof ServerLevel)) return;
        BijuuEntity body = ensureBerserk(player, stage);
        if (body == null) return;
        beginObserver(player);
        player.setCamera(body);
        player.teleportTo(body.getX(), body.getY(), body.getZ());
        player.setDeltaMovement(Vec3.ZERO);
    }

    /** Natural progression follows the 1.7.10 trust + five-hearts breakthrough. */
    public static boolean unlockNextStage(ServerPlayer player, boolean requireBondAndDanger) {
        int current = PlayerBijuuData.unlockedStage(player);
        BijuuType type = PlayerBijuuData.type(player);
        if (type == null || current >= 4) return false;
        if (PlayerBijuuData.fusionDistrust(player, type) && !PlayerBijuuData.bondReady(player, type)) return false;
        if (requireBondAndDanger && (PlayerBijuuData.bond(player) < 50.0F || player.getHealth() > 10.0F)) return false;

        int cost = LEGACY_STAGE_COSTS[current];
        if (!PlayerShinobiData.spendJutsuPoints(player, cost)) {
            if (!requireBondAndDanger || player.tickCount % 200 == 0) {
                player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.jp", cost)
                        .withStyle(ChatFormatting.RED));
            }
            return false;
        }

        int next = current + 1;
        PlayerBijuuData.setUnlockedStage(player, next);
        PlayerBijuuData.setBond(player, 0.0F);
        PlayerSkillData.grantLevels(player, SkillType.NINJUTSU, LEGACY_NINJUTSU_REWARDS[current]);
        grantLegacyReleaseRewards(player, next);
        applyLegacyBreakthroughEffects(player);
        player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.breakthrough_" + next,
                Component.translatable("bijuu.naruto_shinobi_nations." + type.key())).withStyle(next == 4
                ? ChatFormatting.GOLD : ChatFormatting.RED));
        player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.stage_unlocked", next)
                .withStyle(ChatFormatting.GOLD));
        activate(player, next);
        return true;
    }

    private static void applyLegacyBreakthroughEffects(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 250, 10, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 700, 1, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 700, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 700, 1, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 700, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 700, 1, false, false));
    }

    private static void applyStage(ServerPlayer player) {
        int stage = PlayerBijuuData.activeStage(player);
        double speed = switch (stage) { case 1 -> 0.04D; case 2 -> 0.08D; case 3 -> 0.14D; default -> 0.25D; };
        if (stage == 4 && PlayerBijuuData.type(player) == BijuuType.ISOBU && !player.isInWater()) speed = 0.001D;
        AttributeInstance movement = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (movement != null) {
            movement.removeModifier(SPEED_ID);
            movement.addTransientModifier(new AttributeModifier(SPEED_ID, "Legacy Bijuu movement", speed, AttributeModifier.Operation.ADDITION));
        }
        AttributeInstance step = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (step != null) {
            step.removeModifier(STEP_ID);
            boolean juubi = PlayerBijuuData.type(player) == BijuuType.JUUBI;
            double height = switch (stage) {
                case 1 -> 0.5D;
                case 2 -> juubi ? 2.4D : 1.2D;
                case 3 -> juubi ? 4.0D : 2.0D;
                default -> juubi ? 6.0D : 3.0D;
            };
            if (height > 0.0D) step.addTransientModifier(new AttributeModifier(STEP_ID,
                    "Legacy Bijuu step height", height, AttributeModifier.Operation.ADDITION));
        }
        if (stage == 4 && PlayerBijuuData.type(player) == BijuuType.ISOBU) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, false, false));
        }
        applyIsobuArmor(player, stage == 4 && PlayerBijuuData.type(player) == BijuuType.ISOBU);
        applyStageDefenses(player, stage);
        int regeneration = switch (stage) { case 1 -> 0; case 2 -> 0; case 3 -> 1; default -> 2; };
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, regeneration, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 40, Math.max(0, stage - 1), false, false));
        if (stage >= 2) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, false, false));
        }
        boolean chomei = stage == 4 && PlayerBijuuData.type(player) == BijuuType.CHOMEI;
        if (chomei && !player.getAbilities().mayfly) {
            player.getPersistentData().putBoolean(CHOMEI_FLIGHT, true);
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        } else if (!chomei) removeFlight(player);
    }

    private static void removeStageEffects(ServerPlayer player) {
        AttributeInstance movement = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (movement != null) movement.removeModifier(SPEED_ID);
        AttributeInstance step = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (step != null) step.removeModifier(STEP_ID);
        removeStageDefenses(player);
        applyIsobuArmor(player, false);
        removeFlight(player);
    }

    private static void applyStageDefenses(ServerPlayer player, int stage) {
        double armor = switch (stage) { case 1 -> 4.0D; case 2 -> 10.0D; case 3 -> 18.0D; default -> 30.0D; };
        double toughness = switch (stage) { case 1 -> 1.0D; case 2 -> 4.0D; case 3 -> 8.0D; default -> 14.0D; };
        double knockback = switch (stage) { case 1 -> 0.15D; case 2 -> 0.35D; case 3 -> 0.65D; default -> 1.0D; };
        replaceStageModifier(player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR),
                STAGE_ARMOR_ID, "Bijuu stage armor", armor);
        replaceStageModifier(player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS),
                STAGE_TOUGHNESS_ID, "Bijuu stage toughness", toughness);
        replaceStageModifier(player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE),
                STAGE_KNOCKBACK_ID, "Bijuu stage stability", knockback);
    }

    private static void replaceStageModifier(AttributeInstance attribute, UUID id, String name, double amount) {
        if (attribute == null) return;
        AttributeModifier existing = attribute.getModifier(id);
        if (existing != null && Math.abs(existing.getAmount() - amount) < 0.0001D) return;
        if (existing != null) attribute.removeModifier(id);
        attribute.addTransientModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.ADDITION));
    }

    private static void removeStageDefenses(ServerPlayer player) {
        AttributeInstance armor = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        AttributeInstance toughness = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS);
        AttributeInstance knockback = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        if (armor != null) armor.removeModifier(STAGE_ARMOR_ID);
        if (toughness != null) toughness.removeModifier(STAGE_TOUGHNESS_ID);
        if (knockback != null) knockback.removeModifier(STAGE_KNOCKBACK_ID);
    }

    private static void applyIsobuArmor(ServerPlayer player, boolean enabled) {
        AttributeInstance armor = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        AttributeInstance toughness = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS);
        AttributeInstance knockback = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        if (armor != null) armor.removeModifier(ISOBU_ARMOR_ID);
        if (toughness != null) toughness.removeModifier(ISOBU_TOUGHNESS_ID);
        if (knockback != null) knockback.removeModifier(ISOBU_KNOCKBACK_ID);
        if (!enabled) return;
        if (armor != null) armor.addTransientModifier(new AttributeModifier(ISOBU_ARMOR_ID,
                "Isobu shell armor", 20.0D, AttributeModifier.Operation.ADDITION));
        if (toughness != null) toughness.addTransientModifier(new AttributeModifier(ISOBU_TOUGHNESS_ID,
                "Isobu shell toughness", 12.0D, AttributeModifier.Operation.ADDITION));
        if (knockback != null) knockback.addTransientModifier(new AttributeModifier(ISOBU_KNOCKBACK_ID,
                "Isobu shell stability", 1.0D, AttributeModifier.Operation.ADDITION));
    }

    private static void removeFlight(ServerPlayer player) {
        if (!player.getPersistentData().getBoolean(CHOMEI_FLIGHT)) return;
        player.getPersistentData().remove(CHOMEI_FLIGHT);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    public static float attackBonus(ServerPlayer player) {
        return switch (PlayerBijuuData.activeStage(player)) { case 1 -> 5.0F; case 2 -> 12.0F; case 3 -> 24.0F; case 4, 5 -> 40.0F; default -> 0.0F; };
    }

    public static EntityDimensions playerDimensions(BijuuType type, int stage) {
        if (type == null || stage <= 1 || stage == 5) return EntityDimensions.scalable(0.6F, 1.8F);
        if (stage <= 3) return EntityDimensions.scalable(1.8F, 2.5F);
        return fullDimensions(type);
    }

    /** A beast's full size, and a fully transformed player's. */
    public static EntityDimensions fullDimensions(BijuuType type) {
        return switch (type) {
            case SHUKAKU -> EntityDimensions.scalable(9.0F, 11.5F);
            case MATATABI -> EntityDimensions.scalable(5.625F, 5.25F);
            case ISOBU -> EntityDimensions.scalable(10.5F, 5.5F);
            case SON_GOKU -> EntityDimensions.scalable(9.0F, 10.5F);
            case KOKUO -> EntityDimensions.scalable(8.5F, 8.0F);
            case SAIKEN -> EntityDimensions.scalable(8.0F, 10.0F);
            case CHOMEI -> EntityDimensions.scalable(10.0F, 8.5F);
            case GYUKI -> EntityDimensions.scalable(11.0F, 10.0F);
            case KURAMA -> EntityDimensions.scalable(9.5F, 8.0F);
            case JUUBI -> EntityDimensions.scalable(17.0F, 22.0F);
        };
    }

    public static boolean castStageControl(ServerPlayer player, boolean shiftDown) {
        return castStageControl(player, null, shiftDown);
    }

    public static boolean castStageControl(ServerPlayer player, BijuuType requested, boolean shiftDown) {
        BijuuType current = PlayerBijuuData.type(player);
        if (requested != null && !PlayerBijuuData.has(player, requested)) {
            player.displayClientMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.none"), true);
            return false;
        }
        if (current == null && requested != null) {
            PlayerBijuuData.select(player, requested);
            current = requested;
        }
        if (current == null) {
            player.displayClientMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.none"), true);
            return false;
        }
        int active = PlayerBijuuData.activeStage(player);
        boolean uncontrolled = active >= 1 && active <= 3
                && !player.getPersistentData().getBoolean(FORM_CONTROLLED);
        if (uncontrolled && requested != null && current != requested) {
            player.displayClientMessage(Component.translatable(
                    "message.naruto_shinobi_nations.bijuu.uncontrolled_locked"), true);
            return false;
        }
        if (shiftDown) {
            if (active >= 4) {
                if (current == BijuuType.JUUBI) {
                    deactivate(player);
                    return true;
                }
                removeAvatar(player);
                BijuuType next = PlayerBijuuData.cycleFullForm(player);
                if (next != null) {
                    activate(player, 4);
                    player.displayClientMessage(Component.translatable(
                            "message.naruto_shinobi_nations.bijuu.form_selected",
                            Component.translatable("bijuu.naruto_shinobi_nations." + next.key())), true);
                    return true;
                }
            }
            if (active > 0) {
                if (uncontrolled) {
                    player.displayClientMessage(Component.translatable(
                            "message.naruto_shinobi_nations.bijuu.uncontrolled_locked"), true);
                    return false;
                }
                deactivate(player);
                return true;
            }
            return false;
        }

        if (requested != null && current != requested) {
            int previousStage = active;
            removeAvatar(player);
            removeStageEffects(player);
            PlayerBijuuData.select(player, requested);
            current = requested;
            active = 0;
            if (previousStage >= 4 && PlayerBijuuData.unlockedStage(player, requested) >= 4) {
                activate(player, 4);
                return true;
            }
        }

        int unlocked = PlayerBijuuData.unlockedStage(player);
        if (unlocked <= 0) {
            player.displayClientMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.no_stage"), true);
            return false;
        }
        if (current == BijuuType.JUUBI && unlocked >= 4) {
            // User-facing Juubi Stage 1 is the Jinchuriki overlay (internal 5),
            // and Stage 2 is the complete Juubi body (internal 4).
            if (active == 0) activate(player, 5);
            else if (active == 5) activate(player, 4);
            else deactivate(player);
            return true;
        }
        int maximum = unlocked;
        int next = active + 1;
        if (next > maximum) {
            if (uncontrolled) {
                player.displayClientMessage(Component.translatable(
                        "message.naruto_shinobi_nations.bijuu.uncontrolled_locked"), true);
                return false;
            }
            deactivate(player);
        } else {
            activate(player, next);
        }
        return true;
    }

    public static void removeAvatar(ServerPlayer player) {
        if (player.level() instanceof ServerLevel level) {
            // Form transitions must remove every old shell owned by this player. A radius
            // lookup could leave a delayed Stage 2/3 shell behind and render it over Stage 1.
            for (Entity entity : com.google.common.collect.Lists.newArrayList(level.getAllEntities())) {
                if (entity instanceof BijuuEntity bijuu && bijuu.isOwnedBy(player)) {
                    bijuu.discard();
                }
            }
        }
        restoreObserver(player);
    }

    public static boolean isControlledForm(ServerPlayer player) {
        return player.getPersistentData().getBoolean(FORM_CONTROLLED);
    }

    private static BijuuEntity ensureBerserk(ServerPlayer player, int stage) {
        if (!(player.level() instanceof ServerLevel level)) return null;
        BijuuEntity existing = level.getEntitiesOfClass(BijuuEntity.class,
                player.getBoundingBox().inflate(96.0D), entity -> entity.isOwnedBy(player) && entity.isBerserk())
                .stream().findFirst().orElse(null);
        if (existing != null) {
            if (existing.formStage() != stage) existing.setFormStage(stage);
            return existing;
        }
        BijuuEntity body = ModEntities.BIJUU.get().create(level);
        if (body == null) return null;
        body.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        body.bindBerserk(player, PlayerBijuuData.type(player), stage);
        level.addFreshEntity(body);
        body.triggerAction("transform");
        return body;
    }

    private static void beginObserver(ServerPlayer player) {
        if (player.getPersistentData().getBoolean(OBSERVER_ACTIVE)) return;
        player.getPersistentData().putBoolean(OBSERVER_ACTIVE, true);
        player.getPersistentData().putBoolean(OBSERVER_INVULNERABLE, player.isInvulnerable());
        player.getPersistentData().putBoolean(OBSERVER_NO_PHYSICS, player.noPhysics);
        player.getPersistentData().putBoolean(OBSERVER_INVISIBLE, player.isInvisible());
        player.setInvulnerable(true);
        player.noPhysics = true;
        player.setInvisible(true);
    }

    private static void restoreObserver(ServerPlayer player) {
        if (!player.getPersistentData().getBoolean(OBSERVER_ACTIVE)) return;
        player.setCamera(player);
        player.setInvulnerable(player.getPersistentData().getBoolean(OBSERVER_INVULNERABLE));
        player.noPhysics = player.getPersistentData().getBoolean(OBSERVER_NO_PHYSICS);
        player.setInvisible(player.getPersistentData().getBoolean(OBSERVER_INVISIBLE));
        player.getPersistentData().remove(OBSERVER_ACTIVE);
        player.getPersistentData().remove(OBSERVER_INVULNERABLE);
        player.getPersistentData().remove(OBSERVER_NO_PHYSICS);
        player.getPersistentData().remove(OBSERVER_INVISIBLE);
    }

    public static void releaseOnDeath(LivingEntity host) {
        if (!(host.level() instanceof ServerLevel level)) return;
        if (host instanceof ServerPlayer player) {
            for (BijuuType type : List.copyOf(PlayerBijuuData.sealedTypes(player))) {
                if (type == BijuuType.JUUBI) {
                    if (!BijuuWorldData.get(level).releaseJuubiOnDeath()) continue;
                    UUID lineage = PlayerBijuuData.lineage(player, type);
                    UUID creator = PlayerBijuuData.fusionCreator(player);
                    net.minecraft.nbt.CompoundTag nine = PlayerBijuuData.fusionNine(player);
                    PlayerBijuuData.unseal(player, type);
                    removeTransformationItem(player, type);
                    queueReleased(level, host.position(), type, lineage, creator, nine, false);
                    continue;
                }
                // A completed friendship is permanent across player death.
                if (PlayerBijuuData.unlockedStage(player, type) >= 4
                        && !PlayerBijuuData.fusionDistrust(player, type)) continue;
                UUID lineage = PlayerBijuuData.lineage(player, type);
                boolean distrust = PlayerBijuuData.fusionDistrust(player, type);
                PlayerBijuuData.unseal(player, type);
                removeTransformationItem(player, type);
                queueReleased(level, host.position(), type, lineage, null,
                        new net.minecraft.nbt.CompoundTag(), distrust);
            }
            return;
        }
        for (BijuuType type : BijuuHostData.types(host)) {
            UUID lineage = BijuuHostData.lineage(host, type);
            BijuuHostData.remove(host, type);
            queueReleased(level, host.position(), type, lineage,
                    type == BijuuType.JUUBI ? BijuuHostData.hostFusionCreator(host) : null,
                    type == BijuuType.JUUBI ? BijuuHostData.hostFusionNine(host) : new net.minecraft.nbt.CompoundTag(),
                    false);
        }
    }

    private static void queueReleased(ServerLevel level, Vec3 position, BijuuType type, UUID lineage,
                                      UUID creator, net.minecraft.nbt.CompoundTag nine, boolean distrust) {
        Vec3 safePosition = new Vec3(position.x, position.y, position.z);
        net.minecraft.nbt.CompoundTag safeNine = nine == null
                ? new net.minecraft.nbt.CompoundTag() : nine.copy();
        level.getServer().tell(new TickTask(level.getServer().getTickCount() + 1, () -> {
            if (level.getServer() != null) {
                spawnReleased(level, safePosition, type, lineage, creator, safeNine, distrust);
            }
        }));
    }

    static void removeTransformationItem(ServerPlayer player, BijuuType type) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(ModItems.bijuuTransformation(type))) {
                player.getInventory().setItem(slot, ItemStack.EMPTY);
            }
        }
    }

    private static void spawnReleased(ServerLevel level, Vec3 position, BijuuType type, UUID lineage) {
        spawnReleased(level, position, type, lineage, null, new net.minecraft.nbt.CompoundTag());
    }

    private static void spawnReleased(ServerLevel level, Vec3 position, BijuuType type, UUID lineage,
                                      UUID creator, net.minecraft.nbt.CompoundTag nine) {
        spawnReleased(level, position, type, lineage, creator, nine, false);
    }

    private static void spawnReleased(ServerLevel level, Vec3 position, BijuuType type, UUID lineage,
                                      UUID creator, net.minecraft.nbt.CompoundTag nine, boolean distrust) {
        BijuuEntity entity = ModEntities.BIJUU.get().create(level);
        if (entity == null) return;
        entity.setBijuuType(type);
        entity.setLineageId(lineage);
        if (type == BijuuType.JUUBI) entity.setFusionOrigin(creator, nine);
        if (type == BijuuType.JUUBI) entity.setReleasedRampage(true);
        entity.setFusionDistrust(distrust);
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BlockPos.containing(position));
        entity.moveTo(surface.getX() + 0.5D, surface.getY() + 1.0D, surface.getZ() + 0.5D,
                level.random.nextFloat() * 360.0F, 0.0F);
        if (!level.addFreshEntity(entity)) {
            // A disabled wild-spawn policy must not leave an unsealed, nonexistent holder in the unique index.
            BijuuWorldData.get(level).remove(entity.lineageId());
            return;
        }
        BijuuWorldData.get(level).bind(entity.lineageId(), type, BijuuWorldData.HolderKind.WILD,
                entity.getUUID(), level, entity.blockPosition());
        entity.triggerAction("roar");
    }

    public static boolean startBombCharge(ServerPlayer player) {
        int stage = PlayerBijuuData.activeStage(player);
        if (PlayerBijuuData.type(player) == BijuuType.JUUBI && stage == 5) return false;
        if (stage < 3 || !(player.level() instanceof ServerLevel level)) return false;
        if (chargingBomb(player)) {
            player.displayClientMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.bomb_charging"), true);
            return false;
        }
        int cost = 150 + PlayerSkillData.get(player, SkillType.NINJUTSU) * 15 / 100;
        if (stage < 4 && !PlayerSkillData.consumeChakra(player, cost)) {
            player.displayClientMessage(Component.translatable("text.naruto_shinobi_nations.message.not_enough_chakra",
                    cost), true);
            return false;
        }
        int chargeTicks = 200;
        BijuuBombEntity bomb = new BijuuBombEntity(ModEntities.BIJUU_BOMB.get(), level);
        bomb.beginCharge(player, chargeTicks, stage);
        bomb.setPos(bombMouthPosition(player));
        level.addFreshEntity(bomb);
        level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 3.2F, 0.6F);
        triggerAvatarAction(player, "bomb_charge");
        return true;
    }

    public static void releaseBombCharge(ServerPlayer player) {
        if (PlayerBijuuData.activeStage(player) < 4 || !(player.level() instanceof ServerLevel level)) return;
        level.getEntitiesOfClass(BijuuBombEntity.class, player.getBoundingBox().inflate(160.0D),
                bomb -> bomb.isOwnedBy(player) && bomb.isCharging() && bomb.formStage() >= 4)
                .forEach(BijuuBombEntity::releaseCharge);
    }

    public static Vec3 bombMouthPosition(ServerPlayer player) {
        BijuuType type = PlayerBijuuData.type(player);
        if (type == null) return player.getEyePosition().add(player.getLookAngle().scale(1.5D));
        return mouth(type, PlayerBijuuData.activeStage(player), player.position(), Vec3.directionFromRotation(0.0F, player.getYRot()));
    }

    /** The open jaws while the bomb gathers, measured on each model (assets-source/beasts, bomb_charge). */
    public static Vec3 mouth(BijuuType type, int stage, Vec3 feet, Vec3 ahead) {
        if (stage < 4) return feet.add(ahead.scale(0.6D)).add(0.0D, 1.1D, 0.0D);
        double[] at = switch (type) {   // ahead, up
            case SHUKAKU -> new double[]{6.6D, 7.7D};
            case MATATABI -> new double[]{7.3D, 7.4D};
            case ISOBU -> new double[]{9.1D, 2.9D};
            case SON_GOKU -> new double[]{3.6D, 9.6D};
            case KOKUO -> new double[]{12.6D, 9.4D};
            case SAIKEN -> new double[]{3.4D, 11.9D};
            case CHOMEI -> new double[]{1.1D, 10.9D};
            case GYUKI -> new double[]{6.8D, 11.4D};
            case KURAMA -> new double[]{12.8D, 11.3D};
            case JUUBI -> new double[]{5.6D, 22.0D};
        };
        return feet.add(ahead.scale(at[0])).add(0.0D, at[1], 0.0D);
    }

    /** Middle of a ball that touches those jaws; before the low half form it also rises as it grows, clear of the ground. */
    public static Vec3 beforeMouth(Vec3 mouth, int stage, Vec3 ahead, double radius) {
        return stage < 4 ? mouth.add(ahead.scale(radius * 0.74D)).add(0.0D, radius * 0.6D, 0.0D) : mouth.add(ahead.scale(radius * 0.95D));
    }

    /** How big the gathering bomb gets before this beast's jaws, in blocks from its middle. */
    static float bombSize(BijuuType type, int stage) {
        if (stage < 4) return 2.4F;
        return switch (type) {
            case ISOBU -> 2.7F;   // its chin is this far above the ground
            case MATATABI, CHOMEI -> 3.0F;
            case SHUKAKU, SON_GOKU, KOKUO, SAIKEN -> 3.6F;
            case GYUKI -> 4.2F;
            case KURAMA -> 5.0F;
            case JUUBI -> 11.0F;
        };
    }

    public static void triggerAvatarAction(ServerPlayer player, String action) {
        if (!(player.level() instanceof ServerLevel level)) return;
        if (isControlledForm(player) && PlayerBijuuData.activeStage(player) >= 2
                && PlayerBijuuData.activeStage(player) <= 4) {
            ClientboundBijuuActionPacket packet = new ClientboundBijuuActionPacket(player.getId(), action);
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
            ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player), packet);
        }
        level.getEntitiesOfClass(BijuuEntity.class, player.getBoundingBox().inflate(40.0D),
                entity -> entity.isOwnedBy(player)).forEach(entity -> entity.triggerAction(action));
    }

    public static double fullFormReach(BijuuType type) {
        if (type == null) return 20.0D;
        return switch (type) {
            case MATATABI, CHOMEI -> 26.0D;
            case SHUKAKU, ISOBU, SON_GOKU, KOKUO, SAIKEN -> 30.0D;
            case GYUKI, KURAMA -> 36.0D;
            case JUUBI -> 52.0D;
        };
    }

    static boolean chargingBomb(ServerPlayer player) {
        return !player.level().getEntitiesOfClass(BijuuBombEntity.class, player.getBoundingBox().inflate(160.0D),
                bomb -> bomb.isOwnedBy(player) && bomb.isCharging()).isEmpty();
    }

    /** The next blow of the chain; a click during the blow before it does not cut that one short. */
    private static void strike(ServerPlayer player) {
        CompoundTagAccess data = new CompoundTagAccess(player);
        long now = player.level().getGameTime(), since = now - data.getLong(STRIKE_TICK);
        if (since >= 0L && since < 9L) return;
        int variant = since > 60L ? 0 : data.getInt(ATTACK_VARIANT);
        data.putInt(ATTACK_VARIANT, variant + 1);
        data.putLong(STRIKE_TICK, now);
        triggerAvatarAction(player, BijuuEntity.STRIKES[Math.floorMod(variant, BijuuEntity.STRIKES.length)]);
    }

    public static boolean performFullFormMelee(ServerPlayer player) {
        if (PlayerBijuuData.activeStage(player) < 4 || !(player.level() instanceof ServerLevel level)) return false;
        if (chargingBomb(player)) return false;   // its jaws are full
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        double reach = fullFormReach(PlayerBijuuData.type(player));
        Vec3 end = start.add(look.scale(reach));
        double sweep = Math.max(4.0D, player.getBbWidth() * 0.55D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, start, end,
                player.getBoundingBox().expandTowards(look.scale(reach)).inflate(sweep), entity ->
                        entity instanceof LivingEntity living && living.isAlive() && entity != player
                                && (!(entity instanceof BijuuEntity bijuu) || !bijuu.isOwnedBy(player))
                                && (!(entity instanceof net.minecraft.world.entity.player.Player other)
                                || player.canHarmPlayer(other)));
        strike(player);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity target)) return false;
        player.attack(target);
        player.swing(InteractionHand.MAIN_HAND, true);
        return true;
    }

    public static void tickLocator(ServerPlayer player) {
        BijuuType type = PlayerBijuuData.locatorType(player);
        if (type == null || !(player.level() instanceof ServerLevel level) || !ShinobiDimensions.isShinobiWorld(level)) return;
        double dx = player.getX() - PlayerBijuuData.locatorX(player);
        double dz = player.getZ() - PlayerBijuuData.locatorZ(player);
        if (dx * dx + dz * dz > 100.0D) return;
        int countdown = PlayerBijuuData.locatorCountdown(player);
        if (countdown < 0) {
            countdown = 200;
            player.sendSystemMessage(Component.translatable("message.naruto_shinobi_nations.bijuu.awakening").withStyle(ChatFormatting.DARK_RED));
        } else {
            countdown--;
            if (countdown == 160 || countdown == 120 || countdown == 80 || countdown == 40) {
                level.explode(null, PlayerBijuuData.locatorX(player), player.getY(), PlayerBijuuData.locatorZ(player), 2.0F, ServerLevel.ExplosionInteraction.NONE);
            }
            if (countdown <= 0) {
                BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        new BlockPos(PlayerBijuuData.locatorX(player), level.getMinBuildHeight(), PlayerBijuuData.locatorZ(player)));
                BijuuEntity bijuu = ModEntities.BIJUU.get().create(level);
                if (bijuu != null) {
                    bijuu.setBijuuType(type); bijuu.setPos(surface.getX() + 0.5D, surface.getY() + 1.0D, surface.getZ() + 0.5D);
                    level.addFreshEntity(bijuu);
                    bijuu.triggerAction("roar");
                }
                PlayerBijuuData.clearLocator(player);
                return;
            }
        }
        PlayerBijuuData.setLocatorCountdown(player, countdown);
    }

    public static void grantLegacyReleaseRewards(ServerPlayer player, int stage) {
        if (stage != 4) return;
        BijuuType type = PlayerBijuuData.type(player);
        if (type == null) return;
        List<NatureRelease> releases = switch (type) {
            case SHUKAKU -> List.of(NatureRelease.WIND, NatureRelease.EARTH);
            case MATATABI -> List.of(NatureRelease.FIRE);
            case SON_GOKU -> List.of(NatureRelease.FIRE, NatureRelease.EARTH);
            case ISOBU, SAIKEN, GYUKI -> List.of(NatureRelease.WATER);
            case KOKUO -> List.of(NatureRelease.WATER, NatureRelease.FIRE);
            case CHOMEI, KURAMA -> List.of(NatureRelease.WIND);
            case JUUBI -> List.of(NatureRelease.FIRE, NatureRelease.WATER, NatureRelease.EARTH,
                    NatureRelease.WIND, NatureRelease.LIGHTNING);
        };
        releases.forEach(release -> PlayerShinobiData.addNatureRelease(player, release));
    }

    public static void sync(ServerPlayer player) {
        ClientboundBijuuStatePacket packet = new ClientboundBijuuStatePacket(player.getId(), PlayerBijuuData.type(player),
                PlayerBijuuData.activeStage(player), PlayerBijuuData.unlockedStage(player),
                PlayerBijuuData.sealedCount(player), PlayerBijuuData.has(player, BijuuType.JUUBI), isControlledForm(player));
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player), packet);
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                new ClientboundBijuuStatePacket(target.getId(), PlayerBijuuData.type(target),
                        PlayerBijuuData.activeStage(target), PlayerBijuuData.unlockedStage(target),
                        PlayerBijuuData.sealedCount(target), PlayerBijuuData.has(target, BijuuType.JUUBI), isControlledForm(target)));
    }

    public static void onFullFormAttack(ServerPlayer player, LivingEntity target) {
        if (PlayerBijuuData.activeStage(player) < 4 || !(player.level() instanceof ServerLevel level)) return;

        CompoundTagAccess attackData = new CompoundTagAccess(player);
        long now = level.getGameTime();
        long last = attackData.getLong(ATTACK_EFFECT_TICK);
        if (now - last < 6L) return;
        attackData.putLong(ATTACK_EFFECT_TICK, now);
        BijuuType type = PlayerBijuuData.type(player);
        if (type == null) return;
        BijuuEntity.applyTypeImpact(level, type, player.position(), player.getLookAngle(), target, true);

        double radius = switch (type) {
            case SHUKAKU, MATATABI, ISOBU -> 4.0D;
            case SON_GOKU, KOKUO, SAIKEN, CHOMEI -> 5.0D;
            case GYUKI, KURAMA -> 6.0D;
            case JUUBI -> 8.0D;
        };
        level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(radius), other ->
                        other != player && other != target && other.isAlive()
                                && (!(other instanceof net.minecraft.world.entity.player.Player otherPlayer)
                                || player.canHarmPlayer(otherPlayer)))
                .forEach(other -> BijuuEntity.applyTypeImpact(level, type, player.position(),
                        player.getLookAngle(), other, false));
    }

    private static void transformationBurst(ServerPlayer player, BijuuType type, int stage) {
        if (!(player.level() instanceof ServerLevel level)) return;
        double spread = 0.8D + stage * 0.55D;
        int count = 24 + stage * 16;
        net.minecraft.core.particles.ParticleOptions primary = switch (type) {
            case SHUKAKU -> net.minecraft.core.particles.ParticleTypes.POOF;
            case MATATABI -> net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME;
            case ISOBU, SAIKEN -> net.minecraft.core.particles.ParticleTypes.SPLASH;
            case SON_GOKU -> net.minecraft.core.particles.ParticleTypes.FLAME;
            case KOKUO -> net.minecraft.core.particles.ParticleTypes.CLOUD;
            case CHOMEI -> net.minecraft.core.particles.ParticleTypes.END_ROD;
            case GYUKI -> net.minecraft.core.particles.ParticleTypes.SQUID_INK;
            case KURAMA -> net.minecraft.core.particles.ParticleTypes.FLAME;
            case JUUBI -> net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH;
        };
        level.sendParticles(primary, player.getX(), player.getY() + 1.0D, player.getZ(), count,
                spread, 1.2D + stage * 0.25D, spread, 0.08D);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, player.getX(), player.getY() + 0.5D,
                player.getZ(), count / 2, spread, 0.6D, spread, 0.12D);
        level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS,
                1.4F + stage * 0.25F, 0.86F - type.legacyId() * 0.012F);
    }

    /** Tiny wrapper keeps persistent-data calls readable without exposing storage keys elsewhere. */
    private record CompoundTagAccess(ServerPlayer player) {
        int getInt(String key) { return player.getPersistentData().getInt(key); }
        long getLong(String key) { return player.getPersistentData().getLong(key); }
        void putInt(String key, int value) { player.getPersistentData().putInt(key, value); }
        void putLong(String key, long value) { player.getPersistentData().putLong(key, value); }
    }
}
