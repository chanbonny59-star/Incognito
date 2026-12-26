package pl.gaziqfr.incognito;

/*
 * Incognito
 * Copyright (c) 2026 GaziqFr
 * All rights reserved.
 */

import me.libraryaddict.disguise.DisguiseAPI;
import me.libraryaddict.disguise.disguisetypes.PlayerDisguise;
import net.skinsrestorer.api.SkinsRestorer;
import net.skinsrestorer.api.SkinsRestorerProvider;
import net.skinsrestorer.api.property.InputDataResult;
import net.skinsrestorer.api.property.SkinProperty;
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
    private SkinsRestorer skins;

    @Override public void onEnable() {
        saveDefaultConfig();
        skins = SkinsRestorerProvider.get();
        loadState();
        Bukkit.getPluginManager().registerEvents(this, this);
        for (Player p : Bukkit.getOnlinePlayers()) if (active.contains(p.getUniqueId())) {
            applyIncognito(p);
        }
        getLogger().info("Incognito by GaziqFr enabled.");
    }

    @Override public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) restorePresentation(p);
        saveState();
    }

    private void loadState() {
        active.clear(); aliases.clear(); selectedSkins.clear();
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
        FileConfiguration c = getConfig();
        int size = Math.max(9, Math.min(54, c.getInt("gui.size", 27)));
        size = ((size + 8) / 9) * 9;
        Inventory inv = Bukkit.createInventory(null, size, msg(c.getString("gui.title", "&8Incognito")));
        boolean on = active.contains(p.getUniqueId());
        String path = on ? "gui.enabled-item" : "gui.disabled-item";
        Material mat = Material.matchMaterial(c.getString(path + ".material", on ? "LIME_DYE" : "GRAY_DYE"));
        ItemStack item = new ItemStack(mat == null ? Material.GRAY_DYE : mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(msg(c.getString(path + ".name", "&eIncognito")));
            meta.setLore(c.getStringList(path + ".lore").stream().map(this::msg).toList());
            item.setItemMeta(meta);
        }
        inv.setItem(size / 2, item);
        p.openInventory(inv);
    }

    @EventHandler public void onMenuClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!e.getView().getTitle().equals(msg(getConfig().getString("gui.title", "&8Incognito")))) return;
        e.setCancelled(true);
        if (e.getRawSlot() != e.getView().getTopInventory().getSize() / 2) return;
        if (active.contains(p.getUniqueId())) disable(p); else enable(p);
        p.closeInventory();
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
        restoreSkin(p);
        saveState();
        p.sendMessage(msg("&cWyłączono Incognito."));
    }

    private void applyIncognito(Player hidden) {
        UUID id = hidden.getUniqueId();
        String alias = aliases.computeIfAbsent(id, key -> makeAlias());
        hidden.setPlayerListName(msg("&7" + alias));
        hidden.setDisplayName(alias);

        // A player disguise changes the skin and the overhead name in client packets.
        // Admins are excluded from the disguise and therefore see the real player.
        List<Player> admins = Bukkit.getOnlinePlayers().stream()
                .filter(viewer -> !viewer.equals(hidden))
                .filter(viewer -> viewer.hasPermission(getConfig().getString("settings.bypass-permission", "incognito.admin")))
                .toList();

        DisguiseAPI.undisguiseToAll(hidden);
        PlayerDisguise disguise = new PlayerDisguise(alias);
        String skin = selectedSkins.getOrDefault(id, hidden.getName());
        disguise.setSkin(skin);
        disguise.setName(alias);
        disguise.setNameVisible(true);
        disguise.getWatcher().setDisplayedInTab(true);
        disguise.setViewSelfDisguise(true);
        DisguiseAPI.disguiseToPlayers(hidden, disguise, admins);
    }

    private void restorePresentation(Player p) {
        DisguiseAPI.undisguiseToAll(p);
        for (Player viewer : Bukkit.getOnlinePlayers()) if (!viewer.equals(p)) viewer.showPlayer(this, p);
        p.setPlayerListName(p.getName());
        p.setDisplayName(p.getName());
    }

    private void applySkin(Player player, String skinName) {
        UUID id = player.getUniqueId();
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            try {
                Optional<InputDataResult> found = skins.getSkinStorage().findOrCreateSkinData(skinName);
                if (found.isEmpty()) {
                    getLogger().warning("Skin not found: " + skinName);
                    return;
                }
                SkinProperty property = found.get().getProperty();
                Bukkit.getScheduler().runTask(this, () -> {
                    Player online = Bukkit.getPlayer(id);
                    if (online == null || !active.contains(id)) return;
                    skins.getSkinApplier(Player.class).applySkin(online, property);
                });
            } catch (Exception ex) {
                getLogger().warning("Could not apply skin '" + skinName + "': " + ex.getMessage());
            }
        });
    }

    private void restoreSkin(Player p) {
        UUID id = p.getUniqueId();
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            try {
                Bukkit.getScheduler().runTask(this, () -> {
                    Player online = Bukkit.getPlayer(id);
                    if (online == null || active.contains(id)) return;
                    try { skins.getPlayerStorage(); skins.getSkinApplier(Player.class).applySkin(online); }
                    catch (Exception ex) { getLogger().warning("Could not restore skin for " + online.getName() + ": " + ex.getMessage()); }
                });
            } catch (IllegalStateException ignored) {}
        });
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
            String bypass = getConfig().getString("settings.bypass-permission", "incognito.admin");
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
        if (active.contains(p.getUniqueId())) e.setFormat("<" + aliases.getOrDefault(p.getUniqueId(), "Anon") + "> %2$s");
    }

    private String msg(String s) { return ChatColor.translateAlternateColorCodes('&', s == null ? "" : s); }
}
