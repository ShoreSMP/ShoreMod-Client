package net.shoresmp.fabric.mixin;

import net.minecraft.client.gui.components.debug.DebugColumn;
import net.shoresmp.fabric.ShoreF3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugColumn.class)
public abstract class DebugColumnMixin {
    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void shore$hideVanillaText(CallbackInfo ci) {
        if (ShoreF3.active()) ci.cancel();
    }
}
