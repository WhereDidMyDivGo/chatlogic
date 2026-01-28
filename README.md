# ChatLogic

Rule-based chat automation for Fabric.

## Features

- Triggers on incoming chat or game messages
- Sends chat messages or commands
- Random response selection
- Random delay range per rule
- Config GUI via Mod Menu + Cloth Config

## Dependencies

- Minecraft 1.21.x (Fabric Loader)
- Fabric API
- Cloth Config
- Mod Menu (optional, but recommended to open the config menu)

## Rule syntax

One rule per line:

`match -> resp1|resp2|resp3 @min-max`

Examples:

- `apple -> orange @100-500`
- `hello -> hi|yo|sup @200-800`
- `joined the game -> welcome @500-500`

If the response starts with `/`, it is sent as a command.

## Config

Open:
Pause Menu -> Mods -> ChatLogic -> Configure

Or edit:
`.minecraft/config/chatlogic.json`

## Build

```powershell
.\gradlew build
```
