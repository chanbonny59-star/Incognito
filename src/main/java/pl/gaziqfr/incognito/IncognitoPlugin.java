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
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class IncognitoPlugin extends JavaPlugin implements Listener {
    private final Set<UUID> active = new HashSet<>();
    private final Map<UUID, String> aliases = new HashMap<>();
    private final Map<UUID, String> selectedSkins = new HashMap<>();
    private final Set<UUID> hiddenNames = new HashSet<>();
    private final Set<UUID> hiddenSkins = new HashSet<>();

    @Override public void onEnable() {
        saveDefaultConfig();
        loadState();
        Bukkit.getPluginManager().registerEvents(this, this);
        for (Player p : Bukkit.getOnlinePlayers()) if (active.contains(p.getUniqueId())) {
            applyIncognito(p);
        }
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new IncognitoExpansion(this).register();
        }
        getLogger().info("Incognito by GaziqFr enabled.");
    }

    @Override public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) restorePresentation(p);
        saveState();
    }

    private void loadState() {
        active.clear(); aliases.clear(); selectedSkins.clear();
        for (String raw : getConfig().getStringList("data.hidden-names")) { try { hiddenNames.add(UUID.fromString(raw)); } catch (IllegalArgumentException ignored) {} }
        for (String raw : getConfig().getStringList("data.hidden-skins")) { try { hiddenSkins.add(UUID.fromString(raw)); } catch (IllegalArgumentException ignored) {} }
        for (String raw : getConfig().getStringList("data.active")) {
            try { active.add(UUID.fromString(raw)); } catch (IllegalArgumentException ignored) {}
        }
        for (String key : getConfig().getConfigurationSection("data.aliases") == null
                ? Collections.<String>emptySet() : getConfig().getConfigurationSection("data.aliases").getKeys(false)) {
            try { aliases.put(UUID.fromString(key), getConfig().getString("data.aliases." + key)); }
            catch (IllegalArgumentException ignored) {}
        }
        for (String key : getConfig().getConfigurationSection("data.skins") == null
                ? Collections.<String>emptySet() : getConfig().getConfigurationSection("data.skins").getKeys(false)) {
            try { selectedSkins.put(UUID.fromString(key), getConfig().getString("data.skins." + key)); }
            catch (IllegalArgumentException ignored) {}
        }
    }

    private void saveState() {
        getConfig().set("data.active", active.stream().map(UUID::toString).toList());
        getConfig().set("data.hidden-names", hiddenNames.stream().map(UUID::toString).toList());
        getConfig().set("data.hidden-skins", hiddenSkins.stream().map(UUID::toString).toList());
        getConfig().set("data.aliases", null);
        getConfig().set("data.skins", null);
        aliases.forEach((id, name) -> getConfig().set("data.aliases." + id, name));
        selectedSkins.forEach((id, skin) -> getConfig().set("data.skins." + id, skin));
        saveConfig();
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("incognito.admin")) { sender.sendMessage(msg("&cBrak uprawnień.")); return true; }
            reloadConfig(); loadState();
            for (Player p : Bukkit.getOnlinePlayers()) if (active.contains(p.getUniqueId())) applyIncognito(p);
            sender.sendMessage(msg("&aPrzeładowano konfigurację."));
            return true;
        }
        if (!(sender instanceof Player p)) { sender.sendMessage("Tej komendy może użyć gracz."); return true; }
        if (!p.hasPermission("incognito.use")) { p.sendMessage(msg("&cBrak uprawnień.")); return true; }
        if (args.length > 0 && args[0].equalsIgnoreCase("on")) { enable(p); return true; }
        if (args.length > 0 && args[0].equalsIgnoreCase("off")) { disable(p); return true; }
        openMenu(p);
        return true;
    }

    private void openMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, msg("&8Incognito"));
        UUID id = p.getUniqueId();
        inv.setItem(11, menuItem(Material.NAME_TAG, "&eUkryj swój nick",
                hiddenNames.contains(id), "&7Status: ", "&7Twój nick: &f" + aliases.getOrDefault(id, p.getName())));
        inv.setItem(15, menuItem(Material.ARMOR_STAND, "&eUkryj swój skin",
                hiddenSkins.contains(id), "&7Status: ", "&7"));
        p.openInventory(inv);
    }

    private ItemStack menuItem(Material material, String name, boolean enabled, String statusPrefix, String extra) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(msg(name));
            meta.setLore(List.of(msg("&8» " + statusPrefix + (enabled ? "&aTAK" : "&cNIE")),
                    msg("&8» " + extra), msg("&aKliknij LEWYM, aby przełączyć!")));
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler public void onMenuClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!e.getView().getTitle().equals(msg("&8Incognito"))) return;
        e.setCancelled(true);
        UUID id = p.getUniqueId();
        if (e.getRawSlot() == 11) {
            if (!hiddenNames.add(id)) hiddenNames.remove(id);
            if (hiddenNames.contains(id)) {
                if (!active.contains(id)) enable(p);
                else applyIncognito(p);
            } else {
                p.setPlayerListName(p.getName());
                p.setDisplayName(p.getName());
                p.setCustomName(null);
                p.setCustomNameVisible(false);
            }
            saveState();
            openMenu(p);
        } else if (e.getRawSlot() == 15) {
            if (!hiddenSkins.add(id)) hiddenSkins.remove(id);
            saveState();
            openMenu(p);
        }
    }

    private void enable(Player p) {
        UUID id = p.getUniqueId();
        if (!active.add(id)) { p.sendMessage(msg("&eIncognito jest już włączone.")); return; }
        aliases.put(id, makeAlias());
        String skin = chooseSkin();
        if (skin != null) selectedSkins.put(id, skin);
        applyIncognito(p);
        saveState();
        p.sendMessage(msg("&aWłączono Incognito. Twój pseudonim: &f" + aliases.get(id)));
    }

    private void disable(Player p) {
        UUID id = p.getUniqueId();
        if (!active.remove(id)) { p.sendMessage(msg("&eIncognito jest już wyłączone.")); return; }
        aliases.remove(id);
        selectedSkins.remove(id);
        restorePresentation(p);
        saveState();
        p.sendMessage(msg("&cWyłączono Incognito."));
    }

    private void applyIncognito(Player hidden) {
        UUID id = hidden.getUniqueId();
        String alias = aliases.computeIfAbsent(id, key -> makeAlias());
        // Use the alias for the single real player-list entry. Do not ask
        // LibsDisguises to add a second fake tab entry.
        if (hiddenNames.contains(id) || active.contains(id)) {
            hidden.setPlayerListName(msg("&7" + alias));
            hidden.setDisplayName(alias);
        }

        // Every viewer, including operators and admins, receives the disguise.
        // Bukkit-native name masking: no LibsDisguises runtime dependency.
        // This changes the visible custom name and the single real TAB entry.
        hidden.setCustomName(alias);
        hidden.setCustomNameVisible(hiddenNames.contains(id));
    }

    private void restorePresentation(Player p) {
        for (Player viewer : Bukkit.getOnlinePlayers()) if (!viewer.equals(p)) viewer.showPlayer(this, p);
        p.setPlayerListName(p.getName());
        p.setDisplayName(p.getName());
        p.setCustomName(null);
        p.setCustomNameVisible(false);
    }

    private String chooseSkin() {
        List<String> pool = getConfig().getStringList("settings.random-skins");
        if (pool.isEmpty()) return null;
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    private String makeAlias() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        int len = Math.max(5, Math.min(12, getConfig().getInt("settings.nickname-length", 8)));
        StringBuilder out = new StringBuilder("Anon_");
        for (int i = 0; i < len; i++) out.append(chars.charAt(ThreadLocalRandom.current().nextInt(chars.length())));
        return out.toString();
    }

    @EventHandler public void onJoin(PlayerJoinEvent e) {
        Player joining = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(this, () -> {
            for (Player hidden : Bukkit.getOnlinePlayers()) {
                if (!hidden.equals(joining) && active.contains(hidden.getUniqueId())) applyIncognito(hidden);
            }
            if (active.contains(joining.getUniqueId())) applyIncognito(joining);
        }, 2L);
    }

    @EventHandler public void onQuit(PlayerQuitEvent e) {
        // Keep UUID, alias and selected skin in config so the mode survives reconnects.
        saveState();
    }

    @SuppressWarnings("deprecation")
    @EventHandler public void onChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        if (active.contains(p.getUniqueId()) && hiddenNames.contains(p.getUniqueId())) e.setFormat("<" + aliases.getOrDefault(p.getUniqueId(), "Anon") + "> %2$s");
    }

    public boolean isNameHidden(Player p) { return hiddenNames.contains(p.getUniqueId()); }
    public boolean isSkinHidden(Player p) { return hiddenSkins.contains(p.getUniqueId()); }
    public String getAlias(Player p) { return aliases.getOrDefault(p.getUniqueId(), p.getName()); }

    private String msg(String s) { return ChatColor.translateAlternateColorCodes('&', s == null ? "" : s); }
}
