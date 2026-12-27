# Incognito

**Incognito** is a lightweight Paper plugin by GaziqFr for Minecraft 1.21+ (Java 21).

## Dependency
No additional plugins are required. Incognito uses the Bukkit/Paper API only.

## Current features
- Toggle Incognito with `/incognito` or the GUI.
- Random alias generation.
- Alias displayed as the player's custom name above their character.
- Alias in the single real TAB entry (no fake duplicate entry).
- Alias in chat.
- State, alias and selected skin choice are persisted across restarts.

## Current limitations
The Bukkit-only implementation does **not** replace the player's actual GameProfile or skin texture. The configured random skin names are currently stored as selections but are not applied to the player. A full profile/skin disguise and packet-level self-disguise are not implemented yet.

## Commands
- `/incognito` — open the toggle menu.
- `/incognito on` — enable.
- `/incognito off` — disable.
- `/incognito reload` — reload configuration (admin permission).

## Permissions
- `incognito.use` — default: true.
- `incognito.admin` — default: op.

## Build
```bash
mvn --batch-mode clean verify
```

The output JAR is `target/Incognito.jar`.
