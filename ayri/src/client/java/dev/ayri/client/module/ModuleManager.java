package dev.ayri.client.module;

import dev.ayri.client.AyriClient;
import dev.ayri.client.gui.Draw;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ModuleManager {
	private static final int DEFAULT_ACCENT = 0xFF3B8CFF;
	private static final int PANEL = 0xAA060E2A;

	private static final List<Module> MODULES = new ArrayList<>();
	private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("ayriclient.properties");

	private static KeyMapping zoomKey;
	private static int guiAccent = DEFAULT_ACCENT;

	private ModuleManager() {
	}

	public static List<Module> all() {
		return Collections.unmodifiableList(MODULES);
	}

	public static List<Module> inCategory(Module.Category category) {
		List<Module> result = new ArrayList<>();
		for (Module module : MODULES) {
			if (module.getCategory() == category) {
				result.add(module);
			}
		}
		return result;
	}

	public static int getGuiAccentColor() {
		return guiAccent;
	}

	public static void setGuiAccentColor(int rgb) {
		guiAccent = 0xFF000000 | (rgb & 0xFFFFFF);
		save();
	}

	public static boolean isEnabled(String name) {
		for (Module module : MODULES) {
			if (module.getName().equals(name)) {
				return module.isEnabled();
			}
		}
		return false;
	}

	public static void init(KeyMapping zoom) {
		zoomKey = zoom;

		// ---------------- HUD ----------------
		MODULES.add(new Module("FPS", "Zeigt die Bilder pro Sekunde", Module.Category.HUD, true) {
			@Override
			public String getHudText(Minecraft mc) {
				return "FPS  " + mc.getFps();
			}
		});

		MODULES.add(new Module("Koordinaten", "Position und Blickrichtung", Module.Category.HUD, true) {
			@Override
			public String getHudText(Minecraft mc) {
				if (mc.player == null) {
					return null;
				}
				return String.format(Locale.ROOT, "XYZ  %.1f / %.1f / %.1f  %s",
					mc.player.getX(), mc.player.getY(), mc.player.getZ(),
					mc.player.getDirection().getName());
			}
		});

		MODULES.add(new Module("Geschwindigkeit", "Tempo in Bloecken pro Sekunde", Module.Category.HUD, false) {
			@Override
			public String getHudText(Minecraft mc) {
				if (mc.player == null) {
					return null;
				}
				Vec3 motion = mc.player.getDeltaMovement();
				double speed = Math.sqrt(motion.x * motion.x + motion.z * motion.z) * 20.0;
				return String.format(Locale.ROOT, "Speed  %.1f b/s", speed);
			}
		});

		MODULES.add(new Module("Uhrzeit", "Zeigt die echte Uhrzeit", Module.Category.HUD, false) {
			@Override
			public String getHudText(Minecraft mc) {
				return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
			}
		});

		MODULES.add(new Module("Watermark", "Ayri-Client-Logo mit 3D-Wuerfel oben in der Mitte", Module.Category.HUD, true) {
			@Override
			public void renderHud(GuiGraphics graphics, Minecraft mc) {
				String text = AyriClient.CLIENT_NAME;
				int width = mc.font.width(text) + 30;
				int x = (graphics.guiWidth() - width) / 2;
				int y = 4;
				Draw.rounded(graphics, x, y, width, 17, PANEL);
				graphics.fill(x + 2, y + 15, x + width - 2, y + 16, getGuiAccentColor());
				Draw.cube(graphics, x + 11, y + 8, 4.5, Draw.time(), getGuiAccentColor(), 1f);
				graphics.drawString(mc.font, text, x + 22, y + 5, 0xFFFFFFFF, false);
			}
		});

		// ---------------- Visuals ----------------
		MODULES.add(new Module("Keystrokes", "WASD- und Leertaste-Anzeige am linken Rand", Module.Category.VISUALS, true) {
			@Override
			public void renderHud(GuiGraphics graphics, Minecraft mc) {
				int x = 8;
				int y = graphics.guiHeight() / 2 - 30;
				key(graphics, mc, "W", mc.options.keyUp.isDown(), x + 22, y, 20, 20);
				key(graphics, mc, "A", mc.options.keyLeft.isDown(), x, y + 22, 20, 20);
				key(graphics, mc, "S", mc.options.keyDown.isDown(), x + 22, y + 22, 20, 20);
				key(graphics, mc, "D", mc.options.keyRight.isDown(), x + 44, y + 22, 20, 20);
				key(graphics, mc, "___", mc.options.keyJump.isDown(), x, y + 44, 64, 12);
			}

			private void key(GuiGraphics graphics, Minecraft mc, String label, boolean down,
				int x, int y, int w, int h) {
				Draw.rounded(graphics, x, y, w, h, down ? Draw.alpha(getGuiAccentColor(), 0.87f) : PANEL);
				if (label.equals("___")) {
					graphics.fill(x + 20, y + h / 2, x + w - 20, y + h / 2 + 1, 0xFFFFFFFF);
				} else {
					int tx = x + (w - mc.font.width(label)) / 2;
					int ty = y + (h - 8) / 2;
					graphics.drawString(mc.font, label, tx, ty, 0xFFFFFFFF, false);
				}
			}
		});

		MODULES.add(new Module("Ruestungs-HUD", "Zeigt deine Ruestung samt Haltbarkeit rechts", Module.Category.VISUALS, true) {
			private final EquipmentSlot[] slots = {
				EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
			};

			@Override
			public void renderHud(GuiGraphics graphics, Minecraft mc) {
				if (mc.player == null) {
					return;
				}
				int x = graphics.guiWidth() - 26;
				int y = graphics.guiHeight() / 2 - 40;
				Draw.rounded(graphics, x - 3, y - 3, 24, 4 * 20 + 2, PANEL);
				for (int i = 0; i < slots.length; i++) {
					ItemStack stack = mc.player.getItemBySlot(slots[i]);
					if (!stack.isEmpty()) {
						graphics.renderItem(stack, x, y + i * 20);
						graphics.renderItemDecorations(mc.font, stack, x, y + i * 20);
					}
				}
			}
		});

		MODULES.add(new Module("Zoom", "Taste halten (Standard C): weiches Heranzoomen", Module.Category.VISUALS, true) {
			private Integer savedFov = null;

			@Override
			public void onTick(Minecraft mc) {
				boolean zooming = isEnabled() && mc.player != null && mc.screen == null && zoomKey.isDown();
				if (zooming && savedFov == null) {
					savedFov = mc.options.fov().get();
				}
				if (savedFov == null) {
					return;
				}

				int current = mc.options.fov().get();
				int target = zooming ? 30 : savedFov;
				int next;
				if (current < target) {
					next = Math.min(current + 8, target);
				} else {
					next = Math.max(current - 8, target);
				}
				mc.options.fov().set(next);

				if (!zooming && next == savedFov) {
					savedFov = null;
				}
			}

			@Override
			protected void onDisable(Minecraft mc) {
				if (savedFov != null) {
					mc.options.fov().set(savedFov);
					savedFov = null;
				}
			}
		});

		// ---------------- Base Finding ----------------
		MODULES.add(new Module("Storage ESP", "Markiert Truhen, Fässer und Shulkerboxen",
			Module.Category.BASE_FINDING, false) {});

		// ---------------- Player ----------------
		MODULES.add(new Module("Auto-Sprint", "Sprintet automatisch beim Vorwaertslaufen", Module.Category.PLAYER, false) {
			@Override
			public void onTick(Minecraft mc) {
				if (isEnabled() && mc.player != null && mc.screen == null) {
					mc.options.keySprint.setDown(true);
				}
			}

			@Override
			protected void onDisable(Minecraft mc) {
				mc.options.keySprint.setDown(false);
			}
		});

		load();
	}

	public static void tick(Minecraft mc) {
		for (Module module : MODULES) {
			module.onTick(mc);
		}
	}

	public static void load() {
		if (!Files.exists(CONFIG)) {
			return;
		}
		Properties props = new Properties();
		try (InputStream in = Files.newInputStream(CONFIG)) {
			props.load(in);
		} catch (IOException e) {
			return;
		}
		String savedAccent = props.getProperty("guiAccent");
		if (savedAccent != null) {
			try {
				guiAccent = 0xFF000000 | (int) Long.parseLong(savedAccent, 16);
			} catch (NumberFormatException ignored) {
				guiAccent = DEFAULT_ACCENT;
			}
		}
		for (Module module : MODULES) {
			String value = props.getProperty(module.getName());
			if (value != null) {
				module.setEnabled(Boolean.parseBoolean(value));
			}
		}
	}

	public static void save() {
		Properties props = new Properties();
		props.setProperty("guiAccent", String.format(Locale.ROOT, "%06X", guiAccent & 0xFFFFFF));
		for (Module module : MODULES) {
			props.setProperty(module.getName(), Boolean.toString(module.isEnabled()));
		}
		try (OutputStream out = Files.newOutputStream(CONFIG)) {
			props.store(out, "Ayri Client");
		} catch (IOException ignored) {
		}
	}
}
