package net.shoresmp.fabric;

import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;

// The frame ring owns the resources across resource-pack reloads.
final class HistoryTexture extends ExternalTextureProvider implements AutoCloseable {
    private final TextureResources resources;

    HistoryTexture(Object texture, Object view, Object sampler) {
        this(new TextureResources((GpuTexture) texture, (GpuTextureView) view, (GpuSampler) sampler));
    }

    private HistoryTexture(TextureResources resources) {
        super(resources);
        this.resources = resources;
    }

    @Override public void close() { resources.close(); }
}
