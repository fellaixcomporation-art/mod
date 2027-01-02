package ru.rwvisual;

/** Все функции клиента. options - варианты настройки (если есть). */
public enum Module {
    SNOW("Снежный режим", Category.HUD, false),
    ITEM_COOLDOWN("Перезарядка предметов", Category.HUD, false),
    PICKUP_LOG("Что подобрано", Category.HUD, false),
    TIMER("Таймер", Category.HUD, false, "1 мин", "5 мин", "10 мин", "30 мин"),
    DAY_TIMER("Время до ночи", Category.HUD, false),
    DISTANCE("Пройденный путь", Category.HUD, false),
    ONLINE("Онлайн сервера", Category.HUD, false),
    MAIN_MENU("Своё главное меню", Category.HUD, true),
    HOTBAR("Хотбар клиента", Category.HUD, true, "Стекло", "Карточки", "Минимал"),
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

    CUSTOM_HAND("Кастомные руки", Category.VISUAL, false, "Обычная", "Плавная", "Рубящий", "Вбок",
            "Тычок", "Вращение", "Без удара", "Дуга", "Крутка", "Апперкот", "Блок 1.7"),
    CLONE("Клон игрока", Category.VISUAL, false),
    FREE_LOOK("Фрилук (Левый Alt)", Category.VISUAL, false),
    WINGS("Крылья (3 лицо)", Category.VISUAL, false, "Перья", "Демон", "Бабочка", "Лучи"),
    ORBIT("Орбита кристаллов", Category.VISUAL, false, "Кристаллы", "Шарики", "Звёзды", "Сердца", "Пузыри"),
    AURA("Аура под ногами", Category.VISUAL, false, "Дуги", "Кольцо", "Двойное", "Звезда", "Пульс"),
    HOTBAR_GLOW("Свечение хотбара", Category.VISUAL, false),
    CINEMA("Киношные полосы", Category.VISUAL, false),
    FOOTPRINTS("Светящиеся следы", Category.VISUAL, false),
    LIGHTNING("Молния при убийстве", Category.VISUAL, false),
    HELIX("Спираль вокруг игрока", Category.VISUAL, false, "Двойная", "Тройная", "Одна", "Сердца"),
    GYRO("Кольца-гироскоп", Category.VISUAL, false, "Два", "Три", "Атом"),
    METEORS("Метеоры в небе", Category.VISUAL, false),
    TOP_LINE("Радужная полоса сверху", Category.VISUAL, false),
    MOTION_BLUR("Моушен блюр", Category.VISUAL, false),
    CUSTOM_SKY("Своё небо", Category.VISUAL, false),
    SAKURA("Лепестки сакуры", Category.VISUAL, false),
    STARS_RING("Звёздный круг над головой", Category.VISUAL, false, "Шарики", "Звёзды", "Кристаллы", "Сердца"),
    LOW_HP("Красные края при низком HP", Category.VISUAL, true),
    HALO("Нимб (3 лицо)", Category.VISUAL, false, "Кольцо", "Двойной", "Корона", "Искры"),
    NEAR("Панель /near", Category.HUD, false, "50", "60", "100", "200", "Обычная"),
    NEAR_AUTO("Авто-обновление /near", Category.HUD, true, "15 с", "10 с", "30 с", "60 с"),
    BUILD_HELPER("Помощник стройки", Category.HUD, true),
    LIGHT_INFO("Свет и день", Category.HUD, false),
    SUPPLIES("Стрелы и свободные слоты", Category.HUD, false),
    STOPWATCH("Секундомер", Category.HUD, false),
    WAYPOINTS("Метки на экране", Category.VISUAL, true),
    WATER_VIEW("Видимость в воде", Category.VISUAL, false),
    LAVA_VIEW("Видимость в лаве", Category.VISUAL, false),
    TARGET_SQUARE("Квадрат на цели", Category.VISUAL, true, "Скобки", "Ровный", "Уголки"),
    CROSSHAIR("Свой прицел", Category.VISUAL, false, "Крест", "Точка", "Квадрат", "Крест с точкой",
            "Круг", "Круг с точкой", "Т-образный", "Ромб", "Уголки", "Икс", "Шеврон", "Снайпер",
            "Толстый крест", "Треугольник", "Четыре штриха", "Мой"),
    HIT_MARKER("Метка попадания", Category.VISUAL, true),
    HIT_PARTICLES("Эффект удара", Category.VISUAL, true, "Кристаллы", "Искры", "Волна", "Звёзды", "Сердца"),
    HIT_COLOR("Хит колор", Category.VISUAL, false, "Всё", "Скин", "Броня"),
    GLOW("Свечение брони и меча", Category.VISUAL, false),
    EMOTES("Эмоции (клавиша G)", Category.VISUAL, true),
    KILL_EFFECT("Эффект убийства", Category.VISUAL, true, "Луч", "Взрыв", "Души", "Салют",
            "Сердца", "Воронка", "Волны", "Крест"),
    JUMP_CIRCLE("Волна при прыжке", Category.VISUAL, true, "Одна", "Двойная", "Тройная", "Лучи", "Заливка"),
    TRAIL("Шлейф за игроком", Category.VISUAL, true, "Лента", "Две линии", "По земле", "Искры", "Сердца"),
    AMBIENT("Атмосфера вокруг", Category.VISUAL, false, "Светлячки", "Снег", "Звёздочки", "Пузыри", "Пепел"),
    TARGET_RING("Кольцо вокруг цели", Category.VISUAL, false, "Волна", "Двойное", "Призраки", "Кристаллы"),
    CHINA_HAT("Шляпа (3 лицо)", Category.VISUAL, false, "Конус", "Плоская", "Высокая", "Кольца"),
    BLOCK_OVERLAY("Подсветка блока", Category.VISUAL, false, "Заливка", "Градиент", "Пульс", "Перелив",
            "Полосы", "Сканер", "Клетка", "Контур", "Огонь", "Радуга",
            "Вода", "Лава", "Космос", "Голограмма", "Кристалл"),
    TIME_CHANGER("Время суток", Category.VISUAL, false, "Закат", "Ночь", "День", "Утро"),
    LOW_FIRE("Низкий огонь", Category.VISUAL, true),
    NO_HURT_CAM("Без тряски камеры", Category.VISUAL, true),

    T9("Т9 команд", Category.UTIL, true, "Раскладка", "И опечатки"),
    FT_HELPER("ФТ хелпер", Category.UTIL, false),
    HW_HELPER("ХВ хелпер", Category.UTIL, false),
    PREDICT("Траектория перла", Category.UTIL, false),
    LIGHT_OVERLAY("Где спавнятся мобы", Category.UTIL, false),
    CHAT_TIME("Время в чате", Category.UTIL, false),
    EFFECT_ALERT("Конец зелья", Category.UTIL, false),
    DEATH_MARK("Метка на месте смерти", Category.UTIL, false),
    BREAK_REMINDER("Напоминание отдохнуть", Category.UTIL, false),
    NO_RAIN("Без дождя", Category.UTIL, false),
    NO_BOSSBAR("Скрыть боссбар", Category.UTIL, false),
    VOID_ALERT("Осторожно, бездна", Category.UTIL, false),
    DROP_LOCK("Защита от выброса", Category.UTIL, false, "С вещами", "Только слоты"),
    FOOD_ALERT("Напоминание о еде", Category.UTIL, false),
    FULL_INV("Инвентарь заполнен", Category.UTIL, false),
    COPY_COORDS("Копировать XYZ (H)", Category.UTIL, true),
    FPS_GRAPH("График FPS", Category.UTIL, false),
    INV_MANAGER("Менеджер инвентаря", Category.UTIL, true),
    FPS_BOOST("Буст FPS", Category.UTIL, false, "Мягкий", "Сильный", "Максимум"),
    FULLBRIGHT("Fullbright", Category.UTIL, true),
    ZOOM("Зум (клавиша C)", Category.UTIL, true, "4x", "2x", "8x"),
    SPRINT("Авто-спринт", Category.UTIL, false),
    HIT_SOUND("Звук удара", Category.UTIL, false, "Опыт", "Колокол", "Дзынь", "Кристалл", "Стрела",
            "Наковальня", "Крит", "Удар", "Стекло", "Уровень", "Ксилофон", "Щелчок", "Тотем", "Гром", "Фейерверк"),
    CRIT_SOUND("Звук крита", Category.UTIL, false, "Опыт", "Колокол", "Дзынь", "Кристалл", "Стрела",
            "Наковальня", "Крит", "Удар", "Стекло", "Уровень", "Ксилофон", "Щелчок", "Тотем", "Гром", "Фейерверк"),
    SCROLLER("ItemScroller", Category.UTIL, false),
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
    /** Свой звуковой файл, пусто - встроенный звук. */
    public String file = "";
    /** -1 - цвет темы, дальше номер из палитры. */
    public int color = -1;
    /** Свой цвет из палитры, действует когда color == -2. */
    public int rgb = 0x8B5CF6;
    /** Второй цвет для перелива, -1 - выключен. */
    public int color2 = -1;
    /** Сдвиг эффекта по высоте в блоках. */
    public float lift;
    /** Защищённые слоты хотбара: бит 0 - первый слот. */
    public int slots;
    /** Сила эффекта от 0 до 100 (моушен блюр). */
    public int power = 50;
    public float size = 1f;
    public float speed = 1f;
    public float alpha = 1f;
    public float amount = 1f;
    /** Клавиша включения, -1 - не назначена. */
    public int key = -1;
    public boolean keyDown;
    /** Положение на экране в долях (0..1), -1 - стандартное. */
    public float x = -1f;
    public float y = -1f;

    /** Какой блок на экране отвечает за размер и положение этой функции. */
    public Module owner() {
        return switch (this) {
            case FPS, PING, CLOCK -> WATERMARK;
            case BIOME, MEMORY, HAND_ITEM, SESSION, STOPWATCH, LIGHT_INFO, SUPPLIES, ONLINE, DAY_TIMER, DISTANCE -> SPEED;
            default -> this;
        };
    }

    public void reset() {
        slots = 0;
        power = 50;
        color = -1;
        color2 = -1;
        lift = 0f;
        size = speed = alpha = amount = 1f;
        x = y = -1f;
        key = -1;
        file = "";
    }

    Module(String title, Category category, boolean enabled, String... options) {
        this.title = title;
        this.category = category;
        this.enabled = enabled;
        this.options = options;
    }
}
