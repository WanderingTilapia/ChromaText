package com.chromatext.mixin;

import com.chromatext.text.Markup;
import com.chromatext.text.MarkupParser;
import com.chromatext.text.TextMetrics;
import com.chromatext.text.VanillaTextRenderer;
import net.minecraft.client.gui.FontRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让原版字体渲染器认识 {@code &#RRGGBB} / {@code <RRGGBB>} 这类标记。
 *
 * <p>1.12.2 里所有 UI 文本（聊天、告示牌、物品名、书、成就……）最后都会走到这里，
 * 所以只要在这一个类上打补丁就能全覆盖。</p>
 */
@Mixin(FontRenderer.class)
public abstract class MixinFontRenderer {

    /** 补丁真的挂上了才会打这一行，方便以后一眼确认。 */
    @Inject(
        method = "<init>(Lnet/minecraft/client/settings/GameSettings;Lnet/minecraft/util/ResourceLocation;Lnet/minecraft/client/renderer/texture/TextureManager;Z)V",
        at = @At("TAIL")
    )
    private void chroma$logPatching(CallbackInfo callbackInfo) {
        com.chromatext.ChromaText.LOGGER.info("FontRenderer patched, exact RGB text colors are active.");
    }

    @Inject(method = "drawString(Ljava/lang/String;FFIZ)I", at = @At("HEAD"), cancellable = true)
    private void chroma$drawString(String text, float x, float y, int color, boolean shadow,
                                   CallbackInfoReturnable<Integer> callbackInfo) {
        int end = VanillaTextRenderer.render((FontRenderer) (Object) this, text, x, y, color, shadow);
        if (end >= 0) {
            callbackInfo.setReturnValue(end);
        }
    }

    @Inject(method = "drawSplitString", at = @At("HEAD"), cancellable = true)
    private void chroma$drawSplitString(String text, int x, int y, int wrapWidth, int color,
                                        CallbackInfo callbackInfo) {
        if (VanillaTextRenderer.renderSplit((FontRenderer) (Object) this, text, x, y, wrapWidth, color)) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "getStringWidth", at = @At("HEAD"), cancellable = true)
    private void chroma$getStringWidth(String text, CallbackInfoReturnable<Integer> callbackInfo) {
        if (text == null || Markup.isInternal() || Markup.isRaw() || !MarkupParser.hasMarkup(text)) {
            return;
        }
        FontRenderer fontRenderer = (FontRenderer) (Object) this;
        String stripped = MarkupParser.strip(text);
        Markup.enterInternal();
        try {
            callbackInfo.setReturnValue(fontRenderer.getStringWidth(stripped));
        } finally {
            Markup.exitInternal();
        }
    }

    @Inject(method = "trimStringToWidth(Ljava/lang/String;IZ)Ljava/lang/String;",
            at = @At("HEAD"), cancellable = true)
    private void chroma$trimStringToWidth(String text, int width, boolean reverse,
                                          CallbackInfoReturnable<String> callbackInfo) {
        if (text == null || Markup.isInternal() || Markup.isRaw()) {
            return;
        }
        String trimmed = TextMetrics.trim((FontRenderer) (Object) this, text, width, reverse);
        if (trimmed != null) {
            callbackInfo.setReturnValue(trimmed);
        }
    }

    @Inject(method = "sizeStringToWidth", at = @At("HEAD"), cancellable = true)
    private void chroma$sizeStringToWidth(String text, int wrapWidth,
                                          CallbackInfoReturnable<Integer> callbackInfo) {
        if (text == null || Markup.isInternal() || Markup.isRaw()) {
            return;
        }
        int size = TextMetrics.sizeToWidth((FontRenderer) (Object) this, text, wrapWidth);
        if (size >= 0) {
            callbackInfo.setReturnValue(size);
        }
    }

    /**
     * 折行时原版会把这个方法的返回值补到下一行开头。不接管的话，颜色标记一旦跨行，
     * 第二行就会掉色（行内颜色和还没闭合的区间都要带过去）。
     */
    @Inject(method = "getFormatFromString", at = @At("RETURN"), cancellable = true)
    private static void chroma$getFormatFromString(String text, CallbackInfoReturnable<String> callbackInfo) {
        if (text == null || Markup.isInternal() || Markup.isRaw()) {
            return;
        }
        String suffix = MarkupParser.formatSuffix(text);
        if (suffix != null) {
            callbackInfo.setReturnValue(suffix);
        }
    }
}
