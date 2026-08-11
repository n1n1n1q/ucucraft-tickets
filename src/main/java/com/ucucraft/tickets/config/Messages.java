package com.ucucraft.tickets.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Loads a language file from lang/&lt;language&gt;.yml and turns keyed strings
 * into Adventure components. Every user-facing string lives here.
 */
public class Messages {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private YamlConfiguration lang;
    private String prefix;

    public Messages(Plugin plugin, String language, String prefix) {
        reload(plugin, language, prefix);
    }

    /** Reloads the language file in place so held references stay valid after a config reload. */
    public void reload(Plugin plugin, String language, String prefix) {
        this.prefix = prefix == null ? "" : prefix;
        this.lang = loadLanguage(plugin, language);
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
        }
        return config;
    }

    /** Raw string for a key with {placeholder} replacements, no prefix, no colouring. */
    public String raw(String key, String... replacements) {
        String value = lang.getString(key, key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            value = value.replace("{" + replacements[i] + "}", replacements[i + 1]);
        }
        return value;
    }

    /** Prefixed, coloured component ready to send to a player or console. */
    public Component get(String key, String... replacements) {
        return LEGACY.deserialize(prefix + raw(key, replacements));
    }

    /** Coloured component without the plugin prefix (for list lines etc.). */
    public Component line(String key, String... replacements) {
        return LEGACY.deserialize(raw(key, replacements));
    }

    public Component color(String legacyText) {
        return LEGACY.deserialize(legacyText);
    }
}
