package ru.rwvisual;

/** Все функции клиента. Чтобы добавить новую, допишите строку сюда. */
public enum Module {
    WATERMARK("Ватермарка", Category.HUD, true),
    INFO("FPS и пинг", Category.HUD, true),
    COORDS("Координаты + ад/мир", Category.HUD, true),
    ARRAY_LIST("Список включённых", Category.HUD, false),
    ARMOR("Броня и прочность", Category.HUD, true),
    POTIONS("Эффекты зелий", Category.HUD, true),
    KEYSTROKES("Клавиши и CPS", Category.HUD, true),
    COUNTERS("Тотемы, гэпплы, перлы", Category.HUD, true),
    TARGET_HUD("Панель цели", Category.HUD, true),
    SESSION("Время сессии", Category.HUD, false),

    CROSSHAIR("Свой прицел", Category.VISUAL, false),
    JUMP_CIRCLE("Круг при прыжке", Category.VISUAL, true),
    TRAIL("След за игроком", Category.VISUAL, false),
    HIT_PARTICLES("Частицы удара", Category.VISUAL, true),
    TARGET_RING("Кольцо вокруг цели", Category.VISUAL, false),
    TIME_CHANGER("Вечный закат", Category.VISUAL, false),
    LOW_FIRE("Низкий огонь", Category.VISUAL, true),
    NO_HURT_CAM("Без тряски от урона", Category.VISUAL, true),

    FULLBRIGHT("Fullbright", Category.UTIL, true),
    ZOOM("Зум (клавиша C)", Category.UTIL, true),
    SPRINT("Авто-спринт", Category.UTIL, false),
    HIT_SOUND("Звук удара", Category.UTIL, false),
    DURABILITY_ALERT("Предупреждение о поломке", Category.UTIL, true),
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
    public boolean enabled;

    Module(String title, Category category, boolean enabled) {
        this.title = title;
        this.category = category;
        this.enabled = enabled;
    }
}
