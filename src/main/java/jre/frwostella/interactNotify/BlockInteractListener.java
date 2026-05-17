package jre.frwostella.interactNotify;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BlockInteractListener implements Listener {

    private final BlockNotifyPlugin plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public BlockInteractListener(BlockNotifyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;

        Player player = event.getPlayer();
        Location clickedLocation = event.getClickedBlock().getLocation();

        if (plugin.isWand(player.getInventory().getItemInMainHand())) {
            if (!player.hasPermission("interactnotify.admin")) {
                return;
            }

            event.setCancelled(true);

            plugin.setSelectedBlock(clickedLocation);
            player.sendMessage(plugin.getSelectedMessage(clickedLocation));
            return;
        }

        if (!plugin.hasSelectedBlock()) {
            return;
        }

        if (!plugin.isSelectedBlock(clickedLocation)) {
            return;
        }

        if (isOnCooldown(player)) {
            return;
        }

        cooldowns.put(player.getUniqueId(), System.currentTimeMillis());

        player.sendMessage(plugin.getSelfMessage(player));
        Bukkit.broadcastMessage(plugin.getBroadcastMessage(player));

        if (plugin.isSoundEnabled()) {
            player.playSound(
                    player.getLocation(),
                    plugin.getSound(),
                    plugin.getSoundVolume(),
                    plugin.getSoundPitch()
            );
        }

        if (plugin.isRemoveSelectedAfterUse()) {
            plugin.clearSelectedBlock();

            if (!plugin.getRemovedAfterUseMessage().isEmpty()) {
                player.sendMessage(plugin.getRemovedAfterUseMessage());
            }
        }
    }

    private boolean isOnCooldown(Player player) {
        if (plugin.getCooldownSeconds() <= 0) {
            return false;
        }

        UUID uuid = player.getUniqueId();

        if (!cooldowns.containsKey(uuid)) {
            return false;
        }

        long lastInteract = cooldowns.get(uuid);
        long cooldownMillis = plugin.getCooldownSeconds() * 1000L;

        return System.currentTimeMillis() - lastInteract < cooldownMillis;
    }
}