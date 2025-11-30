package de.chestpreview;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Handles events for shelf-chest connections
 */
public class ShelfListener implements Listener {

    private final ChestPreviewPlugin plugin;
    private final ShelfManager shelfManager;

    public ShelfListener(ChestPreviewPlugin plugin, ShelfManager shelfManager) {
        this.plugin = plugin;
        this.shelfManager = shelfManager;
    }

    /**
     * Handle shelf placement - auto-register if placed adjacent to a chest
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Block placed = event.getBlockPlaced();
        
        if (!shelfManager.isShelf(placed)) {
            return;
        }

        Player player = event.getPlayer();
        if (!player.hasPermission("chestpreview.use")) {
            return;
        }

        // Check if the shelf is placed in front of a chest (chest behind it)
        Block chest = shelfManager.findChestBehindShelf(placed);
        
        if (chest != null) {
            // Player placed shelf with chest behind it - register it
            if (player.isSneaking()) {
                // Sneak + place = create preview shelf
                shelfManager.registerShelf(placed, chest);
                player.sendMessage("§a[ChestPreview] §7Shelf registered! It will display the top 3 items from the chest.");
                player.sendMessage("§7Click the shelf to open the chest behind it.");
            } else {
                // Normal placement - just inform about the feature
                player.sendMessage("§e[ChestPreview] §7Tip: Sneak + place a shelf against a chest to create a preview shelf!");
            }
        }
    }

    /**
     * Handle shelf/chest breaking - unregister connections
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block broken = event.getBlock();
        Location brokenLoc = broken.getLocation();

        // If a tracked shelf is broken, unregister it
        if (shelfManager.isShelf(broken) && shelfManager.isTracked(brokenLoc)) {
            shelfManager.unregisterShelf(brokenLoc);
            event.getPlayer().sendMessage("§e[ChestPreview] §7Preview shelf removed.");
            return;
        }

        // If a chest is broken, unregister all shelves connected to it
        if (shelfManager.isChest(broken)) {
            for (Location shelfLoc : shelfManager.getTrackedShelves()) {
                Location chestLoc = shelfManager.getChestLocation(shelfLoc);
                if (chestLoc != null && chestLoc.equals(brokenLoc)) {
                    shelfManager.unregisterShelf(shelfLoc);
                }
            }
        }
    }

    /**
     * Handle shelf interaction - pass through to chest
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        // Only handle main hand to prevent double-firing
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Block clicked = event.getClickedBlock();
        if (clicked == null) {
            return;
        }

        if (!shelfManager.isShelf(clicked)) {
            return;
        }

        Location shelfLoc = clicked.getLocation();
        if (!shelfManager.isTracked(shelfLoc)) {
            return;
        }

        // This is a tracked preview shelf - cancel normal interaction and open chest
        event.setCancelled(true);

        Player player = event.getPlayer();
        Location chestLoc = shelfManager.getChestLocation(shelfLoc);
        
        if (chestLoc == null) {
            return;
        }

        Block chestBlock = chestLoc.getBlock();
        if (chestBlock.getState() instanceof Chest chest) {
            // Open the chest inventory for the player
            player.openInventory(chest.getInventory());
        }
    }
}
