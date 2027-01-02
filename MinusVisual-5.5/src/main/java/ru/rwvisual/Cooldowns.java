package ru.rwvisual;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Перезарядки предметов: сколько секунд осталось. */
public final class Cooldowns {
    public record Row(ItemStack stack, float left, String time) {}

    private static final class Track {
        ItemStack stack;
        long start;
        float first;
        float last;
    }

    /** Предмет запоминаем, чтобы таймер не пропал, когда потрачен последний. */
    private static final Map<Item, Track> TRACKS = new LinkedHashMap<>();
    private static ClientPlayerEntity owner;

    public static List<Row> rows(ClientPlayerEntity player, float tickDelta) {
        if (owner != player) {
            TRACKS.clear();
            owner = player;
        }
        for (int i = 0; i <= 40; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isEmpty() || TRACKS.containsKey(stack.getItem())
                    || player.getItemCooldownManager().getCooldownProgress(stack, tickDelta) <= 0f) continue;
            Track track = new Track();
            track.stack = stack.copy();
            TRACKS.put(stack.getItem(), track);
        }
        List<Row> rows = new ArrayList<>();
        long now = System.currentTimeMillis();
        var iterator = TRACKS.values().iterator();
        while (iterator.hasNext()) {
            Track track = iterator.next();
            float left = player.getItemCooldownManager().getCooldownProgress(track.stack, tickDelta);
            if (left <= 0f) {
                iterator.remove();
                continue;
            }
            // новый отсчёт: первый раз или сервер перезапустил перезарядку
            if (track.start == 0 || left > track.last + 0.05f) {
                track.start = now;
                track.first = left;
            }
            track.last = left;
            String time = "...";
            float passed = track.first - left;
            // игра отдаёт только долю, поэтому секунды считаем по скорости убывания
            if (now - track.start > 250 && passed > 0.001f) {
                float seconds = left * (now - track.start) / passed / 1000f;
                time = seconds >= 10 ? Math.round(seconds) + " с" : String.format("%.1f с", seconds);
            }
            rows.add(new Row(track.stack, left, time));
        }
        return rows;
    }
}
