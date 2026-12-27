package ru.rwvisual;

/** Все функции клиента. options - варианты настройки (если есть). */
public enum Module {
    WATERMARK("Ватермарка", Category.HUD, true),
    FPS("Счётчик FPS", Category.HUD, true),
    PING("Пинг", Category.HUD, true),
    CLOCK("Часы", Category.HUD, false),
    COORDS("Координаты", Category.HUD, true),
    SPEED("Скорость (блоки/с)", Category.HUD, false),
    SESSION("Время сессии", Category.HUD, false),
    ARRAY_LIST("Список функций", Category.HUD, false),
    ARMOR("Броня и прочность", Category.HUD, true),
    INVENTORY("Инвентарь на экране", Category.HUD, false),
    POTIONS("Эффекты зелий", Category.HUD, true),
    KEYSTROKES("Клавиши и CPS", Category.HUD, true),
    COUNTERS("Тотемы и гэпплы", Category.HUD, true),
    TARGET_HUD("Панель цели", Category.HUD, true),

    BIOME("Биом", Category.HUD, false),
    COMPASS("Компас", Category.HUD, true),
    MEMORY("Память (ОЗУ)", Category.HUD, false),
    HAND_ITEM("Предмет в руке", Category.HUD, false),
    COMBO("Счётчик комбо", Category.HUD, true),
    NOTIFY("Уведомления", Category.HUD, true),

    LOW_HP("Красные края при низком HP", Category.VISUAL, true),
    HALO("Нимб (вид от 3 лица)", Category.VISUAL, false, "Белый", "Огонь", "Душа"),
    TARGET_SQUARE("Квадрат на цели", Category.VISUAL, true, "Крутится", "Ровный", "Уголки"),
    CROSSHAIR("Свой прицел", Category.VISUAL, false, "Крест", "Точка", "Квадрат"),
    HIT_MARKER("Метка попадания", Category.VISUAL, true),
    HIT_PARTICLES("Частицы удара", Category.VISUAL, true, "Крит", "Магия", "Сердца", "Искры"),
    KILL_EFFECT("Эффект убийства", Category.VISUAL, true),
    JUMP_CIRCLE("Круг при прыжке", Category.VISUAL, true, "Белый", "Синий", "Огонь"),
    TRAIL("След за игроком", Category.VISUAL, false, "Душа", "Огонь", "Сакура", "Сердца"),
    AMBIENT("Частицы вокруг", Category.VISUAL, false, "Снег", "Сакура", "Искры"),
    TARGET_RING("Кольцо вокруг цели", Category.VISUAL, false),
    TIME_CHANGER("Время суток", Category.VISUAL, false, "Закат", "Ночь", "День", "Утро"),
    LOW_FIRE("Низкий огонь", Category.VISUAL, true),
    NO_HURT_CAM("Без тряски камеры", Category.VISUAL, true),

    FULLBRIGHT("Fullbright", Category.UTIL, true),
    ZOOM("Зум (клавиша C)", Category.UTIL, true, "4x", "2x", "8x"),
    SPRINT("Авто-спринт", Category.UTIL, false),
    HIT_SOUND("Звук удара", Category.UTIL, false, "Опыт", "Колокол", "Дзынь", "Кристалл", "Стрела"),
    COOLDOWN("Полоска заряда удара", Category.UTIL, false),
    DURABILITY_ALERT("Сигнал о поломке", Category.UTIL, true),
    DEATH_COORDS("Координаты смерти", Category.UTIL, true);

    public enum Category {
        HUD("Интерфейс"), VISUAL("Визуалы"), UTIL("Утилиты");

        public final String title;

        Category(String title) {
            this.title = title;
        }
    }

    public final String title;
    public final Category category;
    public final String[] options;
    public boolean enabled;
    public int option;

    Module(String title, Category category, boolean enabled, String... options) {
        this.title = title;
        this.category = category;
        this.enabled = enabled;
        this.options = options;
    }
}
