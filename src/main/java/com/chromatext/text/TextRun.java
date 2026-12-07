package com.chromatext.text;

/**
 * 一段「同一颜色、同一套样式」的文本。
 *
 * <p>{@code text} 里已经带好原版样式码（{@code §l} 之类），颜色则单独放在 {@code rgb} 里，
 * 由渲染方和外部传入的基础色（聊天栏的透明度、告示牌的黑底等）拼成最终颜色。</p>
 */
public final class TextRun {

    /** 已经剥掉颜色标记、补齐样式码的文本。 */
    public final String text;
    /** 这一段的 RGB 颜色，0xRRGGBB。 */
    public final int rgb;

    public TextRun(String text, int rgb) {
        this.text = text;
        this.rgb = rgb;
    }

    @Override
    public String toString() {
        return "TextRun[" + Markup.hex(rgb) + ": " + text + "]";
    }
}
