package dev.bubbleworks.client;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import dev.bubbleworks.BubbleEntity;
import dev.bubbleworks.Bubbleworks;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class BubbleRenderer extends EntityRenderer<BubbleEntity> {

	private static final ResourceLocation TEXTURE = Bubbleworks.asResource("textures/entity/bubble.png");

	private static final RenderType FILM = RenderType.entityTranslucent(TEXTURE);

	private final ItemRenderer itemRenderer;

	public BubbleRenderer(EntityRendererProvider.Context context) {
		super(context);
		itemRenderer = context.getItemRenderer();
	}

	/**
	 * Gives the film a fixed buffer of its own, so that all films are drawn after items and mobs. The film writes
	 * depth, which would hide the contents of the bubble if it came first.
	 */
	static void drawFilmLast() {
		Minecraft.getInstance()
			.renderBuffers()
			.bufferSource().fixedBuffers.put(FILM, new BufferBuilder(FILM.bufferSize()));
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
		ms.pushPose();
		if (bubble.level() instanceof PonderLevel)
			facePonderScreen(size, ms);
		else
			faceCamera(bubble, size, partialTicks, ms);

		float wobble = Mth.sin(time * 0.15f) * 0.03f;
		float halfWidth = size / 2 * (1 + wobble);
		float halfHeight = size / 2 * (1 - wobble);

		// The left half of the texture is ordinary soap, and the right half a film without a color, for dyes
		DyeColor dye = bubble.getColor();
		float left = dye == null ? 0 : .5f;
		int color = dye == null ? -1 : toInt(dye.getTextureDiffuseColors());

		PoseStack.Pose pose = ms.last();
		// Ponder has its own set of buffers, where the late one takes over the role of our fixed buffer
		VertexConsumer film =
			buffer instanceof SuperRenderTypeBuffer ponder ? ponder.getLateBuffer(FILM) : buffer.getBuffer(FILM);
		vertex(film, pose, -halfWidth, -halfHeight, left, 1, color, light);
		vertex(film, pose, halfWidth, -halfHeight, left + .5f, 1, color, light);
		vertex(film, pose, halfWidth, halfHeight, left + .5f, 0, color, light);
		vertex(film, pose, -halfWidth, halfHeight, left, 0, color, light);
		ms.popPose();
	}

	private void faceCamera(BubbleEntity bubble, float size, float partialTicks, PoseStack ms) {
		Vec3 toCamera = entityRenderDispatcher.camera.getPosition()
			.subtract(bubble.getPosition(partialTicks)
				.add(0, size / 2, 0));
		double distance = toCamera.length();
		if (distance > 1.0E-3) {
			double pull = Math.min(size / 2, distance / 2);
			Vec3 offset = toCamera.scale(pull / distance);
			ms.translate(offset.x, offset.y, offset.z);
			// Undo the growth caused by moving closer
			float shrink = (float) ((distance - pull) / distance);
			ms.scale(shrink, shrink, shrink);
		}
		ms.mulPose(entityRenderDispatcher.cameraOrientation());
	}

	/** Ponder turns the whole scene instead of using a camera, so the turn has to be taken from the pose. */
	private static void facePonderScreen(float size, PoseStack ms) {
		Matrix3f toScene = new Matrix3f(ms.last()
			.pose()).invert();
		// Screen space has Y pointing down and Z pointing at the viewer
		Vector3f right = toScene.transform(new Vector3f(1, 0, 0))
			.normalize();
		Vector3f up = toScene.transform(new Vector3f(0, -1, 0))
			.normalize();
		Vector3f viewer = toScene.transform(new Vector3f(0, 0, 1))
			.normalize();
		ms.translate(viewer.x * size / 2, viewer.y * size / 2, viewer.z * size / 2);
		ms.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(right, up, viewer)));
	}

	private static int toInt(float[] color) {
		return FastColor.ARGB32.color(255, (int) (color[0] * 255), (int) (color[1] * 255), (int) (color[2] * 255));
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v,
		int color, int light) {
		buffer.vertex(pose.pose(), x, y, 0)
			.color(color)
			.uv(u, v)
			.overlayCoords(OverlayTexture.NO_OVERLAY)
			.uv2(light)
			.normal(pose.normal(), 0, 1, 0)
			.endVertex();
	}

	@Override
	public ResourceLocation getTextureLocation(BubbleEntity bubble) {
		return TEXTURE;
	}
}
