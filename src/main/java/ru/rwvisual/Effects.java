package ru.rwvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;
import ru.rwvisual.mixin.SimpleOptionAccessor;

/** Логика, которая выполняется каждый тик. Всё только на стороне клиента. */
public final class Effects {
    private static Double oldGamma;
    private static boolean wasOnGround = true;
    private static boolean wasDead;
    private static boolean sprintForced;
    private static int alertCooldown;
    private static int age;
    private static int played;
    private static long lastCommand;
    private static final java.util.Set<Integer> HELD = new java.util.HashSet<>();

    private static LivingEntity lastTarget;
    private static int lastTargetTicks;
    public static long lastHit;
    public static int combo;

    public static void tick(MinecraftClient client) {
        while (RwVisual.menuKey.wasPressed()) {
            if (client.currentScreen == null) client.setScreen(new MenuScreen());
        }
        for (Module m : Module.values()) {
            if (m.key < 0) continue;
            boolean down = false;
            if (client.currentScreen == null && client.player != null) {
                long window = client.getWindow().getHandle();
                down = m.key >= 1000 ? GLFW.glfwGetMouseButton(window, m.key - 1000) == GLFW.GLFW_PRESS
                        : InputUtil.isKeyPressed(window, m.key);
            }
            if (down && !m.keyDown) {
                m.enabled = !m.enabled;
                Hud.notify(m);
                Config.save();
            }
            m.keyDown = down;
        }
        runCommands(client);
        while (RwVisual.markKey.wasPressed()) {
            if (client.player != null) {
                Waypoint.create("");
                client.player.sendMessage(Text.literal(Lang.t("[MinusVisual] Метка поставлена")), true);
            }
        }
        while (RwVisual.nearKey.wasPressed()) {
            Near.send();
        }
        Near.tick(client);
        Clone.tick(client);
        Extras.tick(client);
        FreeLook.tick(client);
        while (RwVisual.copyKey.wasPressed()) {
            if (Module.COPY_COORDS.enabled && client.player != null) {
                client.keyboard.setClipboard(client.player.getBlockX() + " " + client.player.getBlockY()
                        + " " + client.player.getBlockZ());
                client.player.sendMessage(Text.literal(Lang.t("[MinusVisual] Координаты скопированы")), true);
            }
        }
        updateGamma(client);
        FpsBoost.update(client);

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            // только один раз после выхода из мира: мастерская в меню рисует эти же эффекты
            if (wasInWorld) WorldFx.clear();
            wasInWorld = false;
            return;
        }
        wasInWorld = true;

        updateSprint(client);

        if (lastTarget != null && lastTarget.isInvisible()) lastTarget = null;
        if (lastTarget != null) {
            if (lastTarget.isDead()) {
                WorldFx.kill(lastTarget.getPos());
                lastTarget = null;
            } else if (--lastTargetTicks <= 0) {
                lastTarget = null;
            }
        }
        if (player.hurtTime > 0 || System.currentTimeMillis() - lastHit > 3000) combo = 0;

        boolean onGround = player.isOnGround();
        if (wasOnGround && !onGround && player.getVelocity().y > 0) WorldFx.jump(player.getPos());
        wasOnGround = onGround;

        boolean dead = player.isDead();
        if (Module.DEATH_MARK.enabled && dead && !wasDead) {
            Waypoint.create(Lang.t("Смерть"));
        }
        if (Module.BREAK_REMINDER.enabled && ++played % 72000 == 0) {
            player.sendMessage(Text.literal(Lang.t("§bВы играете уже час, сделайте перерыв")), false);
        }
        if (Module.DEATH_COORDS.enabled && dead && !wasDead) {
            player.sendMessage(Text.literal(Lang.t("[MinusVisual] Вы умерли: ")
                    + player.getBlockX() + " " + player.getBlockY() + " " + player.getBlockZ()), false);
        }
        wasDead = dead;

        if (age++ % 200 == 0) {
            if (Module.FOOD_ALERT.enabled && player.getHungerManager().getFoodLevel() <= 6) {
                player.sendMessage(Text.literal(Lang.t("§6Пора поесть")), true);
            }
            if (Module.FULL_INV.enabled && player.getInventory().getEmptySlot() == -1) {
                player.sendMessage(Text.literal(Lang.t("§eИнвентарь заполнен")), true);
            }
        }

        if (Module.EFFECT_ALERT.enabled) {
            for (var effect : player.getStatusEffects()) {
                // ровно за пять секунд до конца, поэтому сообщение одно
                if (!effect.isInfinite() && effect.getDuration() == 100) {
                    player.sendMessage(Text.literal(Lang.t("§eЗаканчивается зелье: ")
                            + effect.getEffectType().value().getName().getString()), true);
                }
            }
        }

        if (Module.VOID_ALERT.enabled && age % 20 == 0 && player.getVelocity().y < -0.5 && player.getY() < 40
                && client.world.getRegistryKey().getValue().getPath().equals("the_end")) {
            player.sendMessage(Text.literal(Lang.t("§cОсторожно: под вами бездна")), true);
        }

        if (alertCooldown > 0) alertCooldown--;
        if (Module.DURABILITY_ALERT.enabled && alertCooldown == 0) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = player.getEquippedStack(slot);
                if (stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() < stack.getMaxDamage() * 0.1) {
                    player.sendMessage(Text.literal(Lang.t("§cСкоро сломается: ") + stack.getName().getString()), true);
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

    /** Одно нажатие - одна команда, не чаще двух раз в секунду. */
    private static boolean wasInWorld;

    private static void runCommands(MinecraftClient client) {
        for (var entry : Config.COMMANDS.entrySet()) {
            int key = entry.getKey();
            boolean down = false;
            if (client.currentScreen == null && client.player != null) {
                long window = client.getWindow().getHandle();
                down = key >= 1000 ? GLFW.glfwGetMouseButton(window, key - 1000) == GLFW.GLFW_PRESS
                        : InputUtil.isKeyPressed(window, key);
            }
            if (!down) {
                HELD.remove(key);
            } else if (HELD.add(key) && System.currentTimeMillis() - lastCommand > 500) {
                lastCommand = System.currentTimeMillis();
                client.player.networkHandler.sendChatCommand(entry.getValue().substring(1));
            }
        }
    }

    public static void onAttack(PlayerEntity player, Entity target) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || player != client.player || !(target instanceof LivingEntity) || target.isInvisible()) return;
        lastTarget = (LivingEntity) target;
        lastTargetTicks = 60;
        combo = System.currentTimeMillis() - lastHit < 3000 ? combo + 1 : 1;
        lastHit = System.currentTimeMillis();
        WorldFx.hit((LivingEntity) target);
        ClientPlayerEntity self = client.player;
        // условия крита: падаем, не в воде и не на лестнице, удар заряжен, не бежим
        boolean crit = self.fallDistance > 0 && !self.isOnGround() && !self.isClimbing()
                && !self.isTouchingWater() && !self.hasVehicle() && !self.isSprinting()
                && !self.hasStatusEffect(StatusEffects.BLINDNESS) && self.getAttackCooldownProgress(0.5f) > 0.9f;
        Glow.hit((LivingEntity) target, crit);
        if (crit && Module.CRIT_SOUND.enabled) {
            Sounds.hit(player, Module.CRIT_SOUND);
        } else if (Module.HIT_SOUND.enabled) {
            Sounds.hit(player, Module.HIT_SOUND);
        }
    }
}
