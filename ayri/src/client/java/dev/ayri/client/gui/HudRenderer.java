package dev.ayri.client.gui;

import dev.ayri.client.module.Module;
import dev.ayri.client.module.ModuleManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class HudRenderer {
	private HudRenderer() {
	}

	public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.player == null) {
			return;
		}

		int x = 6;
		int y = 6;
		for (Module module : ModuleManager.all()) {
			if (!module.isEnabled()) {
				continue;
			}

			String text = module.getHudText(mc);
			if (text != null) {
				int width = mc.font.width(text);
				Draw.rounded(graphics, x, y, width + 12, 14, 0xAA060E2A);
				graphics.fill(x + 1, y + 2, x + 3, y + 12, ModuleManager.getGuiAccentColor());
				graphics.drawString(mc.font, text, x + 7, y + 3, 0xFFFFFFFF, false);
				y += 17;
			}

			module.renderHud(graphics, mc);
		}
	}
}
