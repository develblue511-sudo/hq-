# PvPHQ Tier Tagger

Unofficial client-side Fabric mod for Minecraft 1.21.11. Not affiliated with PvPHQ.

## Status
The source has NOT been compiled against Minecraft or tested in game. Only the `core` package
(config, saved players, web-source parsing) has been compiled and tested.

## Build the jar (no software to install)
1. Create a new repository on github.com.
2. Upload everything in this folder, including the hidden `.github` folder. If it does not upload, use "Add file > Create new file", name it
   `.github/workflows/build.yml` and paste that file's contents.
3. Open the Actions tab, wait for "Build mod", and download `pvphq-tier-tagger-jar`.
4. Put the jar that does not end in `-sources` into `.minecraft/mods`, together with Fabric API.

If the build fails, copy the red error lines back to whoever is helping you.

To build locally instead: install JDK 21 and Gradle 9.2.1, then run `gradle build`.

## Use
- `/pvphq <player>` lookup, `/pvphq config` settings, `/pvphq clear` clear cache
- Settings > Edit player tiers: add, change or delete players
- Key binds for settings and gamemode cycling are under Controls (unbound by default)

## Where tier data comes from
No documented public PvPHQ API was found, so none is built in. Players you add are stored in
`config/pvphqtiers/players.json`:

```json
{
  "somename": { "name": "SomeName", "region": "NA", "notes": "", "tiers": { "sword": "HT3" } }
}
```

`config/pvphqtiers/config.json` holds tiers, their order, gamemodes and options. Edit it while the game is closed.

### Optional web source
If PvPHQ gives you an endpoint and permission to use it, set `source` in config.json:
`url` (https, containing `{name}` or `{uuid}`), `tiersPath`, `gamemodeKey`, `tierKey`, `regionPath`,
`cacheMinutes`. Then restart and turn "Web source" on. Manual entries override web data.
It expects JSON and tier names matching your tier list (add MT1 etc. as tiers if the source uses them).

## Known limits
- Chat tags rely on finding an online player's name near the start of the line, so system
  messages that mention a player can get a tag too.
- Lunar Client is untested. Try it through Lunar's Fabric mod support.
- No Mod Menu button.
