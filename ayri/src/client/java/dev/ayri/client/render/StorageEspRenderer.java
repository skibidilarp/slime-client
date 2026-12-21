package dev.ayri.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import dev.ayri.client.module.ModuleManager;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class StorageEspRenderer {
	private static final int DEFAULT_RANGE = 128;
	private static final int MIN_RANGE = 16;
	private static final int MAX_RANGE = 2000;
	public static final int RANGE_STEP = 50;
	private static final int CHUNKS_PER_TICK = 256;
	private static final int RECHECK_DELAY = 80;
	private static final Path SETTINGS = FabricLoader.getInstance().getConfigDir()
		.resolve("ayriclient-storageesp.properties");
	private static final List<BlockPos> STORAGE_BLOCKS = new ArrayList<>();
	private static final List<ChunkCoordinate> SCAN_QUEUE = new ArrayList<>();
	private static final RenderType LINES_NO_DEPTH = createLinesNoDepth();

	private static Level scannedLevel;
	private static Vec3 scanOrigin;
	private static int scannedRange = DEFAULT_RANGE;
	private static int scanIndex;
	private static int ticksUntilRefresh;
	private static int rangeBlocks = DEFAULT_RANGE;
	private static boolean tracers = true;
	private static boolean throughWalls = true;
	private static RenderStyle renderStyle = RenderStyle.OUTLINE;

	public enum RenderStyle {
		OUTLINE,
		BOX
	}

	private record ChunkCoordinate(int x, int z) {
	}

	private StorageEspRenderer() {
	}

	public static void register() {
		loadSettings();
		ClientTickEvents.END_CLIENT_TICK.register(StorageEspRenderer::tick);
		WorldRenderEvents.AFTER_ENTITIES.register(StorageEspRenderer::render);
	}

	public static int getRangeBlocks() {
		return rangeBlocks;
	}

	public static void adjustRange(int amount) {
		int updated = Math.max(MIN_RANGE, Math.min(MAX_RANGE, rangeBlocks + amount));
		if (updated != rangeBlocks) {
			rangeBlocks = updated;
			invalidateScan();
			saveSettings();
		}
	}

	public static boolean hasTracers() {
		return tracers;
	}

	public static void toggleTracers() {
		tracers = !tracers;
		saveSettings();
	}

	public static boolean rendersThroughWalls() {
		return throughWalls;
	}

	public static void toggleThroughWalls() {
		throughWalls = !throughWalls;
		saveSettings();
	}

	public static RenderStyle getRenderStyle() {
		return renderStyle;
	}

	public static void cycleRenderStyle() {
		renderStyle = renderStyle == RenderStyle.OUTLINE ? RenderStyle.BOX : RenderStyle.OUTLINE;
		saveSettings();
	}

	private static void loadSettings() {
		if (!Files.exists(SETTINGS)) {
			return;
		}
		Properties properties = new Properties();
		try (InputStream input = Files.newInputStream(SETTINGS)) {
			properties.load(input);
		} catch (IOException e) {
			System.getLogger(StorageEspRenderer.class.getName()).log(System.Logger.Level.WARNING,
				"Could not read Storage ESP settings", e);
			return;
		}

		try {
			rangeBlocks = Math.max(MIN_RANGE, Math.min(MAX_RANGE,
				Integer.parseInt(properties.getProperty("range", Integer.toString(DEFAULT_RANGE)))));
			tracers = Boolean.parseBoolean(properties.getProperty("tracers", "true"));
			throughWalls = Boolean.parseBoolean(properties.getProperty("throughWalls", "true"));
			renderStyle = RenderStyle.valueOf(properties.getProperty("style", RenderStyle.OUTLINE.name()));
		} catch (IllegalArgumentException e) {
			rangeBlocks = DEFAULT_RANGE;
			tracers = true;
			throughWalls = true;
			renderStyle = RenderStyle.OUTLINE;
			System.getLogger(StorageEspRenderer.class.getName()).log(System.Logger.Level.WARNING,
				"Invalid Storage ESP settings; defaults will be used", e);
		}
	}

	private static void saveSettings() {
		Properties properties = new Properties();
		properties.setProperty("range", Integer.toString(rangeBlocks));
		properties.setProperty("tracers", Boolean.toString(tracers));
		properties.setProperty("throughWalls", Boolean.toString(throughWalls));
		properties.setProperty("style", renderStyle.name());
		try {
			Files.createDirectories(SETTINGS.getParent());
			try (OutputStream output = Files.newOutputStream(SETTINGS)) {
				properties.store(output, "Ayri Client Storage ESP");
			}
		} catch (IOException e) {
			System.getLogger(StorageEspRenderer.class.getName()).log(System.Logger.Level.WARNING,
				"Could not save Storage ESP settings", e);
		}
	}

	private static RenderType createLinesNoDepth() {
		RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("ayriclient", "pipeline/storage_esp_lines"))
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.build();
		RenderPipelines.register(pipeline);
		RenderSetup setup = RenderSetup.builder(pipeline)
			.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
			.setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
			.sortOnUpload()
			.createRenderSetup();
		return RenderType.create("ayriclient:storage_esp_lines", setup);
	}

	private static void tick(Minecraft client) {
		if (client.player == null || client.level == null || !ModuleManager.isEnabled("Storage ESP")) {
			STORAGE_BLOCKS.clear();
			SCAN_QUEUE.clear();
			scannedLevel = null;
			scanOrigin = null;
			scanIndex = 0;
			ticksUntilRefresh = 0;
			return;
		}

		Vec3 playerPosition = client.player.position();
		double recenterDistance = Math.max(16.0, rangeBlocks / 4.0);
		boolean moved = scanOrigin == null || scanOrigin.distanceToSqr(playerPosition) > recenterDistance * recenterDistance;
		if (client.level != scannedLevel || moved || scannedRange != rangeBlocks) {
			startScan(client.level, playerPosition);
		} else if (scanIndex < SCAN_QUEUE.size()) {
			processScanBatch(client.level);
		} else if (ticksUntilRefresh-- <= 0) {
			startScan(client.level, playerPosition);
		}
	}

	private static void invalidateScan() {
		scannedLevel = null;
		scanOrigin = null;
		SCAN_QUEUE.clear();
		scanIndex = 0;
	}

	private static void startScan(Level level, Vec3 origin) {
		STORAGE_BLOCKS.clear();
		SCAN_QUEUE.clear();
		scannedLevel = level;
		scanOrigin = origin;
		scannedRange = rangeBlocks;
		scanIndex = 0;
		ticksUntilRefresh = RECHECK_DELAY;

		int centerChunkX = ((int) Math.floor(origin.x)) >> 4;
		int centerChunkZ = ((int) Math.floor(origin.z)) >> 4;
		int chunkRadius = (rangeBlocks + 15) / 16;
		double rangeSquared = (double) rangeBlocks * rangeBlocks;
		for (int ring = 0; ring <= chunkRadius; ring++) {
			for (int dx = -ring; dx <= ring; dx++) {
				for (int dz = -ring; dz <= ring; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
						continue;
					}
					int chunkX = centerChunkX + dx;
					int chunkZ = centerChunkZ + dz;
					int minBlockX = chunkX << 4;
					int minBlockZ = chunkZ << 4;
					double nearestX = Math.max(minBlockX, Math.min(origin.x, minBlockX + 15));
					double nearestZ = Math.max(minBlockZ, Math.min(origin.z, minBlockZ + 15));
					double deltaX = nearestX - origin.x;
					double deltaZ = nearestZ - origin.z;
					if (deltaX * deltaX + deltaZ * deltaZ <= rangeSquared) {
						SCAN_QUEUE.add(new ChunkCoordinate(chunkX, chunkZ));
					}
				}
			}
		}
	}

	private static void processScanBatch(Level level) {
		int end = Math.min(scanIndex + CHUNKS_PER_TICK, SCAN_QUEUE.size());
		double rangeSquared = (double) rangeBlocks * rangeBlocks;
		while (scanIndex < end) {
			ChunkCoordinate coordinate = SCAN_QUEUE.get(scanIndex++);
			ChunkAccess candidate = level.getChunkSource().getChunk(
				coordinate.x(), coordinate.z(), ChunkStatus.FULL, false);
			if (!(candidate instanceof LevelChunk chunk)) {
				continue;
			}
			for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
				if (!isStorage(blockEntity.getBlockState().getBlock())) {
					continue;
				}
				BlockPos pos = blockEntity.getBlockPos();
				double dx = pos.getX() + 0.5 - scanOrigin.x;
				double dy = pos.getY() + 0.5 - scanOrigin.y;
				double dz = pos.getZ() + 0.5 - scanOrigin.z;
				if (dx * dx + dy * dy + dz * dz <= rangeSquared) {
					STORAGE_BLOCKS.add(pos.immutable());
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
		RenderType lineType = throughWalls ? LINES_NO_DEPTH : RenderTypes.lines();
		VertexConsumer lines = consumers.getBuffer(lineType);
		int color = ModuleManager.getGuiAccentColor();
		float red = ((color >> 16) & 0xFF) / 255.0f;
		float green = ((color >> 8) & 0xFF) / 255.0f;
		float blue = (color & 0xFF) / 255.0f;
		Vec3 playerPosition = client.player.position();
		double rangeSquared = (double) rangeBlocks * rangeBlocks;

		for (BlockPos pos : STORAGE_BLOCKS) {
			double dx = pos.getX() + 0.5 - playerPosition.x;
			double dy = pos.getY() + 0.5 - playerPosition.y;
			double dz = pos.getZ() + 0.5 - playerPosition.z;
			if (dx * dx + dy * dy + dz * dz > rangeSquared
				|| !isStorage(client.level.getBlockState(pos).getBlock())) {
				continue;
			}
			if (tracers) {
				Vec3 target = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
				edge(lines, matrix, (float) camera.x, (float) camera.y, (float) camera.z,
					(float) target.x, (float) target.y, (float) target.z,
					red, green, blue, 0.82f, 2.0f);
			}
			drawStorageOutline(lines, matrix, pos, red, green, blue);
		}
		matrices.popPose();
	}

	private static void drawStorageOutline(VertexConsumer lines, Matrix4f matrix, BlockPos pos,
		float red, float green, float blue) {
		float x1 = pos.getX();
		float y1 = pos.getY();
		float z1 = pos.getZ();
		float x2 = x1 + 1.0f;
		float y2 = y1 + 1.0f;
		float z2 = z1 + 1.0f;

		drawWire(lines, matrix, x1, y1, z1, x2, y2, z2, red, green, blue, 0.95f, 4.0f);
		float brightRed = Math.min(1.0f, red * 1.12f + 0.12f);
		float brightGreen = Math.min(1.0f, green * 1.12f + 0.12f);
		float brightBlue = Math.min(1.0f, blue * 1.12f + 0.12f);
		if (renderStyle == RenderStyle.BOX) {
			drawWire(lines, matrix, x1, y1, z1, x2, y2, z2,
				brightRed, brightGreen, brightBlue, 1.0f, 2.0f);
		} else {
			drawCorners(lines, matrix, x1, y1, z1, x2, y2, z2,
				brightRed, brightGreen, brightBlue);
		}
	}

	private static void drawWire(VertexConsumer lines, Matrix4f matrix,
		float x1, float y1, float z1, float x2, float y2, float z2,
		float red, float green, float blue, float alpha, float width) {
		edge(lines, matrix, x1, y1, z1, x2, y1, z1, red, green, blue, alpha, width);
		edge(lines, matrix, x2, y1, z1, x2, y1, z2, red, green, blue, alpha, width);
		edge(lines, matrix, x2, y1, z2, x1, y1, z2, red, green, blue, alpha, width);
		edge(lines, matrix, x1, y1, z2, x1, y1, z1, red, green, blue, alpha, width);
		edge(lines, matrix, x1, y2, z1, x2, y2, z1, red, green, blue, alpha, width);
		edge(lines, matrix, x2, y2, z1, x2, y2, z2, red, green, blue, alpha, width);
		edge(lines, matrix, x2, y2, z2, x1, y2, z2, red, green, blue, alpha, width);
		edge(lines, matrix, x1, y2, z2, x1, y2, z1, red, green, blue, alpha, width);
		edge(lines, matrix, x1, y1, z1, x1, y2, z1, red, green, blue, alpha, width);
		edge(lines, matrix, x2, y1, z1, x2, y2, z1, red, green, blue, alpha, width);
		edge(lines, matrix, x2, y1, z2, x2, y2, z2, red, green, blue, alpha, width);
		edge(lines, matrix, x1, y1, z2, x1, y2, z2, red, green, blue, alpha, width);
	}

	private static void drawCorners(VertexConsumer lines, Matrix4f matrix,
		float x1, float y1, float z1, float x2, float y2, float z2,
		float red, float green, float blue) {
		float length = 0.28f;
		for (int ix = 0; ix <= 1; ix++) {
			float x = ix == 0 ? x1 : x2;
			float dx = ix == 0 ? length : -length;
			for (int iy = 0; iy <= 1; iy++) {
				float y = iy == 0 ? y1 : y2;
				float dy = iy == 0 ? length : -length;
				for (int iz = 0; iz <= 1; iz++) {
					float z = iz == 0 ? z1 : z2;
					float dz = iz == 0 ? length : -length;
					edge(lines, matrix, x, y, z, x + dx, y, z, red, green, blue, 1.0f, 2.0f);
					edge(lines, matrix, x, y, z, x, y + dy, z, red, green, blue, 1.0f, 2.0f);
					edge(lines, matrix, x, y, z, x, y, z + dz, red, green, blue, 1.0f, 2.0f);
				}
			}
		}
	}

	private static void edge(VertexConsumer lines, Matrix4f matrix,
		float x1, float y1, float z1, float x2, float y2, float z2,
		float red, float green, float blue, float alpha, float width) {
		lines.addVertex(matrix, x1, y1, z1).setColor(red, green, blue, alpha)
			.setNormal(0.0f, 1.0f, 0.0f).setLineWidth(width);
		lines.addVertex(matrix, x2, y2, z2).setColor(red, green, blue, alpha)
			.setNormal(0.0f, 1.0f, 0.0f).setLineWidth(width);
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
