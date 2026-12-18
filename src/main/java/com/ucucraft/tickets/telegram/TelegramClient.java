package com.ucucraft.tickets.telegram;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.logging.Logger;

/** The Telegram Bot API methods the plugin uses, as JSON POSTs over the JDK HTTP client. */
public class TelegramClient {

    /** An inline keyboard button and the callback data it sends back. */
    public record Button(String text, String data) {
    }

    private final String base;
    private final Logger logger;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public TelegramClient(String apiUrl, String token, Logger logger) {
        String url = apiUrl == null || apiUrl.isBlank() ? "https://api.telegram.org" : apiUrl.strip();
        if (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        this.base = url + "/bot" + token + "/";
        this.logger = logger;
    }

    /** The bot's @username without the @. Blocks. */
    public String username() throws IOException, InterruptedException {
        return call("getMe", new JsonObject(), 15).getAsJsonObject().get("username").getAsString();
    }

    /** Long-poll for messages and button presses. Blocks up to timeout seconds. */
    public JsonArray getUpdates(long offset, int timeoutSeconds) throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        body.addProperty("offset", offset);
        body.addProperty("timeout", timeoutSeconds);
        JsonArray allowed = new JsonArray();
        allowed.add("message");
        allowed.add("callback_query");
        body.add("allowed_updates", allowed);
        return call("getUpdates", body, timeoutSeconds + 15).getAsJsonArray();
    }

    /** Sends a message without blocking the caller. */
    public void sendMessageAsync(String chatId, String text) {
        send(chatId, 0, text, List.of());
    }

    /**
     * Sends plain text to a chat, into forum topic {@code topic} when it is not 0, with inline
     * buttons when {@code rows} is not empty. Completes with the message id, or null on failure.
     */
    public CompletableFuture<Long> send(String chatId, int topic, String text, List<List<Button>> rows) {
        JsonObject body = target(chatId, topic);
        body.addProperty("text", text.length() > 4000 ? text.substring(0, 4000) + "…" : text);
        JsonObject preview = new JsonObject();
        preview.addProperty("is_disabled", true);
        body.add("link_preview_options", preview);
        markup(body, rows);
        return async("sendMessage", body).thenApply(TelegramClient::messageId);
    }

    /** Sends a photo already on Telegram's servers (by file id) with an optional caption. */
    public CompletableFuture<Long> sendPhoto(String chatId, int topic, String fileId, String caption, List<List<Button>> rows) {
        JsonObject body = target(chatId, topic);
        body.addProperty("photo", fileId);
        if (caption != null && !caption.isEmpty()) {
            body.addProperty("caption", caption.length() > 1000 ? caption.substring(0, 1000) + "…" : caption);
        }
        markup(body, rows);
        return async("sendPhoto", body).thenApply(TelegramClient::messageId);
    }

    /** Stops the spinner on a pressed button, with a short notice when text is not null. */
    public void answer(String callbackId, String text) {
        JsonObject body = new JsonObject();
        body.addProperty("callback_query_id", callbackId);
        if (text != null) {
            body.addProperty("text", text);
        }
        async("answerCallbackQuery", body);
    }

    /** Removes the buttons under a message, so a pressed choice can't be pressed again. */
    public void clearButtons(String chatId, long messageId) {
        JsonObject body = new JsonObject();
        body.addProperty("chat_id", chatId);
        body.addProperty("message_id", messageId);
        body.add("reply_markup", keyboard(List.of()));
        async("editMessageReplyMarkup", body);
    }

    private static JsonObject target(String chatId, int topic) {
        JsonObject body = new JsonObject();
        body.addProperty("chat_id", chatId);
        if (topic != 0) {
            body.addProperty("message_thread_id", topic);
        }
        return body;
    }

    private static void markup(JsonObject body, List<List<Button>> rows) {
        if (rows != null && !rows.isEmpty()) {
            body.add("reply_markup", keyboard(rows));
        }
    }

    private static JsonObject keyboard(List<List<Button>> rows) {
        JsonArray keyboard = new JsonArray();
        for (List<Button> row : rows) {
            JsonArray line = new JsonArray();
            for (Button b : row) {
                JsonObject button = new JsonObject();
                button.addProperty("text", b.text());
                button.addProperty("callback_data", b.data());
                line.add(button);
            }
            keyboard.add(line);
        }
        JsonObject markup = new JsonObject();
        markup.add("inline_keyboard", keyboard);
        return markup;
    }

    private static Long messageId(JsonElement result) {
        return result != null && result.isJsonObject() ? result.getAsJsonObject().get("message_id").getAsLong() : null;
    }

    private CompletableFuture<JsonElement> async(String method, JsonObject body) {
        return http.sendAsync(request(method, body, 20), HttpResponse.BodyHandlers.ofString())
                .thenApply(r -> {
                    try {
                        return result(r.body());
                    } catch (IOException e) {
                        throw new CompletionException(e);
                    }
                })
                .exceptionally(e -> {
                    Throwable cause = e instanceof CompletionException && e.getCause() != null ? e.getCause() : e;
                    logger.warning("Telegram " + method + " failed: "
                            + (cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage()));
                    return null;
                });
    }

    private JsonElement call(String method, JsonObject body, int timeoutSeconds) throws IOException, InterruptedException {
        return result(http.send(request(method, body, timeoutSeconds), HttpResponse.BodyHandlers.ofString()).body());
    }

    private HttpRequest request(String method, JsonObject body, int timeoutSeconds) {
        return HttpRequest.newBuilder(URI.create(base + method))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
    }

    private static JsonElement result(String response) throws IOException {
        JsonObject json;
        try {
            json = JsonParser.parseString(response).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("not a Bot API answer");
        }
        if (!json.has("ok") || !json.get("ok").getAsBoolean()) {
            String code = json.has("error_code") ? json.get("error_code").getAsString() + " " : "";
            throw new IOException(code + (json.has("description") ? json.get("description").getAsString() : "unknown error"));
        }
        return json.get("result");
    }
}
