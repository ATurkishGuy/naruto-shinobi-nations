package org.narutoshinobinations.mod;

import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.core.animation.*;

public final class AvatarAnimations {
    private AvatarAnimations(){}
    public static <T extends Entity & AvatarVisual> void register(T entity,AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new AnimationController<T>(entity,"avatar",3,state->{
            String clip=switch(entity.avatarAction()){
                case 1->"left_punch";case 2->"right_punch";case 3->"dive_prepare";case 4->"dive";case 5->"recover";
                default->entity instanceof SusanooEntity s&&s.landing()?"landing":entity.avatarFlying()?((entity instanceof SusanooEntity s&&s.owner()!=null?s.owner().getDeltaMovement().y:entity.getDeltaMovement().y)>.04||!entity.avatarMoving()?"wingbeat":"glide"):
                        !entity.onGround()&&entity instanceof WoodHumanEntity?"jump":entity.avatarMoving()?(entity instanceof SusanooEntity s&&s.avatarSprinting()?"run":"walk"):"idle";
            };
            return state.setAndContinue(entity.avatarAction()>0?RawAnimation.begin().thenPlayAndHold("animation.avatar."+clip):RawAnimation.begin().thenLoop("animation.avatar."+clip));
        }));
    }
}
