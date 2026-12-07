package com.chromatext;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import zone.rong.mixinbooter.IEarlyMixinLoader;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * coremod 入口，同时负责把原版类上的 mixin 配置挂到「早期」通道。
 *
 * <p>为什么不另写一个 {@code IEarlyMixinLoader} 类：MixinBooter 的早期阶段拿的是
 * FML 的 coremod 包装对象，取出里面的 {@code coreModInstance}（即本类）再判断
 * {@code instanceof IEarlyMixinLoader}——它不会去 jar 里翻别的类。所以必须由这个
 * coremod 插件自己实现接口，配置才会在 {@code FontRenderer} 加载之前注册进去。</p>
 *
 * <p>本类不注册任何 ASM 转换器，纯粹是为了拿到早期加载的资格。</p>
 */
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.Name("ChromaText")
public class ChromaTextCorePlugin implements IFMLLoadingPlugin, IEarlyMixinLoader {

    @Override
    public List<String> getMixinConfigs() {
        return Collections.singletonList("mixins.chromatext.json");
    }

    @Override
    public String[] getASMTransformerClass() {
        return new String[0];
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
