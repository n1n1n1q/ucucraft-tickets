package com.ucucraft.tickets.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Loads a language file from lang/&lt;language&gt;.yml (MiniMessage) and turns keyed strings into
 * Adventure components. Every user-facing string lives here. Placeholder values are inserted as
 * plain text, so player-written ticket text cannot add formatting; only {@code status}, which comes
 * from the language file itself, is parsed. Keys missing from the server copy are added on load.
 */
public class Messages {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final java.util.Set<String> PARSED = java.util.Set.of("status");

    private YamlConfiguration lang;
    private String prefix;

    public Messages(Plugin plugin, String language) {
        reload(plugin, language);
    }

    /** Reloads the language file in place so held references stay valid after a config reload. */
    public void reload(Plugin plugin, String language) {
        this.lang = loadLanguage(plugin, language);
        this.prefix = lang.getString("prefix", "");
    }

    private YamlConfiguration loadLanguage(Plugin plugin, String language) {
        String resource = "lang/" + language + ".yml";
        File file = new File(plugin.getDataFolder(), resource);
        if (!file.exists()) {
            // Copy the bundled default if present, otherwise fall back to en.
            if (plugin.getResource(resource) != null) {
                plugin.saveResource(resource, false);
            } else {
                plugin.getLogger().warning("Language '" + language + "' not found, falling back to en.");
                resource = "lang/en.yml";
                file = new File(plugin.getDataFolder(), resource);
                if (!file.exists() && plugin.getResource(resource) != null) {
                    plugin.saveResource(resource, false);
                }
            }
        }

        YamlConfiguration config = file.exists()
                ? YamlConfiguration.loadConfiguration(file)
                : new YamlConfiguration();

        // Layer bundled defaults so new keys never break an old file.
        InputStream defaults = plugin.getResource(resource);
        if (defaults != null) {
            config.setDefaults(YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defaults, StandardCharsets.UTF_8)));
            if (file.exists()) {
                config.options().copyDefaults(true);
                try {
                    config.save(file);
                } catch (java.io.IOException e) {
                    plugin.getLogger().warning("Could not update " + file + ": " + e.getMessage());
                }
            }
        }
        return config;
    }

    /** Plain text for a key with &lt;placeholder&gt; replacements and no prefix, for Telegram. */
    public String raw(String key, String... replacements) {
        String value = lang.getString(key, key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            value = value.replace("<" + replacements[i] + ">", replacements[i + 1]);
        }
        return value;
    }

    /** Prefixed component ready to send to a player or console. */
    public Component get(String key, String... replacements) {
        return MM.deserialize(prefix + lang.getString(key, key), resolvers(replacements));
    }

    /** Component without the plugin prefix (for list lines etc.). */
    public Component line(String key, String... replacements) {
        return MM.deserialize(lang.getString(key, key), resolvers(replacements));
    }

    private static TagResolver resolvers(String... pairs) {
        TagResolver.Builder builder = TagResolver.builder();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            builder.resolver(PARSED.contains(pairs[i])
                    ? Placeholder.parsed(pairs[i], pairs[i + 1])
                    : Placeholder.unparsed(pairs[i], pairs[i + 1]));
        }
        return builder.build();
    }
}
