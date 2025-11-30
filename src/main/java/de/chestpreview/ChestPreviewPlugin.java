package de.chestpreview;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public class ChestPreviewPlugin extends JavaPlugin {

    private ShelfManager shelfManager;
    private ShelfUpdateTask updateTask;

    @Override
    public void onEnable() {
        // Initialize manager
        shelfManager = new ShelfManager(this);
        shelfManager.load(); // Load saved shelf-chest connections

        // Register event listeners
        getServer().getPluginManager().registerEvents(new ShelfListener(this, shelfManager), this);

        // Start the update task (runs every 20 ticks = 1 second)
        updateTask = new ShelfUpdateTask(shelfManager);
        updateTask.runTaskTimer(this, 20L, 20L);

        getLogger().info("ChestPreview enabled!");
        getLogger().info("Sneak + place a shelf against a chest to create an auto-updating preview!");
    }

    @Override
    public void onDisable() {
        if (updateTask != null) {
            updateTask.cancel();
        }
        getLogger().info("ChestPreview disabled!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("chestpreview")) {
            return false;
        }

        if (!sender.hasPermission("chestpreview.admin")) {
            sender.sendMessage("§cYou don't have permission to use this command.");
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            sender.sendMessage("§aChestPreview reloaded!");
            return true;
        }

        sender.sendMessage("§6ChestPreview v" + getDescription().getVersion());
        sender.sendMessage("§7");
        sender.sendMessage("§eHow to use:");
        sender.sendMessage("§71. Place a chest");
        sender.sendMessage("§72. Sneak + place any shelf on the front of the chest");
        sender.sendMessage("§73. The shelf will auto-display the top 3 items!");
        sender.sendMessage("§74. Click the shelf to open the chest behind it");
        sender.sendMessage("§7");
        sender.sendMessage("§7Tracked preview shelves: §f" + shelfManager.getTrackedCount());
        return true;
    }

    public ShelfManager getShelfManager() {
        return shelfManager;
    }
}
