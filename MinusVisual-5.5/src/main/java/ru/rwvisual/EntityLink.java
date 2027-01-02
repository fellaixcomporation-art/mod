package ru.rwvisual;

import net.minecraft.entity.LivingEntity;

/** Запоминаем, чьё это состояние отрисовки. */
public interface EntityLink {
    LivingEntity rwvisual$entity();

    void rwvisual$entity(LivingEntity entity);
}
