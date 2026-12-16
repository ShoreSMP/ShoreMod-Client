package net.shoresmp.fabric.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiGraphicsExtractor.class)
public interface TooltipAccessor {
    @Accessor("deferredTooltip") Runnable shore$getTooltip();
    @Accessor("deferredTooltip") void shore$setTooltip(Runnable tooltip);
}
