package ru.rwvisual;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/** Скины: 18 своих и файлы из папки. Меняется только то, что видите вы. */
public final class Skins {
    public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("rwvisual_skins");
    private static final String[] IDS = {"ninja", "knight", "astronaut", "hoodie", "cyber", "fire", "ice",
            "pirate", "zombie", "robot", "samurai", "ranger", "chef", "panda", "fox", "skeleton", "suit", "neon",
            "hoodred", "hoodblue", "hoodblack", "hoodpink", "sportred", "sportblue", "cat", "bear", "frog", "tiger", "angel", "demon", "alien", "doctor", "fireman", "miner", "king", "vampire", "mummy", "snowman", "bee", "dj", "police", "galaxy", "lava", "student"};
    private static final String[] TITLES = {"Ниндзя", "Рыцарь", "Космонавт", "Худи", "Киберпанк", "Огненный маг",
            "Ледяной маг", "Пират", "Зомби", "Робот", "Самурай", "Лесник", "Повар", "Панда", "Лис", "Скелет",
            "Костюм", "Неон",
            "Красное худи", "Синее худи", "Чёрное худи", "Розовое худи", "Спорт красный", "Спорт синий", "Кот", "Медведь", "Лягушка", "Тигр", "Ангел", "Демон", "Пришелец", "Доктор", "Пожарный", "Шахтёр", "Король", "Вампир", "Мумия", "Снеговик", "Пчела", "Диджей", "Полицейский", "Галактика", "Лавовый", "Студент"};

    /** Пусто - обычный скин, иначе имя из списка или имя файла. */
    public static String selected = "";
    public static boolean slim;

    private static final Map<String, Identifier> LOADED = new HashMap<>();
    private static int registered;

    public static List<String> ids() {
        List<String> list = new ArrayList<>(List.of(IDS));
        try {
            Files.createDirectories(FOLDER);
            try (Stream<Path> files = Files.list(FOLDER)) {
                files.map(p -> p.getFileName().toString())
                        .filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".png"))
                        .sorted()
                        .forEach(list::add);
            }
        } catch (Exception e) {
            System.err.println("[MinusVisual] Папка скинов недоступна: " + e);
        }
        return list;
    }

    public static String title(String id) {
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(id)) return TITLES[i];
        }
        return id.substring(0, Math.max(0, id.lastIndexOf('.')));
    }

    /** Забывает загруженную картинку, чтобы прочитать файл заново. */
    public static void forget(String id) {
        LOADED.remove(id);
    }

    /** Картинка скина или null, если файл не подходит. */
    public static Identifier texture(String id) {
        if (!id.toLowerCase(Locale.ROOT).endsWith(".png")) {
            return Identifier.of("rwvisual", "skins/" + id + ".png");
        }
        if (LOADED.containsKey(id)) return LOADED.get(id);
        Identifier result = null;
        try (InputStream in = Files.newInputStream(FOLDER.resolve(id))) {
            NativeImage image = NativeImage.read(in);
            if (image.getWidth() == 64 && image.getHeight() == 64) {
                result = Identifier.of("rwvisual", "custom/" + registered++);
                MinecraftClient.getInstance().getTextureManager()
                        .registerTexture(result, new NativeImageBackedTexture(image));
            } else {
                image.close();
            }
        } catch (Exception e) {
            System.err.println("[MinusVisual] Скин " + id + " не открылся: " + e);
        }
        LOADED.put(id, result);
        return result;
    }

    /** Выбранный скин или null, если стоит обычный. */
    public static SkinTextures custom() {
        if (selected.isEmpty()) return null;
        Identifier texture = texture(selected);
        if (texture == null) return null;
        return new SkinTextures(texture, null, null, null,
                slim ? SkinTextures.Model.SLIM : SkinTextures.Model.WIDE, true);
    }

    /** То, что показывать в меню: выбранный скин или скин аккаунта. */
    public static SkinTextures current() {
        SkinTextures own = custom();
        if (own != null) return own;
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Accounts.current.isEmpty()) return DefaultSkinHelper.getSkinTextures(Accounts.offlineId(Accounts.current));
        return client.getSkinProvider().getSkinTextures(client.getGameProfile());
    }
}
