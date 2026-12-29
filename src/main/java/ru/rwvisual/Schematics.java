package ru.rwvisual;

import net.minecraft.block.Block;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.Registries;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Схемы построек: 10 готовых и свои файлы .litematic. Только показывает, ничего не ставит само. */
public final class Schematics {
    public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("rwvisual_schematics");

    public record Cell(int x, int y, int z, BlockState state) {}

    public record Schematic(String id, String title, String info, int sx, int sy, int sz, List<Cell> cells) {}

    /** Название выбранной схемы, которая стоит в мире; пусто - ничего не стоит. */
    public static String placed = "";
    public static BlockPos origin = BlockPos.ORIGIN;
    public static int rotation;
    /** -1 - все слои, иначе номер слоя. */
    public static int layer = -1;

    private static final Map<String, Schematic> CACHE = new LinkedHashMap<>();
    private static Schematic world;
    private static String worldKey = "";

    /** Заготовка: блоки по координатам, повторная установка заменяет блок. */
    private static final class Build {
        private final Map<String, int[]> places = new LinkedHashMap<>();
        private final List<String> states = new ArrayList<>();

        void set(int x, int y, int z, String state) {
            states.add(state);
            places.put(x + " " + y + " " + z, new int[]{x, y, z, states.size() - 1});
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, String state) {
            for (int x = x1; x <= x2; x++) {
                for (int y = y1; y <= y2; y++) {
                    for (int z = z1; z <= z2; z++) set(x, y, z, state);
                }
            }
        }

        void air(int x, int y, int z) {
            places.remove(x + " " + y + " " + z);
        }

        Schematic done(String id, String title, String info) {
            List<Cell> cells = new ArrayList<>();
            for (int[] p : places.values()) {
                BlockState state = parse(states.get(p[3]));
                if (!state.isAir()) cells.add(new Cell(p[0], p[1], p[2], state));
            }
            return make(id, title, info, cells);
        }
    }

    /** Строка вида hopper[facing=west]. */
    private static BlockState parse(String text) {
        NbtCompound nbt = new NbtCompound();
        int bracket = text.indexOf('[');
        nbt.putString("Name", "minecraft:" + (bracket < 0 ? text : text.substring(0, bracket)));
        if (bracket >= 0) {
            NbtCompound properties = new NbtCompound();
            for (String pair : text.substring(bracket + 1, text.length() - 1).split(",")) {
                String[] kv = pair.split("=");
                properties.putString(kv[0], kv[1]);
            }
            nbt.put("Properties", properties);
        }
        return NbtHelper.toBlockState(Registries.BLOCK, nbt);
    }

    /** Сдвигает в ноль и считает размеры. */
    private static Schematic make(String id, String title, String info, List<Cell> raw) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Cell c : raw) {
            minX = Math.min(minX, c.x());
            minY = Math.min(minY, c.y());
            minZ = Math.min(minZ, c.z());
            maxX = Math.max(maxX, c.x());
            maxY = Math.max(maxY, c.y());
            maxZ = Math.max(maxZ, c.z());
        }
        if (raw.isEmpty()) return new Schematic(id, title, info, 0, 0, 0, List.of());
        List<Cell> cells = new ArrayList<>();
        for (Cell c : raw) cells.add(new Cell(c.x() - minX, c.y() - minY, c.z() - minZ, c.state()));
        cells.sort(Comparator.comparingInt((Cell c) -> c.y()));
        return new Schematic(id, title, info, maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1, cells);
    }

    /** Все доступные схемы: сначала готовые, потом из папки. */
    public static List<String> ids() {
        List<String> list = new ArrayList<>(List.of("brewer", "furnace", "cactus", "mobs", "wheat",
                "cane", "pumpkin", "enchant", "storage", "house"));
        try {
            Files.createDirectories(FOLDER);
            try (Stream<Path> files = Files.list(FOLDER)) {
                files.map(p -> p.getFileName().toString())
                        .filter(n -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".litematic"))
                        .sorted()
                        .forEach(list::add);
            }
        } catch (Exception e) {
            System.err.println("[MinusVisual] Папка схем недоступна: " + e);
        }
        return list;
    }

    public static Schematic get(String id) {
        return CACHE.computeIfAbsent(id, key -> {
            try {
                return key.endsWith("atic") ? load(key) : builtIn(key);
            } catch (Exception e) {
                System.err.println("[MinusVisual] Схема " + key + " не открылась: " + e);
                return new Schematic(key, key, "Файл не открылся", 0, 0, 0, List.of());
            }
        });
    }

    public static void reload() {
        CACHE.clear();
        worldKey = "";
    }

    private static Schematic builtIn(String id) {
        Build b = new Build();
        switch (id) {
            case "brewer" -> {
                machine(b, "brewing_stand");
                b.set(2, 0, 2, "stone");
                b.set(2, 0, 3, "lever[face=wall,facing=south]");
                return b.done(id, "Зельеварка (простая)",
                        "Верх: ингредиент. Бок: порошок и бутылки. Рычаг вкл - варит, выкл - забирает.");
            }
            case "furnace" -> {
                machine(b, "furnace[facing=north]");
                return b.done(id, "Авто-печь", "Верхний сундук: что плавить. Боковой: топливо. Нижний: готовое.");
            }
            case "cactus" -> {
                b.fill(0, 0, 0, 4, 0, 4, "stone");
                b.fill(0, 1, 0, 4, 1, 4, "glass");
                for (int x = 1; x <= 3; x++) {
                    for (int z = 1; z <= 3; z++) b.air(x, 1, z);
                }
                b.set(3, 0, 3, "hopper[facing=east]");
                b.set(4, 0, 3, "chest[facing=east]");
                b.set(1, 1, 1, "water");
                b.set(2, 1, 2, "sand");
                b.set(2, 2, 2, "cactus");
                b.set(3, 3, 2, "oak_fence");
                return b.done(id, "Ферма кактуса", "Кактус растёт, ломается о забор, вода несёт его в воронку.");
            }
            case "mobs" -> {
                mobs(b);
                return b.done(id, "Ферма мобов и опыта",
                        "Стройте в воздухе. Мобы падают с 1 HP, бейте через щель над сундуком.");
            }
            case "wheat" -> {
                b.fill(0, 0, 0, 8, 0, 8, "farmland[moisture=7]");
                b.fill(0, 1, 0, 8, 1, 8, "wheat");
                b.set(4, 0, 4, "water");
                b.air(4, 1, 4);
                return b.done(id, "Грядка 9x9", "Один источник воды в центре поливает всё поле.");
            }
            case "cane" -> {
                b.fill(0, 0, 0, 10, 0, 6, "stone");
                for (int z : new int[]{1, 4}) {
                    b.fill(1, 0, z - 1, 9, 0, z - 1, "dirt");
                    b.fill(1, 1, z - 1, 9, 1, z - 1, "sugar_cane");
                    b.fill(1, 0, z, 9, 0, z, "water");
                    b.fill(1, 0, z + 1, 9, 0, z + 1, "dirt");
                    b.fill(1, 1, z + 1, 9, 1, z + 1, "sugar_cane");
                }
                return b.done(id, "Ферма тростника", "Ломайте верхние блоки, нижний вырастет заново.");
            }
            case "pumpkin" -> {
                b.fill(0, 0, 0, 10, 0, 4, "stone");
                b.fill(1, 0, 0, 9, 0, 0, "dirt");
                b.fill(1, 0, 4, 9, 0, 4, "dirt");
                b.fill(1, 0, 1, 9, 0, 1, "farmland[moisture=7]");
                b.fill(1, 0, 3, 9, 0, 3, "farmland[moisture=7]");
                b.fill(1, 0, 2, 9, 0, 2, "water");
                b.fill(1, 1, 1, 9, 1, 1, "pumpkin_stem");
                b.fill(1, 1, 3, 9, 1, 3, "melon_stem");
                return b.done(id, "Тыквы и арбузы", "Плоды растут на крайних грядках из земли.");
            }
            case "enchant" -> {
                for (int x = 0; x < 5; x++) {
                    for (int z = 0; z < 5; z++) {
                        if (x == 0 || x == 4 || z == 0 || z == 4) b.set(x, 0, z, "bookshelf");
                    }
                }
                b.air(2, 0, 0);
                b.set(2, 0, 2, "enchanting_table");
                return b.done(id, "Стол зачарований 30", "15 полок дают максимальный уровень.");
            }
            case "storage" -> {
                for (int x = 0; x < 8; x++) {
                    for (int y = 0; y < 3; y++) {
                        b.set(x, y, 0, "chest[facing=north,type=" + (x % 2 == 0 ? "left" : "right") + "]");
                    }
                }
                return b.done(id, "Стена склада", "12 двойных сундуков. Подпишите их рамками.");
            }
            default -> {
                b.fill(0, 0, 0, 6, 4, 6, "cobblestone");
                b.fill(1, 1, 1, 5, 3, 5, "air");
                b.fill(0, 0, 0, 6, 0, 6, "oak_planks");
                b.fill(0, 4, 0, 6, 4, 6, "oak_planks");
                b.fill(0, 2, 2, 0, 2, 4, "glass");
                b.fill(6, 2, 2, 6, 2, 4, "glass");
                b.set(3, 1, 0, "oak_door[facing=south,half=lower]");
                b.set(3, 2, 0, "oak_door[facing=south,half=upper]");
                b.set(1, 1, 5, "crafting_table");
                b.set(2, 1, 5, "furnace[facing=north]");
                b.set(3, 1, 5, "chest[facing=north]");
                b.set(5, 1, 4, "red_bed[facing=south,part=foot]");
                b.set(5, 1, 5, "red_bed[facing=south,part=head]");
                b.set(1, 1, 1, "torch");
                b.set(5, 1, 1, "torch");
                return b.done("house", "Убежище", "Дом 7x7 с кроватью, печью, верстаком и сундуком.");
            }
        }
    }

    /** Три сундука и три воронки вокруг печи или зельеварки. */
    private static void machine(Build b, String block) {
        b.set(1, 0, 1, "chest[facing=north]");
        b.set(2, 0, 1, "hopper[facing=west]");
        b.set(2, 1, 1, block);
        b.set(2, 2, 1, "hopper[facing=down]");
        b.set(2, 3, 1, "chest[facing=north]");
        b.set(3, 1, 1, "hopper[facing=west]");
        b.set(3, 2, 1, "chest[facing=north]");
    }

    /** Тёмная комната 18x18, вода к центру, падение 22 блока. */
    private static void mobs(Build b) {
        int h = 22;
        // стены колодца
        b.fill(8, 1, 8, 11, h, 11, "cobblestone");
        for (int y = 1; y <= h; y++) {
            for (int x = 9; x <= 10; x++) {
                for (int z = 9; z <= 10; z++) b.air(x, y, z);
            }
        }
        // дно каналов и площадки, где появляются мобы
        for (int x = 1; x <= 18; x++) {
            for (int z = 1; z <= 18; z++) {
                boolean alongX = x == 9 || x == 10;
                boolean alongZ = z == 9 || z == 10;
                if (alongX && alongZ) continue;
                b.set(x, alongX || alongZ ? h : h + 1, z, "cobblestone");
            }
        }
        for (int y = h + 1; y <= h + 3; y++) {
            for (int i = 0; i <= 19; i++) {
                b.set(i, y, 0, "cobblestone");
                b.set(i, y, 19, "cobblestone");
                b.set(0, y, i, "cobblestone");
                b.set(19, y, i, "cobblestone");
            }
        }
        b.fill(0, h + 4, 0, 19, h + 4, 19, "cobblestone");
        for (int i = 9; i <= 10; i++) {
            b.set(i, h + 1, 1, "water");
            b.set(i, h + 1, 18, "water");
            b.set(1, h + 1, i, "water");
            b.set(18, h + 1, i, "water");
            b.set(i, 0, 9, "hopper[facing=north]");
            b.set(i, 0, 10, "hopper[facing=north]");
            b.air(i, 1, 8);
        }
        b.set(9, 0, 8, "chest[facing=north,type=left]");
        b.set(10, 0, 8, "chest[facing=north,type=right]");
    }

    /** Формат Litematica: палитра и плотно упакованные номера блоков. */
    private static Schematic load(String name) throws Exception {
        Path file = FOLDER.resolve(name);
        if (Files.size(file) > 5_000_000) throw new IllegalStateException("файл больше 5 МБ");
        NbtCompound root = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());
        NbtCompound regions = root.getCompound("Regions");
        List<Cell> cells = new ArrayList<>();
        for (String key : regions.getKeys()) {
            NbtCompound region = regions.getCompound(key);
            NbtCompound position = region.getCompound("Position");
            NbtCompound size = region.getCompound("Size");
            int[] dim = new int[3];
            int[] start = new int[3];
            String[] axis = {"x", "y", "z"};
            for (int i = 0; i < 3; i++) {
                int length = size.getInt(axis[i]);
                dim[i] = Math.abs(length);
                start[i] = position.getInt(axis[i]) + (length < 0 ? length + 1 : 0);
            }
            NbtList paletteTag = region.getList("BlockStatePalette", 10);
            List<BlockState> palette = new ArrayList<>();
            for (int i = 0; i < paletteTag.size(); i++) {
                palette.add(NbtHelper.toBlockState(Registries.BLOCK, paletteTag.getCompound(i)));
            }
            long[] data = region.getLongArray("BlockStates");
            int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(Math.max(1, palette.size() - 1)));
            long mask = (1L << bits) - 1;
            long volume = (long) dim[0] * dim[1] * dim[2];
            if (volume > 2_000_000) throw new IllegalStateException("схема слишком большая");
            for (int index = 0; index < volume; index++) {
                long bit = (long) index * bits;
                int word = (int) (bit >>> 6);
                int shift = (int) (bit & 63);
                if (word >= data.length) break;
                long value = data[word] >>> shift;
                if (shift + bits > 64 && word + 1 < data.length) value |= data[word + 1] << (64 - shift);
                int id = (int) (value & mask);
                if (id >= palette.size() || palette.get(id).isAir()) continue;
                int x = index % dim[0];
                int z = index / dim[0] % dim[2];
                int y = index / dim[0] / dim[2];
                cells.add(new Cell(start[0] + x, start[1] + y, start[2] + z, palette.get(id)));
                if (cells.size() > 60_000) throw new IllegalStateException("слишком много блоков");
            }
        }
        String title = name.substring(0, name.lastIndexOf('.'));
        return make(name, title, "Ваш файл", cells);
    }

    /** Ставит голограмму в трёх блоках перед игроком. */
    public static void place(MinecraftClient client, String id) {
        if (client.player == null) return;
        placed = id;
        origin = client.player.getBlockPos().offset(client.player.getHorizontalFacing(), 3);
        layer = -1;
        Config.save();
    }

    /** Схема в мире с учётом поворота, null - ничего не стоит. */
    public static Schematic inWorld() {
        if (placed.isEmpty()) return null;
        String key = placed + " " + rotation;
        if (!key.equals(worldKey)) {
            Schematic s = get(placed);
            BlockRotation turn = BlockRotation.values()[rotation];
            List<Cell> cells = new ArrayList<>();
            for (Cell c : s.cells()) {
                int x = c.x();
                int z = c.z();
                int nx = rotation == 1 ? s.sz() - 1 - z : rotation == 2 ? s.sx() - 1 - x : rotation == 3 ? z : x;
                int nz = rotation == 1 ? x : rotation == 2 ? s.sz() - 1 - z : rotation == 3 ? s.sx() - 1 - x : z;
                cells.add(new Cell(nx, c.y(), nz, c.state().rotate(turn)));
            }
            world = make(s.id(), s.title(), s.info(), cells);
            worldKey = key;
        }
        return world;
    }

    private static List<String> progress = List.of();
    private static long counted;

    /** Сколько уже построено, каких блоков не хватает и сколько их у вас с собой. */
    public static List<String> progress(MinecraftClient client) {
        if (System.currentTimeMillis() - counted < 1000) return progress;
        counted = System.currentTimeMillis();
        Schematic s = inWorld();
        if (s == null || client.world == null || client.player == null) return progress = List.of();
        int done = 0;
        int wrong = 0;
        Map<Block, Integer> missing = new LinkedHashMap<>();
        for (Cell c : s.cells()) {
            BlockState there = client.world.getBlockState(origin.add(c.x(), c.y(), c.z()));
            if (there.isOf(c.state().getBlock())) {
                done++;
                continue;
            }
            if (!there.isAir() && !there.isReplaceable()) wrong++;
            missing.merge(c.state().getBlock(), 1, Integer::sum);
        }
        List<String> lines = new ArrayList<>();
        int total = Math.max(1, s.cells().size());
        lines.add("Построено: " + done * 100 / total + "% (" + done + "/" + s.cells().size() + ")");
        if (wrong > 0) lines.add("Ошибок: " + wrong);
        missing.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(5)
                .forEach(e -> {
                    int have = 0;
                    for (int i = 0; i < client.player.getInventory().size(); i++) {
                        var stack = client.player.getInventory().getStack(i);
                        if (!stack.isEmpty() && stack.getItem() == e.getKey().asItem()) have += stack.getCount();
                    }
                    lines.add(e.getKey().getName().getString() + ": " + have + " / " + e.getValue());
                });
        return progress = lines;
    }

    /** Цвет блока для рисунка и голограммы. */
    public static int color(BlockState state) {
        String name = Registries.BLOCK.getId(state.getBlock()).getPath();
        if (name.contains("glass")) return 0xAADDF5;
        if (name.contains("torch") || name.equals("lever")) return 0xFFC845;
        if (name.equals("hopper")) return 0x77777F;
        if (name.equals("water")) return 0x3F76E4;
        int color = state.getMapColor(MinecraftClient.getInstance().world, BlockPos.ORIGIN).color;
        return color == 0 ? 0xBBBBBB : color;
    }
}
