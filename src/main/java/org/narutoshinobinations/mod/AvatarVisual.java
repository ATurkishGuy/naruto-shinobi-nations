package org.narutoshinobinations.mod;

import software.bernie.geckolib.animatable.GeoEntity;

/** Read-only bridge from server state to geometry/animation. */
public interface AvatarVisual extends GeoEntity {
    int avatarAction();
    long avatarActionStart();
    /** Game time a strike connected (pose freezes there, then retracts), or -1. */
    long avatarImpactAt();
    boolean avatarFlying();
    boolean avatarMoving();
}
