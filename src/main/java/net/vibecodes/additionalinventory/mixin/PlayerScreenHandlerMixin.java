package net.vibecodes.additionalinventory.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerScreenHandler.class)
public abstract class PlayerScreenHandlerMixin extends ScreenHandler {
    @Unique
    private static final int EXTRA_ROWS = 2;
    @Unique
    private static final int EXTRA_SLOTS = 18;
    @Unique
    private static final int FIRST_INVENTORY_INDEX = 43;
    @Unique
    private static final int FIRST_SCREEN_SLOT = 46;
    @Unique
    private static final int LAST_SCREEN_SLOT_EXCLUSIVE = FIRST_SCREEN_SLOT + EXTRA_SLOTS; // 64 (indices 46..63)

    protected PlayerScreenHandlerMixin(@Nullable ScreenHandlerType<?> type, int syncId) {
        super(type, syncId);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void additionalInventory$addExtraSlots(PlayerInventory inventory, boolean onServer, PlayerEntity owner, CallbackInfo ci) {
        for (int row = 0; row < EXTRA_ROWS; row++) {
            for (int col = 0; col < 9; col++) {
                int invIndex = FIRST_INVENTORY_INDEX + row * 9 + col;
                int x = 8 + col * 18;
                int y = 166 + row * 18;
                this.addSlot(new Slot(inventory, invIndex, x, y));
            }
        }
    }

    @Inject(method = "quickMove", at = @At("HEAD"), cancellable = true)
    private void additionalInventory$quickMove(PlayerEntity player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
        if (slotIndex < 0 || slotIndex >= this.slots.size()) {
            return;
        }

        Slot sourceSlot = this.slots.get(slotIndex);
        if (sourceSlot == null || !sourceSlot.hasStack()) {
            return;
        }

        ItemStack sourceStack = sourceSlot.getStack();
        ItemStack originalStack = sourceStack.copy();

        // Case 1: Shift-clicking OUT of the 18 extra slots (screen indices 46..63) -> move to main inventory + hotbar (9..45)
        if (slotIndex >= FIRST_SCREEN_SLOT && slotIndex < LAST_SCREEN_SLOT_EXCLUSIVE) {
            if (!this.insertItem(sourceStack, 9, 45, false)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
            if (sourceStack.isEmpty()) {
                sourceSlot.setStack(ItemStack.EMPTY);
            } else {
                sourceSlot.markDirty();
            }
            if (sourceStack.getCount() == originalStack.getCount()) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
            sourceSlot.onTakeItem(player, sourceStack);
            cir.setReturnValue(originalStack);
            return;
        }

        // Case 2: Shift-clicking FROM main inventory (9..35) or hotbar (36..44)
        // Let vanilla try armor/offhand/main<->hotbar first; if full or non-equippable, insert into extra slots (46..63).
        if (slotIndex >= 9 && slotIndex < 45) {
            // Try moving into extra slots if vanilla target range (main <-> hotbar) would fail
            boolean isMain = slotIndex < 36;
            int targetStart = isMain ? 36 : 9;
            int targetEnd = isMain ? 45 : 36;

            // Check if standard vanilla destination has room; if not, spill into extra slots (46..63)
            ItemStack probe = sourceStack.copy();
            boolean canFitVanilla = false;
            for (int i = targetStart; i < targetEnd; i++) {
                Slot dest = this.slots.get(i);
                ItemStack destStack = dest.getStack();
                if (destStack.isEmpty() || (ItemStack.areItemsAndComponentsEqual(probe, destStack) && destStack.getCount() < dest.getMaxItemCount(destStack))) {
                    canFitVanilla = true;
                    break;
                }
            }

            if (!canFitVanilla) {
                if (!this.insertItem(sourceStack, FIRST_SCREEN_SLOT, LAST_SCREEN_SLOT_EXCLUSIVE, false)) {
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
}
