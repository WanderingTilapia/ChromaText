package com.chromatext;

import net.minecraftforge.fml.common.Loader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * 只在装了 Obscure Tooltips 时才应用工具提示那一个 mixin。
 *
 * <p>原版 {@code FontRenderer} 上的补丁走的是另一份配置（{@code mixins.chromatext.json}），
 * 不经过这里，所以没装工具提示 mod 时那部分照常生效。</p>
 */
public class ChromaTextMixinPlugin implements IMixinConfigPlugin {

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        try {
            if (Loader.isModLoaded("obscure_tooltips")) {
                ChromaText.mixinsApplied = true;
                return true;
            }
        } catch (Throwable ignored) {
            // 加载早期 Loader 还不可用时按「没装」处理，工具提示的补丁本来也用不上。
        }
        return false;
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
