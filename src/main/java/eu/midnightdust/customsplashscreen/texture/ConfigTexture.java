package eu.midnightdust.customsplashscreen.texture;

import com.mojang.blaze3d.platform.NativeImage;
import eu.midnightdust.customsplashscreen.CustomSplashScreenClient;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;

public class ConfigTexture extends TextureProvider2d {
    public static int randomBackgroundId;
    public static int prevBackgroundLength;
    // Load textures from the config directory //
    public boolean shouldBlur = false;
    protected final Identifier location;

    public ConfigTexture(Identifier location) {
        this.location = location;
    }

    @Override
    public TextureContents prepareState(ResourceManager resourceManager, Identifier identifier) throws IOException {
        InputStream input = new FileInputStream(CustomSplashScreenClient.CONFIG_PATH+"/"+this.location.getPath());
        if (this.location.getPath().equals("background.png") && CustomSplashScreenClient.CONFIG_PATH.toPath().resolve("backgrounds").toFile().isDirectory()) {
            if (CustomSplashScreenClient.CONFIG_PATH.toPath().resolve("backgrounds").toFile().listFiles() != null) {
                File[] backgrounds = Arrays.stream(Objects.requireNonNull(CustomSplashScreenClient.CONFIG_PATH.toPath().resolve("backgrounds").toFile().listFiles())).filter(file -> file.toString().endsWith(".png") || file.toString().endsWith(".jpg") || file.toString().endsWith(".jpeg")).toList().toArray(new File[0]);
                if (backgrounds.length > 0) {
                    if (ConfigTexture.randomBackgroundId == -1 || ConfigTexture.prevBackgroundLength != backgrounds.length) ConfigTexture.randomBackgroundId = RandomSource.create().nextInt(backgrounds.length);
                    input.close();
                    input = new FileInputStream(backgrounds[ConfigTexture.randomBackgroundId]);
                    ConfigTexture.prevBackgroundLength = backgrounds.length;
                }
            }
        }
        try (InputStream in = input) {
            return new TextureContents(NativeImage.read(in), new TextureMetadataSection(shouldBlur, true, MipmapStrategy.AUTO, 0.0F));
        }
    }
}
