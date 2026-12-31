package kestrelmod.test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Random;
import javax.imageio.ImageIO;
import kestrelmod.Kestrel;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Draws a difficult but fixed screen with the HUD features on and off. Every pixel must match. */
final class HudPixelTest {
	private HudPixelTest() {
	}

	static void run(ClientGameTestContext context) {
		TestScreen screen = context.computeOnClient(mc -> new TestScreen());
		context.setScreen(() -> screen);
		context.runOnClient(mc -> mc.options.showAutosaveIndicator().set(false)); // "Saving world" fades in and out.
		context.waitTicks(80);
		// Alternating steps would show text that is wrongly reused after it changed.
		compare(context, screen, "default font");
		context.runOnClient(mc -> mc.options.forceUnicodeFont().set(true));
		context.waitTicks(40);
		compare(context, screen, "after the font was replaced");
		context.runOnClient(mc -> mc.options.forceUnicodeFont().set(false));
		context.waitTicks(40);
		compare(context, screen, "default font again");
		context.setScreen(() -> null);
		Kestrel.CONFIG.fastHud = true;
	}

	private static void compare(ClientGameTestContext context, TestScreen screen, String name) {
		BufferedImage[] on = new BufferedImage[3], off = new BufferedImage[3];
		for (int step = 0; step < 3; step++) on[step] = draw(context, screen, step, true);
		for (int step = 0; step < 3; step++) off[step] = draw(context, screen, step, false);
		for (int step = 0; step < 3; step++) {
			int noise = differentPixels(off[step], draw(context, screen, step, false));
			if (noise != 0) throw new AssertionError("the test scene itself is animated: " + noise + " pixels");
			int different = differentPixels(on[step], off[step]);
			if (different != 0) throw new AssertionError(name + ", step " + step + ": " + different + " pixels differ");
		}
		int change = differentPixels(on[0], on[1]);
		if (change < 1000) throw new AssertionError("test screen barely changes between steps: " + change);
		Kestrel.LOGGER.info("[TEST] HUD pixels identical on and off, {} ({} pixels change between steps)", name, change);
	}

	private static BufferedImage draw(ClientGameTestContext context, TestScreen screen, int step, boolean fast) {
		context.runOnClient(mc -> {
			Kestrel.CONFIG.fastHud = fast;
			screen.step = step;
		});
		context.waitTicks(3);
		try {
			return ImageIO.read(context.takeScreenshot("hud-pixels").toFile());
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private static int differentPixels(BufferedImage a, BufferedImage b) {
		if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return Integer.MAX_VALUE;
		int different = 0;
		for (int y = 0; y < a.getHeight(); y++) {
			for (int x = 0; x < a.getWidth(); x++) if (a.getRGB(x, y) != b.getRGB(x, y)) different++;
		}
		return different;
	}

	private static final class TestScreen extends Screen {
		private static final ChatFormatting[] FORMATS = {ChatFormatting.BOLD, ChatFormatting.ITALIC, ChatFormatting.UNDERLINE,
				ChatFormatting.STRIKETHROUGH, ChatFormatting.RED, ChatFormatting.GOLD, ChatFormatting.AQUA};
		private volatile int step;

		TestScreen() {
			super(Component.literal("Kestrel pixel test"));
		}

		@Override
		public void extractBackground(GuiGraphicsExtractor graphics) {
			graphics.fill(0, 0, width, height, 0xFF203040);
		}

		@Override
		public void extractRenderState(GuiGraphicsExtractor graphics) {
			Random random = new Random(7);
			for (int i = 0; i < 250; i++) {
				int x = random.nextInt(width) - 20, y = random.nextInt(height) - 4, color = random.nextInt() | 0x60000000;
				boolean scissor = random.nextInt(5) == 0, scaled = random.nextInt(5) == 0, shadow = random.nextBoolean();
				if (scissor) graphics.enableScissor(x + 5, y + 2, x + 60, y + 7);
				if (scaled) {
					graphics.pose().pushMatrix();
					graphics.pose().translate(x, y);
					graphics.pose().scale(1.5F, 0.75F);
					graphics.pose().rotate(0.2F);
					graphics.pose().translate(-x, -y);
				}
				switch (random.nextInt(6)) {
					case 0 -> graphics.fill(x, y, x + 5 + random.nextInt(40), y + 5 + random.nextInt(20), color);
					case 1 -> graphics.item(new ItemStack(random.nextBoolean() ? Items.STONE : Items.DIAMOND_SWORD), x, y);
					case 2 -> graphics.text(font, "Plain text " + i + " step " + step, x, y, color, shadow);
					case 3 -> graphics.text(font, "Same text, moving", x + step * 3, y, color, shadow);
					case 4 -> graphics.text(font, "\u00a7lCodes \u00a7ninside\u00a7r \u4f60\u597d \u0416 \u00e9 \ud83d\ude00", x, y, color + step, shadow);
					default -> {
						MutableComponent text = Component.empty();
						for (int part = 0; part < 4; part++) {
							text.append(Component.literal("Part" + part + " ").withStyle(FORMATS[random.nextInt(FORMATS.length)], FORMATS[random.nextInt(FORMATS.length)]));
						}
						graphics.text(font, text, x, y, color, shadow);
					}
				}
				if (scaled) graphics.pose().popMatrix();
				if (scissor) graphics.disableScissor();
			}
		}
	}
}
