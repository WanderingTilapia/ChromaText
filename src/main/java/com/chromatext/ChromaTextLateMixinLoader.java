package com.chromatext;

import zone.rong.mixinbooter.ILateMixinLoader;
import zone.rong.mixinbooter.MixinLoader;

import java.util.Collections;
import java.util.List;

/**
 * 注册只在装了 Obscure Tooltips 时才需要的 mixin。
 *
 * <p>它盯的是第三方的 {@code TextComponent} 类，而那个类要等 mod 构造完才可能被加载，
 * 所以走晚加载通道，并交给 {@link ChromaTextMixinPlugin} 按 mod 是否在场决定要不要应用。</p>
 *
 * <p>仓库里不含 Obscure Tooltips 的 jar：没有它时那段代码根本不参与编译，
 * 配置文件也不在 jar 里，所以这里要先确认配置存在。</p>
 */
@MixinLoader
public class ChromaTextLateMixinLoader implements ILateMixinLoader {

    private static final String CONFIG = "mixins.chromatext.late.json";

    @Override
    public List<String> getMixinConfigs() {
        if (ChromaTextLateMixinLoader.class.getClassLoader().getResource(CONFIG) == null) {
            return Collections.emptyList();
        }
        return Collections.singletonList(CONFIG);
    }
}
