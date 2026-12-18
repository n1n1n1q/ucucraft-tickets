# Testing and known bugs

This file feeds the repo's GitHub issues. Each `###` entry under **Known bugs** becomes a Bug issue, and each one under **To test** a Testing issue. After adding entries, run `python3 scripts/sync_issues.py <path to this checkout>` from [ucucraft/.github](https://github.com/ucucraft/.github). It opens the missing issues and writes their numbers after the headings. When an issue is closed, remove its entry.

## Known bugs

No known bugs. The 38-check headless run on 2026-12-18 passed after the restart duplicate was fixed.

## To test

### Staff chats in real Telegram: groups, privacy mode and forum topics · #2

**Kind:** Needs testing · **Environment:** a test bot, a private supergroup with topics, the scratch server

Only a fake Bot API has been used so far.

- [ ] With privacy mode on, the bot sees replies to its messages and `/list`, `/view`, `/close`, `/reopen`, `/reply` in a group
- [ ] A type with `chat-id` and `topic-id` posts into that topic, and replies inside the topic reach the player
- [ ] Photos sent by players arrive in the staff chat; a staff photo reply reaches the player
- [ ] **Close** and **Reopen** buttons work for every member of the chat
- [ ] Messages near Telegram's limits (4000 characters of text, 1000 of caption) are cut, not rejected

### Players with several linked accounts · #3

**Kind:** Needs testing · **Environment:** UcucraftAuth with two Minecraft accounts linked to one Telegram user

Not covered by the automated run.

- [ ] **New ticket** asks which account, and the ticket shows under that account's `/ticket list` in game
- [ ] **My tickets** lists the tickets of both accounts
- [ ] `/ticket` replies from staff reach the shared Telegram chat

### Player drafts: cancel, expiry and stray messages · #4

**Kind:** Needs testing

- [ ] `/cancel` in the middle of a new ticket or a reply stops it
- [ ] A draft left alone for 30 minutes expires; the next message is not turned into a ticket
- [ ] A message sent without starting a ticket shows the menu instead of opening one
- [ ] With `telegram.players.allow-guests: false`, an unlinked user is told to link through Auth first

### No duplicate tickets after a restart with real Telegram · #5

**Kind:** Needs testing

The bot confirms its last batch of updates when it stops. This was checked against the fake API.

- [ ] Send a ticket, restart the server within a few seconds, and confirm only one ticket exists
- [ ] Stop the server while Telegram is unreachable; on the next start, at most the last batch comes again

### In game: types, tab completion and Ukrainian text · #6

**Kind:** Needs testing · **Environment:** real 26.4 client

- [ ] `/ticket types` entries are clickable and fill in `/ticket create <type> `
- [ ] Tab completion offers types after `create`, `new` and `open`
- [ ] `/ticket open bug` lists only bugs for staff
- [ ] With `language: uk`, every message and type name reads well in game and in Telegram
