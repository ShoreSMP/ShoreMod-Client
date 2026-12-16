package net.shoresmp.fabric.mixin;

import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(FontTexture.class)
public abstract class GlyphBakerMixin {
    @Shadow @Final private Identifier textureId;

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/systems/SamplerCache;getRepeat(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"), index = 0)
    private FilterMode shore$fontFilter(FilterMode mode) {
        String path = textureId.getPath();
        if (textureId.getNamespace().equals("shoremod") && (path.startsWith("px_") ||
                path.startsWith("ui") || path.startsWith("heading"))) return FilterMode.LINEAR;
        return mode;
    }
}
