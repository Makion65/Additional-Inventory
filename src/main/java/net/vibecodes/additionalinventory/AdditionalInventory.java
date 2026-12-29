package net.vibecodes.additionalinventory;

import net.fabricmc.api.ModInitializer;

/**
 * Entry point for the Additional Inventory mod.
 *
 * <p>All functionality is provided through mixins; there is nothing to
 * initialize at runtime.</p>
 */
public class AdditionalInventory implements ModInitializer {
    public static final String MOD_ID = "additional_inventory";

    @Override
    public void onInitialize() {
        // Intentionally empty - behavior is injected via mixins.
    }
}