package net.vibecodes.additionalinventory.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chests (and other generic 9-wide containers) use their own screen
 * handler — {@code GenericContainerScreenHandler} — instead of
 * {@code PlayerScreenHandler}, so the extra slots added by
 * {@link PlayerScreenHandlerMixin} never appeared there. Its constructor
 * only registers the container slots plus the player's main inventory and
 * hotbar; slots 43-60 of the (already enlarged) {@link PlayerInventory}
 * were never part of the synced slot list.
 *
 * <p>This mixin appends the same 18 extra slots below the hotbar, using
 * the identical geometry as the player inventory screen (rows at
 * hotbarY + 24 and hotbarY + 42), and teaches quick-move to spill from
 * the main inventory/hotbar into the extra rows when the container is
 * full — mirroring {@link PlayerScreenHandlerMixin#additionalInventory$quickMove}.
 */
@Mixin(GenericContainerScreenHandler.class)
public abstract class GenericContainerScreenHandlerMixin extends ScreenHandler {
    @Unique
    private static final int EXTRA_ROWS = 2;
    @Unique
    private static final int EXTRA_SLOTS = 18;
    @Unique
    private static final int FIRST_INVENTORY_INDEX = 43;
    /**
     * Slot layout inside a chest handler: container slots 0..rows*9-1,
     * then the player's 27 main slots, 9 hotbar slots, and finally the
     * 18 extra slots appended by this mixin. 36 = 27 main + 9 hotbar.
     */
    @Unique
    private static final int PLAYER_SLOTS_BEFORE_EXTRA = 36;

    protected GenericContainerScreenHandlerMixin(ScreenHandlerType<?> type, int syncId) {
        super(type, syncId);
    }

    @Inject(
            method = "<init>(Lnet/minecraft/screen/ScreenHandlerType;ILnet/minecraft/entity/player/PlayerInventory;Lnet/minecraft/inventory/Inventory;I)V",
            at = @At("RETURN")
    )
    private void additionalInventory$addExtraSlots(ScreenHandlerType<?> type, int syncId, PlayerInventory playerInventory, Inventory inventory, int rows, CallbackInfo ci) {
        // Mirrors the vanilla constructor: container slots start at y=18,
        // the player section starts at 18 + rows*18 + 13, hotbar at +58.
        int playerSectionTop = 18 + rows * 18 + 13;
        int hotbarY = playerSectionTop + 58;
        for (int row = 0; row < EXTRA_ROWS; row++) {
            for (int col = 0; col < 9; col++) {
                int invIndex = FIRST_INVENTORY_INDEX + row * 9 + col;
                int x = 8 + col * 18;
                int y = hotbarY + 24 + row * 18;
                this.addSlot(new Slot(playerInventory, invIndex, x, y));
            }
        }
    }

    /**
     * Vanilla quick-move only shuttles items between the container and the
     * main inventory/hotbar. If the container is full, let main-inventory
     * and hotbar stacks spill into the extra rows instead of doing nothing.
     * Quick-moving OUT of the extra rows (and from the container) is left
     * to vanilla — the appended extra slots are already valid insertItem
     * targets for those paths.
     */
    @Inject(method = "quickMove", at = @At("HEAD"), cancellable = true)
    private void additionalInventory$quickMove(PlayerEntity player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
        if (slotIndex < 0 || slotIndex >= this.slots.size()) {
            return;
        }

        int containerEnd = ((GenericContainerScreenHandler) (Object) this).getRows() * 9;
        int firstExtra = containerEnd + PLAYER_SLOTS_BEFORE_EXTRA;
        int lastExtra = firstExtra + EXTRA_SLOTS;

        // Shift-clicking FROM the extra rows: vanilla already moves the
        // stack into the container (slot >= rows*9 -> insertItem(0, rows*9)).
        if (slotIndex >= firstExtra && slotIndex < lastExtra) {
            return;
        }

        // Shift-clicking FROM main inventory or hotbar: only intervene when
        // the container has no room, otherwise let vanilla run untouched.
        if (slotIndex >= containerEnd && slotIndex < firstExtra) {
            Slot sourceSlot = this.slots.get(slotIndex);
            if (sourceSlot == null || !sourceSlot.hasStack()) {
                return;
            }

            ItemStack sourceStack = sourceSlot.getStack();
            ItemStack probe = sourceStack.copy();
            boolean canFitContainer = false;
            for (int i = 0; i < containerEnd; i++) {
                Slot dest = this.slots.get(i);
                ItemStack destStack = dest.getStack();
                if (destStack.isEmpty()
                        || (ItemStack.areItemsAndComponentsEqual(probe, destStack)
                                && destStack.getCount() < dest.getMaxItemCount(destStack))) {
                    canFitContainer = true;
                    break;
                }
            }
            if (canFitContainer) {
                return;
            }

            ItemStack originalStack = sourceStack.copy();
            if (!this.insertItem(sourceStack, firstExtra, lastExtra, false)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
            if (sourceStack.isEmpty()) {
                sourceSlot.setStack(ItemStack.EMPTY);
            } else {
                sourceSlot.markDirty();
            }
            sourceSlot.onTakeItem(player, sourceStack);
            cir.setReturnValue(originalStack);
        }
    }
}