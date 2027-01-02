package ru.rwvisual;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Base64;

/** Скачивает скин лицензионного игрока по нику с официальных серверов Mojang. */
public final class SkinLoader {
    /** Что показать под полем ввода. */
    public static volatile String status = "";
    /** Имя скачанного файла, который ждёт применения в игровом потоке. */
    public static volatile String ready = "";
    public static volatile boolean readySlim;
    private static volatile boolean busy;

    public static void download(String name) {
        if (busy || !name.matches("[A-Za-z0-9_]{1,16}")) return;
        busy = true;
        status = "Скачиваю...";
        Thread thread = new Thread(() -> {
            try {
                HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
                JsonObject user = json(http, "https://api.mojang.com/users/profiles/minecraft/" + name);
                JsonObject profile = json(http, "https://sessionserver.mojang.com/session/minecraft/profile/"
                        + user.get("id").getAsString());
                String encoded = profile.getAsJsonArray("properties").get(0).getAsJsonObject()
                        .get("value").getAsString();
                JsonObject skin = new Gson().fromJson(
                                new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8), JsonObject.class)
                        .getAsJsonObject("textures").getAsJsonObject("SKIN");
                String url = skin.get("url").getAsString().replace("http://", "https://");
                HttpResponse<byte[]> image = http.send(request(url), HttpResponse.BodyHandlers.ofByteArray());
                if (image.statusCode() != 200 || image.body().length > 200_000) throw new IllegalStateException();
                Files.createDirectories(Skins.FOLDER);
                Files.write(Skins.FOLDER.resolve(name + ".png"), image.body());
                readySlim = skin.has("metadata");
                ready = name + ".png";
                status = "Готово";
            } catch (Exception e) {
                status = "Не нашёл такой скин";
            } finally {
                busy = false;
            }
        }, "MinusVisual-skin");
        thread.setDaemon(true);
        thread.start();
    }

    private static HttpRequest request(String url) {
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).build();
    }

    private static JsonObject json(HttpClient http, String url) throws Exception {
        HttpResponse<String> response = http.send(request(url), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IllegalStateException("код " + response.statusCode());
        return new Gson().fromJson(response.body(), JsonObject.class);
    }
}
