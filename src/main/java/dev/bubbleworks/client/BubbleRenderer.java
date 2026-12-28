package dev.bubbleworks.client;

import org.joml.Quaternionf;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import dev.bubbleworks.BubbleEntity;
import dev.bubbleworks.Bubbleworks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class BubbleRenderer extends EntityRenderer<BubbleEntity> {

	private static final ResourceLocation TEXTURE = Bubbleworks.asResource("textures/entity/bubble.png");

	/**
	 * Registered as a fixed buffer, so that all films are drawn after items and mobs. The film writes depth,
	 * which would hide the contents of the bubble if it came first.
	 */
	static final RenderType FILM = RenderType.entityTranslucent(TEXTURE);

	private final ItemRenderer itemRenderer;

	public BubbleRenderer(EntityRendererProvider.Context context) {
		super(context);
		itemRenderer = context.getItemRenderer();
	}

	@Override
	public void render(BubbleEntity bubble, float yaw, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light) {
		float size = bubble.getBbWidth();
		// Bubbles made at the same time should not wobble in sync
		float time = bubble.tickCount + partialTicks + bubble.getId() * 7;

		ms.pushPose();
		ms.translate(0, size / 2, 0);
		renderItem(bubble, time, ms, buffer, light);
		renderBubble(bubble, size, time, partialTicks, ms, buffer, light);
		ms.popPose();

		super.render(bubble, yaw, partialTicks, ms, buffer, light);
	}

	private void renderItem(BubbleEntity bubble, float time, PoseStack ms, MultiBufferSource buffer, int light) {
		ItemStack stack = bubble.getItem();
		if (stack.isEmpty())
			return;
		ms.pushPose();
		ms.mulPose(Axis.YP.rotationDegrees(time * 2));
		ms.scale(0.4f, 0.4f, 0.4f);
		itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ms, buffer,
			bubble.level(), bubble.getId());
		ms.popPose();
	}

	/** Draws a camera-facing film, pulled towards the viewer so that it covers what is inside. */
	private void renderBubble(BubbleEntity bubble, float size, float time, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light) {
		Quaternionf camera = entityRenderDispatcher.cameraOrientation();
		Vec3 toCamera = entityRenderDispatcher.camera.getPosition()
			.subtract(bubble.getPosition(partialTicks)
				.add(0, size / 2, 0));
		double distance = toCamera.length();
		double pull = Math.min(size / 2, distance / 2);

		ms.pushPose();
		if (distance > 1.0E-3) {
			Vec3 offset = toCamera.scale(pull / distance);
			ms.translate(offset.x, offset.y, offset.z);
			// Undo the growth caused by moving closer
			float shrink = (float) ((distance - pull) / distance);
			ms.scale(shrink, shrink, shrink);
		}
		ms.mulPose(camera);

		float wobble = Mth.sin(time * 0.15f) * 0.03f;
		float halfWidth = size / 2 * (1 + wobble);
		float halfHeight = size / 2 * (1 - wobble);

		PoseStack.Pose pose = ms.last();
		VertexConsumer film = buffer.getBuffer(FILM);
		vertex(film, pose, -halfWidth, -halfHeight, 0, 1, light);
		vertex(film, pose, halfWidth, -halfHeight, 1, 1, light);
		vertex(film, pose, halfWidth, halfHeight, 1, 0, light);
		vertex(film, pose, -halfWidth, halfHeight, 0, 0, light);
		ms.popPose();
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v,
		int light) {
		buffer.addVertex(pose, x, y, 0)
			.setColor(255, 255, 255, 255)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(light)
			.setNormal(pose, 0, 1, 0);
	}

	@Override
	public ResourceLocation getTextureLocation(BubbleEntity bubble) {
		return TEXTURE;
	}
}
