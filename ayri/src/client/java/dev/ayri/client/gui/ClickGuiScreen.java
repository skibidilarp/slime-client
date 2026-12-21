package dev.ayri.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ayri.client.AyriClient;
import dev.ayri.client.module.Module;
import dev.ayri.client.module.ModuleManager;
import dev.ayri.client.render.StorageEspRenderer;
import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ClickGuiScreen extends Screen {
	private static final int PANEL_W = 620;
	private static final int PANEL_H = 380;
	private static final int SIDE_W = 150;
	private static final int CARD_H = 48;
	private static final int CARD_GAP = 8;
	private static final int[] GUI_COLORS = {
		0x3B8CFF, 0x39D353, 0x00E5FF, 0xA855F7, 0xFF4FA3, 0xFF9F1C, 0xFF3B3B, 0xFFFFFF, 0xFFD700,
		0x4F46E5, 0x14B8A6, 0xF472B6, 0x8B5CF6, 0xF97316, 0x94A3B8, 0x10B981, 0x22C55E, 0x7C3AED
	};
	private static final int TEXT = 0xFFF3F6FF;
	private static final int TEXT_DIM = 0xFF98A6BE;
	private static final int CARD = 0xC9141B2B;
	private static final int CARD_HOVER = 0xE0202B40;

	private Module.Category selected = Module.Category.HUD;
	private final Map<Module, Float> toggleAnim = new HashMap<>();
	private int scrollRows;
	private long lastFrame = System.nanoTime();

	public ClickGuiScreen() {
		super(Component.literal(AyriClient.GUI_TITLE));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private int panelWidth() {
		return Math.min(PANEL_W, Math.max(1, this.width - 24));
	}

	private int panelHeight() {
		return Math.min(PANEL_H, Math.max(1, this.height - 24));
	}

	private int x0() {
		return (this.width - panelWidth()) / 2;
	}

	private int y0() {
		return (this.height - panelHeight()) / 2;
	}

	private int contentX() {
		return x0() + SIDE_W + 20;
	}

	private int contentW() {
		return x0() + panelWidth() - 20 - contentX();
	}

	private int gridTop() {
		return y0() + 76;
	}

	private int gridBottom() {
		return y0() + panelHeight() - (selected == Module.Category.VISUALS ? 126 : 36);
	}

	private int columns() {
		return contentW() > 350 ? 2 : 1;
	}

	private int cardWidth() {
		return (contentW() - CARD_GAP * (columns() - 1)) / columns();
	}

	private int cardX(int column) {
		return contentX() + column * (cardWidth() + CARD_GAP);
	}

	private int cardY(int row) {
		return gridTop() + row * (CARD_H + CARD_GAP);
	}

	private int paletteY() {
		return y0() + panelHeight() - 104;
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static String categoryMark(Module.Category category) {
		return switch (category) {
			case HUD -> "01";
			case VISUALS -> "02";
			case BASE_FINDING -> "03";
			case PLAYER -> "04";
		};
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastFrame) / 1.0e9f);
		lastFrame = now;
		double time = Draw.time();
		int x = x0();
		int y = y0();
		int w = panelWidth();
		int h = panelHeight();
		int accent = ModuleManager.getGuiAccentColor();
		int accentBright = Draw.lerp(accent, 0xFFFFFFFF, 0.3f);

		g.fillGradient(0, 0, this.width, this.height, 0xB8070B12, 0xD9060910);
		Draw.rounded(g, x - 2, y - 2, w + 4, h + 4, Draw.alpha(accent, 0.36f));
		Draw.rounded(g, x, y, w, h, 0xF00C111C);
		g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xF0151D2B, 0xF00D121D);
		g.fillGradient(x + 1, y + 1, x + SIDE_W, y + h - 1, 0xF0192231, 0xF0101724);
		g.fill(x + SIDE_W, y + 1, x + SIDE_W + 1, y + h - 1, 0x553A465B);

		renderSidebar(g, mouseX, mouseY, time, accent, accentBright);
		renderContent(g, mouseX, mouseY, dt, accent, accentBright);
	}

	private void renderSidebar(GuiGraphics g, int mouseX, int mouseY, double time, int accent, int accentBright) {
		int x = x0();
		int y = y0();
		Draw.rounded(g, x + 17, y + 17, 34, 34, Draw.alpha(accent, 0.16f));
		Draw.cube(g, x + 34, y + 34, 10.0, time * 0.7, accentBright, 0.95f);
		g.drawString(this.font, Component.literal("AYRI").withStyle(ChatFormatting.BOLD),
			x + 60, y + 20, TEXT, false);
		g.drawString(this.font, "CLIENT  /  1.3", x + 60, y + 34, TEXT_DIM, false);
		g.fill(x + 17, y + 62, x + SIDE_W - 17, y + 63, 0x443A465B);
		g.drawString(this.font, "WORKSPACE", x + 20, y + 76, 0xFF73829C, false);

		Module.Category[] categories = Module.Category.values();
		for (int i = 0; i < categories.length; i++) {
			Module.Category category = categories[i];
			int rowY = y + 96 + i * 36;
			boolean active = category == selected;
			boolean hovered = inside(mouseX, mouseY, x + 12, rowY - 5, SIDE_W - 24, 30);
			if (active) {
				Draw.rounded(g, x + 12, rowY - 5, SIDE_W - 24, 30, Draw.alpha(accent, 0.2f));
				g.fill(x + 12, rowY + 1, x + 14, rowY + 19, accentBright);
			} else if (hovered) {
				Draw.rounded(g, x + 12, rowY - 5, SIDE_W - 24, 30, 0x222C3546);
			}
			g.drawString(this.font, categoryMark(category), x + 23, rowY + 3,
				active ? accentBright : 0xFF71809A, false);
			g.drawString(this.font, category.getLabel(), x + 50, rowY + 3,
				active ? TEXT : TEXT_DIM, false);
			int count = ModuleManager.inCategory(category).size();
			g.drawString(this.font, Integer.toString(count), x + SIDE_W - 32, rowY + 3, 0xFF75839A, false);
		}

		int enabled = 0;
		for (Module module : ModuleManager.all()) {
			if (module.isEnabled()) {
				enabled++;
			}
		}
		int statusY = y + panelHeight() - 58;
		Draw.rounded(g, x + 16, statusY, SIDE_W - 32, 38, 0x77232D3B);
		g.fill(x + 27, statusY + 14, x + 33, statusY + 20, 0xFF61D095);
		g.drawString(this.font, "ACTIVE MODULES", x + 41, statusY + 8, 0xFF8391A8, false);
		g.drawString(this.font, enabled + " enabled", x + 41, statusY + 21, TEXT, false);
	}

	private void renderContent(GuiGraphics g, int mouseX, int mouseY, float dt, int accent, int accentBright) {
		int x = contentX();
		int right = x0() + panelWidth() - 20;
		int y = y0();
		g.drawString(this.font, "CLIENT CONTROL", x, y + 19, 0xFF7F8CA3, false);
		g.drawString(this.font, Component.literal(selected.getLabel()).withStyle(ChatFormatting.BOLD),
			x, y + 35, TEXT, false);
		g.fill(x, y + 57, right, y + 58, 0x443A465B);
		g.fill(x, y + 57, Math.min(right, x + 42), y + 58, accent);

		List<Module> modules = ModuleManager.inCategory(selected);
		int perRow = columns();
		int rows = (modules.size() + perRow - 1) / perRow;
		int maxRows = Math.max(1, (gridBottom() - gridTop() + CARD_GAP) / (CARD_H + CARD_GAP));
		scrollRows = Math.max(0, Math.min(scrollRows, Math.max(0, rows - maxRows)));
		for (int i = 0; i < modules.size(); i++) {
			int row = i / perRow - scrollRows;
			if (row < 0 || row >= maxRows) {
				continue;
			}
			int column = i % perRow;
			int cx = cardX(column);
			int cy = cardY(row);
			int cw = cardWidth();
			Module module = modules.get(i);
			renderModuleCard(g, mouseX, mouseY, dt, module, cx, cy, cw, accent, accentBright);
		}
		if (selected == Module.Category.BASE_FINDING) {
			renderStorageOptions(g, mouseX, mouseY, accent);
		}
		if (rows > maxRows) {
			String hint = "Scroll to see more  /  " + (scrollRows + 1) + "/" + (rows - maxRows + 1);
			g.drawString(this.font, hint, x, gridBottom() + 9, TEXT_DIM, false);
		}
		if (selected == Module.Category.VISUALS) {
			renderPalette(g, mouseX, mouseY, accent, accentBright);
		}
		g.drawString(this.font, "RIGHT SHIFT  /  ESC", x, y + panelHeight() - 18, 0xFF69768B, false);
		g.drawString(this.font, "AYRI CLIENT", right - this.font.width("AYRI CLIENT"), y + panelHeight() - 18,
			0xFF69768B, false);
	}

	private void renderStorageOptions(GuiGraphics g, int mouseX, int mouseY, int accent) {
		int x = contentX();
		int w = contentW();
		int rangeY = gridTop() + CARD_H + 16;
		g.drawString(this.font, "STORAGE ESP OPTIONS", x, rangeY, 0xFF8794AA, false);

		int rowY = rangeY + 16;
		Draw.rounded(g, x, rowY, w, 28, CARD);
		g.drawString(this.font, "Range", x + 10, rowY + 10, TEXT, false);
		String rangeText = StorageEspRenderer.getRangeBlocks() + " / 2000 blocks";
		g.drawString(this.font, rangeText, x + 67, rowY + 10, TEXT_DIM, false);
		int minusX = x + w - 48;
		int plusX = x + w - 25;
		renderOptionButton(g, mouseX, mouseY, minusX, rowY + 5, 19, 18, "-", accent);
		renderOptionButton(g, mouseX, mouseY, plusX, rowY + 5, 19, 18, "+", accent);

		int optionsY = rowY + 38;
		int gap = 6;
		int optionW = (w - gap * 2) / 3;
		boolean tracer = StorageEspRenderer.hasTracers();
		boolean walls = StorageEspRenderer.rendersThroughWalls();
		String style = StorageEspRenderer.getRenderStyle() == StorageEspRenderer.RenderStyle.OUTLINE
			? "Outline" : "Box";
		renderOptionButton(g, mouseX, mouseY, x, optionsY, optionW, 28,
			"Tracer: " + (tracer ? "ON" : "OFF"), tracer ? accent : 0xFF3A4557);
		renderOptionButton(g, mouseX, mouseY, x + optionW + gap, optionsY, optionW, 28,
			"Walls: " + (walls ? "ON" : "OFF"), walls ? accent : 0xFF3A4557);
		renderOptionButton(g, mouseX, mouseY, x + (optionW + gap) * 2, optionsY, optionW, 28,
			"Style: " + style, accent);
	}

	private void renderOptionButton(GuiGraphics g, int mouseX, int mouseY, int x, int y, int w, int h,
		String label, int accent) {
		boolean hovered = inside(mouseX, mouseY, x, y, w, h);
		Draw.rounded(g, x, y, w, h, hovered ? CARD_HOVER : CARD);
		g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, Draw.alpha(accent, 0.8f));
		int textX = x + Math.max(6, (w - this.font.width(label)) / 2);
		g.drawString(this.font, label, textX, y + (h - 8) / 2, TEXT, false);
	}

	private void renderModuleCard(GuiGraphics g, int mouseX, int mouseY, float dt, Module module,
		int x, int y, int w, int accent, int accentBright) {
		boolean hovered = inside(mouseX, mouseY, x, y, w, CARD_H);
		float anim = toggleAnim.getOrDefault(module, module.isEnabled() ? 1f : 0f);
		float target = module.isEnabled() ? 1f : 0f;
		anim += (target - anim) * Math.min(1f, dt * 13f);
		toggleAnim.put(module, anim);
		Draw.rounded(g, x, y, w, CARD_H, hovered ? CARD_HOVER : CARD);
		if (anim > 0.02f) {
			g.fill(x + 1, y + 8, x + 3, y + CARD_H - 8, Draw.alpha(accentBright, anim));
		}

		g.drawString(this.font, module.getName(), x + 12, y + 9, TEXT, false);
		String description = module.getDescription();
		int maxDescriptionWidth = Math.max(20, w - 62);
		while (this.font.width(description) > maxDescriptionWidth && description.length() > 4) {
			description = description.substring(0, description.length() - 4) + "...";
		}
		g.drawString(this.font, description, x + 12, y + 26, TEXT_DIM, false);

		int sx = x + w - 40;
		int sy = y + 17;
		Draw.rounded(g, sx, sy, 29, 14, Draw.alpha(Draw.lerp(0xFF3A4557, accent, anim), 0.95f));
		int knobX = sx + 2 + (int) (15f * anim);
		Draw.rounded(g, knobX, sy + 2, 10, 10, 0xFFEAF0FA);
	}

	private void renderPalette(GuiGraphics g, int mouseX, int mouseY, int accent, int accentBright) {
		int x = contentX();
		int y = paletteY();
		g.drawString(this.font, "ACCENT COLOR", x, y, 0xFF8794AA, false);
		for (int i = 0; i < GUI_COLORS.length; i++) {
			int sx = x + (i % 9) * 23;
			int sy = y + 17 + (i / 9) * 19;
			boolean selectedColor = (GUI_COLORS[i] & 0xFFFFFF) == (accent & 0xFFFFFF);
			boolean hovered = inside(mouseX, mouseY, sx - 2, sy - 2, 20, 17);
			if (selectedColor || hovered) {
				Draw.rounded(g, sx - 2, sy - 2, 20, 17, Draw.alpha(selectedColor ? accentBright : TEXT, 0.75f));
			}
			g.fill(sx, sy, sx + 16, sy + 13, 0xFF000000 | GUI_COLORS[i]);
		}

		int barX = x + 220;
		int barY = y + 19;
		int barWidth = Math.max(1, x0() + panelWidth() - 20 - barX);
		for (int i = 0; i < barWidth; i++) {
			int rgb = Color.HSBtoRGB(i / (float) Math.max(1, barWidth - 1), 0.85f, 1f);
			g.fill(barX + i, barY, barX + i + 1, barY + 12, rgb);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
		if (event.button() == 0) {
			double mx = event.x();
			double my = event.y();
			int sx = x0();
			int sy = y0();
			for (int i = 0; i < Module.Category.values().length; i++) {
				if (inside(mx, my, sx + 12, sy + 91 + i * 36, SIDE_W - 24, 30)) {
					selected = Module.Category.values()[i];
					scrollRows = 0;
					return true;
				}
			}

			List<Module> modules = ModuleManager.inCategory(selected);
			int perRow = columns();
			int maxRows = Math.max(1, (gridBottom() - gridTop() + CARD_GAP) / (CARD_H + CARD_GAP));
			for (int i = 0; i < modules.size(); i++) {
				int row = i / perRow - scrollRows;
				if (row < 0 || row >= maxRows) {
					continue;
				}
				int column = i % perRow;
				if (inside(mx, my, cardX(column), cardY(row), cardWidth(), CARD_H)) {
					modules.get(i).toggle();
					ModuleManager.save();
					return true;
				}
			}

			if (selected == Module.Category.BASE_FINDING) {
				int optionsX = contentX();
				int rangeY = gridTop() + CARD_H + 32;
				int minusX = optionsX + contentW() - 48;
				int plusX = optionsX + contentW() - 25;
				if (inside(mx, my, minusX, rangeY + 5, 19, 18)) {
					StorageEspRenderer.adjustRange(-StorageEspRenderer.RANGE_STEP);
					return true;
				}
				if (inside(mx, my, plusX, rangeY + 5, 19, 18)) {
					StorageEspRenderer.adjustRange(StorageEspRenderer.RANGE_STEP);
					return true;
				}

				int optionsY = rangeY + 38;
				int gap = 6;
				int optionW = (contentW() - gap * 2) / 3;
				if (inside(mx, my, optionsX, optionsY, optionW, 28)) {
					StorageEspRenderer.toggleTracers();
					return true;
				}
				if (inside(mx, my, optionsX + optionW + gap, optionsY, optionW, 28)) {
					StorageEspRenderer.toggleThroughWalls();
					return true;
				}
				if (inside(mx, my, optionsX + (optionW + gap) * 2, optionsY, optionW, 28)) {
					StorageEspRenderer.cycleRenderStyle();
					return true;
				}
			}

			if (selected == Module.Category.VISUALS) {
				int px = contentX();
				int py = paletteY();
				for (int i = 0; i < GUI_COLORS.length; i++) {
					int colorX = px + (i % 9) * 23;
					int colorY = py + 15 + (i / 9) * 19;
					if (inside(mx, my, colorX, colorY, 16, 13)) {
						ModuleManager.setGuiAccentColor(GUI_COLORS[i]);
						return true;
					}
				}
				int barX = px + 220;
				int barY = py + 17;
				int barWidth = Math.max(1, x0() + panelWidth() - 20 - barX);
				if (inside(mx, my, barX, barY, barWidth, 16)) {
					float hue = (float) ((mx - barX) / Math.max(1, barWidth - 1));
					ModuleManager.setGuiAccentColor(Color.HSBtoRGB(hue, 0.85f, 1f));
					return true;
				}
			}
		}
		return super.mouseClicked(event, isDoubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (inside(mouseX, mouseY, contentX(), gridTop(), contentW(), gridBottom() - gridTop())) {
			List<Module> modules = ModuleManager.inCategory(selected);
			int perRow = columns();
			int rows = (modules.size() + perRow - 1) / perRow;
			int maxRows = Math.max(1, (gridBottom() - gridTop() + CARD_GAP) / (CARD_H + CARD_GAP));
			scrollRows = Math.max(0, Math.min(Math.max(0, rows - maxRows), scrollRows - (int) Math.signum(verticalAmount)));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_RSHIFT) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}
}
