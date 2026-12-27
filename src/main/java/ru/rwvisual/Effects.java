package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import ru.rwvisual.mixin.SimpleOptionAccessor;

/** Логика, которая выполняется каждый тик. Всё только на стороне клиента. */
public final class Effects {
    private static Double oldGamma;
    private static boolean wasOnGround = true;
    private static boolean wasDead;
    private static boolean sprintForced;
    private static int alertCooldown;
    private static int age;

    private static final String[] SOUNDS = {"entity.experience_orb.pickup", "block.note_block.bell",
            "block.note_block.pling", "block.amethyst_block.chime", "entity.arrow.hit_player"};
    private static LivingEntity lastTarget;
    private static int lastTargetTicks;
    public static long lastHit;
    public static int combo;

    public static void playHitSound(PlayerEntity player) {
        player.playSound(SoundEvent.of(Identifier.ofVanilla(SOUNDS[Module.HIT_SOUND.option])), 0.6f, 1.4f);
    }

    public static void tick(MinecraftClient client) {
        while (RwVisual.menuKey.wasPressed()) {
            if (client.currentScreen == null) client.setScreen(new MenuScreen());
        }
        updateGamma(client);

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return;
        age++;

        updateSprint(client);

        ParticleEffect[] circle = {ParticleTypes.END_ROD, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.FLAME};
        ParticleEffect[] trail = {ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.FLAME,
                ParticleTypes.CHERRY_LEAVES, ParticleTypes.HEART};
        ParticleEffect[] ambient = {ParticleTypes.SNOWFLAKE, ParticleTypes.CHERRY_LEAVES, ParticleTypes.END_ROD};

        if (Module.AMBIENT.enabled && age % 2 == 0) {
            client.world.addParticle(ambient[Module.AMBIENT.option],
                    player.getX() + (Math.random() - 0.5) * 16, player.getY() + Math.random() * 6,
                    player.getZ() + (Math.random() - 0.5) * 16, 0, -0.02, 0);
        }

        if (lastTarget != null) {
            if (lastTarget.isDead()) {
                if (Module.KILL_EFFECT.enabled) {
                    for (int i = 0; i < 40; i++) {
                        client.world.addParticle(ParticleTypes.TOTEM_OF_UNDYING,
                                lastTarget.getX(), lastTarget.getY() + 1, lastTarget.getZ(),
                                (Math.random() - 0.5) * 0.8, Math.random() * 0.8, (Math.random() - 0.5) * 0.8);
                    }
                }
                lastTarget = null;
            } else if (--lastTargetTicks <= 0) {
                lastTarget = null;
            }
        }

        if (player.hurtTime > 0 || System.currentTimeMillis() - lastHit > 3000) combo = 0;

        if (Module.HALO.enabled && !client.options.getPerspective().isFirstPerson()) {
            ParticleEffect[] halo = {ParticleTypes.END_ROD, ParticleTypes.FLAME, ParticleTypes.SOUL_FIRE_FLAME};
            double a = age * 0.5;
            client.world.addParticle(halo[Module.HALO.option],
                    player.getX() + Math.cos(a) * 0.35, player.getY() + player.getHeight() + 0.25,
                    player.getZ() + Math.sin(a) * 0.35, 0, 0, 0);
        }

        boolean onGround = player.isOnGround();
        if (Module.JUMP_CIRCLE.enabled && wasOnGround && !onGround && player.getVelocity().y > 0) {
            for (int i = 0; i < 36; i++) {
                double a = Math.PI * 2 * i / 36;
                client.world.addParticle(circle[Module.JUMP_CIRCLE.option],
                        player.getX() + Math.cos(a) * 0.4, player.getY() + 0.05, player.getZ() + Math.sin(a) * 0.4,
                        Math.cos(a) * 0.08, 0, Math.sin(a) * 0.08);
            }
        }
        wasOnGround = onGround;

        if (Module.TRAIL.enabled && player.getVelocity().horizontalLengthSquared() > 0.005) {
            client.world.addParticle(trail[Module.TRAIL.option],
                    player.getX(), player.getY() + 0.1, player.getZ(), 0, 0, 0);
        }

        // Только пока прицел наведён на цель: не подсвечивает через стены
        if (Module.TARGET_RING.enabled && client.targetedEntity instanceof LivingEntity target) {
            double a = age * 0.35;
            double y = target.getY() + (Math.sin(age * 0.15) + 1) / 2 * target.getHeight();
            double r = target.getWidth() * 0.9;
            for (int i = 0; i < 2; i++) {
                double angle = a + Math.PI * i;
                client.world.addParticle(ParticleTypes.END_ROD,
                        target.getX() + Math.cos(angle) * r, y, target.getZ() + Math.sin(angle) * r, 0, 0, 0);
            }
        }

        boolean dead = player.isDead();
        if (Module.DEATH_COORDS.enabled && dead && !wasDead) {
            player.sendMessage(Text.literal("[RW Visual] Вы умерли: "
                    + player.getBlockX() + " " + player.getBlockY() + " " + player.getBlockZ()), false);
        }
        wasDead = dead;

        if (alertCooldown > 0) alertCooldown--;
        if (Module.DURABILITY_ALERT.enabled && alertCooldown == 0) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = player.getEquippedStack(slot);
                if (stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() < stack.getMaxDamage() * 0.1) {
                    player.sendMessage(Text.literal("§cСкоро сломается: " + stack.getName().getString()), true);
                    alertCooldown = 100;
                    break;
                }
            }
        }
    }

    private static void updateSprint(MinecraftClient client) {
        if (Module.SPRINT.enabled && client.currentScreen == null && client.options.forwardKey.isPressed()) {
            client.options.sprintKey.setPressed(true);
            sprintForced = true;
        } else if (sprintForced) {
            client.options.sprintKey.setPressed(false);
            sprintForced = false;
        }
    }

    @SuppressWarnings("unchecked")
    private static void updateGamma(MinecraftClient client) {
        if (Module.FULLBRIGHT.enabled) {
            if (oldGamma == null) oldGamma = Math.min(client.options.getGamma().getValue(), 1.0);
            ((SimpleOptionAccessor<Double>) (Object) client.options.getGamma()).rwvisual$setValue(12.0);
        } else {
            restoreGamma(client);
        }
    }

    @SuppressWarnings("unchecked")
    public static void restoreGamma(MinecraftClient client) {
        if (oldGamma == null) return;
        ((SimpleOptionAccessor<Double>) (Object) client.options.getGamma()).rwvisual$setValue(oldGamma);
        oldGamma = null;
    }

    public static void onAttack(PlayerEntity player, Entity target) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || player != client.player || !(target instanceof LivingEntity)) return;
        lastTarget = (LivingEntity) target;
        lastTargetTicks = 60;
        combo = System.currentTimeMillis() - lastHit < 3000 ? combo + 1 : 1;
        lastHit = System.currentTimeMillis();
        if (Module.HIT_PARTICLES.enabled) {
            ParticleEffect[] hit = {ParticleTypes.CRIT, ParticleTypes.ENCHANTED_HIT,
                    ParticleTypes.HEART, ParticleTypes.END_ROD};
            int count = Module.HIT_PARTICLES.option == 2 ? 4 : 14;
            for (int i = 0; i < count; i++) {
                client.world.addParticle(hit[Module.HIT_PARTICLES.option],
                        target.getX(), target.getY() + target.getHeight() / 2, target.getZ(),
                        (Math.random() - 0.5) * 0.8, Math.random() * 0.5, (Math.random() - 0.5) * 0.8);
            }
        }
        if (Module.HIT_SOUND.enabled) playHitSound(player);
    }
}
