package com.ikun.autotranslate.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.io.IOException;
import java.util.List;
import java.util.Set;

/** Install the optional GuideME hooks together, or leave the normal font path intact. */
public final class GuideMixinPlugin implements IMixinConfigPlugin {
    private boolean available;

    @Override
    public void onLoad(String mixinPackage) {
        available = supports("internal/screen/GuideScreen",
                "loadPage(Lnet/minecraft/resources/ResourceLocation;)V", "updateScreenLayout()V",
                "scaledRender(Lnet/minecraft/client/gui/GuiGraphics;Lguideme/render/RenderContext;IIF)V")
                && supports("internal/screen/GuideNavBar", "setPinned(Z)V", "updateLayout()V")
                && supports("document/block/LytDocument", "invalidateLayout()V",
                        "updateLayout(Lguideme/layout/LayoutContext;I)V")
                && supports("layout/flow/LineBuilder",
                        "appendText(Ljava/lang/String;Lguideme/document/flow/LytFlowContent;)V")
                && supports("layout/flow/LineTextRun",
                        "renderBatch(Lguideme/render/RenderContext;Lnet/minecraft/client/renderer/MultiBufferSource;)V");
    }

    // Reading method signatures avoids loading any game classes before Mixin is ready.
    private static boolean supports(String path, String... signatures) {
        try (var input = GuideMixinPlugin.class.getClassLoader().getResourceAsStream("guideme/" + path + ".class")) {
            if (input == null) {
                return false;
            }
            ClassNode node = new ClassNode();
            new ClassReader(input).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            for (String signature : signatures) {
                if (node.methods.stream().noneMatch(method -> signature.equals(method.name + method.desc))) {
                    return false;
                }
            }
            return true;
        } catch (IOException | IllegalArgumentException ignored) {
            return false;
        }
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return !targetClassName.startsWith("guideme.") || available;
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public List<String> getMixins() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public void preApply(String target, ClassNode node, String name, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String name, IMixinInfo info) {}
}
