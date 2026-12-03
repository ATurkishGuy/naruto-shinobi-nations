package org.narutoshinobinations.mod;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/**
 * A clan shinobi's body, left lying for a minute after death (PLAN_SIMYA_DNA.md): the only way to an enemy's blood.
 * It shows the dead one (a player's skin or the NPC's look) lying down, and gives three tubes of blood.
 */
public class CorpseEntity extends Entity {
    public static final int LIFETIME = 60 * 20, TUBES = 3;
    private static final EntityDataAccessor<String> DONOR = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DONOR_ID = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> VARIANT = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> CLAN = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.INT);
    /** The dead one's village (diplomacy key), "" for none: village mates need the Kage's leave even for a body. */
    private String village = "";
    /** Blood quality on top of the source (rank, a legend), and whether it is a legend's (server only). */
    private int bonus;
    private boolean legend;

    public CorpseEntity(EntityType<? extends CorpseEntity> type, Level level) {
        super(type, level);
    }

    public static CorpseEntity of(ServerLevel level, LivingEntity dead, ShinobiClan clan) {
        CorpseEntity corpse = new CorpseEntity(ModEntities.CORPSE.get(), level);
        corpse.moveTo(dead.getX(), dead.getY(), dead.getZ(), dead.getYRot(), 0.0F);
        corpse.entityData.set(DONOR, dead.getName().getString());
        corpse.entityData.set(CLAN, clan.key());
        if (dead instanceof Player) corpse.entityData.set(DONOR_ID, dead.getUUID().toString());
        if (dead instanceof NarutoNpcEntity npc) corpse.entityData.set(VARIANT, npc.getVariant().key());
        String key = VillageAffiliation.diplomacyKey(dead);
        corpse.village = key == null ? "" : key;
        corpse.bonus = BloodDraw.bonus(dead);
        corpse.legend = BloodDraw.legend(dead);
        return corpse;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DONOR, "");
        entityData.define(DONOR_ID, "");
        entityData.define(VARIANT, "");
        entityData.define(CLAN, "");
        entityData.define(LEFT, TUBES);
    }

    public String donor() { return entityData.get(DONOR); }
    public String variant() { return entityData.get(VARIANT); }
    public ShinobiClan clan() { return ShinobiClan.fromKey(entityData.get(CLAN)); }
    public int tubesLeft() { return entityData.get(LEFT); }
    public String village() { return village; }
    public int bonus() { return bonus; }
    public boolean legend() { return legend; }

    /** Warm for 20 s, cooling for 20 more, then cold: the blood goes off with it (part 3.1). */
    public int baseQuality() {
        return tickCount < 400 ? 85 : tickCount < 800 ? 65 : 40;
    }

    /** No blood at all (the same one killed again within ten minutes: no blood farm at a spawn). */
    public void dry() {
        entityData.set(LEFT, 0);
    }

    public UUID donorId() {
        String id = entityData.get(DONOR_ID);
        return id.isEmpty() ? null : UUID.fromString(id);
    }

    public void takeTube() {
        entityData.set(LEFT, Math.max(0, tubesLeft() - 1));
    }

    @Override
    public void tick() {
        super.tick();
        if (!isNoGravity()) setDeltaMovement(getDeltaMovement().add(0.0D, -0.04D, 0.0D));
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(0.5D, 0.98D, 0.5D));
        if (!level().isClientSide && tickCount > LIFETIME) discard();
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
