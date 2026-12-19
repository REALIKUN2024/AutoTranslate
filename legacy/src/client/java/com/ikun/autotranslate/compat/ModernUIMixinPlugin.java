package com.ikun.autotranslate.compat;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Enables the optional ModernUI bridge only when its text layout engine with
 * the expected lookup API is present. Clients without ModernUI skip the bridge
 * cleanly (no missing-target errors, no hard dependency).
 */
public final class ModernUIMixinPlugin implements IMixinConfigPlugin {
    private boolean available;

    @Override
    public void onLoad(String mixinPackage) {
        available = detect();
    }

    private static boolean detect() {
        try {
            // Do not load or reflect on ModernUI classes here: method signature
            // resolution would load Minecraft's FontManager before its own
            // mixins are prepared. A resource lookup is side-effect free.
            return ModernUIMixinPlugin.class.getClassLoader()
                    .getResource("icyllis/modernui/mc/text/TextLayoutEngine.class") != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return available;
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
