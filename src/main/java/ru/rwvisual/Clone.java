package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;

/** Копия игрока, которую видите только вы. Сервер о ней не знает. */
public final class Clone {
    private static OtherClientPlayerEntity copy;

    public static boolean is(Entity entity) {
        return copy != null && entity == copy;
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (copy != null && (client.world == null || copy.getWorld() != client.world)) copy = null;
        if (player == null || client.world == null) return;
        if (Module.CLONE.enabled && copy == null) {
            // клон не толкает игрока, чтобы не менять движение на сервере
            copy = new OtherClientPlayerEntity(client.world, player.getGameProfile()) {
                @Override
                public boolean isPushable() {
                    return false;
                }

                @Override
                protected void tickCramming() {
                }
            };
            copy.copyPositionAndRotation(player);
            copy.setHeadYaw(player.getHeadYaw());
            copy.setBodyYaw(player.getYaw());
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                copy.equipStack(slot, player.getEquippedStack(slot).copy());
            }
            copy.setId(-774411);
            client.world.addEntity(copy);
        } else if (!Module.CLONE.enabled && copy != null) {
            client.world.removeEntity(copy.getId(), Entity.RemovalReason.DISCARDED);
            copy = null;
        }
    }
}
