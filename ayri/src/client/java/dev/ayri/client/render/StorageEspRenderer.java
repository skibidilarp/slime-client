package dev.ayri.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ayri.client.module.ModuleManager;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class StorageEspRenderer {
	private static final int HORIZONTAL_RADIUS = 16;
	private static final int VERTICAL_RADIUS = 8;
	private static final int SCAN_INTERVAL = 10;
	private static final List<BlockPos> STORAGE_BLOCKS = new ArrayList<>();

	private static Level scannedLevel;
	private static int ticksUntilScan;

	private StorageEspRenderer() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(StorageEspRenderer::tick);
		WorldRenderEvents.AFTER_ENTITIES.register(StorageEspRenderer::render);
	}

	private static void tick(Minecraft client) {
		if (client.player == null || client.level == null || !ModuleManager.isEnabled("Storage ESP")) {
			STORAGE_BLOCKS.clear();
			scannedLevel = null;
			ticksUntilScan = 0;
			return;
		}

		if (client.level != scannedLevel || ticksUntilScan-- <= 0) {
			scannedLevel = client.level;
			ticksUntilScan = SCAN_INTERVAL;
			scan(client.level, client.player.blockPosition());
		}
	}

	private static void scan(Level level, BlockPos center) {
		STORAGE_BLOCKS.clear();
		for (int x = center.getX() - HORIZONTAL_RADIUS; x <= center.getX() + HORIZONTAL_RADIUS; x++) {
			for (int y = center.getY() - VERTICAL_RADIUS; y <= center.getY() + VERTICAL_RADIUS; y++) {
				for (int z = center.getZ() - HORIZONTAL_RADIUS; z <= center.getZ() + HORIZONTAL_RADIUS; z++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (isStorage(level.getBlockState(pos).getBlock())) {
						STORAGE_BLOCKS.add(pos);
					}
				}
			}
		}
	}

	private static void render(WorldRenderContext context) {
		if (!ModuleManager.isEnabled("Storage ESP") || STORAGE_BLOCKS.isEmpty()) {
			return;
		}

		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return;
		}
		PoseStack matrices = context.matrices();
		MultiBufferSource consumers = context.consumers();
		if (matrices == null || consumers == null) {
			return;
		}

		Vec3 camera = context.gameRenderer().getMainCamera().position();
		matrices.pushPose();
		matrices.translate(-camera.x, -camera.y, -camera.z);
		Matrix4f matrix = matrices.last().pose();
		VertexConsumer lines = consumers.getBuffer(RenderTypes.lines());
		int color = ModuleManager.getGuiAccentColor();
		float red = ((color >> 16) & 0xFF) / 255.0f;
		float green = ((color >> 8) & 0xFF) / 255.0f;
		float blue = (color & 0xFF) / 255.0f;

		for (BlockPos pos : STORAGE_BLOCKS) {
			if (isStorage(client.level.getBlockState(pos).getBlock())) {
				drawBox(lines, matrix, pos, red, green, blue);
			}
		}
		matrices.popPose();
	}

	private static void drawBox(VertexConsumer lines, Matrix4f matrix, BlockPos pos,
		float red, float green, float blue) {
		float x1 = pos.getX();
		float y1 = pos.getY();
		float z1 = pos.getZ();
		float x2 = x1 + 1.0f;
		float y2 = y1 + 1.0f;
		float z2 = z1 + 1.0f;

		edge(lines, matrix, x1, y1, z1, x2, y1, z1, red, green, blue);
		edge(lines, matrix, x2, y1, z1, x2, y1, z2, red, green, blue);
		edge(lines, matrix, x2, y1, z2, x1, y1, z2, red, green, blue);
		edge(lines, matrix, x1, y1, z2, x1, y1, z1, red, green, blue);
		edge(lines, matrix, x1, y2, z1, x2, y2, z1, red, green, blue);
		edge(lines, matrix, x2, y2, z1, x2, y2, z2, red, green, blue);
		edge(lines, matrix, x2, y2, z2, x1, y2, z2, red, green, blue);
		edge(lines, matrix, x1, y2, z2, x1, y2, z1, red, green, blue);
		edge(lines, matrix, x1, y1, z1, x1, y2, z1, red, green, blue);
		edge(lines, matrix, x2, y1, z1, x2, y2, z1, red, green, blue);
		edge(lines, matrix, x2, y1, z2, x2, y2, z2, red, green, blue);
		edge(lines, matrix, x1, y1, z2, x1, y2, z2, red, green, blue);
	}

	private static void edge(VertexConsumer lines, Matrix4f matrix,
		float x1, float y1, float z1, float x2, float y2, float z2,
		float red, float green, float blue) {
		lines.addVertex(matrix, x1, y1, z1).setColor(red, green, blue, 1.0f)
			.setNormal(0.0f, 1.0f, 0.0f).setLineWidth(1.0f);
		lines.addVertex(matrix, x2, y2, z2).setColor(red, green, blue, 1.0f)
			.setNormal(0.0f, 1.0f, 0.0f).setLineWidth(1.0f);
	}

	private static boolean isStorage(Block block) {
		return block == Blocks.CHEST
			|| block == Blocks.TRAPPED_CHEST
			|| block == Blocks.ENDER_CHEST
			|| block == Blocks.BARREL
			|| block == Blocks.HOPPER
			|| block == Blocks.DISPENSER
			|| block == Blocks.DROPPER
			|| block instanceof ShulkerBoxBlock;
	}
}
