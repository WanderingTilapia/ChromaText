package com.chromatext;

import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * 给 Minecraft 1.12.2 的文本加上精确 RGB 颜色。
 *
 * <p>支持三种写法：{@code &#RRGGBB}（或 {@code §#RRGGBB}）行内切换颜色、
 * {@code <RRGGBB>…</RRGGBB>} 包裹一段文字、以及 Obscure Tooltips 原有的
 * {@code {#RRGGBB}}。补丁打在 {@code FontRenderer} 上，所以聊天、告示牌、书、
 * 物品名等所有界面文本都会生效；没装 Obscure Tooltips 时只有工具提示那部分不生效。</p>
 */
@Mod(modid = ChromaText.MODID,
        name = "Chroma Text",
        version = "1.0.0",
        clientSideOnly = true,
        acceptableRemoteVersions = "*",
        dependencies = "required-after:mixinbooter")
public class ChromaText {

    public static final String MODID = "chromatext";

    public static final Logger LOGGER = LogManager.getLogger("ChromaText");

    /** 由 Mixin 插件在工具提示的补丁真正应用时置为 true。 */
    public static volatile boolean mixinsApplied = false;

    public ChromaText() {
    }
}
