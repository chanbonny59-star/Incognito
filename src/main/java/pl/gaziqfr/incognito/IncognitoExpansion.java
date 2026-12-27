package pl.gaziqfr.incognito;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class IncognitoExpansion extends PlaceholderExpansion {
    private final IncognitoPlugin plugin;
    public IncognitoExpansion(IncognitoPlugin plugin) { this.plugin = plugin; }
    @Override public @NotNull String getIdentifier() { return "incognito"; }
    @Override public @NotNull String getAuthor() { return "GaziqFr"; }
    @Override public @NotNull String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }
    @Override public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) return "";
        return switch (params.toLowerCase()) {
            case "status", "nickname_status" -> plugin.isNameHidden(player) ? "TAK" : "NIE";
            case "nickname" -> plugin.getAlias(player);
            case "skin_status" -> plugin.isSkinHidden(player) ? "TAK" : "NIE";
            default -> null;
        };
    }
}
