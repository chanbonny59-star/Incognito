package pl.gaziqfr.incognito;

import net.skinsrestorer.api.SkinsRestorer;
import net.skinsrestorer.api.SkinsRestorerProvider;
import net.skinsrestorer.api.property.SkinProperty;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Optional bridge to the public SkinsRestorer API.
 * This class is only loaded when the SkinsRestorer plugin is enabled.
 */
final class SkinRestorerHook {
    private final IncognitoPlugin plugin;
    private final SkinsRestorer api;

    SkinRestorerHook(IncognitoPlugin plugin) {
        this.plugin = plugin;
        this.api = SkinsRestorerProvider.get();
    }

    void applyRandomSkin(Player player, List<String> candidates,
                         Consumer<String> success, Consumer<String> failure) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String lastError = "Brak profilu z publicznym skinem.";
            for (String name : candidates) {
                if (name == null || !name.matches("[A-Za-z0-9_]{3,16}")) continue;
                try {
                    Optional<?> result = api.getSkinStorage().findOrCreateSkinData(name);
                    if (result.isEmpty()) {
                        lastError = name + ": brak danych skina";
                        continue;
                    }
                    Object skinData = result.get();
                    SkinProperty property = (SkinProperty) skinData.getClass()
                            .getMethod("getProperty").invoke(skinData);
                    if (property == null || property.getValue() == null || property.getValue().isBlank()) {
                        lastError = name + ": profil bez tekstury";
                        continue;
                    }
                    String selected = name;
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        if (!player.isOnline()) return;
                        try {
                            api.getSkinApplier(Player.class).applySkin(player, property);
                            success.accept(selected);
                        } catch (RuntimeException ex) {
                            failure.accept(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
                        }
                    });
                    return;
                } catch (Exception ex) {
                    Throwable cause = ex;
                    while (cause.getCause() != null) cause = cause.getCause();
                    lastError = name + ": " + (cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage());
                }
            }
            String error = lastError;
            Bukkit.getScheduler().runTask(plugin, () -> failure.accept(error));
        });
    }
}
