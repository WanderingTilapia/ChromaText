package com.chromatext.mixin;

import com.chromatext.text.Markup;
import net.minecraft.client.gui.GuiTextField;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 所有文本输入框（聊天输入框、铁砧命名、搜索框……）在编辑时按原文显示。
 *
 * <p>输入的时候要能看见自己敲的 {@code &#ff8800}，光标和滚动也按原文字符算；
 * 发送/确认之后，聊天记录、物品名这些地方才按颜色渲染。</p>
 */
@Mixin(GuiTextField.class)
public abstract class MixinGuiTextField {

    @Inject(method = "drawTextBox", at = @At("HEAD"))
    private void chroma$rawBegin(CallbackInfo callbackInfo) {
        Markup.enterRaw();
    }

    @Inject(method = "drawTextBox", at = @At("RETURN"))
    private void chroma$rawEnd(CallbackInfo callbackInfo) {
        Markup.exitRaw();
    }

    @Inject(method = "textboxKeyTyped", at = @At("HEAD"))
    private void chroma$rawKeyBegin(char typedChar, int keyCode, CallbackInfoReturnable<Boolean> callbackInfo) {
        Markup.enterRaw();
    }

    @Inject(method = "textboxKeyTyped", at = @At("RETURN"))
    private void chroma$rawKeyEnd(char typedChar, int keyCode, CallbackInfoReturnable<Boolean> callbackInfo) {
        Markup.exitRaw();
    }
}
