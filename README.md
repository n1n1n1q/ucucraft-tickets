# UCUCraft Tickets

In-game support tickets with staff permissions and an optional Telegram integration for Paper. Players open tickets in game. Staff can manage them from Minecraft or Telegram. Requires Paper 26.4 and Java 25.

## Features

- Players create, list, view and comment on their own tickets.
- Staff view every ticket and can close, reopen, assign and comment.
- Admins are alerted about open tickets when they join.
- Permission nodes are configurable, so LuckPerms controls who sees what.
- Optional Telegram bot: pushes events and accepts management commands.
- Everything user-facing lives in per-language files (`lang/en.yml`, `lang/uk.yml`).
- Tickets persist to `plugins/UcucraftTickets/tickets.json`.

## Build

```bash
gradle build
```

The plugin jar is written to `build/libs/ucucraft-tickets-0.9.0.jar`.
Drop it into your server's `plugins/` folder and restart.

## Commands

All under `/ticket` (alias `/tickets`).

| Command | Permission | Description |
|---|---|---|
| `/ticket help` | `use` | List the commands you can use |
| `/ticket create <message>` | `use` | Open a new ticket |
| `/ticket list` | `use` | List your tickets |
| `/ticket view <id>` | `use` / owner | View a ticket |
| `/ticket comment <id> <message>` | `use` / owner | Add a comment |
| `/ticket close <id>` | owner (if enabled) or `admin` | Close a ticket |
| `/ticket open` | `admin` | List all open tickets |
| `/ticket reopen <id>` | `admin` | Reopen a ticket |
| `/ticket assign <id> [player]` | `admin` | Assign (`none` to clear) |
| `/ticket reload` | `admin` | Reload config and language |

## Permissions

| Permission | Default | Grants |
|---|---|---|
| `ucucraft.tickets.use` | true | Create and manage your own tickets |
| `ucucraft.tickets.admin` | op | Manage all tickets |
| `ucucraft.tickets.notify` | op | In-game ticket notifications |

The nodes can be renamed under `permissions:` in `config.yml`; keep the defaults unless a permission plugin setup needs otherwise.

## Messages

Chat messages use the `[Tickets]` prefix in dark aqua (`[Тікети]` in Ukrainian). The plugin sends nothing to the action bar, boss bar or titles, and follows the [plugin conventions](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md) with no exceptions. `lang/en.yml` and `lang/uk.yml` hold every message in MiniMessage, including the Telegram texts (`tg-*`, sent as plain text). Text that players type is inserted literally, so ticket messages cannot carry formatting. New keys are added to an existing language file on startup and edited values are kept. Telegram messages start with `telegram.prefix` from `config.yml`.

## Telegram

Enable it in `config.yml` under `telegram:` with your `bot-token` and `chat-id`.
Only messages from the configured chat are accepted. Bot commands:

```
/list            list open tickets
/view <id>       ticket details
/close <id>      close a ticket
/reopen <id>     reopen a ticket
/reply <id> ...  add a comment the player sees in-game
```

## Project layout

```
config/     config + language loading
model/      Ticket, Comment, enums
storage/    JSON persistence
manager/    TicketManager + event listener interface
command/    /ticket command
listener/   admin join alerts
notify/     in-game notifications
telegram/   bot, HTTP client, notifier
```
