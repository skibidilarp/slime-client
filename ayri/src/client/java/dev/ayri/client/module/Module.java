package dev.ayri.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public abstract class Module {
	public enum Category {
		HUD("HUD"),
		VISUALS("Visuals"),
		BASE_FINDING("Base Finding"),
		PLAYER("Player");

		private final String label;

		Category(String label) {
			this.label = label;
		}

		public String getLabel() {
			return label;
		}
	}

	private final String name;
	private final String description;
	private final Category category;
	private boolean enabled;

	protected Module(String name, String description, Category category, boolean enabledByDefault) {
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = enabledByDefault;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public Category getCategory() {
		return category;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled == enabled) {
			return;
		}
		this.enabled = enabled;
		Minecraft mc = Minecraft.getInstance();
		if (enabled) {
			onEnable(mc);
		} else {
			onDisable(mc);
		}
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	/** Wird jeden Client-Tick aufgerufen (auch wenn das Modul aus ist). */
	public void onTick(Minecraft mc) {
	}

	protected void onEnable(Minecraft mc) {
	}

	protected void onDisable(Minecraft mc) {
	}

	/** Text fuer die HUD-Liste oben links, oder null wenn nichts angezeigt werden soll. */
	public String getHudText(Minecraft mc) {
		return null;
	}

	/** Eigenes HUD-Element zeichnen (wird nur aufgerufen, wenn das Modul an ist). */
	public void renderHud(GuiGraphics graphics, Minecraft mc) {
	}
}
