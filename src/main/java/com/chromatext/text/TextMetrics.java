package com.chromatext.text;

import net.minecraft.client.gui.FontRenderer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * 让原版 {@code FontRenderer} 的几个宽度/折行函数认识我们的标记。
 *
 * <p>标记一律算「零宽、不可从中间切开」：{@code &#ff8800} 不占任何像素，
 * 折行和裁剪也不会把它切成两半。</p>
 */
public final class TextMetrics {

    private static final int LITERAL = 0;
    private static final int TOKEN = 1;
    private static final int SECTION = 2;

    private TextMetrics() {
    }

    /** 剥掉标记后的真实宽度，语义与原版 {@code getStringWidth} 完全一致。 */
    public static int width(FontRenderer fontRenderer, String text) {
        if (text == null) {
            return 0;
        }
        String stripped = MarkupParser.strip(text);
        Markup.enterInternal();
        try {
            return fontRenderer.getStringWidth(stripped);
        } finally {
            Markup.exitInternal();
        }
    }

    /**
     * 标记感知版 {@code trimStringToWidth}。
     *
     * @return 处理结果；{@code null} 表示文本里没有标记，交给原版
     */
    public static String trim(FontRenderer fontRenderer, String text, int width, boolean reverse) {
        if (!MarkupParser.hasMarkup(text)) {
            return null;
        }
        List<Unit> units = units(text);
        StringBuilder builder = new StringBuilder(text.length());

        if (reverse) {
            Deque<Unit> kept = new ArrayDeque<Unit>();
            int used = 0;
            for (int i = units.size() - 1; i >= 0; i--) {
                if (used >= width) {
                    break;
                }
                Unit unit = units.get(i);
                if (unit.kind != LITERAL) {
                    kept.addFirst(unit);
                    continue;
                }
                used += fontRenderer.getCharWidth(unit.character);
                if (used > width) {
                    break;
                }
                kept.addFirst(unit);
            }
            for (Unit unit : kept) {
                appendRaw(builder, text, unit);
            }
            return builder.toString();
        }

        int used = 0;
        boolean bold = false;
        for (Unit unit : units) {
            if (used >= width) {
                break;
            }
            if (unit.kind == TOKEN) {
                appendRaw(builder, text, unit);
                continue;
            }
            if (unit.kind == SECTION) {
                if (unit.character == 'l') {
                    bold = true;
                } else if (unit.character == 'r' || Markup.isVanillaColor(unit.character)) {
                    bold = false;
                }
                appendRaw(builder, text, unit);
                continue;
            }
            used += fontRenderer.getCharWidth(unit.character) + (bold ? 1 : 0);
            if (used > width) {
                break;
            }
            builder.append(unit.character);
        }
        return builder.toString();
    }

    /**
     * 标记感知版 {@code sizeStringToWidth}：返回折行时应当切在哪个下标。
     *
     * @return 切点；{@code -1} 表示文本里没有标记，交给原版
     */
    public static int sizeToWidth(FontRenderer fontRenderer, String text, int wrapWidth) {
        if (!MarkupParser.hasMarkup(text)) {
            return -1;
        }
        List<Unit> units = units(text);
        int used = 0;
        boolean bold = false;
        int lastSpace = -1;
        int index = 0;

        for (Unit unit : units) {
            if (unit.kind == TOKEN) {
                index += unit.length;
                continue;
            }
            if (unit.kind == SECTION) {
                if (unit.character == 'l') {
                    bold = true;
                } else if (unit.character == 'r' || Markup.isVanillaColor(unit.character)) {
                    bold = false;
                }
                index += unit.length;
                continue;
            }

            char c = unit.character;
            if (c == '\n') {
                return index + unit.length;
            }
            if (c == ' ') {
                lastSpace = index;
            }
            used += fontRenderer.getCharWidth(c) + (bold ? 1 : 0);
            int position = index;
            index += unit.length;
            if (used > wrapWidth) {
                return lastSpace != -1 && lastSpace < position ? lastSpace : position;
            }
        }
        return index;
    }

    private static List<Unit> units(String text) {
        List<Unit> units = new ArrayList<Unit>(text.length());
        int length = text.length();
        int depth = 0;
        int i = 0;
        while (i < length) {
            int token = Markup.scan(text, i, depth);
            if (token < 0) {
                units.add(Unit.literal(text.charAt(i + 1), 2, i));
                i += 2;
                continue;
            }
            if (token > 0) {
                if (Markup.isSpanOpen(text, i)) {
                    depth++;
                } else if (Markup.isSpanClose(text, i)) {
                    depth--;
                }
                units.add(Unit.token(token, i));
                i += token;
                continue;
            }
            char c = text.charAt(i);
            if (c == Markup.SECTION && i + 1 < length) {
                units.add(Unit.section(Character.toLowerCase(text.charAt(i + 1)), i));
                i += 2;
                continue;
            }
            units.add(Unit.literal(c, 1, i));
            i++;
        }
        return units;
    }

    private static void appendRaw(StringBuilder builder, String text, Unit unit) {
        builder.append(text, unit.start, unit.start + unit.length);
    }

    private static final class Unit {

        final int kind;
        final int length;
        final int start;
        final char character;

        private Unit(int kind, int length, int start, char character) {
            this.kind = kind;
            this.length = length;
            this.start = start;
            this.character = character;
        }

        static Unit literal(char character, int length, int start) {
            return new Unit(LITERAL, length, start, character);
        }

        static Unit token(int length, int start) {
            return new Unit(TOKEN, length, start, '\0');
        }

        static Unit section(char code, int start) {
            return new Unit(SECTION, 2, start, code);
        }
    }
}
