package eu.midnightdust.customsplashscreen.texture;

import net.minecraft.resources.Identifier;

public class BlurredConfigTexture extends ConfigTexture {
    // Load textures from the config directory //
    public BlurredConfigTexture(Identifier location) {
        super(location);
        shouldBlur = true;
    }
}
