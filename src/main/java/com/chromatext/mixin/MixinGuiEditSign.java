package com.chromatext.mixin;

import com.chromatext.text.Markup;
import net.minecraft.client.gui.inventory.GuiEditSign;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 告示牌编辑：编辑期间按原文显示。
 *
 * <p>玩家敲进去的 {@code &#ff8800} 就是 8 个可见字符，得让人看见；
 * 按确定之后，世界里的牌子再按颜色渲染。宽度限制也因此按原文计算，
 * 所见即所得。</p>
 */
@Mixin(GuiEditSign.class)
public abstract class MixinGuiEditSign {

    @Inject(method = "drawScreen", at = @At("HEAD"))
    private void chroma$rawBegin(int mouseX, int mouseY, float partialTicks, CallbackInfo callbackInfo) {
        Markup.enterRaw();
    }

    @Inject(method = "drawScreen", at = @At("RETURN"))
    private void chroma$rawEnd(int mouseX, int mouseY, float partialTicks, CallbackInfo callbackInfo) {
        Markup.exitRaw();
    }

    @Inject(method = "keyTyped", at = @At("HEAD"))
    private void chroma$rawKeyBegin(char typedChar, int keyCode, CallbackInfo callbackInfo) {
        Markup.enterRaw();
    }

    @Inject(method = "keyTyped", at = @At("RETURN"))
    private void chroma$rawKeyEnd(char typedChar, int keyCode, CallbackInfo callbackInfo) {
        Markup.exitRaw();
    }
}
