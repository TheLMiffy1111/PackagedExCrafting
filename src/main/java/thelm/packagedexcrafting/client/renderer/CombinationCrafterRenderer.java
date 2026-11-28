package thelm.packagedexcrafting.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import thelm.packagedauto.client.RenderTimer;
import thelm.packagedexcrafting.block.entity.CombinationCrafterBlockEntity;

public class CombinationCrafterRenderer implements BlockEntityRenderer<CombinationCrafterBlockEntity, CombinationCrafterRenderer.State> {

	private final ItemModelResolver itemModelResolver;

	public CombinationCrafterRenderer(BlockEntityRendererProvider.Context context) {
		itemModelResolver = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CombinationCrafterBlockEntity blockEntity, State state, float partialTick, Vec3 cameraPosition, CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
		state.stack = blockEntity.getItemHandler().getStack(blockEntity.isWorking ? 0 : 1);
		state.partialTick = partialTick;
		int seed = HashCommon.long2int(state.blockPos.asLong());
		itemModelResolver.updateForTopItem(state.itemRenderState, state.stack, ItemDisplayContext.FIXED, blockEntity.getLevel(), null, seed);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if(!state.stack.isEmpty()) {
			poseStack.pushPose();
			poseStack.translate(0.5, 1.2, 0.5);
			float scale = state.stack.getItem() instanceof BlockItem ? 0.9F : 0.65F;
			poseStack.scale(scale, scale, scale);
			double tick = (RenderTimer.INSTANCE.getTicks()+state.partialTick)/16D;
			poseStack.translate(0, Math.sin(tick % (Math.PI*2))*0.065, 0);
			poseStack.mulPose(Axis.YP.rotationDegrees((float)(tick*40 % 360)));
			state.itemRenderState.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
		}
	}

	public static class State extends BlockEntityRenderState {
		public ItemStack stack = ItemStack.EMPTY;
		public float partialTick;
		public ItemStackRenderState itemRenderState = new ItemStackRenderState();
	}
}
