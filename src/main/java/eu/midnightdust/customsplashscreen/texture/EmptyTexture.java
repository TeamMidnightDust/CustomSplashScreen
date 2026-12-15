package eu.midnightdust.customsplashscreen.texture;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public class EmptyTexture extends TextureProvider2d {
    // Empty texture used for hiding the default mojang logo when using other logo styles //
    @Override
    public TextureContents prepareState(ResourceManager resourceManager, Identifier identifier) throws IOException {
        InputStream input = Thread.currentThread().getContextClassLoader().getResourceAsStream("empty.png");
        if (input == null) throw new FileNotFoundException("empty.png");
        try (InputStream in = input) {
            return new TextureContents(NativeImage.read(in), new TextureMetadataSection(true, true, MipmapStrategy.AUTO, 0.0F));
        }
    }
}
