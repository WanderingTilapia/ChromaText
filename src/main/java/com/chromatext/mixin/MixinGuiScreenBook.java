package com.chromatext.mixin;

import com.chromatext.text.Markup;
import net.minecraft.client.gui.GuiScreenBook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 书与笔：只有「未签名、还在编辑」时按原文显示；已经签名的成书按颜色渲染。
 */
@Mixin(GuiScreenBook.class)
public abstract class MixinGuiScreenBook {

    @Shadow
    @Final
    private boolean bookIsUnsigned;

    @Inject(method = "drawScreen", at = @At("HEAD"))
    private void chroma$rawBegin(int mouseX, int mouseY, float partialTicks, CallbackInfo callbackInfo) {
        if (this.bookIsUnsigned) {
            Markup.enterRaw();
        }
    }

    @Inject(method = "drawScreen", at = @At("RETURN"))
    private void chroma$rawEnd(int mouseX, int mouseY, float partialTicks, CallbackInfo callbackInfo) {
        if (this.bookIsUnsigned) {
            Markup.exitRaw();
        }
    }

    @Inject(method = "keyTyped", at = @At("HEAD"))
    private void chroma$rawKeyBegin(char typedChar, int keyCode, CallbackInfo callbackInfo) {
        if (this.bookIsUnsigned) {
            Markup.enterRaw();
        }
    }

    @Inject(method = "keyTyped", at = @At("RETURN"))
    private void chroma$rawKeyEnd(char typedChar, int keyCode, CallbackInfo callbackInfo) {
        if (this.bookIsUnsigned) {
            Markup.exitRaw();
        }
    }
}
