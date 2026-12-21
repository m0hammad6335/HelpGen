package ir.devwebs.helpgen.spigot.integration;

import static org.junit.Assert.*;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.Test;

/**
 * <------------------------------------------------------------------------>
 * | Validate provider item stacks without needing either optional provider |
 * | or a server.                                                           |
 * >------------------------------------------------------------------------<
 */
public class ProviderItemsTest {
    /**
     * <------------------------------------------------------------------------>
     * | Verify that changing quantity does not touch the provider prototype.   |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void changingQuantityDoesNotTouchTheProviderPrototype() {
        ItemStack original = new ItemStack(Material.DIAMOND, 1);
        ItemStack copy = IntegrationManager.sizedCopy(original, 10);
        assertNotSame(original, copy);
        assertEquals(1, original.getAmount());
        assertEquals(10, copy.getAmount());
        assertThrows(
                IllegalArgumentException.class, () -> IntegrationManager.sizedCopy(original, 0));
        assertThrows(
                IllegalArgumentException.class, () -> IntegrationManager.sizedCopy(original, 65));
    }
}
