package com.ucucraft.tickets.identity;

import java.util.List;
import java.util.UUID;

/** Who a Telegram user is in Minecraft. Backed by UcucraftAuth when it is installed. Any thread. */
public interface Identity {
    record Account(UUID uuid, String name) {}

    /** Minecraft accounts linked to this Telegram user; empty when none or without Auth. */
    List<Account> accountsOf(long telegramUserId);

    /** The Telegram user id linked to this player, or null. */
    Long telegramOf(UUID player);

    /** Whether links come from somewhere (Auth is installed), so "link your account" makes sense. */
    boolean available();

    Identity NONE = new Identity() {
        @Override
        public List<Account> accountsOf(long telegramUserId) {
            return List.of();
        }

        @Override
        public Long telegramOf(UUID player) {
            return null;
        }

        @Override
        public boolean available() {
            return false;
        }
    };
}
