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
import com.destroystokyo.paper.profile.PlayerProfile;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.entity.Entity;
import org.bukkit.Location;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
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
    private final Map<UUID, UUID> aliasDisplays = new HashMap<>();
    private final Map<UUID, String> nameTeams = new HashMap<>();
    private final Map<UUID, BukkitTask> displayTasks = new HashMap<>();
    private final Map<UUID, PlayerProfile> originalProfiles = new HashMap<>();
    private final Set<UUID> skinRequests = new HashSet<>();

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
        for (Player p : Bukkit.getOnlinePlayers()) { restorePresentation(p); restoreSkin(p); }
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
            try {
                UUID id = UUID.fromString(key);
                String alias = getConfig().getString("data.aliases." + key);
                if (alias != null && !alias.startsWith("Anon_") && alias.matches("[A-Za-z0-9_]{3,16}")) aliases.put(id, alias);
            } catch (IllegalArgumentException ignored) {}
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
                removeAliasDisplay(p);
                restoreVanillaNametag(p);
                p.setPlayerListName(p.getName());
                p.setDisplayName(p.getName());
                p.setCustomName(null);
                p.setCustomNameVisible(false);
            }
            saveState();
            openMenu(p);
        } else if (e.getRawSlot() == 15) {
            if (!hiddenSkins.add(id)) {
                hiddenSkins.remove(id);
                restoreSkin(p);
                p.sendMessage(msg("&ePrzywrócono poprzedni skin."));
            } else {
                if (!active.contains(id)) {
                    active.add(id);
                    aliases.putIfAbsent(id, makeAlias());
                }
                applyRandomSkin(p);
            }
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
        hiddenNames.remove(id);
        hiddenSkins.remove(id);
        restorePresentation(p);
        restoreSkin(p);
        saveState();
        p.sendMessage(msg("&cWyłączono Incognito."));
    }

    private void applyIncognito(Player hidden) {
        UUID id = hidden.getUniqueId();
        String alias = aliases.compute(id, (key, old) -> old == null || old.startsWith("Anon_") || !old.matches("[A-Za-z0-9_]{3,16}") ? makeAlias() : old);
        // Use the alias for the single real player-list entry. Do not ask
        // LibsDisguises to add a second fake tab entry.
        if (hiddenNames.contains(id) || active.contains(id)) {
            hidden.setPlayerListName(msg("&7" + alias));
            hidden.setDisplayName(alias);
        }

        // Hide the vanilla nametag through a scoreboard team, then attach
        // a TextDisplay passenger that renders the alias above the player's head.
        if (hiddenSkins.contains(id)) applyRandomSkin(hidden);
        if (hiddenNames.contains(id)) {
            hideVanillaNametag(hidden);
            showAliasAboveHead(hidden, alias);
        } else {
            removeAliasDisplay(hidden);
            restoreVanillaNametag(hidden);
        }
    }


    private void hideVanillaNametag(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        String teamName = "inc_" + player.getUniqueId().toString().replace("-", "").substring(0, 12);
        Team team = board.getTeam(teamName);
        if (team == null) team = board.registerNewTeam(teamName);
        team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
        if (!team.hasEntry(player.getName())) team.addEntry(player.getName());
        nameTeams.put(player.getUniqueId(), teamName);
    }

    private void restoreVanillaNametag(Player player) {
        String teamName = nameTeams.remove(player.getUniqueId());
        if (teamName == null) teamName = "inc_" + player.getUniqueId().toString().replace("-", "").substring(0, 12);
        Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(teamName);
        if (team != null) {
            team.removeEntry(player.getName());
            if (team.getEntries().isEmpty()) team.unregister();
        }
    }

    private void showAliasAboveHead(Player player, String alias) {
        removeAliasDisplay(player);
        // Attach the label as a passenger so the server keeps it in sync with
        // movement. Never teleport a display every tick (that causes jitter).
        TextDisplay display = player.getWorld().spawn(player.getLocation(), TextDisplay.class, entity -> {
            entity.setText(msg("&f" + alias));
            entity.setBillboard(Display.Billboard.CENTER);
            entity.setSeeThrough(false);
            entity.setShadowed(true);
            entity.setDefaultBackground(false);
            entity.setPersistent(false);
            entity.setInvulnerable(true);
            entity.setLineWidth(200);
            entity.setTransformation(new Transformation(
                    new Vector3f(0.0f, 1.65f, 0.0f),
                    new org.joml.Quaternionf(),
                    new Vector3f(1.0f, 1.0f, 1.0f),
                    new org.joml.Quaternionf()));
        });
        player.addPassenger(display);
        aliasDisplays.put(player.getUniqueId(), display.getUniqueId());
    }

    private void removeAliasDisplay(Player player) {
        BukkitTask task = displayTasks.remove(player.getUniqueId());
        if (task != null) task.cancel();
        UUID displayId = aliasDisplays.remove(player.getUniqueId());
        if (displayId == null) return;
        Entity entity = Bukkit.getEntity(displayId);
        if (entity != null) entity.remove();
    }

    private void restorePresentation(Player p) {
        for (Player viewer : Bukkit.getOnlinePlayers()) if (!viewer.equals(p)) viewer.showPlayer(this, p);
        removeAliasDisplay(p);
        restoreVanillaNametag(p);
        p.setPlayerListName(p.getName());
        p.setDisplayName(p.getName());
        p.setCustomName(null);
        p.setCustomNameVisible(false);
    }


    private void applyRandomSkin(Player player) {
        UUID id = player.getUniqueId();
        if (!skinRequests.add(id)) return;
        String skinName = selectedSkins.computeIfAbsent(id, key -> chooseSkin());
        if (skinName == null || skinName.isBlank()) {
            skinRequests.remove(id);
            player.sendMessage(msg("&cBrak nicków skinów w settings.random-skins."));
            return;
        }
        originalProfiles.putIfAbsent(id, player.getPlayerProfile());
        Bukkit.createProfile(skinName).update().whenComplete((skinProfile, error) ->
                Bukkit.getScheduler().runTask(this, () -> {
                    skinRequests.remove(id);
                    if (!player.isOnline() || !hiddenSkins.contains(id)) return;
                    if (error != null || skinProfile == null || !skinProfile.hasTextures()) {
                        getLogger().warning("Nie udało się pobrać skina dla " + skinName + ": " + error);
                        player.sendMessage(msg("&cNie udało się pobrać skina: &f" + skinName));
                        return;
                    }
                    PlayerProfile changed = player.getPlayerProfile();
                    changed.setTextures(skinProfile.getTextures());
                    player.setPlayerProfile(changed);
                    // Re-send the updated player profile/entity to every viewer.
                    for (Player viewer : Bukkit.getOnlinePlayers()) {
                        if (viewer.equals(player)) continue;
                        viewer.hidePlayer(this, player);
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            if (viewer.isOnline() && player.isOnline()) viewer.showPlayer(this, player);
                        }, 2L);
                    }
                    player.sendMessage(msg("&aZmieniono skin na: &f" + skinName));
                }));
    }

    private void restoreSkin(Player player) {
        UUID id = player.getUniqueId();
        PlayerProfile original = originalProfiles.remove(id);
        skinRequests.remove(id);
        if (original != null && player.isOnline()) player.setPlayerProfile(original);
    }

    private String chooseSkin() {
        List<String> pool = getConfig().getStringList("settings.random-skins");
        if (pool.isEmpty()) return null;
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    private String makeAlias() {
        // Human-looking Polish-style aliases, similar to Spoconymaciek_056.
        String[] firstNames = {
                "Spoconymaciek", "Koxu", "Mati", "Kubson", "Pawel", "Kacper",
                "Szymek", "Milosz", "Wojtek", "Bartek", "Franek", "Oskar",
                "Minecraftowy", "Zielony", "Cichy", "Szybki", "Nocny",
                "Krecik", "Bananowy", "Nieogar", "ProMati", "Mroczny"
        };
        String base = firstNames[ThreadLocalRandom.current().nextInt(firstNames.length)];
        String candidate = base + "_" + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
        return candidate.length() <= 16 ? candidate : candidate.substring(0, 16);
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
