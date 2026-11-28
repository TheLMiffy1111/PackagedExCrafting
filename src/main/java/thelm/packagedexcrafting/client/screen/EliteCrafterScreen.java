package thelm.packagedexcrafting.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import thelm.packagedauto.client.screen.BaseScreen;
import thelm.packagedexcrafting.menu.EliteCrafterMenu;

public class EliteCrafterScreen extends BaseScreen<EliteCrafterMenu> {

	public static final Identifier BACKGROUND = Identifier.parse("packagedexcrafting:textures/gui/elite_crafter.png");

	public EliteCrafterScreen(EliteCrafterMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 234, 238);
	}

	@Override
	protected Identifier getBackgroundTexture() {
		return BACKGROUND;
	}

	@Override
	protected void extractBackgroundAdditional(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos+174, topPos+71, 234, 0, menu.blockEntity.getScaledProgress(22), 16, 256, 256);
		int scaledEnergy = menu.blockEntity.getScaledEnergy(40);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos+10, topPos+46+40-scaledEnergy, 234, 16+40-scaledEnergy, 12, scaledEnergy, 256, 256);
	}

	@Override
	protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		super.extractTooltip(graphics, mouseX, mouseY);
		if(mouseX-leftPos >= 10 && mouseY-topPos >= 46 && mouseX-leftPos <= 21 && mouseY-topPos <= 85) {
			graphics.setTooltipForNextFrame(font, Component.literal(menu.blockEntity.getEnergyStorage().getAmountAsInt()+" / "+menu.blockEntity.getEnergyStorage().getCapacityAsInt()+" FE"), mouseX, mouseY);
		}
	}
}
