# UCUCraft Tickets

Support tickets for the Sundered Sea. Players open them in game or by talking to a Telegram bot, choose what kind of ticket it is, and staff answer from Minecraft or from their Telegram chats. Requires Paper 26.4 and Java 25. UcucraftAuth is optional: with it, the bot knows which Minecraft account a Telegram user is.

## Ticket types

| Id | Name | What the player is asked to include |
|---|---|---|
| `bug` | Bug | what happened, what they expected, where (coordinates), how to repeat it; a screenshot |
| `country` | Country progression | the country and what is stuck: an era requirement, a claim, the vault, a path or diplomacy |
| `rules` | Rules question | their question |
| `report` | Player report | who did what, where and when; coordinates and screenshots |
| `appeal` | Appeal | which punishment, when, and why it should be lifted |
| `other` | Other | what they need |

Types live under `types:` in `config.yml`, in the order players see them. Their names and hints are `type-<id>` and `type-<id>-hint` in the language files. `other` always exists and is what a ticket without a type becomes, including every ticket saved before types existed.

Each type can send its staff notifications to its own Telegram chat (`chat-id`) and into a forum topic of that chat (`topic-id`). That way bugs can go to the developers, appeals to the moderators, and country progression to whoever runs eras. Types without their own chat use `telegram.chat-id`.

## Players in Telegram

Players open a private chat with the bot:

1. **New ticket** → pick a type → the bot shows the type's hint → send one message. A photo with a caption works too, for bug screenshots.
2. Staff replies arrive in the same chat. **Reply** (or a Telegram reply to any message about the ticket) adds to it, and replying to a closed ticket reopens it. **Close ticket** closes it, if `tickets.allow-user-close` is on.
3. **My tickets** lists their tickets, open ones first.

`/new`, `/tickets`, `/cancel` and `/start` work as typed commands too.

With UcucraftAuth installed, a Telegram user who linked their Minecraft account through it opens tickets as that account, so the ticket shows up under `/ticket list` in game. Someone with several linked accounts picks one. Telegram users with no linked account open tickets under their Telegram name (`telegram.players.allow-guests`, on by default, so banned players can still appeal). With `allow-guests: false` they are told to link first.

Tickets opened in game by a player with a linked Telegram also get staff replies in Telegram (`telegram.players.notify-linked`).

## Staff in Telegram

Every chat in `telegram.chat-id` and the types' `chat-id`s counts as staff. Anyone in those chats can manage tickets, so keep them private.

- New tickets arrive with their type, owner and where they were opened, plus a **Close** button. Photos follow as separate messages.
- **Reply to any message about a ticket** to answer the player: the reply goes to their Telegram and to them in game. Photos work too. In a group with the bot's privacy mode on, the bot still sees replies to its own messages.
- Commands: `/list [type]`, `/types`, `/view <id>`, `/close <id>`, `/reopen <id>`, `/reply <id> <text>`.

The bot must have a token of its own. Telegram lets only one program read a bot's messages, so it can't share the UcucraftAuth bot. If it stops while a batch of messages is unread, it confirms that batch on shutdown so nothing opens twice after a restart.

## Commands

All under `/ticket` (alias `/tickets`).

| Command | Permission | What it does |
|---|---|---|
| `/ticket help` | `use` | the commands you can use |
| `/ticket create [type] <message>` | `use` | open a ticket; a first word that names a type picks it, otherwise `other` |
| `/ticket types` | `use` | the types and what to write; click one to start the command |
| `/ticket list` | `use` | your tickets |
| `/ticket view <id>` | `use`, owner | a ticket with its type, comments and photo count |
| `/ticket comment <id> <message>` | `use`, owner | add a comment |
| `/ticket close <id>` | owner (if allowed) or `admin` | close a ticket |
| `/ticket open [type]` | `admin` | open tickets, optionally of one type |
| `/ticket reopen <id>` | `admin` | reopen a ticket |
| `/ticket assign <id> [player]` | `admin` | assign it (`none` clears) |
| `/ticket reload` | `admin` | reload config and language and restart the bot |

## Permissions

| Permission | Default | What it allows |
|---|---|---|
| `ucucraft.tickets.use` | everyone | create and manage your own tickets |
| `ucucraft.tickets.admin` | op | manage every ticket |
| `ucucraft.tickets.notify` | op | in-game notices of new tickets and player replies |

The node names can be changed under `permissions:` in `config.yml`.

## Messages

- Prefix `[Tickets]` in dark aqua (`[Тікети]` in Ukrainian). Chat only: nothing in the action bar, boss bar or titles.
- Every message is in `lang/en.yml` and `lang/uk.yml`. The `tg-*` keys and the type names are plain text sent to Telegram, with `telegram.prefix` in front. Text players type is inserted literally, so it can't carry formatting.
- Follows the [plugin conventions](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md) with no exceptions.

## Files

`tickets.json` in the data folder: every ticket with its type, source, owner's Telegram id, photo file ids and comments.

## Building

`sh gradlew build` (Java 25). With `../ucucraft-auth` checked out beside this repo, the build compiles against its API. Otherwise put `ucucraft-auth-0.9.0.jar` in `libs/`.
