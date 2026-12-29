package net.vibecodes.additionalinventory.mixin;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends HandledScreen<PlayerScreenHandler> {
    @Unique
    private static final Identifier ADDITIONAL_INVENTORY_TEXTURE =
            Identifier.ofVanilla("textures/gui/container/inventory.png");
    @Unique
    private static final int ADDITIONAL_INVENTORY_VANILLA_HEIGHT = 166;
    @Unique
    private static final int ADDITIONAL_INVENTORY_EXTRA_HEIGHT = 41;

    protected InventoryScreenMixin(PlayerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    protected boolean isClickOutsideBounds(double mouseX, double mouseY, int left, int top) {
        if (!((Object) this instanceof CreativeInventoryScreen)) {
            if (mouseX >= left && mouseX < left + this.backgroundWidth
                    && mouseY >= top + ADDITIONAL_INVENTORY_VANILLA_HEIGHT
                    && mouseY < top + ADDITIONAL_INVENTORY_VANILLA_HEIGHT + ADDITIONAL_INVENTORY_EXTRA_HEIGHT) {
                return false;
            }
        }
        return super.isClickOutsideBounds(mouseX, mouseY, left, top);
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void additionalInventory$drawExtendedBackground(DrawContext context, float deltaTicks, int mouseX, int mouseY, CallbackInfo ci) {
        if ((Object) this instanceof CreativeInventoryScreen) {
            return;
        }
        int baseX = this.x;
        int startY = this.y + 160;

        // 4px horizontal separator bar + first row (22px tall from v=79..101 in inventory.png)
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                ADDITIONAL_INVENTORY_TEXTURE,
                baseX,
                startY,
                0.0F,
                79.0F,
                176,
                22,
                256,
                256
        );

        // Second row of 9 slots (18px tall from v=83..101 in inventory.png)
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                ADDITIONAL_INVENTORY_TEXTURE,
                baseX,
                startY + 22,
                0.0F,
                83.0F,
                176,
                18,
                256,
                256
        );

        // 7px bottom border cap (176x7 slice from u=0, v=159 in inventory.png)
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                ADDITIONAL_INVENTORY_TEXTURE,
                baseX,
                startY + 40,
                0.0F,
                159.0F,
                176,
                7,
                256,
                256
        );
    }
}
