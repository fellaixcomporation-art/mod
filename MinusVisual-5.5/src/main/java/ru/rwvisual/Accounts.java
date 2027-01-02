package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import ru.rwvisual.mixin.SessionAccessor;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Оффлайн-аккаунты: только ник, без паролей. Работают на серверах без лицензии. */
public final class Accounts {
    public static final List<String> ALL = new ArrayList<>();
    /** Пусто - аккаунт, с которым запустили игру. */
    public static String current = "";
    private static Session original;

    public static UUID offlineId(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }

    public static boolean valid(String name) {
        return name.matches("[A-Za-z0-9_]{3,16}");
    }

    public static String launcherName() {
        return original == null ? MinecraftClient.getInstance().getSession().getUsername() : original.getUsername();
    }

    /** Переключает ник. Пустая строка возвращает аккаунт из лаунчера. */
    public static void use(String name) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (original == null) original = client.getSession();
        Session session = name.isEmpty() ? original
                : new Session(name, offlineId(name), "0", Optional.empty(), Optional.empty(),
                Session.AccountType.LEGACY);
        ((SessionAccessor) client).rwvisual$setSession(session);
        current = name;
    }
}
