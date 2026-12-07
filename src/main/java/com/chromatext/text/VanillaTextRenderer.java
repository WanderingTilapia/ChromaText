package com.chromatext.text;

import net.minecraft.client.gui.FontRenderer;

import java.util.List;

/**
 * 在原版 {@code FontRenderer} 上分段绘制带标记的文本。
 *
 * <p>每段都是一次普通的 {@code drawString}：段内只有样式码，颜色由参数直接给出，
 * 所以精确 RGB、阴影、透明度（聊天栏淡出）都跟原版走同一条路径。</p>
 */
public final class VanillaTextRenderer {

    /** 原版阴影就是把这几个通道右移两位。 */
    private static final int SHADOW_MASK = 0xFCFCFC;

    private VanillaTextRenderer() {
    }

    /**
     * 绘制一行文本。
     *
     * @return 绘制结束时的 x 坐标（与原版 {@code drawString} 的返回值一致）；没有标记时返回 {@code -1}
     */
    public static int render(FontRenderer fontRenderer, String text, float x, float y,
                             int color, boolean shadow) {
        if (text == null || text.isEmpty() || Markup.isInternal() || Markup.isRaw()) {
            return -1;
        }
        if (fontRenderer.getBidiFlag()) {
            // 双向文字需要整串重排，分段绘制会把顺序弄乱；这时按原样画，标记会显示出来
            return -1;
        }
        List<TextRun> runs = MarkupParser.parse(text, color & 0xFFFFFF);
        if (runs == null) {
            return -1;
        }

        int alpha = color & 0xFF000000;
        Markup.enterInternal();
        try {
            if (shadow) {
                float shadowX = x + 1.0F;
                float shadowY = y + 1.0F;
                for (int i = 0; i < runs.size(); i++) {
                    TextRun run = runs.get(i);
                    fontRenderer.drawString(run.text, shadowX, shadowY, alpha | darken(run.rgb), false);
                    shadowX += fontRenderer.getStringWidth(run.text);
                }
            }
            float cursor = x;
            for (int i = 0; i < runs.size(); i++) {
                TextRun run = runs.get(i);
                fontRenderer.drawString(run.text, cursor, y, alpha | run.rgb, false);
                cursor += fontRenderer.getStringWidth(run.text);
            }
            return (int) cursor;
        } finally {
            Markup.exitInternal();
        }
    }

    /**
     * 绘制原版 {@code drawSplitString} 那样的多行文本（书、附魔台、创建世界提示）。
     *
     * @return {@code true} 表示已经由我们接管，调用方应取消原版逻辑
     */
    public static boolean renderSplit(FontRenderer fontRenderer, String text, int x, int y,
                                      int wrapWidth, int color) {
        if (text == null || text.isEmpty() || Markup.isInternal() || Markup.isRaw()
            || !MarkupParser.hasMarkup(text)) {
            return false;
        }
        // 这里不能进 internal：折行本身要靠打过补丁的 sizeStringToWidth 才能不切断标记
        List<String> lines = fontRenderer.listFormattedStringToWidth(text, wrapWidth);
        int lineY = y;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (render(fontRenderer, line, x, lineY, color, false) < 0) {
                fontRenderer.drawString(line, x, lineY, color, false);
            }
            lineY += fontRenderer.FONT_HEIGHT;
        }
        return true;
    }

    private static int darken(int rgb) {
        return (rgb & SHADOW_MASK) >> 2;
    }
}
