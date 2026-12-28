package ru.rwvisual;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

/** Метка: точка, которую игрок сохранил сам. */
public class Waypoint {
    public static final List<Waypoint> ALL = new ArrayList<>();

    public String name;
    public String world;
    public int x;
    public int y;
    public int z;
    public int color;

    /** Метки разных серверов и измерений не смешиваются. */
    public static String currentWorld() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return "";
        String server = client.getCurrentServerEntry() == null ? "local" : client.getCurrentServerEntry().address;
        return server + "/" + client.world.getRegistryKey().getValue().getPath();
    }

    public static void create(String name) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        Waypoint point = new Waypoint();
        point.name = name.isBlank() ? "Метка " + (ALL.size() + 1) : name;
        point.world = currentWorld();
        point.x = client.player.getBlockX();
        point.y = client.player.getBlockY();
        point.z = client.player.getBlockZ();
        point.color = ALL.size() % Config.PALETTE.length;
        ALL.add(point);
        Config.save();
    }

    public static List<Waypoint> here() {
        String world = currentWorld();
        return ALL.stream().filter(p -> world.equals(p.world)).toList();
    }
}
