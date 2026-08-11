package com.ucucraft.tickets.telegram;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.logging.Logger;

/** Thin wrapper over the Telegram Bot HTTP API using the JDK HttpClient. */
public class TelegramClient {

    private final String token;
    private final Logger logger;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public TelegramClient(String token, Logger logger) {
        this.token = token;
        this.logger = logger;
    }

    private String base() {
        return "https://api.telegram.org/bot" + token + "/";
    }

    /** Sends a message without blocking the caller. */
    public void sendMessageAsync(String chatId, String text) {
        String url = base() + "sendMessage?chat_id=" + enc(chatId) + "&text=" + enc(text);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        http.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                .exceptionally(ex -> {
                    logger.warning("Telegram sendMessage failed: " + ex.getMessage());
                    return null;
                });
    }

    /** Long-poll for updates. Blocks up to timeout seconds. Returns the "result" array. */
    public JsonArray getUpdates(long offset, int timeoutSeconds) throws Exception {
        String url = base() + "getUpdates?timeout=" + timeoutSeconds + "&offset=" + offset;
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSeconds + 10L))
                .GET()
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        JsonObject body = JsonParser.parseString(response.body()).getAsJsonObject();
        if (!body.get("ok").getAsBoolean()) {
            throw new IllegalStateException("Telegram API error: " + response.body());
        }
        return body.getAsJsonArray("result");
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
