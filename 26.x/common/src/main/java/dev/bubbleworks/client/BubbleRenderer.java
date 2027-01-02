package dev.bubbleworks.client;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import dev.bubbleworks.BubbleEntity;
import dev.bubbleworks.Bubbleworks;
import net.createmod.ponder.api.client.level.PonderLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

public class BubbleRenderer extends EntityRenderer<BubbleEntity, BubbleRenderer.State> {

	private static final RenderType FILM =
		RenderTypes.entityTranslucent(Bubbleworks.asResource("textures/entity/bubble.png"));

	/** Later than items and mobs. The film writes depth, which would hide what is inside if it came first. */
	private static final int FILM_ORDER = 1;

	private final ItemModelResolver itemModels;

	public BubbleRenderer(EntityRendererProvider.Context context) {
		super(context);
		itemModels = context.getItemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(BubbleEntity bubble, State state, float partialTicks) {
		super.extractRenderState(bubble, state, partialTicks);
		state.size = bubble.getBbWidth();
		// Bubbles made at the same time should not wobble in sync
		state.time = bubble.tickCount + partialTicks + bubble.getId() * 7;
		state.color = bubble.getColor();
		state.inPonder = bubble.level() instanceof PonderLevel;
		itemModels.updateForTopItem(state.item, bubble.getItem(), ItemDisplayContext.FIXED, bubble.level(), null,
			bubble.getId());
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		ms.pushPose();
		ms.translate(0, state.size / 2, 0);
		submitItem(state, ms, collector);
		submitFilm(state, ms, collector, camera);
		ms.popPose();
		super.submit(state, ms, collector, camera);
	}

	private static void submitItem(State state, PoseStack ms, SubmitNodeCollector collector) {
		if (state.item.isEmpty())
			return;
		ms.pushPose();
		ms.last()
			.rotate(Axis.YP.rotationDegrees(state.time * 2));
		ms.scale(0.4f, 0.4f, 0.4f);
		state.item.submit(ms, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		ms.popPose();
	}

	/** Draws a camera-facing film, pulled towards the viewer so that it covers what is inside. */
	private static void submitFilm(State state, PoseStack ms, SubmitNodeCollector collector,
		CameraRenderState camera) {
		ms.pushPose();
		if (state.inPonder)
			facePonderScreen(state.size, ms);
		else
			faceCamera(state, ms, camera);

		float wobble = Mth.sin(state.time * 0.15f) * 0.03f;
		float halfWidth = state.size / 2 * (1 + wobble);
		float halfHeight = state.size / 2 * (1 - wobble);
		int light = state.lightCoords;
		// The left half of the texture is ordinary soap, and the right half a film without a color, for dyes
		float left = state.color == null ? 0 : .5f;
		int color = state.color == null ? -1 : state.color.getTextureDiffuseColor();

		collector.order(FILM_ORDER)
			.submitCustomGeometry(ms, FILM, (pose, film) -> {
				vertex(film, pose, -halfWidth, -halfHeight, left, 1, color, light);
				vertex(film, pose, halfWidth, -halfHeight, left + .5f, 1, color, light);
				vertex(film, pose, halfWidth, halfHeight, left + .5f, 0, color, light);
				vertex(film, pose, -halfWidth, halfHeight, left, 0, color, light);
			});
		ms.popPose();
	}

	private static void faceCamera(State state, PoseStack ms, CameraRenderState camera) {
		Vec3 toCamera = camera.pos.subtract(state.x, state.y + state.size / 2, state.z);
		double distance = toCamera.length();
		if (distance > 1.0E-3) {
			double pull = Math.min(state.size / 2, distance / 2);
			Vec3 offset = toCamera.scale(pull / distance);
			ms.translate(offset.x, offset.y, offset.z);
			// Undo the growth caused by moving closer
			float shrink = (float) ((distance - pull) / distance);
			ms.scale(shrink, shrink, shrink);
		}
		ms.last()
			.rotate(camera.orientation);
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
		ms.last()
			.rotate(new Quaternionf().setFromNormalized(new Matrix3f(right, up, viewer)));
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v,
		int color, int light) {
		buffer.addVertex(pose, x, y, 0)
			.setColor(color)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(light)
			.setNormal(pose, 0, 1, 0);
	}

	public static class State extends EntityRenderState {
		private final ItemStackRenderState item = new ItemStackRenderState();
		private float size;
		private float time;
		private @Nullable DyeColor color;
		private boolean inPonder;
	}
}
