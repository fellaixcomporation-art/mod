package ru.rwvisual;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Панель /near: показывает на экране только то, что ответил сам сервер. */
public final class Near {
    private static final Pattern ANSWER = Pattern.compile(
            "(?iu).*(рядом|поблизости|nearby|никого|\\d+\\s*(м|m|б|блок\\p{L}*)(?!\\p{L})|\\(\\s*\\d+).*");
    private static final List<String> LINES = new ArrayList<>();
    private static long asked;
    private static boolean fresh;
    /** true - запрос автоматический, ответ прячем из чата. */
    private static boolean quiet;

    public static void tick(MinecraftClient client) {
        // только на сервере и только пока панель включена
        if (!Module.NEAR.enabled || !Module.NEAR_AUTO.enabled || client.player == null
                || client.getCurrentServerEntry() == null) {
            return;
        }
        long pause = new long[]{15, 10, 30, 60}[Module.NEAR_AUTO.option] * 1000;
        if (System.currentTimeMillis() - asked >= pause) {
            send();
            quiet = true;
        }
    }

    /** Отправляет команду один раз: по клавише или по таймеру. */
    public static void send() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        Module m = Module.NEAR;
        m.enabled = true;
        String range = m.options[m.option];
        client.player.networkHandler.sendChatCommand(Character.isDigit(range.charAt(0)) ? "near " + range : "near");
    }

    /** Срабатывает и на клавишу, и когда игрок сам пишет /near. */
    public static void onCommand(String command) {
        if (command.equals("near") || command.startsWith("near ")) {
            asked = System.currentTimeMillis();
            fresh = true;
            quiet = false;
        }
    }

    /** Возвращает false, если строку не нужно показывать в чате. */
    public static boolean onMessage(String message) {
        if (System.currentTimeMillis() - asked > 2000) return true;
        boolean matched = false;
        for (String line : message.split("\n")) {
            String clean = line.replaceAll("§.", "").trim();
            // сообщения игроков в чате не трогаем
            if (clean.isEmpty() || clean.contains("»") || clean.contains("⇨") || clean.startsWith("<")
                    || !ANSWER.matcher(clean).matches()) {
                continue;
            }
            matched = true;
            if (fresh) {
                LINES.clear();
                fresh = false;
            }
            // "Рядом: Ник(5м), Ник2(9м)" раскладываем по строкам
            int colon = clean.indexOf(':');
            String list = colon >= 0 && colon < clean.length() - 1 ? clean.substring(colon + 1) : clean;
            for (String part : list.split(",")) {
                if (!part.isBlank() && LINES.size() < 10) LINES.add(part.trim());
            }
        }
        return !(matched && quiet);
    }

    /** Строка про игрока, который сейчас в невидимости. */
    private static boolean invisible(String line) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return false;
        for (var player : client.world.getPlayers()) {
            if (!player.isInvisible()) continue;
            String name = Pattern.quote(player.getGameProfile().getName());
            // имя целиком, чтобы Max не прятал заодно Maxim
            if (Pattern.compile("(?<![A-Za-z0-9_])" + name + "(?![A-Za-z0-9_])").matcher(line).find()) return true;
        }
        return false;
    }

    public static List<String> lines() {
        List<String> result = new ArrayList<>();
        if (asked == 0) {
            result.add("/near: нажмите N");
            return result;
        }
        long age = (System.currentTimeMillis() - asked) / 1000;
        String range = Module.NEAR.options[Module.NEAR.option];
        result.add("/near " + (Character.isDigit(range.charAt(0)) ? range : "") + "  •  " + age + " с назад");
        if (fresh && LINES.isEmpty()) {
            result.add(age < 2 ? "ждём ответ..." : "сервер не прислал список");
        } else {
            for (String line : LINES) {
                if (!invisible(line)) result.add(line);
            }
        }
        return result;
    }
}
