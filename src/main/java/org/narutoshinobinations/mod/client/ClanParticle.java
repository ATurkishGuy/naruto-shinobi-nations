package org.narutoshinobinations.mod.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

public class ClanParticle extends TextureSheetParticle {
    protected ClanParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            double velocityX,
            double velocityY,
            double velocityZ,
            SpriteSet sprites,
            float red,
            float green,
            float blue,
            float scale,
            int lifetime
    ) {
        super(level, x, y, z, velocityX, velocityY, velocityZ);
        this.rCol = red;
        this.gCol = green;
        this.bCol = blue;
        this.quadSize = scale;
        this.lifetime = lifetime + random.nextInt(Math.max(2, lifetime / 3));
        this.gravity = -0.01F;
        this.friction = 0.92F;
        this.hasPhysics = false;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        alpha = Mth.clamp(1.0F - age / (float)lifetime, 0.0F, 1.0F);
        quadSize *= 0.985F;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static ParticleProvider<SimpleParticleType> provider(
            SpriteSet sprites,
            float red,
            float green,
            float blue,
            float scale,
            int lifetime
    ) {
        return (type, level, x, y, z, vx, vy, vz) -> {
            float chance = switch (org.narutoshinobinations.mod.ModClientConfig.EFFECT_QUALITY.get()) {
                case LOW -> 0.38F;
                case MEDIUM -> 0.72F;
                case HIGH -> 1.0F;
            };

            if (level.random.nextFloat() > chance) {
                return null;
            }

            return new ClanParticle(level, x, y, z, vx, vy, vz, sprites, red, green, blue, scale, lifetime);
        };
    }
}
