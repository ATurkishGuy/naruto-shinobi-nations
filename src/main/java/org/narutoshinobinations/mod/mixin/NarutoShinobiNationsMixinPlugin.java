package org.narutoshinobinations.mod.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class NarutoShinobiNationsMixinPlugin implements IMixinConfigPlugin {
    private static final String EMBEDDIUM_RENDERER =
            "me/jellysquid/mods/sodium/client/render/SodiumWorldRenderer.class";

    private boolean embeddiumLoaded;

    @Override
    public void onLoad(String mixinPackage) {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        embeddiumLoaded = loader != null && loader.getResource(EMBEDDIUM_RENDERER) != null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("LevelRendererMixin")) {
            return !embeddiumLoaded;
        }
        if (mixinClassName.endsWith("EmbeddiumWorldRendererMixin")) {
            return embeddiumLoaded;
        }
        return true;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
