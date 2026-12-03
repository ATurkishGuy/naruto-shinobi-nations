package org.narutoshinobinations.mod.client;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.*;

/** One owner lookup and coordinate convention for both camera modes and player visibility. */
public final class AvatarViewState {
    private AvatarViewState(){}
    public static Entity avatar(Entity owner){
        if(owner==null)return null;
        if(owner.getVehicle() instanceof WoodHumanEntity wood&&wood.isOwnedBy(owner))return wood;
        return owner.level().getEntitiesOfClass(SusanooEntity.class,owner.getBoundingBox().inflate(48),
                entity->entity.isOwnedBy(owner)&&entity.visualStage()>=5&&!entity.isRemoved()).stream().findFirst().orElse(null);
    }
    public static boolean transformed(Entity owner){return avatar(owner)!=null;}
    public static double zoom(Entity avatar){return Math.max(12,avatar.getBbHeight()*(avatar instanceof SusanooEntity?1.6:1.45));}
    public static Vec3 anchor(Entity avatar,Entity owner,float partial,boolean thirdPerson){
        Entity frame=avatar instanceof SusanooEntity?owner:avatar;
        double x=Mth.lerp(partial,frame.xOld,frame.getX()),y=Mth.lerp(partial,frame.yOld,frame.getY()),z=Mth.lerp(partial,frame.zOld,frame.getZ());
        double height=avatar.getBbHeight();
        // v3 Susanoo 5-6 are drawn 1.3x taller than their hitbox; eyes sit at 141/128 of it.
        boolean susanoo=avatar instanceof SusanooEntity;
        if(thirdPerson)return new Vec3(x,y+height*(susanoo?.7:.55),z);
        // Place the eyes in front of the face; never add the rider's seat height twice.
        double yaw=Math.toRadians(Mth.rotLerp(partial,owner.yRotO,owner.getYRot()));
        double forward=height*(susanoo?.1:.075);
        return new Vec3(x-Math.sin(yaw)*forward,y+height*(susanoo?1.1:.84),z+Math.cos(yaw)*forward);
    }
}
