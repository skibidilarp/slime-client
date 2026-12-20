package dev.ayri.client.gui;

import net.minecraft.client.gui.GuiGraphics;

/** Kleine Zeichen-Helfer (nur fill-Aufrufe, daher versionsstabil). */
public final class Draw {
	private static final long START = System.nanoTime();

	private static final double[][] CUBE_VERTS = {
		{-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1},
		{-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}
	};
	private static final int[][] CUBE_EDGES = {
		{0, 1}, {1, 2}, {2, 3}, {3, 0},
		{4, 5}, {5, 6}, {6, 7}, {7, 4},
		{0, 4}, {1, 5}, {2, 6}, {3, 7}
	};

	private Draw() {
	}

	/** Sekunden seit Spielstart des Clients. */
	public static double time() {
		return (System.nanoTime() - START) / 1.0e9;
	}

	/** Multipliziert die Transparenz einer ARGB-Farbe mit a (0..1). */
	public static int alpha(int color, float a) {
		float clamped = Math.max(0f, Math.min(1f, a));
		int al = (int) (((color >>> 24) & 0xFF) * clamped);
		return (al << 24) | (color & 0xFFFFFF);
	}

	public static int lerp(int c1, int c2, float t) {
		float f = Math.max(0f, Math.min(1f, t));
		int a = (int) (((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * f);
		int r = (int) (((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * f);
		int g = (int) (((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * f);
		int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * f);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	/** Rechteck mit abgeschnittenen Ecken (wirkt abgerundet), ohne Ueberlappung. */
	public static void rounded(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x + 1, y, x + w - 1, y + h, color);
		g.fill(x, y + 1, x + 1, y + h - 1, color);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	public static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
		int dx = Math.abs(x1 - x0);
		int sx = x0 < x1 ? 1 : -1;
		int dy = -Math.abs(y1 - y0);
		int sy = y0 < y1 ? 1 : -1;
		int err = dx + dy;
		for (int i = 0; i < 400; i++) {
			g.fill(x0, y0, x0 + 1, y0 + 1, color);
			if (x0 == x1 && y0 == y1) {
				break;
			}
			int e2 = 2 * err;
			if (e2 >= dy) {
				err += dy;
				x0 += sx;
			}
			if (e2 <= dx) {
				err += dx;
				y0 += sy;
			}
		}
	}

	/** Rotierender 3D-Drahtgitter-Wuerfel mit Perspektive und Tiefenschattierung. */
	public static void cube(GuiGraphics g, int cx, int cy, double size, double t, int color, float a) {
		double ay = t * 0.9;
		double ax = t * 0.6 + 0.5;
		double cosY = Math.cos(ay);
		double sinY = Math.sin(ay);
		double cosX = Math.cos(ax);
		double sinX = Math.sin(ax);

		int[] px = new int[8];
		int[] py = new int[8];
		double[] pz = new double[8];

		for (int i = 0; i < 8; i++) {
			double x = CUBE_VERTS[i][0];
			double y = CUBE_VERTS[i][1];
			double z = CUBE_VERTS[i][2];

			double x1 = x * cosY + z * sinY;
			double z1 = -x * sinY + z * cosY;
			double y2 = y * cosX - z1 * sinX;
			double z2 = y * sinX + z1 * cosX;

			double perspective = 4.0 / (4.0 - z2);
			px[i] = cx + (int) Math.round(x1 * size * perspective);
			py[i] = cy + (int) Math.round(y2 * size * perspective);
			pz[i] = z2;
		}

		for (int[] edge : CUBE_EDGES) {
			double depth = (pz[edge[0]] + pz[edge[1]]) / 2.0;
			float shade = (float) ((depth + 1.8) / 3.6);
			float factor = 0.3f + 0.7f * Math.max(0f, Math.min(1f, shade));
			line(g, px[edge[0]], py[edge[0]], px[edge[1]], py[edge[1]], alpha(color, a * factor));
		}
		for (int i = 0; i < 8; i++) {
			float shade = (float) ((pz[i] + 1.8) / 3.6);
			float factor = 0.4f + 0.6f * Math.max(0f, Math.min(1f, shade));
			g.fill(px[i] - 1, py[i] - 1, px[i] + 1, py[i] + 1, alpha(0xFFFFFFFF, a * factor));
		}
	}
}
