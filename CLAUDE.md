# UCUCraft Tickets agent guide

Paper plugin (Paper 26.4, Java 25): support tickets of configurable types, opened in game or in a private chat with a Telegram bot, answered by staff from Minecraft or Telegram staff chats.

- `TicketManager` owns tickets and is thread-safe; listeners (`InGameNotifier`, `TelegramNotifier`) may be called from the Telegram thread. `InGameNotifier` hops to the main thread itself.
- Types are `TicketType` records read live from `config.yml` `types:`; names and hints are `type-<id>` and `type-<id>-hint` in the language files (`TypesTest` checks both languages). A ticket's type and source default to `other` and `game`, so old `tickets.json` files keep loading.
- `telegram/TelegramBot` serves staff chats (commands, Close/Reopen buttons, replies to a bot message about `#<id>` become staff comments) and players in private chats (a small per-user draft: type → account → text, or reply). Every message that refers to a ticket must contain `#<id>`: replies are matched by it.
- `identity/` hides UcucraftAuth: `AuthIdentity` names Auth's API and is only loaded when Auth is enabled; without it everything works with Telegram users as guests. Keep any other Auth reference out of the rest of the code.
- The bot token must differ from Auth's. `telegram.api-url` points at a fake Bot API for tests.
- Build from this checkout with Java 25 and `sh gradlew build`. The sibling `../ucucraft-auth` is a composite build.

[Plugin configuration](src/main/resources/config.yml) · [Plugin conventions](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md) · [Workspace map](https://github.com/ucucraft/ucucraft-map/blob/main/WORKSPACE_MAP.md)

- Known bugs and what is still to test live in [TESTING.md](TESTING.md), one GitHub issue per entry. Add an entry when you find a bug or leave something untested, then run `scripts/sync_issues.py` from ucucraft/.github to open its issue.
