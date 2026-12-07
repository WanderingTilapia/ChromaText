package com.chromatext.text;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkupParserTest {

    private static final int WHITE = 0xFFFFFF;
    private static final int RED = 0xFF0000;
    private static final int GREEN = 0x00FF00;
    private static final int BLUE = 0x0000FF;
    private static final int GREY = 0x888888;

    @Test
    void plainTextIsNotTouched() {
        assertNull(MarkupParser.parse("hello world", WHITE));
        assertEquals("hello world", MarkupParser.strip("hello world"));
        assertNull(MarkupParser.formatSuffix("hello world"));
    }

    @Test
    void inlineColorSwitchesTheRest() {
        List<TextRun> runs = MarkupParser.parse("a &#ff0000 b", WHITE);
        assertNotNull(runs);
        assertEquals(2, runs.size());
        assertEquals("a ", runs.get(0).text);
        assertEquals(WHITE, runs.get(0).rgb);
        assertEquals(" b", runs.get(1).text);
        assertEquals(RED, runs.get(1).rgb);
    }

    @Test
    void sectionSignInlineColorWorksToo() {
        List<TextRun> runs = MarkupParser.parse("x \u00a7#00ff00y", WHITE);
        assertNotNull(runs);
        assertEquals(2, runs.size());
        assertEquals(GREEN, runs.get(1).rgb);
        assertEquals("y", runs.get(1).text);
    }

    @Test
    void curlyTooltipSyntaxIsStillSupported() {
        List<TextRun> runs = MarkupParser.parse("{#0000ff}tip", WHITE);
        assertNotNull(runs);
        assertEquals(1, runs.size());
        assertEquals(BLUE, runs.get(0).rgb);
        assertEquals("tip", runs.get(0).text);
    }

    @Test
    void spansRestoreThePreviousColor() {
        List<TextRun> runs = MarkupParser.parse("a<ff0000>b</ff0000>c", WHITE);
        assertNotNull(runs);
        assertEquals(3, runs.size());
        assertEquals("a", runs.get(0).text);
        assertEquals(WHITE, runs.get(0).rgb);
        assertEquals("b", runs.get(1).text);
        assertEquals(RED, runs.get(1).rgb);
        assertEquals("c", runs.get(2).text);
        assertEquals(WHITE, runs.get(2).rgb);
    }

    @Test
    void spansNestAndCloseInAnyOrder() {
        List<TextRun> runs = MarkupParser.parse("<ff0000>a<00ff00>b</ff0000>c", WHITE);
        assertNotNull(runs);
        assertEquals(3, runs.size());
        assertEquals(RED, runs.get(0).rgb);
        assertEquals(GREEN, runs.get(1).rgb);
        // 闭标签只看栈顶、不比对颜色：</ff0000> 关掉的是内层绿色区间，于是回到红色
        assertEquals("c", runs.get(2).text);
        assertEquals(RED, runs.get(2).rgb);
    }

    @Test
    void unclosedSpanRunsToTheEnd() {
        List<TextRun> runs = MarkupParser.parse("<ff0000>a b c", WHITE);
        assertNotNull(runs);
        assertEquals(1, runs.size());
        assertEquals("a b c", runs.get(0).text);
        assertEquals(RED, runs.get(0).rgb);
    }

    @Test
    void strayCloseTagIsLiteralText() {
        List<TextRun> runs = MarkupParser.parse("a</ff0000>b", WHITE);
        assertNull(runs);
        assertEquals("a</ff0000>b", MarkupParser.strip("a</ff0000>b"));
    }

    @Test
    void backslashEscapesAMarker() {
        List<TextRun> runs = MarkupParser.parse("\\&#ff0000", WHITE);
        assertNotNull(runs);
        assertEquals(1, runs.size());
        assertEquals("&#ff0000", runs.get(0).text);
        assertEquals(WHITE, runs.get(0).rgb);
    }

    @Test
    void escapedAngleBracketIsDisplayed() {
        List<TextRun> runs = MarkupParser.parse("\\<ff0000>x", WHITE);
        assertNotNull(runs);
        assertEquals("<ff0000>x", runs.get(0).text);
        assertEquals(WHITE, runs.get(0).rgb);
    }

    @Test
    void sectionXFormIsReadAsOneColor() {
        List<TextRun> runs = MarkupParser.parse("\u00a7x\u00a7f\u00a7f\u00a70\u00a70\u00a70\u00a70hi", WHITE);
        assertNotNull(runs);
        assertEquals(1, runs.size());
        assertEquals(RED, runs.get(0).rgb);
        assertEquals("hi", runs.get(0).text);
    }

    @Test
    void invalidHexStaysLiteral() {
        assertNull(MarkupParser.parse("&#ff88", WHITE));
        assertNull(MarkupParser.parse("<zzzzzz>x", WHITE));
        assertNull(MarkupParser.parse("{#12345}", WHITE));
    }

    @Test
    void vanillaStylesAreCarriedIntoTheNextRun() {
        List<TextRun> runs = MarkupParser.parse("\u00a7lbold&#ff0000red", WHITE);
        assertNotNull(runs);
        assertEquals(2, runs.size());
        assertEquals("\u00a7lbold", runs.get(0).text);
        assertEquals(WHITE, runs.get(0).rgb);
        assertEquals("\u00a7lred", runs.get(1).text);
        assertEquals(RED, runs.get(1).rgb);
    }

    @Test
    void vanillaColorCodeAlsoBreaksTheRun() {
        List<TextRun> runs = MarkupParser.parse("a\u00a7cb&#ff0000c", WHITE);
        assertNotNull(runs);
        assertEquals(3, runs.size());
        assertEquals(0xFF5555, runs.get(1).rgb);
        assertEquals(RED, runs.get(2).rgb);
    }

    @Test
    void stripRemovesMarkersButKeepsVanillaCodes() {
        assertEquals("ab\u00a7lcd", MarkupParser.strip("a&#ff0000b\u00a7lcd"));
        assertEquals("ab", MarkupParser.strip("<ff0000>a</ff0000>b"));
        assertEquals("x", MarkupParser.strip("\u00a7x\u00a7f\u00a7f\u00a70\u00a70\u00a70\u00a70x"));
    }

    @Test
    void formatSuffixCarriesOpenSpansAndInlineColors() {
        assertEquals("<" + Markup.hex(GREY) + ">", MarkupParser.formatSuffix("<888888>abc"));
        assertEquals("&#ff0000", MarkupParser.formatSuffix("a&#ff0000bc"));
        // 区间打开时会把此前的颜色存进栈里，所以切点处只需要重开区间的标签
        assertEquals("<888888>", MarkupParser.formatSuffix("&#ff0000a<888888>b"));
        assertEquals("<888888>&#ff0000", MarkupParser.formatSuffix("<888888>a&#ff0000b"));
        assertEquals("\u00a7l<ff0000>", MarkupParser.formatSuffix("\u00a7l<ff0000>abc"));
    }

    @Test
    void hasMarkupIsFalseForOrdinaryAmpersands() {
        assertTrue(MarkupParser.hasMarkup("&#ff0000"));
        assertTrue(MarkupParser.hasMarkup("\\&"));
        assertFalse(MarkupParser.hasMarkup(null));
    }
}
