package com.ucucraft.tickets.identity;

import java.util.List;
import java.util.UUID;
import net.ucucraft.auth.api.AuthApi;
import org.bukkit.Bukkit;

/**
 * Telegram links from UcucraftAuth. Load this class only when Auth is installed: it names Auth's
 * API, which is absent otherwise.
 */
public final class AuthIdentity implements Identity {
    private final AuthApi api;

    private AuthIdentity(AuthApi api) {
        this.api = api;
    }

    /** Auth's links, or {@link Identity#NONE} when its service is not registered. */
    public static Identity create() {
        AuthApi api = Bukkit.getServicesManager().load(AuthApi.class);
        return api == null ? NONE : new AuthIdentity(api);
    }

    @Override
    public List<Account> accountsOf(long telegramUserId) {
        return api.accountsOf(telegramUserId).stream().map(l -> new Account(l.uuid(), l.name())).toList();
    }

    @Override
    public Long telegramOf(UUID player) {
        return api.telegramOf(player);
    }

    @Override
    public boolean available() {
        return true;
    }
}
