package com.chromatext.mixin;

import com.chromatext.ChromaTextRenderer;
import dev.obscuria.tooltips.client.render.GuiGraphics;
import net.minecraft.client.gui.FontRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 给 Obscure Tooltips 的文本组件加上 {#RRGGBB} 颜色支持。 */
@Mixin(targets = "dev.obscuria.tooltips.client.component.TextComponent", remap = false)
public abstract class MixinTextComponent {

    @Shadow
    public abstract String text();

    @Inject(method = "renderText", at = @At("HEAD"), cancellable = true, remap = false)
    private void chroma$renderText(FontRenderer fontRenderer, int x, int y, GuiGraphics graphics,
                                   CallbackInfo callbackInfo) {
        String text = this.text();
        if (!ChromaTextRenderer.hasMarkers(text)) {
            return;
        }
        ChromaTextRenderer.render(graphics, fontRenderer, text, x, y);
        callbackInfo.cancel();
    }

    @Inject(method = "getWidth", at = @At("HEAD"), cancellable = true, remap = false)
    private void chroma$getWidth(FontRenderer fontRenderer, CallbackInfoReturnable<Integer> callbackInfo) {
        String text = this.text();
        if (!ChromaTextRenderer.hasMarkers(text)) {
            return;
        }
        callbackInfo.setReturnValue(ChromaTextRenderer.width(fontRenderer, text));
    }
}
