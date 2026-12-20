package dev.ayri.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ayri.client.gui.ClickGuiScreen;
import dev.ayri.client.gui.HudRenderer;
import dev.ayri.client.module.ModuleManager;
import dev.ayri.client.render.StorageEspRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class AyriClient implements ClientModInitializer {
	public static final String MOD_ID = "ayriclient";
	public static final String CLIENT_NAME = "Ayri Client";
	public static final String GUI_TITLE = CLIENT_NAME;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath(MOD_ID, "main"));

		KeyMapping openGui = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.ayriclient.open_gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		KeyMapping zoom = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.ayriclient.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

		ModuleManager.init(zoom);
		StorageEspRenderer.register();

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			ModuleManager.tick(mc);
			while (openGui.consumeClick()) {
				if (mc.screen == null) {
					mc.setScreen(new ClickGuiScreen());
				}
			}
		});

		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
			Identifier.fromNamespaceAndPath(MOD_ID, "hud"), HudRenderer::render);
	}
}
