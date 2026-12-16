package net.shoresmp.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.DyeColor;

/** Keep a reloadable snapshot while the texture manager owns each GPU allocation. */
public final class ShoreImage extends TextureProvider2d implements AutoCloseable {
    private final Supplier<String> label;
    private final int width;
    private final int height;
    private volatile int[] pixels;
    private TextureResources current;

    public ShoreImage(Supplier<String> label, NativeImage source) {
        this.label = label;
        width = source.getWidth();
        height = source.getHeight();
        setPixels(source);
    }

    public void setPixels(NativeImage source) {
        try (source) {
            if (source.getWidth() != width || source.getHeight() != height)
                throw new IllegalArgumentException("Texture size changed");
            pixels = source.getPixels();
            if (current != null)
                source.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), current.texture());
        }
    }

    @Override public TextureContents prepareState(ResourceManager manager, Identifier id) {
        int[] snapshot = pixels;
        var image = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++) image.setPixel(x, y, snapshot[y * width + x]);
        return new TextureContents(image, null);
    }

    @Override public TextureResources createTexture(TextureContents contents, Identifier id) {
        current = TextureResources.from2dImage(label, contents.image());
        return current;
    }

    @Override public void releaseTexture(TextureResources resources) {
        if (current == resources) current = null;
        resources.close();
    }

    @Override public void close() {
        if (current != null) releaseTexture(current);
    }

    // Preserve the prior shulker palette after Minecraft moved dye colors out of the enum.
    private static final int[] DYES = {
        0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
        0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21
    };

    static int dyeRgb(DyeColor color) { return DYES[color.getId()]; }
}
