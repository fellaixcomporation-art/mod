package ru.rwvisual;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.libc.LibCStdlib;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/** Свои звуки из папки config/rwvisual_sounds (форматы .wav и .ogg). */
public final class CustomSounds {
    public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("rwvisual_sounds");
    private static final Map<String, Data> CACHE = new HashMap<>();

    private record Data(byte[] pcm, AudioFormat format) {}

    /** Звуки, которые идут вместе с модом. */
    public static final String[] PACK = {"bubble", "click", "neon", "coin", "laser", "bass", "crystal", "pop", "cyber", "blade", "metal", "bit", "drop", "whip", "gong"};
    public static final String[] PACK_TITLES = {"Бабл", "Клик", "Неон", "Монета", "Лазер", "Бас", "Хрусталь", "Поп", "Кибер", "Клинок", "Металл", "8-бит", "Капля", "Хлыст", "Гонг"};

    public static List<String> list() {
        try {
            Files.createDirectories(FOLDER);
            try (Stream<Path> files = Files.list(FOLDER)) {
                return files.map(p -> p.getFileName().toString())
                        .filter(n -> {
                            String low = n.toLowerCase(Locale.ROOT);
                            return low.endsWith(".wav") || low.endsWith(".ogg");
                        })
                        .sorted()
                        .toList();
            }
        } catch (Exception e) {
            return List.of();
        }
    }

    public static void reload() {
        CACHE.clear();
    }

    private static Data load(String name) throws Exception {
        if (name.startsWith("pack:")) {
            String path = "/assets/rwvisual/sfx/" + name.substring(5) + ".wav";
            try (AudioInputStream in = AudioSystem.getAudioInputStream(
                    new java.io.BufferedInputStream(CustomSounds.class.getResourceAsStream(path)))) {
                return new Data(in.readAllBytes(), in.getFormat());
            }
        }
        Path file = FOLDER.resolve(name);
        if (Files.size(file) > 5_000_000) throw new IllegalStateException("файл больше 5 МБ");
        if (name.toLowerCase(Locale.ROOT).endsWith(".wav")) {
            try (AudioInputStream in = AudioSystem.getAudioInputStream(file.toFile())) {
                return new Data(in.readAllBytes(), in.getFormat());
            }
        }
        byte[] bytes = Files.readAllBytes(file);
        ByteBuffer input = org.lwjgl.BufferUtils.createByteBuffer(bytes.length);
        input.put(bytes).flip();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer channels = stack.mallocInt(1);
            IntBuffer rate = stack.mallocInt(1);
            ShortBuffer samples = STBVorbis.stb_vorbis_decode_memory(input, channels, rate);
            if (samples == null) throw new IllegalStateException("не получилось прочитать ogg");
            ByteBuffer out = ByteBuffer.allocate(samples.remaining() * 2).order(ByteOrder.LITTLE_ENDIAN);
            while (samples.hasRemaining()) out.putShort(samples.get());
            LibCStdlib.free(samples);
            return new Data(out.array(), new AudioFormat(rate.get(0), 16, channels.get(0), true, false));
        }
    }

    public static void play(String name, float volume, float pitch) {
        try {
            Data data = CACHE.get(name);
            if (data == null) {
                data = load(name);
                CACHE.put(name, data);
            }
            AudioFormat f = data.format();
            AudioFormat shifted = new AudioFormat(f.getEncoding(), f.getSampleRate() * pitch,
                    f.getSampleSizeInBits(), f.getChannels(), f.getFrameSize(), f.getFrameRate() * pitch,
                    f.isBigEndian());
            Clip clip = AudioSystem.getClip();
            clip.open(new AudioInputStream(new ByteArrayInputStream(data.pcm()), shifted,
                    data.pcm().length / f.getFrameSize()));
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float master = MinecraftClient.getInstance().options.getSoundVolume(SoundCategory.MASTER);
                float db = (float) (20 * Math.log10(Math.max(0.001f, volume * 0.6f * master)));
                gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
            }
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) clip.close();
            });
            clip.start();
        } catch (Exception e) {
            System.err.println("[MinusVisual] Звук " + name + " не проигрался: " + e);
        }
    }
}
