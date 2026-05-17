package jre.frwostella.interactNotify;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class BlockNotifyPlugin extends JavaPlugin {

    private NamespacedKey wandKey;

    private String selectedWorld;
    private int selectedX;
    private int selectedY;
    private int selectedZ;

    private int cooldownSeconds;
    private boolean removeSelectedAfterUse;

    private Material wandMaterial;
    private String wandName;
    private List<String> wandLore;

    private String noPermissionMessage;
    private String usageMessage;
    private String reloadMessage;
    private String wandGivenMessage;
    private String selectedMessage;
    private String clearedMessage;
    private String noBlockSelectedMessage;
    private String removedAfterUseMessage;
    private String selfMessage;
    private String broadcastMessage;

    private boolean soundEnabled;
    private Sound sound;
    private float soundVolume;
    private float soundPitch;

    @Override
    public void onEnable() {
        wandKey = new NamespacedKey(this, "interactnotify_wand");

        saveDefaultConfig();
        loadSettings();

        getServer().getPluginManager().registerEvents(new BlockInteractListener(this), this);

        getLogger().info("InteractNotify enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("InteractNotify disabled!");
    }

    public void loadSettings() {
        reloadConfig();

        selectedWorld = getConfig().getString("selected-block.world", "");
        selectedX = getConfig().getInt("selected-block.x", 0);
        selectedY = getConfig().getInt("selected-block.y", 0);
        selectedZ = getConfig().getInt("selected-block.z", 0);

        cooldownSeconds = getConfig().getInt("cooldown-seconds", 5);
        removeSelectedAfterUse = getConfig().getBoolean("remove-selected-after-use", true);

        String materialName = getConfig().getString("wand.material", "BLAZE_ROD");
        wandMaterial = Material.matchMaterial(materialName);

        if (wandMaterial == null) {
            getLogger().warning("Invalid wand material in config.yml! Falling back to BLAZE_ROD.");
            wandMaterial = Material.BLAZE_ROD;
        }

        wandName = color(getConfig().getString("wand.name", "&eInteractNotify Wand"));

        wandLore = new ArrayList<>();
        for (String line : getConfig().getStringList("wand.lore")) {
            wandLore.add(color(line));
        }

        noPermissionMessage = color(getConfig().getString("messages.no-permission", "&cYou don't have permission."));
        usageMessage = color(getConfig().getString("messages.usage", "&cUsage: /interactnotify <wand|reload|clear>"));
        reloadMessage = color(getConfig().getString("messages.reload", "&aInteractNotify config reloaded!"));
        wandGivenMessage = color(getConfig().getString("messages.wand-given", "&aYou received the InteractNotify wand."));
        selectedMessage = color(getConfig().getString("messages.selected", "&aSelected block at &e%x% %y% %z% &7in world &e%world%&a."));
        clearedMessage = color(getConfig().getString("messages.cleared", "&cSelected block has been cleared."));
        noBlockSelectedMessage = color(getConfig().getString("messages.no-block-selected", "&cNo selected block has been set yet."));
        removedAfterUseMessage = color(getConfig().getString("messages.removed-after-use", "&cThe selected block has now been removed from InteractNotify."));
        selfMessage = color(getConfig().getString("messages.self", "&aYou interacted with the special block!"));
        broadcastMessage = color(getConfig().getString("messages.broadcast", "&e%player% &7has interacted with the special block!"));

        soundEnabled = getConfig().getBoolean("sound.enabled", true);
        soundVolume = (float) getConfig().getDouble("sound.volume", 1.0);
        soundPitch = (float) getConfig().getDouble("sound.pitch", 1.0);

        String soundName = getConfig().getString("sound.name", "ENTITY_EXPERIENCE_ORB_PICKUP");

        try {
            sound = Sound.valueOf(soundName.toUpperCase());
        } catch (IllegalArgumentException e) {
            getLogger().warning("Invalid sound in config.yml! Falling back to ENTITY_EXPERIENCE_ORB_PICKUP.");
            sound = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
        }
    }

    public ItemStack createWand() {
        ItemStack item = new ItemStack(wandMaterial);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(wandName);
            meta.setLore(wandLore);
            meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }

        return item;
    }

    public boolean isWand(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;

        Byte value = meta.getPersistentDataContainer().get(wandKey, PersistentDataType.BYTE);
        return value != null && value == (byte) 1;
    }

    public void setSelectedBlock(Location location) {
        if (location.getWorld() == null) return;

        selectedWorld = location.getWorld().getName();
        selectedX = location.getBlockX();
        selectedY = location.getBlockY();
        selectedZ = location.getBlockZ();

        getConfig().set("selected-block.world", selectedWorld);
        getConfig().set("selected-block.x", selectedX);
        getConfig().set("selected-block.y", selectedY);
        getConfig().set("selected-block.z", selectedZ);
        saveConfig();
    }

    public void clearSelectedBlock() {
        selectedWorld = "";
        selectedX = 0;
        selectedY = 0;
        selectedZ = 0;

        getConfig().set("selected-block.world", "");
        getConfig().set("selected-block.x", 0);
        getConfig().set("selected-block.y", 0);
        getConfig().set("selected-block.z", 0);
        saveConfig();
    }

    public boolean hasSelectedBlock() {
        return selectedWorld != null && !selectedWorld.isEmpty();
    }

    public boolean isSelectedBlock(Location location) {
        if (!hasSelectedBlock()) return false;

        World world = location.getWorld();
        if (world == null) return false;

        return world.getName().equals(selectedWorld)
                && location.getBlockX() == selectedX
                && location.getBlockY() == selectedY
                && location.getBlockZ() == selectedZ;
    }

    public int getCooldownSeconds() {
        return cooldownSeconds;
    }

    public boolean isRemoveSelectedAfterUse() {
        return removeSelectedAfterUse;
    }

    public String getSelectedMessage(Location location) {
        if (location.getWorld() == null) return selectedMessage;

        return selectedMessage
                .replace("%world%", location.getWorld().getName())
                .replace("%x%", String.valueOf(location.getBlockX()))
                .replace("%y%", String.valueOf(location.getBlockY()))
                .replace("%z%", String.valueOf(location.getBlockZ()));
    }

    public String getClearedMessage() {
        return clearedMessage;
    }

    public String getNoBlockSelectedMessage() {
        return noBlockSelectedMessage;
    }

    public String getRemovedAfterUseMessage() {
        return removedAfterUseMessage;
    }

    public String getSelfMessage(Player player) {
        return selfMessage.replace("%player%", player.getName());
    }

    public String getBroadcastMessage(Player player) {
        return broadcastMessage.replace("%player%", player.getName());
    }

    public boolean isSoundEnabled() {
        return soundEnabled;
    }

    public Sound getSound() {
        return sound;
    }

    public float getSoundVolume() {
        return soundVolume;
    }

    public float getSoundPitch() {
        return soundPitch;
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("interactnotify.admin")) {
            sender.sendMessage(noPermissionMessage);
            return true;
        }

        if (args.length != 1) {
            sender.sendMessage(usageMessage);
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            loadSettings();
            sender.sendMessage(reloadMessage);
            return true;
        }

        if (args[0].equalsIgnoreCase("wand")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(color("&cOnly players can use this command."));
                return true;
            }

            player.getInventory().addItem(createWand());
            player.sendMessage(wandGivenMessage);
            return true;
        }

        if (args[0].equalsIgnoreCase("clear")) {
            if (!hasSelectedBlock()) {
                sender.sendMessage(noBlockSelectedMessage);
                return true;
            }

            clearSelectedBlock();
            sender.sendMessage(clearedMessage);
            return true;
        }

        sender.sendMessage(usageMessage);
        return true;
    }
}