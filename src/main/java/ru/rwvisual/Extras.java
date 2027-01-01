package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Таймер и список подобранных вещей. */
public final class Extras {
    public static final class Pickup {
        ItemStack stack;
        String name;
        int count;
        long time;
    }

    private static final int[] MINUTES = {1, 5, 10, 30};
    private static final List<Pickup> PICKUPS = new ArrayList<>();
    private static Map<String, Integer> before;
    private static ClientPlayerEntity owner;
    private static long timerEnd;
    private static int timerOption = -1;

    private static double walked;
    private static net.minecraft.util.math.Vec3d last;

    public static int walked() {
        return (int) walked;
    }

    /** Считаем путь по горизонтали, телепорты не учитываем. */
    private static void distance(ClientPlayerEntity player) {
        if (!Module.DISTANCE.enabled) {
            walked = 0;
            last = null;
            return;
        }
        net.minecraft.util.math.Vec3d now = player.getPos();
        if (last != null) {
            double step = Math.hypot(now.x - last.x, now.z - last.z);
            if (step < 8) walked += step;
        }
        last = now;
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null) {
            before = null;
            return;
        }
        timer(player);
        distance(player);
        pickups(client, player);
    }

    private static void timer(ClientPlayerEntity player) {
        Module m = Module.TIMER;
        if (!m.enabled) {
            timerEnd = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (timerEnd == 0 || timerOption != m.option) {
            timerOption = m.option;
            timerEnd = now + MINUTES[Math.floorMod(m.option, MINUTES.length)] * 60000L;
        }
        if (now >= timerEnd) {
            m.enabled = false;
            timerEnd = 0;
            Config.save();
            player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            player.sendMessage(Text.literal(Lang.t("[MinusVisual] Таймер закончился")), false);
        }
    }

    public static String timeLeft() {
        if (timerEnd == 0) return "";
        long s = Math.max(0, (timerEnd - System.currentTimeMillis() + 999) / 1000);
        return String.format("%d:%02d", s / 60, s % 60);
    }

    /** Сравниваем количество вещей. Пока открыт любой экран, перекладывания не считаем. */
    private static void pickups(MinecraftClient client, ClientPlayerEntity player) {
        if (!Module.PICKUP_LOG.enabled || client.currentScreen != null
                && !(client.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen) || owner != player) {
            owner = player;
            before = null;
            if (!Module.PICKUP_LOG.enabled) PICKUPS.clear();
            return;
        }
        Map<String, Integer> now = new HashMap<>();
        Map<String, ItemStack> sample = new HashMap<>();
        for (int i = 0; i <= 40; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isEmpty()) continue;
            String name = stack.getName().getString();
            now.merge(name, stack.getCount(), Integer::sum);
            sample.put(name, stack);
        }
        if (before != null) {
            now.forEach((name, count) -> {
                int added = count - before.getOrDefault(name, 0);
                if (added > 0) add(name, sample.get(name), added);
            });
        }
        before = now;
    }

    private static void add(String name, ItemStack stack, int count) {
        for (Pickup pickup : PICKUPS) {
            if (pickup.name.equals(name)) {
                pickup.count += count;
                pickup.time = System.currentTimeMillis();
                return;
            }
        }
        Pickup pickup = new Pickup();
        pickup.stack = stack.copy();
        pickup.name = name;
        pickup.count = count;
        pickup.time = System.currentTimeMillis();
        PICKUPS.add(pickup);
        if (PICKUPS.size() > 5) PICKUPS.remove(0);
    }

    public static List<Pickup> recent() {
        PICKUPS.removeIf(pickup -> System.currentTimeMillis() - pickup.time > 4000);
        return PICKUPS;
    }
}
