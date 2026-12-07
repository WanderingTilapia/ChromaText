package com.chromatext.text;

/**
 * 文本标记扫描器，负责在字符串里认出「颜色标记」，但是不做任何状态推演。
 *
 * <p>支持的写法（颜色一律 6 位十六进制，大小写均可）：</p>
 * <ul>
 *     <li>{@code &#RRGGBB} 与 {@code §#RRGGBB}：行内切换颜色，8 个字符；</li>
 *     <li>{@code {#RRGGBB}}：Obscure Tooltips 的既有写法，9 个字符；</li>
 *     <li>{@code §x§R§R§G§G§B§B}：生态里别的 mod / 服务器写 RGB 的方式，14 个字符，只读兼容；</li>
 *     <li>{@code <RRGGBB>} 与 {@code </RRGGBB>}：颜色区间，8 / 9 个字符；</li>
 *     <li>{@code \&}、{@code \§}、{@code \<}：转义，渲染时去掉反斜杠，显示被转义的字符。</li>
 * </ul>
 *
 * <p>标记一律按「零宽」处理：既不计入文本宽度，也不会被折行/裁剪从中间切断。</p>
 */
public final class Markup {

    /** 段落符号，Minecraft 的格式码前缀。 */
    public static final char SECTION = '\u00a7';

    /** {@code &#RRGGBB} / {@code §#RRGGBB} 的长度。 */
    public static final int INLINE_LENGTH = 8;
    /** {@code {#RRGGBB}} 的长度。 */
    public static final int CURLY_LENGTH = 9;
    /** {@code §x§R§R§G§G§B§B} 的长度。 */
    public static final int SECTION_X_LENGTH = 14;
    /** {@code <RRGGBB>} 的长度。 */
    public static final int SPAN_OPEN_LENGTH = 8;
    /** {@code </RRGGBB>} 的长度。 */
    public static final int SPAN_CLOSE_LENGTH = 9;

    public static final int BOLD = 1;
    public static final int ITALIC = 1 << 1;
    public static final int UNDERLINE = 1 << 2;
    public static final int STRIKETHROUGH = 1 << 3;
    public static final int OBFUSCATED = 1 << 4;

    private static final int[] PALETTE = {
        0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,
        0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
        0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
        0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
    };

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    /**
     * 重入计数：渲染 / 测宽时我们自己会再次调用 {@code FontRenderer} 的方法，
     * 那时必须让原版逻辑接管，免得把已经剥掉标记的文本再解析一遍。
     */
    private static int internal;

    /**
     * 编辑态计数：在输入框、告示牌编辑器、书里，玩家要看到自己敲的原文，
     * 所以这期间所有标记处理都要关掉，完全交给原版绘制。
     */
    private static int raw;

    private Markup() {
    }

    public static boolean isInternal() {
        return internal > 0;
    }

    public static void enterInternal() {
        internal++;
    }

    public static void exitInternal() {
        if (internal > 0) {
            internal--;
        }
    }

    public static boolean isRaw() {
        return raw > 0;
    }

    public static void enterRaw() {
        raw++;
    }

    public static void exitRaw() {
        if (raw > 0) {
            raw--;
        }
    }

    /** 只要出现任一可能的标记起始字符就算「可能是标记」，真正是否成立交给 {@link #scan}。 */
    public static boolean mayContainMarkup(CharSequence text) {
        if (text == null) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '&' || c == SECTION || c == '<' || c == '{' || c == '\\') {
                return true;
            }
        }
        return false;
    }

    /**
     * 扫描 {@code index} 处的标记。
     *
     * @param spanDepth 当前已经打开的 {@code <RRGGBB>} 层数；只有栈里有东西时，
     *                  孤立的 {@code </RRGGBB>} 才算标记，否则按普通文字处理
     * @return 正数表示标记长度（渲染宽度为 0，整段跳过）；
     *         负数表示转义长度（绝对值，显示 {@code index + 1} 处的那个字符）；
     *         0 表示普通字符
     */
    public static int scan(CharSequence text, int index, int spanDepth) {
        if (text == null || index < 0 || index >= text.length()) {
            return 0;
        }
        char c = text.charAt(index);
        int length = text.length();

        if (c == '\\' && index + 1 < length) {
            char next = text.charAt(index + 1);
            if (next == '&' || next == SECTION || next == '<') {
                return -2;
            }
            return 0;
        }

        if (c == '&' || c == SECTION) {
            if (index + 1 < length && text.charAt(index + 1) == '#') {
                return index + INLINE_LENGTH <= length && isHexAt(text, index + 2, 6)
                    ? INLINE_LENGTH
                    : 0;
            }
            if (c == SECTION && index + 1 < length
                && Character.toLowerCase(text.charAt(index + 1)) == 'x') {
                return isSectionXAt(text, index) ? SECTION_X_LENGTH : 0;
            }
            return 0;
        }

        if (c == '{' && index + 1 < length && text.charAt(index + 1) == '#') {
            return index + CURLY_LENGTH <= length
                && text.charAt(index + CURLY_LENGTH - 1) == '}'
                && isHexAt(text, index + 2, 6) ? CURLY_LENGTH : 0;
        }

        if (c == '<') {
            if (index + 1 < length && text.charAt(index + 1) == '/') {
                if (index + SPAN_CLOSE_LENGTH > length || text.charAt(index + SPAN_CLOSE_LENGTH - 1) != '>'
                    || !isHexAt(text, index + 2, 6)) {
                    return 0;
                }
                return spanDepth > 0 ? SPAN_CLOSE_LENGTH : 0;
            }
            if (index + SPAN_OPEN_LENGTH <= length
                && text.charAt(index + SPAN_OPEN_LENGTH - 1) == '>'
                && isHexAt(text, index + 1, 6)) {
                return SPAN_OPEN_LENGTH;
            }
            return 0;
        }

        return 0;
    }

    /** 取出一个颜色标记对应的 RGB；调用方须先用 {@link #scan} 确认过。 */
    public static int colorOf(CharSequence text, int index) {
        char c = text.charAt(index);
        if (c == '&' || c == SECTION) {
            if (text.charAt(index + 1) == '#') {
                return parseHex(text, index + 2);
            }
            return parseSectionX(text, index);
        }
        if (c == '{') {
            return parseHex(text, index + 2);
        }
        // '<'
        return parseHex(text, text.charAt(index + 1) == '/' ? index + 2 : index + 1);
    }

    public static boolean isSpanOpen(CharSequence text, int index) {
        return text.charAt(index) == '<' && text.charAt(index + 1) != '/';
    }

    public static boolean isSpanClose(CharSequence text, int index) {
        return text.charAt(index) == '<' && text.charAt(index + 1) == '/';
    }

    public static boolean isVanillaColor(char code) {
        return (code >= '0' && code <= '9') || (code >= 'a' && code <= 'f')
            || (code >= 'A' && code <= 'F');
    }

    public static boolean isVanillaStyle(char code) {
        char lower = Character.toLowerCase(code);
        return lower == 'k' || lower == 'l' || lower == 'm' || lower == 'n' || lower == 'o';
    }

    public static int styleBit(char code) {
        switch (Character.toLowerCase(code)) {
            case 'k':
                return OBFUSCATED;
            case 'l':
                return BOLD;
            case 'm':
                return STRIKETHROUGH;
            case 'n':
                return UNDERLINE;
            case 'o':
                return ITALIC;
            default:
                return 0;
        }
    }

    public static int paletteColor(char code) {
        int index = Character.digit(Character.toLowerCase(code), 16);
        return index >= 0 && index < PALETTE.length ? PALETTE[index] : 0xFFFFFF;
    }

    /** 把样式位拼成原版格式码，顺序固定，便于比较。 */
    public static void appendStyleCodes(StringBuilder builder, int style) {
        if ((style & OBFUSCATED) != 0) {
            builder.append(SECTION).append('k');
        }
        if ((style & BOLD) != 0) {
            builder.append(SECTION).append('l');
        }
        if ((style & STRIKETHROUGH) != 0) {
            builder.append(SECTION).append('m');
        }
        if ((style & UNDERLINE) != 0) {
            builder.append(SECTION).append('n');
        }
        if ((style & ITALIC) != 0) {
            builder.append(SECTION).append('o');
        }
    }

    public static String hex(int rgb) {
        char[] out = new char[6];
        int value = rgb & 0xFFFFFF;
        for (int i = 5; i >= 0; i--) {
            out[i] = HEX[value & 0xF];
            value >>>= 4;
        }
        return new String(out);
    }

    private static boolean isHexAt(CharSequence text, int start, int count) {
        if (start < 0 || start + count > text.length()) {
            return false;
        }
        for (int i = 0; i < count; i++) {
            char c = text.charAt(start + i);
            if (Character.digit(c, 16) < 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean isSectionXAt(CharSequence text, int index) {
        if (index + SECTION_X_LENGTH > text.length()) {
            return false;
        }
        for (int pos = index + 2; pos < index + SECTION_X_LENGTH; pos += 2) {
            if (text.charAt(pos) != SECTION) {
                return false;
            }
            if (Character.digit(text.charAt(pos + 1), 16) < 0) {
                return false;
            }
        }
        return true;
    }

    private static int parseHex(CharSequence text, int start) {
        int rgb = 0;
        for (int i = 0; i < 6; i++) {
            rgb = (rgb << 4) | Character.digit(text.charAt(start + i), 16);
        }
        return rgb & 0xFFFFFF;
    }

    private static int parseSectionX(CharSequence text, int index) {
        int rgb = 0;
        for (int pos = index + 2; pos < index + SECTION_X_LENGTH; pos += 2) {
            rgb = (rgb << 4) | Character.digit(text.charAt(pos + 1), 16);
        }
        return rgb & 0xFFFFFF;
    }
}
