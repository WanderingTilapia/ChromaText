package com.chromatext;

import com.chromatext.text.Markup;
import com.chromatext.text.MarkupParser;
import com.chromatext.text.TextMetrics;
import com.chromatext.text.TextRun;
import dev.obscuria.tooltips.client.render.GuiGraphics;
import net.minecraft.client.gui.FontRenderer;

import java.util.List;

/**
 * Obscure Tooltips 的文本组件渲染：复用统一的标记解析。
 *
 * <p>除了它原本的 {@code {#RRGGBB}}，这里同样认识 {@code &#RRGGBB} 和 {@code <RRGGBB>} 区间，
 * 所以工具提示和原版界面的写法保持一致。</p>
 */
public final class ChromaTextRenderer {

    /** 工具提示的默认文字色，和 Obscure Tooltips 自己用的 {@code -1} 一致。 */
    private static final int BASE_COLOR = 0xFFFFFF;

    private ChromaTextRenderer() {
    }

    public static boolean hasMarkers(String text) {
        return MarkupParser.hasMarkup(text);
    }

    public static void render(GuiGraphics graphics, FontRenderer fontRenderer, String text, int x, int y) {
        List<TextRun> runs = MarkupParser.parse(text, BASE_COLOR);
        if (runs == null) {
            return;
        }
        Markup.enterInternal();
        try {
            int cursor = x;
            for (int i = 0; i < runs.size(); i++) {
                TextRun run = runs.get(i);
                graphics.drawString(fontRenderer, run.text, cursor, y, 0xFF000000 | run.rgb);
                cursor += fontRenderer.getStringWidth(run.text);
            }
        } finally {
            Markup.exitInternal();
        }
    }

    public static int width(FontRenderer fontRenderer, String text) {
        return TextMetrics.width(fontRenderer, text);
    }
}
