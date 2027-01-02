package ru.rwvisual;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;

import java.util.UUID;

/** Копия игрока, которую видите только вы. Сервер о ней не знает. */
public final class Clone {
    private static OtherClientPlayerEntity copy;

    public static OtherClientPlayerEntity get() {
        return copy;
    }

    public static boolean is(Entity entity) {
        return copy != null && entity == copy;
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        // клон появляется только по нажатию: после смены мира и перезахода он выключен
        if (client.world == null) Module.CLONE.enabled = false;
        if (copy != null && (client.world == null || copy.getWorld() != client.world)) {
            copy = null;
            Module.CLONE.enabled = false;
            Config.save();
        }
        if (player == null || client.world == null) return;
        if (Module.CLONE.enabled && copy == null) {
            // своё UUID, чтобы игра не путала копию с самим игроком; скин берём у игрока
            SkinTextures skin = player.getSkinTextures();
            // клон не толкает игрока, чтобы не менять движение на сервере
            copy = new OtherClientPlayerEntity(client.world,
                    new GameProfile(UUID.randomUUID(), player.getGameProfile().getName())) {
                {
                    // все слои скина: куртка, шапка, рукава
                    dataTracker.set(PLAYER_MODEL_PARTS, (byte) 0x7f);
                }

                @Override
                public SkinTextures getSkinTextures() {
                    return skin;
                }

                @Override
                public boolean isPushable() {
                    return false;
                }

                @Override
                protected void tickCramming() {
                }
            };
            // ставим в двух блоках перед игроком, лицом к нему, иначе копию не видно
            double angle = Math.toRadians(player.getYaw());
            float back = player.getYaw() + 180f;
            copy.refreshPositionAndAngles(player.getX() - Math.sin(angle) * 2, player.getY(),
                    player.getZ() + Math.cos(angle) * 2, back, 0f);
            copy.setHeadYaw(back);
            copy.setBodyYaw(back);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                copy.equipStack(slot, player.getEquippedStack(slot).copy());
            }
            copy.setId(-774411);
            copy.setInvisible(false);
            client.world.addEntity(copy);
        } else if (!Module.CLONE.enabled && copy != null) {
            client.world.removeEntity(copy.getId(), Entity.RemovalReason.DISCARDED);
            copy = null;
        }
    }
}
