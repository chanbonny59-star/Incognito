package pl.gaziqfr.incognito;

/*
 * Incognito
 * Copyright (c) 2026 GaziqFr
 * All rights reserved.
 */

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class IncognitoPlugin extends JavaPlugin implements Listener {
    private final Set<UUID> incognito = new HashSet<>();
    private final Random random = new Random();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("Incognito by GaziqFr enabled.");
    }

    @Override
    public void onDisable() {
        for (Player player : Bukkit.getOnlinePlayers()) showToEveryone(player);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("incognito.admin")) {
                sender.sendMessage(color("&cBrak uprawnień."));
                return true;
            }
            reloadConfig();
            sender.sendMessage(color("&aKonfiguracja Incognito została przeładowana."));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Tej komendy może użyć tylko gracz.");
            return true;
        }
        if (!player.hasPermission("incognito.use")) {
            player.sendMessage(color("&cNie masz uprawnień."));
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("on")) {
            enableIncognito(player);
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("off")) {
            disableIncognito(player);
            return true;
        }
        openMenu(player);
        return true;
    }

    private void openMenu(Player player) {
        FileConfiguration cfg = getConfig();
        int size = Math.max(9, Math.min(54, cfg.getInt("gui.size", 27)));
        size = ((size + 8) / 9) * 9;
        Inventory menu = Bukkit.createInventory(null, size, color(cfg.getString("gui.title", "&8Incognito")));
        boolean active = incognito.contains(player.getUniqueId());
        String path = active ? "gui.enabled-item" : "gui.disabled-item";
        Material material = Material.matchMaterial(cfg.getString(path + ".material", "GRAY_DYE"));
        ItemStack item = new ItemStack(material == null ? Material.GRAY_DYE : material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(cfg.getString(path + ".name", "&eIncognito")));
            meta.setLore(cfg.getStringList(path + ".lore").stream().map(this::color).toList());
            item.setItemMeta(meta);
        }
        menu.setItem(size / 2, item);
        player.openInventory(menu);
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().equals(color(getConfig().getString("gui.title", "&8Incognito")))) return;
        event.setCancelled(true);
        if (event.getRawSlot() != event.getView().getTopInventory().getSize() / 2) return;
        if (incognito.contains(player.getUniqueId())) disableIncognito(player);
        else enableIncognito(player);
        player.closeInventory();
    }

    private void enableIncognito(Player player) {
        if (!incognito.add(player.getUniqueId())) {
            player.sendMessage(color("&eTryb incognito jest już włączony."));
            return;
        }
        applyVisibility(player);
        player.sendMessage(color("&aTryb incognito został włączony."));
        player.sendMessage(color("&7Losowy pseudonim (podgląd): &f" + randomAlias()));
    }

    private void disableIncognito(Player player) {
        if (!incognito.remove(player.getUniqueId())) {
            player.sendMessage(color("&eTryb incognito jest już wyłączony."));
            return;
        }
        showToEveryone(player);
        player.sendMessage(color("&cTryb incognito został wyłączony."));
    }

    private void applyVisibility(Player hidden) {
        if (!getConfig().getBoolean("settings.hide-player", true)) return;
        String permission = getConfig().getString("settings.bypass-permission", "incognito.admin");
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.equals(hidden)) continue;
            if (viewer.hasPermission(permission)) viewer.showPlayer(this, hidden);
            else viewer.hidePlayer(this, hidden);
        }
    }

    private void showToEveryone(Player target) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.equals(target)) viewer.showPlayer(this, target);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player joining = event.getPlayer();
        String permission = getConfig().getString("settings.bypass-permission", "incognito.admin");
        for (Player hidden : Bukkit.getOnlinePlayers()) {
            if (!hidden.equals(joining) && incognito.contains(hidden.getUniqueId())) {
                if (joining.hasPermission(permission)) joining.showPlayer(this, hidden);
                else joining.hidePlayer(this, hidden);
            }
        }
        if (incognito.contains(joining.getUniqueId())) applyVisibility(joining);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // This baseline intentionally clears runtime state on logout.
        incognito.remove(event.getPlayer().getUniqueId());
    }

    private String randomAlias() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        int length = Math.max(5, Math.min(16, getConfig().getInt("settings.nickname-length", 10)));
        StringBuilder result = new StringBuilder("Player_");
        for (int i = 0; i < length; i++) result.append(alphabet.charAt(random.nextInt(alphabet.length())));
        return result.toString();
    }

    private String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input == null ? "" : input);
    }
}
