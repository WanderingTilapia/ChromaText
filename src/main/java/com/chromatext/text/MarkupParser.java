package com.chromatext.text;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 把带标记的文本解析成 {@link TextRun} 序列，并提供测宽/换行要用的「剥掉标记」版本。
 *
 * <p>解析规则：</p>
 * <ul>
 *     <li>行内颜色（{@code &#} / {@code §#} / {@code {#}} / {@code §x…}）立即生效，
 *         并清空当前样式（与原版颜色码一致）；</li>
 *     <li>{@code <RRGGBB>} 压栈，{@code </RRGGBB>} 弹栈；闭合标签不校验颜色是否对得上，
 *         与 HexText 的行为一致；栈为空时的孤立闭标签按普通文字处理；</li>
 *     <li>{@code §r} 与原版一致：回白色并清空样式；</li>
 *     <li>未闭合的区间一直作用到文本结尾。</li>
 * </ul>
 */
public final class MarkupParser {

    /** 基础色：没有 {@code §r} 之外的颜色来源时用白色，与原版默认一致。 */
    private static final int DEFAULT_COLOR = 0xFFFFFF;

    private MarkupParser() {
    }

    /** 文本里是否真的有标记（含转义）；只有 {@code &}/{@code <} 之类普通字符时返回 false。 */
    public static boolean hasMarkup(String text) {
        if (text == null || text.isEmpty() || !Markup.mayContainMarkup(text)) {
            return false;
        }
        int length = text.length();
        for (int i = 0; i < length; ) {
            int token = Markup.scan(text, i, 0);
            if (token != 0) {
                return true;
            }
            i++;
        }
        return false;
    }

    /**
     * 解析成颜色分段。
     *
     * @param baseRgb 基础色（通常是 {@code drawString} 传进来的颜色去掉 alpha）
     * @return 没有标记时返回 {@code null}；有标记但全是标记字符（没有任何可见文字）时返回空列表
     */
    public static List<TextRun> parse(String text, int baseRgb) {
        if (!hasMarkup(text)) {
            return null;
        }
        List<TextRun> runs = new ArrayList<TextRun>();
        StringBuilder buffer = new StringBuilder(text.length());
        ArrayDeque<Integer> spans = new ArrayDeque<Integer>();
        int rgb = baseRgb & 0xFFFFFF;
        int style = 0;
        int length = text.length();
        int i = 0;

        while (i < length) {
            int token = Markup.scan(text, i, spans.size());

            if (token < 0) {
                // 转义：反斜杠不显示，只留被转义的那个字符
                buffer.append(text.charAt(i + 1));
                i += 2;
                continue;
            }

            if (token > 0) {
                flush(runs, buffer, style, rgb);
                if (Markup.isSpanClose(text, i)) {
                    if (!spans.isEmpty()) {
                        rgb = spans.pop();
                    }
                } else if (Markup.isSpanOpen(text, i)) {
                    spans.push(rgb);
                    rgb = Markup.colorOf(text, i);
                } else {
                    rgb = Markup.colorOf(text, i);
                }
                i += token;
                continue;
            }

            char c = text.charAt(i);
            if (c == Markup.SECTION && i + 1 < length) {
                char code = Character.toLowerCase(text.charAt(i + 1));
                if (Markup.isVanillaColor(code)) {
                    flush(runs, buffer, style, rgb);
                    rgb = Markup.paletteColor(code);
                    style = 0;
                    i += 2;
                    continue;
                }
                if (code == 'r') {
                    flush(runs, buffer, style, rgb);
                    rgb = DEFAULT_COLOR;
                    style = 0;
                    i += 2;
                    continue;
                }
                if (Markup.isVanillaStyle(code)) {
                    flush(runs, buffer, style, rgb);
                    style |= Markup.styleBit(code);
                    i += 2;
                    continue;
                }
            }

            buffer.append(c);
            i++;
        }

        flush(runs, buffer, style, rgb);
        return runs;
    }

    /** 去掉所有标记与转义反斜杠，保留原版格式码（宽度为 0，但会影响加粗宽度）。 */
    public static String strip(String text) {
        if (!hasMarkup(text)) {
            return text;
        }
        StringBuilder builder = new StringBuilder(text.length());
        int length = text.length();
        int depth = 0;
        int i = 0;
        while (i < length) {
            int token = Markup.scan(text, i, depth);
            if (token < 0) {
                builder.append(text.charAt(i + 1));
                i += 2;
                continue;
            }
            if (token > 0) {
                if (Markup.isSpanOpen(text, i)) {
                    depth++;
                } else if (Markup.isSpanClose(text, i)) {
                    depth--;
                }
                i += token;
                continue;
            }
            builder.append(text.charAt(i));
            i++;
        }
        return builder.toString();
    }

    /**
     * 文本结尾仍生效的格式：样式码 + 还没闭合的颜色区间 + 当前行内颜色。
     *
     * <p>折行时原版会把这个前缀补到下一行开头，否则第二行之后就会掉色。</p>
     *
     * @return 没有标记时返回 {@code null}
     */
    public static String formatSuffix(String text) {
        if (!hasMarkup(text)) {
            return null;
        }
        ArrayDeque<Span> spans = new ArrayDeque<Span>();
        ColorState current = new ColorState(DEFAULT_COLOR, null);
        int style = 0;
        int length = text.length();
        int i = 0;

        while (i < length) {
            int token = Markup.scan(text, i, spans.size());

            if (token < 0) {
                i += 2;
                continue;
            }

            if (token > 0) {
                if (Markup.isSpanClose(text, i)) {
                    if (!spans.isEmpty()) {
                        current = spans.pop().saved;
                    }
                } else if (Markup.isSpanOpen(text, i)) {
                    int rgb = Markup.colorOf(text, i);
                    spans.push(new Span(rgb, current));
                    current = new ColorState(rgb, null);
                } else {
                    current = new ColorState(Markup.colorOf(text, i), text.substring(i, i + token));
                }
                i += token;
                continue;
            }

            char c = text.charAt(i);
            if (c == Markup.SECTION && i + 1 < length) {
                char code = Character.toLowerCase(text.charAt(i + 1));
                if (Markup.isVanillaColor(code)) {
                    style = 0;
                    current = new ColorState(Markup.paletteColor(code), text.substring(i, i + 2));
                    i += 2;
                    continue;
                }
                if (code == 'r') {
                    style = 0;
                    current = new ColorState(DEFAULT_COLOR, "\u00a7r");
                    i += 2;
                    continue;
                }
                if (Markup.isVanillaStyle(code)) {
                    style |= Markup.styleBit(code);
                    i += 2;
                    continue;
                }
            }
            i++;
        }

        StringBuilder builder = new StringBuilder();
        Markup.appendStyleCodes(builder, style);
        Iterator<Span> iterator = spans.descendingIterator();
        while (iterator.hasNext()) {
            builder.append('<').append(Markup.hex(iterator.next().rgb)).append('>');
        }
        if (current.token != null) {
            builder.append(current.token);
        }
        return builder.toString();
    }

    private static void flush(List<TextRun> runs, StringBuilder buffer, int style, int rgb) {
        if (buffer.length() == 0) {
            return;
        }
        StringBuilder text = new StringBuilder(buffer.length() + 10);
        Markup.appendStyleCodes(text, style);
        text.append(buffer);
        runs.add(new TextRun(text.toString(), rgb));
        buffer.setLength(0);
    }

    private static final class ColorState {

        final int rgb;
        /** 还原这个颜色要写的标记；{@code null} 表示由外层区间或基础色决定。 */
        final String token;

        ColorState(int rgb, String token) {
            this.rgb = rgb;
            this.token = token;
        }
    }

    private static final class Span {

        final int rgb;
        final ColorState saved;

        Span(int rgb, ColorState saved) {
            this.rgb = rgb;
            this.saved = saved;
        }
    }
}
