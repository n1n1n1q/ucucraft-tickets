# UcuCraft Tickets

In-game support tickets with staff permissions and an optional Telegram integration for Paper. Players open tickets in game. Staff can manage them from Minecraft or Telegram. Requires Paper 26.4 and Java 25.

## Features

- Players create, list, view and comment on their own tickets.
- Staff view every ticket and can close, reopen, assign and comment.
- Admins are alerted about open tickets when they join.
- Permission nodes are configurable, so LuckPerms controls who sees what.
- Optional Telegram bot: pushes events and accepts management commands.
- Everything user-facing lives in per-language files (`lang/en.yml`, `lang/uk.yml`).
- Tickets persist to `plugins/UcuCraftTickets/tickets.json`.

## Build

```bash
gradle build
```

The plugin jar is written to `build/libs/UcuCraftTickets-1.0.0.jar`.
Drop it into your server's `plugins/` folder and restart.

## Commands

All under `/ticket` (alias `/tickets`).

| Command | Permission | Description |
|---|---|---|
| `/ticket create <message>` | `use` | Open a new ticket |
| `/ticket list` | `use` | List your tickets |
| `/ticket view <id>` | `use` / owner | View a ticket |
| `/ticket comment <id> <message>` | `use` / owner | Add a comment |
| `/ticket close <id>` | owner (if enabled) or `admin` | Close a ticket |
| `/ticket open` | `admin` | List all open tickets |
| `/ticket reopen <id>` | `admin` | Reopen a ticket |
| `/ticket assign <id> [player]` | `admin` | Assign (`none` to clear) |
| `/ticket reload` | `admin` | Reload config and language |

## Permissions (configurable in `config.yml`)

| Default node | Purpose |
|---|---|
| `ucucraft.tickets.use` | Create/manage own tickets |
| `ucucraft.tickets.admin` | Manage all tickets |
| `ucucraft.tickets.notify` | Receive in-game notifications |

Rename the nodes in `config.yml` to match your LuckPerms setup.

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
