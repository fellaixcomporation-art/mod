package ru.rwvisual;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Звуки для обычного удара и крита. Порядок совпадает с вариантами в Module. */
public final class Sounds {
    private static final String[] IDS = {
            "entity.experience_orb.pickup", "block.note_block.bell", "block.note_block.pling",
            "block.amethyst_block.chime", "entity.arrow.hit_player", "block.anvil.land",
            "entity.player.attack.crit", "entity.player.attack.strong", "block.glass.break",
            "entity.player.levelup", "block.note_block.xylophone", "block.note_block.hat",
            "item.totem.use", "item.trident.thunder", "entity.firework_rocket.blast"};

    /** true, пока играет наш собственный звук, чтобы не заглушить его же. */
    private static boolean own;
    /** До какого момента глушить ванильный звук удара. */
    private static long muteUntil;

    public static boolean replaces(String path) {
        return !own && System.currentTimeMillis() < muteUntil && path.startsWith("entity.player.attack.");
    }

    /** Вызывается при нашем ударе, если для него выбран свой звук. */
    public static void hit(PlayerEntity player, Module module) {
        muteUntil = System.currentTimeMillis() + 1000;
        play(player, module);
    }

    /** amount - громкость, speed - высота тона. */
    public static void play(PlayerEntity player, Module module) {
        if (!module.file.isEmpty()) {
            CustomSounds.play(module.file, module.amount, module.speed);
            return;
        }
        own = true;
        player.playSound(SoundEvent.of(Identifier.ofVanilla(IDS[module.option])),
                Math.min(1f, 0.8f * module.amount), module.speed);
        own = false;
    }
}
