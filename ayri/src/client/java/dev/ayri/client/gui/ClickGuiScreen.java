package dev.ayri.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ayri.client.AyriClient;
import dev.ayri.client.module.Module;
import dev.ayri.client.module.ModuleManager;
import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ClickGuiScreen extends Screen {
	private static final int W = 380;
	private static final int H = 236;
	private static final int SIDE = 104;

	private static final int[] GUI_COLORS = {
		0x3B8CFF, 0x39D353, 0x00E5FF, 0xA855F7, 0xFF4FA3, 0xFF9F1C, 0xFF3B3B, 0xFFFFFF, 0xFFD700,
		0x4F46E5, 0x14B8A6, 0xF472B6, 0x8B5CF6, 0xF97316, 0x94A3B8, 0x10B981, 0x22C55E, 0x7C3AED
	};
	private static final int TEXT = 0xFFFFFFFF;
	private static final int TEXT_DIM = 0xFF8FA8D8;
	private static final int SWITCH_OFF = 0xFF2A3A66;

	private static final int PARTICLES = 48;
	private static final float[] PX = new float[PARTICLES];
	private static final float[] PY = new float[PARTICLES];
	private static final float[] PS = new float[PARTICLES];

	static {
		Random random = new Random(7);
		for (int i = 0; i < PARTICLES; i++) {
			PX[i] = random.nextFloat();
			PY[i] = random.nextFloat();
			PS[i] = 0.3f + random.nextFloat() * 0.7f;
		}
	}

	private final long openedAt = System.nanoTime();
	private long lastFrame = System.nanoTime();
	private Module.Category selected = Module.Category.HUD;
	private final Map<Module, Float> toggleAnim = new HashMap<>();

	public ClickGuiScreen() {
		super(Component.literal(AyriClient.GUI_TITLE));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ---------- Geometrie (wird fuer Zeichnen UND Klicks benutzt) ----------

	private float openProgress() {
		float t = Math.min(1f, (System.nanoTime() - openedAt) / 280_000_000f);
		float inv = 1f - t;
		return 1f - inv * inv * inv;
	}

	private int x0() {
		return (this.width - W) / 2;
	}

	private int y0() {
		return (this.height - H) / 2 + (int) ((1f - openProgress()) * 16f);
	}

	private int tabX() {
		return x0() + 8;
	}

	private int tabY(int index) {
		return y0() + 54 + index * 24;
	}

	private int tabW() {
		return SIDE - 16;
	}

	private int rowX() {
		return x0() + SIDE + 12;
	}

	private int rowY(int index) {
		return y0() + 46 + index * 32;
	}

	private int rowW() {
		return W - SIDE - 24;
	}

	private int swatchX(int index) {
		return rowX() + (index % 9) * 26;
	}

	private int swatchY(int index) {
		return y0() + 160 + (index / 9) * 20;
	}

	private int hueBarY() {
		return y0() + 202;
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	// ---------- Zeichnen ----------

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastFrame) / 1.0e9f);
		lastFrame = now;

		float p = openProgress();
		double t = Draw.time();
		int x0 = x0();
		int y0 = y0();
		int accent = ModuleManager.getGuiAccentColor();
		int accentLight = Draw.lerp(accent, 0xFFFFFFFF, 0.42f);

		// Hintergrund + Partikel
		g.fillGradient(0, 0, this.width, this.height,
			Draw.alpha(0xFF050C24, 0.72f * p), Draw.alpha(0xFF020611, 0.88f * p));
		for (int i = 0; i < PARTICLES; i++) {
			float y = ((PY[i] - (float) t * PS[i] * 0.03f) % 1f + 1f) % 1f;
			int py = (int) (y * this.height);
			int px = (int) (PX[i] * this.width + Math.sin(t * 0.7 + i) * 8.0);
			int size = PS[i] > 0.65f ? 2 : 1;
			g.fill(px, py, px + size, py + size, Draw.alpha(accentLight, (0.15f + 0.45f * PS[i]) * p));
		}

		// Fenster: leuchtender Rand + Koerper
		Draw.rounded(g, x0 - 2, y0 - 2, W + 4, H + 4, Draw.alpha(accent, 0.18f * p));
		Draw.rounded(g, x0 - 1, y0 - 1, W + 2, H + 2, Draw.alpha(accent, 0.55f * p));
		g.fillGradient(x0, y0, x0 + W, y0 + H, Draw.alpha(0xFF0C1840, p), Draw.alpha(0xFF060C26, p));

		// Seitenleiste
		g.fillGradient(x0, y0, x0 + SIDE, y0 + H, Draw.alpha(0xFF0A1636, p), Draw.alpha(0xFF050A1E, p));
		g.fill(x0 + SIDE, y0, x0 + SIDE + 1, y0 + H, Draw.alpha(accent, 0.35f * p));

		// Logo
		Draw.cube(g, x0 + 20, y0 + 22, 8.0, t, accentLight, p);
		g.drawString(this.font, Component.literal(AyriClient.GUI_TITLE).withStyle(ChatFormatting.BOLD),
			x0 + 38, y0 + 13, Draw.alpha(TEXT, p), false);
		g.drawString(this.font, AyriClient.CLIENT_NAME, x0 + 38, y0 + 25, Draw.alpha(TEXT_DIM, p), false);

		// Kategorien
		Module.Category[] categories = Module.Category.values();
		for (int i = 0; i < categories.length; i++) {
			int tx = tabX();
			int ty = tabY(i);
			boolean isSelected = categories[i] == selected;
			boolean hovered = inside(mouseX, mouseY, tx, ty, tabW(), 20);

			if (isSelected) {
				Draw.rounded(g, tx, ty, tabW(), 20, Draw.alpha(accent, 0.28f * p));
				g.fill(tx, ty + 3, tx + 2, ty + 17, Draw.alpha(accentLight, p));
			} else if (hovered) {
				Draw.rounded(g, tx, ty, tabW(), 20, Draw.alpha(0xFFFFFFFF, 0.07f * p));
			}
			g.drawString(this.font, categories[i].getLabel(), tx + 10, ty + 6,
				Draw.alpha(isSelected ? TEXT : TEXT_DIM, p), false);
		}

		// grosser 3D-Wuerfel unten in der Seitenleiste
		Draw.cube(g, x0 + SIDE / 2, y0 + H - 38, 17.0, t * 0.8, accent, p);
		Draw.cube(g, x0 + SIDE / 2, y0 + H - 38, 8.0, -t * 1.3, accentLight, p * 0.8f);

		// Inhalt: Titel der Kategorie
		int cx = rowX();
		g.drawString(this.font,
			Component.literal(selected.getLabel()).withStyle(ChatFormatting.BOLD),
			cx, y0 + 16, Draw.alpha(TEXT, p), false);
		g.fill(cx, y0 + 32, cx + rowW(), y0 + 33, Draw.alpha(accent, 0.5f * p));

		// Module
		List<Module> modules = ModuleManager.inCategory(selected);
		for (int i = 0; i < modules.size(); i++) {
			Module module = modules.get(i);
			int rx = cx;
			int ry = rowY(i);
			int rw = rowW();
			boolean hovered = inside(mouseX, mouseY, rx, ry, rw, 28);

			float anim = toggleAnim.getOrDefault(module, module.isEnabled() ? 1f : 0f);
			float target = module.isEnabled() ? 1f : 0f;
			anim += (target - anim) * Math.min(1f, dt * 14f);
			toggleAnim.put(module, anim);

			int base = hovered ? 0xFF16295F : 0xFF0F1D4A;
			Draw.rounded(g, rx, ry, rw, 28, Draw.alpha(base, p));
			if (anim > 0.02f) {
				g.fill(rx, ry + 4, rx + 2, ry + 24, Draw.alpha(accentLight, anim * p));
			}

			g.drawString(this.font, module.getName(), rx + 10, ry + 6, Draw.alpha(TEXT, p), false);
			g.drawString(this.font, module.getDescription(), rx + 10, ry + 17, Draw.alpha(TEXT_DIM, p), false);

			// Schalter
			int sx = rx + rw - 34;
			int sy = ry + 8;
			Draw.rounded(g, sx, sy, 24, 12, Draw.alpha(Draw.lerp(SWITCH_OFF, accent, anim), p));
			int knobX = sx + 2 + (int) (12f * anim);
			Draw.rounded(g, knobX, sy + 2, 8, 8, Draw.alpha(TEXT, p));
		}

		if (selected == Module.Category.VISUALS) {
			renderColorPalette(g, mouseX, mouseY, p, accent, accentLight);
		}

		String hint = "Rechts-Shift oder ESC: schliessen";
		g.drawString(this.font, hint, cx, y0 + H - 14, Draw.alpha(TEXT_DIM, 0.8f * p), false);
	}

	private void renderColorPalette(GuiGraphics g, int mouseX, int mouseY, float alpha,
		int accent, int accentLight) {
		int titleY = y0() + 143;
		g.drawString(this.font, "GUI-Farben", rowX(), titleY, Draw.alpha(TEXT_DIM, alpha), false);

		for (int i = 0; i < GUI_COLORS.length; i++) {
			int sx = swatchX(i);
			int sy = swatchY(i);
			boolean selectedColor = (GUI_COLORS[i] & 0xFFFFFF) == (accent & 0xFFFFFF);
			boolean hovered = inside(mouseX, mouseY, sx - 1, sy - 1, 20, 16);
			if (selectedColor || hovered) {
				Draw.rounded(g, sx - 1, sy - 1, 20, 16,
					Draw.alpha(selectedColor ? accentLight : TEXT, alpha));
			}
			g.fill(sx, sy, sx + 18, sy + 14, 0xFF000000 | GUI_COLORS[i]);
		}

		int barX = rowX();
		int barY = hueBarY();
		int barWidth = rowW();
		for (int i = 0; i < barWidth; i++) {
			int rgb = Color.HSBtoRGB(i / (float) (barWidth - 1), 0.85f, 1f);
			g.fill(barX + i, barY, barX + i + 1, barY + 8, Draw.alpha(rgb, alpha));
		}
	}

	// ---------- Eingabe ----------

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
		if (event.button() == 0 && openProgress() > 0.6f) {
			double mx = event.x();
			double my = event.y();

			Module.Category[] categories = Module.Category.values();
			for (int i = 0; i < categories.length; i++) {
				if (inside(mx, my, tabX(), tabY(i), tabW(), 20)) {
					selected = categories[i];
					return true;
				}
			}

			List<Module> modules = ModuleManager.inCategory(selected);
			for (int i = 0; i < modules.size(); i++) {
				if (inside(mx, my, rowX(), rowY(i), rowW(), 28)) {
					modules.get(i).toggle();
					ModuleManager.save();
					return true;
				}
			}

			if (selected == Module.Category.VISUALS) {
				for (int i = 0; i < GUI_COLORS.length; i++) {
					if (inside(mx, my, swatchX(i), swatchY(i), 18, 14)) {
						ModuleManager.setGuiAccentColor(GUI_COLORS[i]);
						return true;
					}
				}
				if (inside(mx, my, rowX(), hueBarY(), rowW(), 8)) {
					float hue = (float) ((mx - rowX()) / (rowW() - 1));
					ModuleManager.setGuiAccentColor(Color.HSBtoRGB(hue, 0.85f, 1f));
					return true;
				}
			}
		}
		return super.mouseClicked(event, isDoubleClick);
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
