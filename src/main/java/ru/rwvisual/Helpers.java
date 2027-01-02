package ru.rwvisual;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** ФТ и ХВ хелперы: размеры предметов в руке. */
public final class Helpers {
    public enum Shape { CIRCLE, THROW, BOX, WALL }

    /**
     * size - радиус или сторона по умолчанию; known - число взято из вики сервера.
     */
    public record Kind(String id, String title, Shape shape, int size, boolean known, Pattern name) {}

    public record Active(Module module, Kind kind, int size, String source) {}

    public static final List<Kind> FT = List.of(
            kind("ft.trap", "Трапка", Shape.BOX, 5, false, "трапк"),
            kind("ft.plast", "Пласт", Shape.WALL, 5, false, "(^|[^а-яё])пласт([^а-яё]|$)"),
            kind("ft.disorient", "Дезориентация", Shape.CIRCLE, 10, true, "дезориент"),
            kind("ft.dust", "Явная пыль", Shape.CIRCLE, 10, true, "явн\\S* пыл"),
            kind("ft.snow", "Снежок заморозка", Shape.THROW, 7, true, "заморозк"),
            kind("ft.aura", "Божья аура", Shape.CIRCLE, 2, false, "божь\\S* аур"));

    public static final List<Kind> HW = List.of(
            kind("hw.blasttrap", "Взрывная трапка", Shape.CIRCLE, 3, true, "взрывн\\S* трапк"),
            kind("hw.trap", "Трапка", Shape.BOX, 5, false, "трапк"),
            kind("hw.stun", "Стан", Shape.BOX, 30, true, "(^|[^а-яё])стан([^а-яё]|$)"),
            kind("hw.snow", "Ком снега", Shape.THROW, 7, false, "ком снега"),
            kind("hw.thing", "Взрывная штучка", Shape.CIRCLE, 3, false, "взрывн\\S* штуч"));

    /** Свои значения, заданные в меню хелпера. */
    public static final Map<String, Integer> OWN = new HashMap<>();

    private static final Pattern RADIUS = Pattern.compile("радиус\\D{0,15}?(\\d{1,3})");
    private static final Pattern SIDE = Pattern.compile("(\\d{1,2})\\s*[xх×*]\\s*\\d{1,2}");

    private static Kind kind(String id, String title, Shape shape, int size, boolean known, String name) {
        return new Kind(id, title, shape, size, known, Pattern.compile(name));
    }

    public static List<Kind> of(Module module) {
        return module == Module.FT_HELPER ? FT : HW;
    }

    public static Active current(ClientPlayerEntity player) {
        for (ItemStack stack : new ItemStack[]{player.getMainHandStack(), player.getOffHandStack()}) {
            if (stack.isEmpty()) continue;
            String name = stack.getName().getString().toLowerCase(Locale.ROOT);
            for (Module module : new Module[]{Module.FT_HELPER, Module.HW_HELPER}) {
                if (!module.enabled) continue;
                for (Kind kind : of(module)) {
                    if (kind.name().matcher(name).find()) return resolve(module, kind, stack);
                }
            }
        }
        return null;
    }

    /** Своё значение важнее описания предмета, описание важнее значения по умолчанию. */
    private static Active resolve(Module module, Kind kind, ItemStack stack) {
        Integer own = OWN.get(kind.id());
        if (own != null) return new Active(module, kind, own, "своё значение");
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore != null) {
            StringBuilder text = new StringBuilder();
            for (Text line : lore.lines()) text.append(line.getString()).append(' ');
            boolean round = kind.shape() == Shape.CIRCLE || kind.shape() == Shape.THROW;
            Matcher found = (round ? RADIUS : SIDE).matcher(text.toString().toLowerCase(Locale.ROOT));
            if (found.find()) {
                int size = Integer.parseInt(found.group(1));
                if (size > 0 && size <= 100) return new Active(module, kind, size, "из описания предмета");
            }
        }
        String source = !kind.known() ? "не проверено, можно изменить"
                : module == Module.FT_HELPER ? "по вики FunTime" : "по вики HolyWorld";
        return new Active(module, kind, kind.size(), source);
    }

    public static String describe(Shape shape, int size) {
        return switch (shape) {
            case BOX -> size + "×" + size + "×" + size;
            case WALL -> size + "×" + size;
            default -> "Радиус " + size + " бл.";
        };
    }
}
