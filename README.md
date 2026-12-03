# JustTPA for Fabric

Fabric port of [JustTPA](https://github.com/JustPlayerDE/just-tpa) by JustPlayer, a simple TPA plugin for Paper/Spigot.
Server-side only: vanilla clients can join, and it also works in singleplayer/LAN.

Supported Minecraft versions: **1.21–1.21.1**, **1.21.11**, **26.3**.

Requires [Fabric API](https://modrinth.com/mod/fabric-api). The [fabric-permissions-api](https://github.com/lucko/fabric-permissions-api) is bundled, so LuckPerms and other permission mods work out of the box.

## Commands

| Command | Permission | Default |
|---|---|---|
| `/tpa <player>`: request to teleport to a player | `justplayer.tpa.request` | everyone |
| `/tpahere <player>`: request a player to teleport to you | `justplayer.tpa.here` | everyone |
| `/tpaccept [player]`: accept the latest (or that player's) request | `justplayer.tpa.accept` | everyone |
| `/tpadeny [player]`: deny a request | `justplayer.tpa.deny` | everyone |
| `/tpacancel`: cancel your outgoing request | `justplayer.tpa.cancel` | everyone |
| `/tpareturn`, `/return`: go back to where you were before your last teleport | `justplayer.tpa.return` | everyone |
| `/tpareload`: reload the config | `justplayer.tpa.reload` | op |

## Other permissions

| Permission | Default |
|---|---|
| `justplayer.tpa.world.same`: teleport within the same dimension | everyone |
| `justplayer.tpa.world.other`: teleport across dimensions | everyone |
| `justplayer.tpa.wait.bypass`: skip the teleport wait time | op |
| `justplayer.tpa.return-timeout.bypass`: `/tpareturn` never times out | op |

Without a permission mod, "op" means permission level 2.

## Config

`config/justtpa.json` is created on first start. Keys match the original `config.yml`:

| Key | Default | Meaning |
|---|---|---|
| `tpa.timeout` | 60 | Seconds to accept a request |
| `tpa.return-timeout` | 60 | Seconds `/tpareturn` stays available (0 = forever) |
| `tpa.wait` | 0 | Seconds to stand still before teleporting. Moving to another block or taking damage cancels it. 0 disables |
| `tpa.cooldowns.tpa` / `tpa.cooldowns.tpaHere` | 60 | Seconds between requests |
| `tpa.check-target-position.enabled` | true | Validate the target location |
| `tpa.check-target-position.max-retries` | 15 | Retries (once a second) while the target is unsafe; 0 fails instantly, -1 retries forever |
| `tpa.check-target-position.checks.world-ceiling.enabled` / `.buffer` | true / 2 | Reject targets within N blocks of the build limit (e.g. Nether roof) |
| `tpa.check-target-position.checks.solid-ground` | true | Require solid ground |
| `tpa.check-target-position.checks.room-to-stand` | true | Require space for feet and head |
| `tpa.check-target-position.checks.nearby-harmful` | true | Reject lava/fire nearby |
| `tpa.verbose` | false | Debug logging |
| `features.tpa` / `features.tpa-here` / `features.tpa-return` | true | Feature toggles |
| `messages.*` | | All player-facing text. `§` color codes work |

Run `/tpareload` after editing.

## Differences from the Paper plugin

- bStats and the update checker are removed (Bukkit-only).
- The config is JSON instead of YAML.
- Request processing runs on the server thread every 20 ticks instead of on an async timer.

## Building

```bash
JAVA_HOME=/path/to/jdk-25 ./gradlew build             # jars in versions/<mc>/build/libs
./gradlew :26.3:runGameTest :1.21.11:runGameTest      # in-game tests
```

## Branches

- `fabric` (default): the Fabric port.
- `master`: mirrors upstream. Upstream changes are merged into `fabric` and ported there.

## License

MIT, same as upstream. Original work © 2023 Justin Klüver.
