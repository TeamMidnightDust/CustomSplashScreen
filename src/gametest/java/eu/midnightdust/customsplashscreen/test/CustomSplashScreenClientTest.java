package eu.midnightdust.customsplashscreen.test;

import eu.midnightdust.customsplashscreen.config.CustomSplashScreenConfig;
import eu.midnightdust.lib.config.MidnightConfig;
import eu.midnightdust.lib.config.MidnightConfigScreen;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleReloadInstance;

/**
 * Opens the loading overlay with different config values and checks the rendered pixels.
 */
public class CustomSplashScreenClientTest implements FabricClientGameTest {
	private static final int SDL_BUTTON_LEFT = 1;
	private int failures = 0;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.waitForScreen(TitleScreen.class);

		// Default config: red background, white vanilla progress bar frame
		BufferedImage defaults = capture(context, "css-default");
		check(near(pixel(defaults, 0.02, 0.02), 0xEF323D), "the default background is #EF323D (" + hex(pixel(defaults, 0.02, 0.02)) + ")");
		check(columnHas(defaults, 0.5, 0.80, 0.86, 0xFFFFFF), "the vanilla progress bar frame is drawn in white");
		check(distinctColors(defaults, 0.25, 0.40, 0.75, 0.60) > 2, "the logo is drawn in the middle of the screen");

		// Custom colors
		CustomSplashScreenConfig.splashBackgroundColor = "#1E90FF";
		CustomSplashScreenConfig.splashProgressFrameColor = "#00FF00";
		BufferedImage colors = capture(context, "css-custom-colors");
		check(near(pixel(colors, 0.02, 0.02), 0x1E90FF), "splashBackgroundColor changes the background (" + hex(pixel(colors, 0.02, 0.02)) + ")");
		check(columnHas(colors, 0.5, 0.80, 0.86, 0x00FF00), "splashProgressFrameColor changes the progress bar frame");
		reset();

		// Faded-in overlay (resource reload over a screen) also uses the configured color
		CustomSplashScreenConfig.splashBackgroundColor = "#1E90FF";
		BufferedImage fadeIn = capture(context, "css-fade-in", true);
		check(near(pixel(fadeIn, 0.02, 0.02), 0x1E90FF), "the fade-in background uses splashBackgroundColor (" + hex(pixel(fadeIn, 0.02, 0.02)) + ")");
		reset();

		// Background image
		CustomSplashScreenConfig.backgroundImage = true;
		BufferedImage image = capture(context, "css-background-image");
		int imageColors = distinctColors(image, 0.0, 0.0, 0.2, 0.2);
		check(imageColors > 20, "backgroundImage draws background.png behind the logo (" + imageColors + " colors in the corner)");
		reset();

		// Square logo replaces the wide Mojang logo
		CustomSplashScreenConfig.logoStyle = CustomSplashScreenConfig.LogoStyle.Aspect1to1;
		BufferedImage square = capture(context, "css-square-logo");
		int squareChanged = changed(defaults, square, 0.0, 0.0, 1.0, 0.75);
		check(squareChanged > 2000, "logoStyle Aspect1to1 draws the square logo (" + squareChanged + " pixels changed)");
		reset();

		// Hidden logo leaves only the background in the logo area
		CustomSplashScreenConfig.logoStyle = CustomSplashScreenConfig.LogoStyle.Hidden;
		BufferedImage hidden = capture(context, "css-hidden-logo");
		check(distinctColors(hidden, 0.25, 0.40, 0.75, 0.60) == 1, "logoStyle Hidden draws no logo");
		reset();

		// With the config screen open the overlay shows full progress, as in the Preview button
		context.setScreen(() -> MidnightConfig.getScreen(null, "customsplashscreen"));
		context.waitForScreen(MidnightConfigScreen.class);
		BufferedImage full = capture(context, "css-full-progress");
		check(regionHas(full, 0.25, 0.81, 0.26, 0.85, 0xFFFFFF) && regionHas(full, 0.74, 0.81, 0.75, 0.85, 0xFFFFFF), "the overlay shows a full progress bar while the config screen is open");

		context.setScreen(TitleScreen::new);
		context.waitForScreen(TitleScreen.class);
		reset();

		// Custom progress bar texture (progressbar.png is a rainbow gradient), shown at full progress
		CustomSplashScreenConfig.progressBarType = CustomSplashScreenConfig.ProgressBarType.Custom;
		BufferedImage custom = capture(context, "css-custom-progress-bar", false, FULL_PROGRESS);
		check(!columnHas(custom, 0.5, 0.80, 0.86, 0xFFFFFF), "the custom progress bar hides the vanilla frame");
		int barColors = distinctColors(custom, 0.25, 0.81, 0.75, 0.83);
		check(barColors > 30, "the custom progress bar draws progressbar.png (" + barColors + " colors in the bar)");
		reset();

		// Spinning circle progress indicator
		CustomSplashScreenConfig.progressBarType = CustomSplashScreenConfig.ProgressBarType.SpinningCircle;
		CustomSplashScreenConfig.splashProgressBarColor = "#FFFF00";
		BufferedImage circle = capture(context, "css-spinning-circle");
		check(regionHas(circle, 0.40, 0.70, 0.60, 0.97, 0xFFFF00), "the spinning circle is drawn in splashProgressBarColor");
		reset();

		// Hidden progress bar
		CustomSplashScreenConfig.progressBarType = CustomSplashScreenConfig.ProgressBarType.Hidden;
		BufferedImage noBar = capture(context, "css-hidden-progress-bar");
		check(distinctColors(noBar, 0.2, 0.80, 0.8, 0.86) == 1, "progressBarType Hidden draws no progress bar");
		reset();

		// Progress bar background
		CustomSplashScreenConfig.progressBarBackground = true;
		CustomSplashScreenConfig.splashProgressBackgroundColor = "#000000";
		BufferedImage barBackground = capture(context, "css-progress-bar-background");
		check(regionHas(barBackground, 0.45, 0.80, 0.55, 0.86, 0x000000), "progressBarBackground fills the bar with splashProgressBackgroundColor");
		reset();

		// logoBlend off swaps the logo pipeline without breaking the logo
		CustomSplashScreenConfig.logoBlend = false;
		BufferedImage noBlend = capture(context, "css-no-logo-blend");
		check(distinctColors(noBlend, 0.25, 0.40, 0.75, 0.60) > 2, "the logo still draws with logoBlend off");
		reset();

		// A real resource reload goes through the overlay and finishes
		context.runOnClient(Minecraft::reloadResourcePacks);
		context.waitFor(mc -> mc.gui.overlay() instanceof LoadingOverlay, 200);
		context.waitFor(mc -> mc.gui.overlay() == null, 1200);
		check(true, "a resource reload shows the custom overlay and finishes");

		// The Preview button in the config screen opens the overlay
		context.setScreen(() -> MidnightConfig.getScreen(null, "customsplashscreen"));
		context.waitForScreen(MidnightConfigScreen.class);
		context.waitTicks(5);
		int[] preview = context.computeOnClient(mc -> mc.gui.screen().children().stream()
				.filter(w -> w instanceof Button b && b.getMessage().getString().equals("Preview"))
				.map(w -> (Button) w)
				.map(b -> new int[] {b.getX() + b.getWidth() / 2, b.getY() + b.getHeight() / 2})
				.findFirst().orElse(null));
		check(preview != null, "the config screen has a Preview button");
		if (preview != null) {
			double scale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());
			context.getInput().setCursorPos(preview[0] * scale, preview[1] * scale);
			context.waitTicks(2);
			context.getInput().pressMouse(SDL_BUTTON_LEFT);
			context.waitTicks(10);
			check(context.computeOnClient(mc -> mc.gui.overlay() instanceof LoadingOverlay), "Preview opens the loading overlay");
			context.takeScreenshot("css-preview");
			context.runOnClient(mc -> mc.gui.setOverlay(null));
		}
		context.setScreen(() -> null);

		log(failures == 0 ? "all checks passed" : failures + " checks failed");
		if (failures > 0) {
			throw new AssertionError(failures + " Custom Splash Screen checks failed");
		}
	}

	private static void reset() {
		CustomSplashScreenConfig.progressBarType = CustomSplashScreenConfig.ProgressBarType.Vanilla;
		CustomSplashScreenConfig.logoStyle = CustomSplashScreenConfig.LogoStyle.Mojang;
		CustomSplashScreenConfig.backgroundImage = false;
		CustomSplashScreenConfig.logoBlend = true;
		CustomSplashScreenConfig.splashBackgroundColor = "#EF323D";
		CustomSplashScreenConfig.splashProgressBarColor = "#FFFFFF";
		CustomSplashScreenConfig.splashProgressFrameColor = "#FFFFFF";
		CustomSplashScreenConfig.splashProgressBackgroundColor = "#000000";
		CustomSplashScreenConfig.progressBarBackground = false;
	}

	/** A reload that reports full progress but never finishes. */
	private static final ReloadInstance FULL_PROGRESS = new ReloadInstance() {
		private final CompletableFuture<?> never = new CompletableFuture<>();

		@Override
		public CompletableFuture<?> done() {
			return never;
		}

		@Override
		public float getActualProgress() {
			return 1.0F;
		}
	};

	private static BufferedImage capture(ClientGameTestContext context, String name) {
		return capture(context, name, false);
	}

	private static BufferedImage capture(ClientGameTestContext context, String name, boolean fadeIn) {
		return capture(context, name, fadeIn, SimpleReloadInstance.of(ResourceManager.Empty.INSTANCE, List.of(), Runnable::run, Runnable::run, new CompletableFuture<>()));
	}

	/** Shows a loading overlay whose reload never finishes, so it stays on screen for the screenshot. */
	private static BufferedImage capture(ClientGameTestContext context, String name, boolean fadeIn, ReloadInstance reload) {
		context.runOnClient(mc -> mc.gui.setOverlay(new LoadingOverlay(mc, reload, error -> {}, fadeIn)));
		context.waitTicks(fadeIn ? 30 : 20);
		Path path = context.takeScreenshot(name);
		context.runOnClient(mc -> mc.gui.setOverlay(null));
		context.waitTicks(2);
		try {
			return ImageIO.read(path.toFile());
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	private static int pixel(BufferedImage image, double fx, double fy) {
		return image.getRGB((int) (fx * (image.getWidth() - 1)), (int) (fy * (image.getHeight() - 1))) & 0xFFFFFF;
	}

	private static boolean near(int a, int b) {
		return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255)) <= 12;
	}

	private static boolean columnHas(BufferedImage image, double fx, double fy0, double fy1, int color) {
		return regionHas(image, fx, fy0, fx, fy1, color);
	}

	private static boolean regionHas(BufferedImage image, double fx0, double fy0, double fx1, double fy1, int color) {
		int w = image.getWidth() - 1, h = image.getHeight() - 1;
		for (int y = (int) (fy0 * h); y <= (int) (fy1 * h); y++) {
			for (int x = (int) (fx0 * w); x <= (int) (fx1 * w); x++) {
				if (near(image.getRGB(x, y) & 0xFFFFFF, color)) {
					return true;
				}
			}
		}
		return false;
	}

	private static int distinctColors(BufferedImage image, double fx0, double fy0, double fx1, double fy1) {
		Set<Integer> colors = new HashSet<>();
		int w = image.getWidth() - 1, h = image.getHeight() - 1;
		for (int y = (int) (fy0 * h); y <= (int) (fy1 * h); y++) {
			for (int x = (int) (fx0 * w); x <= (int) (fx1 * w); x++) {
				colors.add(image.getRGB(x, y) & 0xFFFFFF);
			}
		}
		return colors.size();
	}

	private static int changed(BufferedImage a, BufferedImage b, double fx0, double fy0, double fx1, double fy1) {
		int count = 0;
		int w = Math.min(a.getWidth(), b.getWidth()) - 1, h = Math.min(a.getHeight(), b.getHeight()) - 1;
		for (int y = (int) (fy0 * h); y <= (int) (fy1 * h); y++) {
			for (int x = (int) (fx0 * w); x <= (int) (fx1 * w); x++) {
				if (!near(a.getRGB(x, y) & 0xFFFFFF, b.getRGB(x, y) & 0xFFFFFF)) {
					count++;
				}
			}
		}
		return count;
	}

	private static String hex(int rgb) {
		return String.format("#%06X", rgb);
	}

	private void check(boolean ok, String what) {
		if (!ok) {
			failures++;
		}
		log((ok ? "ok: " : "FAIL: ") + what);
	}

	private static void log(String message) {
		System.out.println("[CSSTest] " + message);
	}
}
