package eu.midnightdust.customsplashscreen.mixin;

import eu.midnightdust.customsplashscreen.CustomSplashScreenClient;
import eu.midnightdust.customsplashscreen.config.CustomSplashScreenConfig;
import eu.midnightdust.customsplashscreen.texture.BlurredConfigTexture;
import eu.midnightdust.customsplashscreen.texture.ConfigTexture;
import eu.midnightdust.customsplashscreen.texture.EmptyTexture;
import eu.midnightdust.lib.config.MidnightConfigScreen;
import eu.midnightdust.lib.util.MidnightColorUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import static eu.midnightdust.customsplashscreen.CustomSplashScreenClient.id;

@Mixin(value = LoadingOverlay.class, priority = 3000)
public abstract class MixinSplashScreen {

    @Shadow @Final public static Identifier MOJANG_STUDIOS_LOGO_LOCATION;
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private boolean fadeIn;
    @Shadow private float currentProgress;
    @Shadow private long fadeOutStart;
    @Shadow private long fadeInStart;

    @Shadow
    private static int replaceAlpha(int color, int alpha) {
        return 0;
    }

    @Shadow @Final private static IntSupplier BRAND_BACKGROUND;
    @Unique private static final Identifier MOJANG_TEXTURE = id("wide_logo.png");
    @Unique private static final Identifier ASPECT_1to1_TEXTURE = id("square_logo.png");
    @Unique private static final Identifier CUSTOM_PROGRESS_BAR_TEXTURE = id("progressbar.png");
    @Unique private static final Identifier CUSTOM_PROGRESS_BAR_BACKGROUND_TEXTURE = id("progressbar_background.png");
    @Unique private static final Identifier BACKGROUND_TEXTURE = id("background.png");

    @Inject(method = "<init>", at = @At("TAIL"))
    private void css$init(Minecraft client, ReloadInstance monitor, Consumer<Optional<Throwable>> exceptionHandler, boolean reloading, CallbackInfo ci) { // Load our custom textures on screen init //
        TextureManager textureManager = client.getTextureManager();
        if (CustomSplashScreenConfig.logoStyle.equals(CustomSplashScreenConfig.LogoStyle.Mojang))
            textureManager.registerProvider(MOJANG_STUDIOS_LOGO_LOCATION, new BlurredConfigTexture(MOJANG_TEXTURE));
        else textureManager.registerProvider(MOJANG_STUDIOS_LOGO_LOCATION, new EmptyTexture());

        if (CustomSplashScreenConfig.logoStyle.equals(CustomSplashScreenConfig.LogoStyle.Aspect1to1)) {
            textureManager.registerProvider(ASPECT_1to1_TEXTURE, new ConfigTexture(ASPECT_1to1_TEXTURE));
        }
        if (CustomSplashScreenConfig.backgroundImage) textureManager.registerProvider(BACKGROUND_TEXTURE, new ConfigTexture(BACKGROUND_TEXTURE));

        if (CustomSplashScreenConfig.progressBarType.equals(CustomSplashScreenConfig.ProgressBarType.Custom)) {
            textureManager.registerProvider(CUSTOM_PROGRESS_BAR_TEXTURE, new ConfigTexture(CUSTOM_PROGRESS_BAR_TEXTURE));
            textureManager.registerProvider(CUSTOM_PROGRESS_BAR_BACKGROUND_TEXTURE, new ConfigTexture(CUSTOM_PROGRESS_BAR_BACKGROUND_TEXTURE));
        }
    }
    @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V", ordinal = 0))
    private void css$renderSplashBackground(GuiGraphicsExtractor context, CallbackInfo ci) {
        if (CustomSplashScreenConfig.backgroundImage) {
            int width = context.guiWidth();
            int height = context.guiHeight();
            float f = this.fadeOutStart > -1L ? (float)(Util.getMillis() - this.fadeOutStart) / 1000.0F : -1.0F;
            float g = this.fadeInStart> -1L ? (float)(Util.getMillis() - this.fadeInStart) / 500.0F : -1.0F;
            float s;
            if (f >= 1.0F) s = 1.0F - Math.clamp(f - 1.0F, 0.0F, 1.0F);
            else if (fadeIn) s = Math.clamp(g, 0.0F, 1.0F);
            else s = 1.0F;
            context.blit(GuiPipeline.TEXTURED, BACKGROUND_TEXTURE, 0, 0, 0, 0, width, height, width, height, ARGB.colorFromFloat(s, 1.f, 1.f, 1.f));
        }
    }

    @Inject(at = @At("TAIL"), method = "extractRenderState")
    public void css$render(GuiGraphicsExtractor context, CallbackInfo ci) {
        if (CustomSplashScreenConfig.logoStyle == CustomSplashScreenConfig.LogoStyle.Aspect1to1) {
            float f = this.fadeOutStart > -1L ? (float)(Util.getMillis() - this.fadeOutStart) / 1000.0F : -1.0F;
            float s = 1.0f;

            if (f >= 1.0F) s = 1.0F - Math.clamp(f - 1.0F, 0.0F, 1.0F);
            else if (this.fadeIn) s = Math.clamp((this.fadeInStart > -1L ? (float)(Util.getMillis() - this.fadeInStart) / 500.0F : -1.0F), 0.0F, 1.0F);

            double d = Math.min((double)context.guiWidth() * 0.75D, context.guiHeight()) * 0.25D;
            int w = (int)(d * 2);
            // Render the Logo
            context.blit(GuiPipeline.TEXTURED, ASPECT_1to1_TEXTURE,(int)(context.guiWidth() * 0.5D) - (w / 2), (int)(d * 0.5D), 0, 0, w, w, 512, 512, 512, 512, ARGB.colorFromFloat(s, 1.f, 1.f, 1.f));
        }
    }

    @Inject(at = @At("TAIL"), method = "update")
    private void css$fillProgressInConfigPreview(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (minecraft.gui.screen() instanceof MidnightConfigScreen) this.currentProgress = 1f;
    }

    @Inject(at = @At("TAIL"), method = "extractProgressBar")
    private void css$renderProgressBar(GuiGraphicsExtractor context, int x1, int y1, int x2, int y2, float opacity, CallbackInfo ci) {
        int i = Mth.ceil((float)(x2 - x1 - 2) * this.currentProgress);

        // Custom Progress Bar
        if (CustomSplashScreenConfig.progressBarType == CustomSplashScreenConfig.ProgressBarType.Custom) {
            int regionWidth = CustomSplashScreenConfig.customProgressBarMode == CustomSplashScreenConfig.ProgressBarMode.Stretch ? x2 - x1 : i;
            int height = (int) (((x2 - x1) / 400f) * 10);
            int u = CustomSplashScreenConfig.customProgressBarMode.equals(CustomSplashScreenConfig.ProgressBarMode.Slide) ? x2 - x1 - i : 0;
            if (CustomSplashScreenConfig.progressBarBackground) {
                context.blit(GuiPipeline.TEXTURED, CUSTOM_PROGRESS_BAR_BACKGROUND_TEXTURE, x1, y1, 0, 0, x2 - x1, height, x2 - x1, height, x2 - x1, height, ARGB.colorFromFloat(1.f, 1.f, 1.f, 1.f));
            }
            context.blit(GuiPipeline.TEXTURED, CUSTOM_PROGRESS_BAR_TEXTURE, x1, y1, u, 0, i, height, regionWidth, height, x2 - x1, height, ARGB.colorFromFloat(1.f, 1.f, 1.f, 1.f));
        }
        // Spinning Circle Progress Indicator
        if (CustomSplashScreenConfig.progressBarType == CustomSplashScreenConfig.ProgressBarType.SpinningCircle) {
            int centerX = x1+(x2-x1)/2;
            int centerY = y1+(y2-y1)/2;
            int size = (y2-y1)*CustomSplashScreenConfig.spinningCircleSize;
            float f = this.fadeOutStart > -1L ? (float) (Util.getMillis() - this.fadeOutStart) / 1000.0F : -1.0F;
            int m = Mth.ceil((1.0F - Math.clamp(f - 1.0F, 0.0F, 1.0F)) * 255.0F);
            int time = (((int) (CustomSplashScreenClient.spinningProgress * 24 * CustomSplashScreenConfig.spinningCircleSpeed))%24)-1;

            int color = replaceAlpha(MidnightColorUtil.hex2Rgb(CustomSplashScreenConfig.splashProgressBarColor).getRGB(), m);
            for (int j = 0; j<=CustomSplashScreenConfig.spinningCircleTrail; j++) {
                renderSpinningCircle(context,(time+j) % 24,centerY - size,centerY + size, centerX - size, centerX + size,size/5,color);
            }
        }
    }
    @Unique
    private void renderSpinningCircle(GuiGraphicsExtractor context, int time, int top, int bottom, int left, int right, int blockSize, int color) {
        switch (time) {
            //top
            case 0 -> context.fill(left + 4*blockSize, top, left + 3*blockSize, top + blockSize, color);
            case 1 -> context.fill(left + 5*blockSize, top, left + 4*blockSize, top + blockSize, color);
            case 2 -> context.fill(left + 6*blockSize, top, left + 5*blockSize, top + blockSize, color);
            case 3 -> context.fill(left + 7*blockSize, top, left + 6*blockSize, top + blockSize, color);
            //top right
            case 4 -> context.fill(right - 3*blockSize, top + blockSize, right - 2*blockSize, top + 2*blockSize, color);
            case 5 -> context.fill(right - 2*blockSize, top + 2*blockSize, right - blockSize, top + 3*blockSize, color);
            //right
            case 6 -> context.fill(right - blockSize, top + 3*blockSize, right, top + 4*blockSize, color);
            case 7 -> context.fill(right - blockSize, top + 4*blockSize, right, top + 5*blockSize, color);
            case 8 -> context.fill(right - blockSize, top + 5*blockSize, right, top + 6*blockSize, color);
            case 9 -> context.fill(right - blockSize, top + 6*blockSize, right, top + 7*blockSize, color);
            //bottom right
            case 10 -> context.fill(right - 2*blockSize, bottom - 2*blockSize, right - blockSize, bottom - 3*blockSize, color);
            case 11 -> context.fill(right - 3*blockSize, bottom - blockSize, right - 2*blockSize, bottom - 2*blockSize, color);
            //bottom
            case 12 -> context.fill(right - 4*blockSize, bottom, right - 3*blockSize, bottom - blockSize, color);
            case 13 -> context.fill(right - 5*blockSize, bottom, right - 4*blockSize, bottom - blockSize, color);
            case 14 -> context.fill(right - 6*blockSize, bottom, right - 5*blockSize, bottom - blockSize, color);
            case 15 -> context.fill(right - 7*blockSize, bottom, right - 6*blockSize, bottom - blockSize, color);
            //bottom left
            case 16 -> context.fill(left + 3*blockSize, bottom - blockSize, left + 2*blockSize, bottom - 2*blockSize, color);
            case 17 -> context.fill(left + 2*blockSize, bottom - 2*blockSize, left + blockSize, bottom - 3*blockSize, color);
            //left
            case 18 -> context.fill(left + blockSize, bottom - 3*blockSize, left, bottom - 4*blockSize, color);
            case 19 -> context.fill(left + blockSize, bottom - 4*blockSize, left, bottom - 5*blockSize, color);
            case 20 -> context.fill(left + blockSize, bottom - 5*blockSize, left, bottom - 6*blockSize, color);
            case 21 -> context.fill(left + blockSize, bottom - 6*blockSize, left, bottom - 7*blockSize, color);
            //top left
            case 22 -> context.fill(left + 2*blockSize, top + 2*blockSize, left + blockSize, top + 3*blockSize, color);
            case 23 -> context.fill(left + 3*blockSize, top + blockSize, left + 2 * blockSize, top + 2*blockSize, color);
        }
    }
//    Replaced by the methods below for compatibility with Puzzle
//    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"))
//    private int css$modifyBackground(IntSupplier instance) { // Set the Background Color to our configured value //
//        return !CustomSplashScreenConfig.backgroundImage ? MidnightColorUtil.hex2Rgb(CustomSplashScreenConfig.backgroundColor).getRGB() | 255 << 24 : 0;
//    }
    @Inject(method = "replaceAlpha", at = @At("RETURN"), cancellable = true)
    private static void css$modifyBackgroundColor(int color, int alpha, CallbackInfoReturnable<Integer> cir) {
        if (color == BRAND_BACKGROUND.getAsInt()) {
            int configColor = !CustomSplashScreenConfig.backgroundImage ? MidnightColorUtil.hex2Rgb(CustomSplashScreenConfig.splashBackgroundColor).getRGB() | 255 << 24 : 0;
            cir.setReturnValue(configColor & 16777215 | alpha << 24);
        }
    }
    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;setVector4fFromARGB32(Lorg/joml/Vector4f;I)Lorg/joml/Vector4f;"), index = 1)
    private int css$clearModifiedColor(int color) {
        int k = !CustomSplashScreenConfig.backgroundImage ? MidnightColorUtil.hex2Rgb(CustomSplashScreenConfig.splashBackgroundColor).getRGB() : 0;
        return k | 255 << 24;
    }
    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V"), index = 0)
    private GuiPipeline css$betterBlend(GuiPipeline pipeline) {
        return CustomSplashScreenConfig.logoBlend ? pipeline : GuiPipeline.TEXTURED;
    }
    @Inject(method = "extractProgressBar", at = @At("HEAD"))
    private void css$addProgressBarBackground(GuiGraphicsExtractor context, int minX, int minY, int maxX, int maxY, float opacity, CallbackInfo ci) {
        if (CustomSplashScreenConfig.progressBarType.equals(CustomSplashScreenConfig.ProgressBarType.Vanilla) && CustomSplashScreenConfig.progressBarBackground) {
            float f = this.fadeOutStart > -1L ? (float) (Util.getMillis() - this.fadeOutStart) / 1000.0F : -1.0F;
            int m = Mth.ceil((1.0F - Math.clamp(f - 1.0F, 0.0F, 1.0F)) * 255.0F);
            context.fill(minX, minY, maxX, maxY, replaceAlpha(MidnightColorUtil.hex2Rgb(CustomSplashScreenConfig.splashProgressBackgroundColor).getRGB(), m));
        }
    }

    @ModifyArg(method = "extractProgressBar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), index = 4)
    private int css$modifyProgressFrame(int color) { // Set the Progress Bar Frame Color to our configured value //
        return CustomSplashScreenConfig.progressBarType.equals(CustomSplashScreenConfig.ProgressBarType.Vanilla) ? MidnightColorUtil.hex2Rgb(CustomSplashScreenConfig.splashProgressFrameColor).getRGB() | 255 << 24 : 0;
    }
    @ModifyArg(method = "extractProgressBar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 0), index = 4)
    private int css$modifyProgressColor(int color) { // Set the Progress Bar Color to our configured value //
        return CustomSplashScreenConfig.progressBarType.equals(CustomSplashScreenConfig.ProgressBarType.Vanilla) ? MidnightColorUtil.hex2Rgb(CustomSplashScreenConfig.splashProgressBarColor).getRGB() | 255 << 24 : 0;
    }
}
