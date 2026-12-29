package net.vibecodes.additionalinventory.mixin;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client side of {@link GenericContainerScreenHandlerMixin}: chest (and
 * other generic container) screens draw a background whose height is
 * fixed at {@code 114 + rows * 18}, ending 7px below the hotbar. Grow it
 * by {@link #ADDITIONAL_INVENTORY_EXTRA_HEIGHT} and paint the same
 * extension slices from inventory.png that {@link InventoryScreenMixin}
 * uses for the player inventory screen, so the two extra slot rows added
 * by the handler mixin have a background and stay inside the screen's
 * clickable bounds ({@code HandledScreen.isClickOutsideBounds} checks
 * against {@code backgroundHeight}).
 */
@Mixin(GenericContainerScreen.class)
public abstract class GenericContainerScreenMixin extends HandledScreen<GenericContainerScreenHandler> {
    @Unique
    private static final Identifier ADDITIONAL_INVENTORY_TEXTURE =
            Identifier.ofVanilla("textures/gui/container/inventory.png");
    /**
     * 4px separator + first row + second row + 7px bottom cap minus the
     * 7px overlap with the vanilla background bottom (mirrors the
     * InventoryScreen geometry: startY = backgroundBottom - 7, rows at
     * startY + 6 and startY + 24, cap ending exactly at the new bottom).
     */
    @Unique
    private static final int ADDITIONAL_INVENTORY_EXTRA_HEIGHT = 40;

    protected GenericContainerScreenMixin(GenericContainerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    // GenericContainerScreen has exactly one constructor, so no descriptor is needed.
    @Inject(method = "<init>", at = @At("RETURN"))
    private void additionalInventory$extendBackground(GenericContainerScreenHandler handler, PlayerInventory inventory, Text title, CallbackInfo ci) {
        this.backgroundHeight += ADDITIONAL_INVENTORY_EXTRA_HEIGHT;
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void additionalInventory$drawExtendedBackground(DrawContext context, float deltaTicks, int mouseX, int mouseY, CallbackInfo ci) {
        int startY = this.y + this.backgroundHeight - ADDITIONAL_INVENTORY_EXTRA_HEIGHT - 7;

        // 4px horizontal separator bar + first row (22px tall from v=79..101 in inventory.png)
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                ADDITIONAL_INVENTORY_TEXTURE,
                this.x,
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
                this.x,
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
                this.x,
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