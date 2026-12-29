package net.vibecodes.additionalinventory.mixin;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@code Inventory.isValid(int, ItemStack)} (class_1263 / method_5437) is a
 * default method on the Inventory interface and is NOT overridden by
 * PlayerInventory, so it cannot be injected via a mixin targeting
 * PlayerInventory (class_1661) — that caused a critical injection failure
 * crash. Instead we inject into the interface default method itself and
 * guard on the instance type, so only the player's extra slots (43-60) are
 * affected and every other inventory keeps vanilla validation untouched.
 */
@Mixin(Inventory.class)
public interface InventoryMixin {
    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    default void additionalInventory$isValid(int index, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (index >= 43 && index <= 60 && this instanceof PlayerInventory) {
            cir.setReturnValue(true);
        }
    }
}