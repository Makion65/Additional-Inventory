package net.vibecodes.additionalinventory.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.StackWithSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.collection.DefaultedList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerInventory.class)
public abstract class PlayerInventoryMixin {
    @Unique
    private static final int ADDITIONAL_INVENTORY_FIRST_EXTRA = 43;
    @Unique
    private static final int ADDITIONAL_INVENTORY_LAST_EXTRA = 60;
    @Unique
    private static final int ADDITIONAL_INVENTORY_EXTRA_COUNT = 18;
    @Unique
    private static final int ADDITIONAL_INVENTORY_NEW_SIZE = 61;

    @Shadow
    @Final
    public PlayerEntity player;

    @Shadow
    public abstract int getEmptySlot();

    @Unique
    private final DefaultedList<ItemStack> additionalInventory$extraSlots =
            DefaultedList.ofSize(ADDITIONAL_INVENTORY_EXTRA_COUNT, ItemStack.EMPTY);

    @Unique
    private boolean additionalInventory$isExtraSlot(int index) {
        return index >= ADDITIONAL_INVENTORY_FIRST_EXTRA
                && index <= ADDITIONAL_INVENTORY_LAST_EXTRA;
    }

    @Inject(method = "size", at = @At("RETURN"), cancellable = true)
    private void additionalInventory$size(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(ADDITIONAL_INVENTORY_NEW_SIZE);
    }

    @Inject(method = "getStack(I)Lnet/minecraft/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void additionalInventory$getStack(int index, CallbackInfoReturnable<ItemStack> cir) {
        if (additionalInventory$isExtraSlot(index)) {
            cir.setReturnValue(additionalInventory$extraSlots.get(index - ADDITIONAL_INVENTORY_FIRST_EXTRA));
        }
    }

    @Inject(method = "setStack", at = @At("HEAD"), cancellable = true)
    private void additionalInventory$setStack(int index, ItemStack stack, CallbackInfo ci) {
        if (additionalInventory$isExtraSlot(index)) {
            additionalInventory$extraSlots.set(index - ADDITIONAL_INVENTORY_FIRST_EXTRA, stack);
            ci.cancel();
        }
    }

    @Inject(method = "removeStack(I)Lnet/minecraft/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void additionalInventory$removeStack(int index, CallbackInfoReturnable<ItemStack> cir) {
        if (additionalInventory$isExtraSlot(index)) {
            int offset = index - ADDITIONAL_INVENTORY_FIRST_EXTRA;
            ItemStack stack = additionalInventory$extraSlots.get(offset);
            additionalInventory$extraSlots.set(offset, ItemStack.EMPTY);
            cir.setReturnValue(stack);
        }
    }

    @Inject(method = "removeStack(II)Lnet/minecraft/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void additionalInventory$removeStackAmount(int index, int amount, CallbackInfoReturnable<ItemStack> cir) {
        if (additionalInventory$isExtraSlot(index)) {
            ItemStack stack = additionalInventory$extraSlots.get(index - ADDITIONAL_INVENTORY_FIRST_EXTRA);
            cir.setReturnValue(stack.isEmpty() ? ItemStack.EMPTY : stack.split(amount));
        }
    }

    @Inject(method = "removeOne", at = @At("RETURN"))
    private void additionalInventory$removeOne(ItemStack stack, CallbackInfo ci) {
        for (int offset = 0; offset < ADDITIONAL_INVENTORY_EXTRA_COUNT; offset++) {
            if (additionalInventory$extraSlots.get(offset) == stack) {
                additionalInventory$extraSlots.set(offset, ItemStack.EMPTY);
                return;
            }
        }
    }

    @Inject(method = "getEmptySlot", at = @At("RETURN"), cancellable = true)
    private void additionalInventory$getEmptySlot(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() == -1) {
            for (int offset = 0; offset < ADDITIONAL_INVENTORY_EXTRA_COUNT; offset++) {
                if (additionalInventory$extraSlots.get(offset).isEmpty()) {
                    cir.setReturnValue(ADDITIONAL_INVENTORY_FIRST_EXTRA + offset);
                    return;
                }
            }
        }
    }

    /**
     * Ground pickup ({@code ItemEntity.onPlayerCollision}) goes through
     * {@code insertStack -> addStack}, which first asks
     * {@code getOccupiedSlotWithRoomForStack} for a slot it can merge into.
     * Vanilla only scans the selected slot, offhand and the 36 main slots,
     * so the extra slots (43-60) were never considered as merge targets —
     * every pickup fell through to {@code getEmptySlot} and landed in the
     * first empty extra slot, scattering partial stacks. Scan the extra
     * slots here when vanilla finds nothing, mirroring vanilla's
     * {@code canStackAddMore} check.
     */
    @Inject(method = "getOccupiedSlotWithRoomForStack", at = @At("RETURN"), cancellable = true)
    private void additionalInventory$occupancyExtra(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() == -1) {
            for (int offset = 0; offset < ADDITIONAL_INVENTORY_EXTRA_COUNT; offset++) {
                ItemStack existing = additionalInventory$extraSlots.get(offset);
                if (!existing.isEmpty()
                        && ItemStack.areItemsAndComponentsEqual(existing, stack)
                        && existing.isStackable()
                        // mirrors Inventory.getMaxCount: min(per-stack cap of 99, item max)
                        && existing.getCount() < Math.min(99, existing.getMaxCount())) {
                    cir.setReturnValue(ADDITIONAL_INVENTORY_FIRST_EXTRA + offset);
                    return;
                }
            }
        }
    }

    /**
     * The damaged-item branch of {@code insertStack} writes straight into the
     * private {@code main} list ({@code this.main.set(slot, ...)}), which would
     * throw for extra-slot indices. Handle that case here before vanilla runs.
     */
    @Inject(method = "insertStack(ILnet/minecraft/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void additionalInventory$damagedItemExtra(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!stack.isEmpty() && stack.isDamaged()) {
            int target = slot != -1 ? slot : this.getEmptySlot();
            if (additionalInventory$isExtraSlot(target)) {
                ItemStack placed = stack.copyAndEmpty();
                placed.setBobbingAnimationTime(5);
                additionalInventory$extraSlots.set(target - ADDITIONAL_INVENTORY_FIRST_EXTRA, placed);
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "isEmpty", at = @At("RETURN"), cancellable = true)
    private void additionalInventory$isEmpty(CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) {
            for (ItemStack stack : additionalInventory$extraSlots) {
                if (!stack.isEmpty()) {
                    cir.setReturnValue(false);
                    return;
                }
            }
        }
    }

    @Inject(method = "contains(Lnet/minecraft/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true)
    private void additionalInventory$contains(ItemStack targetStack, CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue())) {
            for (ItemStack stack : additionalInventory$extraSlots) {
                if (!stack.isEmpty() && ItemStack.areItemsAndComponentsEqual(stack, targetStack)) {
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
    }

    @Inject(method = "dropAll", at = @At("RETURN"))
    private void additionalInventory$dropAll(CallbackInfo ci) {
        for (int offset = 0; offset < ADDITIONAL_INVENTORY_EXTRA_COUNT; offset++) {
            ItemStack stack = additionalInventory$extraSlots.get(offset);
            if (!stack.isEmpty()) {
                this.player.dropItem(stack, true, false);
                additionalInventory$extraSlots.set(offset, ItemStack.EMPTY);
            }
        }
    }

    @Inject(method = "clear", at = @At("RETURN"))
    private void additionalInventory$clear(CallbackInfo ci) {
        for (int offset = 0; offset < ADDITIONAL_INVENTORY_EXTRA_COUNT; offset++) {
            additionalInventory$extraSlots.set(offset, ItemStack.EMPTY);
        }
    }

    @Inject(method = "writeData", at = @At("RETURN"))
    private void additionalInventory$writeData(WriteView.ListAppender<StackWithSlot> list, CallbackInfo ci) {
        for (int offset = 0; offset < ADDITIONAL_INVENTORY_EXTRA_COUNT; offset++) {
            ItemStack stack = additionalInventory$extraSlots.get(offset);
            if (!stack.isEmpty()) {
                list.add(new StackWithSlot(ADDITIONAL_INVENTORY_FIRST_EXTRA + offset, stack));
            }
        }
    }

    @Inject(method = "readData", at = @At("HEAD"))
    private void additionalInventory$clearBeforeReadData(ReadView.TypedListReadView<StackWithSlot> list, CallbackInfo ci) {
        for (int offset = 0; offset < ADDITIONAL_INVENTORY_EXTRA_COUNT; offset++) {
            additionalInventory$extraSlots.set(offset, ItemStack.EMPTY);
        }
    }

    @Inject(method = "readData", at = @At("RETURN"))
    private void additionalInventory$readData(ReadView.TypedListReadView<StackWithSlot> list, CallbackInfo ci) {
        for (StackWithSlot entry : list) {
            int slot = entry.slot();
            if (additionalInventory$isExtraSlot(slot)) {
                additionalInventory$extraSlots.set(slot - ADDITIONAL_INVENTORY_FIRST_EXTRA, entry.stack());
            }
        }
    }
}
