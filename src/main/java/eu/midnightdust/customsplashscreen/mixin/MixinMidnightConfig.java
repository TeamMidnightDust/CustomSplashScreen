package eu.midnightdust.customsplashscreen.mixin;

import eu.midnightdust.lib.config.MidnightConfig;
import eu.midnightdust.lib.config.MidnightConfigScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleReloadInstance;

@Mixin(value = MidnightConfigScreen.class)
public class MixinMidnightConfig extends Screen {
    @Shadow @Final
    public String modid;

    protected MixinMidnightConfig(Component title) {
        super(title);
    }

    @Inject(at = @At("HEAD"), method = "init")
    protected void init(CallbackInfo ci) {
        if(this.modid.equals("customsplashscreen")) {
            this.addRenderableWidget(Button.builder(Component.literal("Preview"), (button) -> {
                MidnightConfig.write("customsplashscreen");
                (Objects.requireNonNull(this.minecraft)).gui.setOverlay(
                                new LoadingOverlay(minecraft, SimpleReloadInstance.of(ResourceManager.Empty.INSTANCE, List.of()
                                        ,Object::notify,Object::notify,new CompletableFuture<>()), throwable -> {}, true));
            }).bounds(this.width / 2 + 157, this.height - 26, 50, 20).build());
        }
    }
}
