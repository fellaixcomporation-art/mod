package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

/** Невидимок клиент не показывает нигде. */
public final class Seen {
    /** Существо под прицелом, но только если оно не в невидимости. */
    public static LivingEntity target(MinecraftClient client) {
        return client.targetedEntity instanceof LivingEntity living && !living.isInvisible() ? living : null;
    }
}
