package ru.rwvisual;

import java.util.HashMap;
import java.util.Map;

/** Английский язык интерфейса: переводим готовые строки перед выводом. */
public final class Lang {
    private static final Map<String, String> EXACT = new HashMap<>();
    /** Куски строк, в которых есть числа или названия. */
    private static final String[][] PARTS = {
            {"[MinusVisual] Таймер закончился", "[MinusVisual] Timer is up"},
            {"Что подобрано", "Pickup log"},
            {"Чем левее ползунки, тем ближе туман", "Sliders to the left bring fog closer"},
            {"Своё небо", "Custom sky"},
            {"Цвет неба", "Sky color"},
            {"Туман от", "Fog start"},
            {"Туман до", "Fog end"},
            {"Тяните мышкой, чтобы повернуть", "Drag to rotate"},
            {"Мастерская", "Workshop"},
            {"Перелив в два цвета: вкл", "Two-color gradient: on"},
            {"Второй цвет (перелив)", "Second color (gradient)"},
            {"Высота", "Height"},
            {"Убрать", "Remove"},
            {"Возьмите предмет в руку, и появится зона", "Hold an item to see its zone"},
            {"не проверено, можно изменить", "unverified, can be changed"},
            {"из описания предмета", "from item description"},
            {"своё значение", "custom value"},
            {"по вики FunTime", "FunTime wiki"},
            {"по вики HolyWorld", "HolyWorld wiki"},
            {"[MinusVisual] Команда исправлена:", "[MinusVisual] Command fixed:"},
            {"Т9 команд", "Command T9"},
            {"И опечатки", "And typos"},
            {"Раскладка", "Layout"},
            {"Воронка", "Vortex"},
            {"Взрыв", "Burst"},
            {"Свечение брони и меча", "Armor and sword glow"},
            {"Что красить у противника", "What to tint on the enemy"},
            {"Меч и инструменты", "Sword and tools"},
            {"Посмотреть на себя", "Look at yourself"},
            {"Здесь выключено", "Off here"},
            {"Здесь включено", "On here"},
            {"Время, сек", "Time, sec"},
            {"Противника", "Enemy"},
            {"Свечение", "Glow"},
            {"Хит колор", "Hit color"},
            {"Галактика", "Galaxy"},
            {"Перелив", "Shimmer"},
            {"Яркость", "Brightness"},
            {"Вешаются на рукоять меча и инструментов", "Hang on sword and tool handles"},
            {"Брелки", "Charms"},
            {"Эмоции (клавиша G)", "Emotes (G key)"},
            {"Эмоции", "Emotes"},
            {"Помахать", "Wave"},
            {"Танец", "Dance"},
            {"Хлопать", "Clap"},
            {"Приветствие", "Salute"},
            {"Дэб", "Dab"},
            {"Победа", "Victory"},
            {"Фейспалм", "Facepalm"},
            {"Не знаю", "Shrug"},
            {"Отмена", "Cancel"},
            {"Кликай по мишеням 30 секунд", "Click targets for 30 seconds"},
            {"Складывай одинаковые плитки", "Merge equal tiles"},
            {"Игра окончена. Пробел - заново", "Game over. Space to restart"},
            {"Ходов нет. Пробел - заново", "No moves. Space to restart"},
            {"Стрелки или WASD", "Arrows or WASD"},
            {"Тренировка аима", "Aim trainer"},
            {"Мини-игры", "Mini games"},
            {"Змейка", "Snake"},
            {"Салют", "Fireworks"},
            {"Души", "Souls"},
            {"Волны", "Waves"},
            {"Анимация удара (обе руки)", "Swing animation (both hands)"},
            {"В покое: нет", "Idle: none"},
            {"Не опускать", "Keep raised"},
            {"Без удара", "No swing"},
            {"Апперкот", "Uppercut"},
            {"Рубящий", "Chop"},
            {"Блок 1.7", "1.7 block"},
            {"Кружение", "Spinning"},
            {"Парение", "Floating"},
            {"Скорость", "Speed"},
            {"Крутка", "Twirl"},
            {"Дуга", "Arc"},
            {"Кастомные руки", "Custom hands"},
            {"Влево / вправо", "Left / right"},
            {"Вниз / вверх", "Down / up"},
            {"Дальше / ближе", "Far / near"},
            {"Правая рука", "Right hand"},
            {"Левая рука", "Left hand"},
            {"Показать удар", "Show swing"},
            {"Сбросить руку", "Reset hand"},
            {"Без анимации", "No animation"},
            {"Удар вниз", "Chop"},
            {"Плавная", "Smooth"},
            {"Вращение", "Spin"},
            {"Обычная", "Default"},
            {"Тычок", "Stab"},
            {"Размах", "Strength"},
            {"Вбок", "Side"},
            {"ФТ хелпер", "FT helper"},
            {"ХВ хелпер", "HW helper"},
            {"Цвет и вид", "Color and style"},
            {"Перезарядка: нет", "Cooldowns: none"},
            {"На врага", "On enemy"},
            {"На себе", "On you"},
            {"Противник", "Enemy"},
            {"Надето", "Wearing"},
            {"Активно", "Active"},
            {"Пусто", "Empty"},
            {"Косметика", "Cosmetics"},
            {"Лепестки сакуры", "Sakura petals"},
            {"Звёздный круг над головой", "Star ring"},
            {"График FPS", "FPS graph"},
            {"Пройденный путь", "Distance walked"},
            {"Пройдено: ", "Walked: "},
            {"Магазин", "Shop"},
            {"Снять всё", "Remove all"},
            {"Страница ", "Page "},
            {"Время до ночи", "Time until night"},
            {"До утра ", "Until day "},
            {"До ночи ", "Until night "},
            {"Таймер", "Timer"},
            {"Перезарядка предметов", "Item cooldowns"},
            {"Онлайн сервера", "Server online"},
            {"Выключить снег", "Turn snow off"},
            {"Снежный режим", "Snow mode"},
            {"Онлайн: ", "Online: "},
            {"Серверов пока нет, нажмите «Добавить»", "No servers yet, press Add"},
            {"Сервер не найден", "Server not found"},
            {"Сетевая игра", "Multiplayer"},
            {"Игроки: ", "Players: "},
            {"Пинг: ", "Ping: "},
            {"Версия: ", "Version: "},
            {"Фон: ", "Background: "},
            {"Менеджер инвентаря", "Inventory manager"},
            {"Мест нет (максимум 4)", "Full (4 max)"},
            {"+ Сохранить инвентарь", "+ Save inventory"},
            {"Наборы вещей", "Item kits"},
            {"Название набора", "Kit name"},
            {"Всё на месте", "All in place"},
            {"Не хватает:", "Missing:"},
            {"...и ещё ", "...and "},
            {"Наборы", "Kits"},
            {"Набор ", "Kit "},
            {"Вы играете как ", "Playing as "},
            {"Из лаунчера: ", "Launcher: "},
            {"Стрелы: ", "Arrows: "},
            {"Свободно слотов: ", "Free slots: "},
            {"Свет: ", "Light: "},
            {"День: ", "Day: "},
            {"§eЗаканчивается зелье: ", "§ePotion ending: "},
            {"Построено: ", "Built: "},
            {"Ошибок: ", "Mistakes: "},
            {"Слой: все", "Layer: all"},
            {"Слой: ", "Layer: "},
            {"[MinusVisual] Вы умерли: ", "[MinusVisual] You died: "},
            {"Клавиша включения: ", "Toggle key: "},
            {"Выбрано: ", "Selected: "},
            {"   •   страница ", "   •   page "},
            {" (колёсико)", " (scroll)"},
            {" из ", " of "},
            {"Биом: ", "Biome: "},
            {"ОЗУ ", "RAM "},
            {" МБ", " MB"},
            {"Секундомер ", "Stopwatch "},
            {"Сессия ", "Session "},
            {" бл/с", " b/s"},
            {"Комбо x", "Combo x"},
            {"Прицелы: ", "Crosshairs: "},
            {"Прицел: ", "Crosshair: "},
            {"Зеркало: ", "Mirror: "},
            {"Мышь ", "Mouse "},
            {" с назад", " s ago"},
            {"§cСкоро сломается: ", "§cAlmost broken: "},
            {"Мир ", "Overworld "},
            {"Ад ", "Nether "},
    };

    static {
        add("Красное худи", "Red hoodie");
        add("Синее худи", "Blue hoodie");
        add("Чёрное худи", "Black hoodie");
        add("Розовое худи", "Pink hoodie");
        add("Спорт красный", "Red sport");
        add("Спорт синий", "Blue sport");
        add("Кот", "Cat");
        add("Медведь", "Bear");
        add("Лягушка", "Frog");
        add("Тигр", "Tiger");
        add("Ангел", "Angel");
        add("Демон", "Demon");
        add("Пришелец", "Alien");
        add("Доктор", "Doctor");
        add("Пожарный", "Firefighter");
        add("Шахтёр", "Miner");
        add("Король", "King");
        add("Вампир", "Vampire");
        add("Мумия", "Mummy");
        add("Снеговик", "Snowman");
        add("Пчела", "Bee");
        add("Диджей", "DJ");
        add("Полицейский", "Police");
        add("Галактика", "Galaxy");
        add("Лавовый", "Lava");
        add("Студент", "Student");
        add("Ник игрока...", "Player nick...");
        add("Скачать", "Download");
        add("Скачиваю...", "Downloading...");
        add("Не нашёл такой скин", "Skin not found");
        add("Своё главное меню", "Custom main menu");
        add("Одиночная игра", "Singleplayer");
        add("Сетевая игра", "Multiplayer");
        add("Моды", "Mods");
        add("Настройки игры", "Game options");
        add("Выйти из игры", "Quit game");
        add("Аккаунты", "Accounts");
        add("Скины", "Skins");
        add("Классическое меню", "Classic menu");
        add("Не удалось открыть список модов", "Could not open the mod list");
        add("Новый ник (латиницей)", "New nickname");
        add("Создать", "Create");
        add("Только для серверов без лицензии. Колёсико листает.", "Offline-mode servers only. Scroll to page.");
        add("Скин видите только вы", "Only you see this skin");
        add("не 64x64", "not 64x64");
        add("Руки: тонкие", "Arms: slim");
        add("Руки: обычные", "Arms: classic");
        add("Обычный скин", "Default skin");
        add("Колёсико - дальше", "Scroll for more");
        add("Ниндзя", "Ninja");
        add("Рыцарь", "Knight");
        add("Космонавт", "Astronaut");
        add("Худи", "Hoodie");
        add("Киберпанк", "Cyberpunk");
        add("Огненный маг", "Fire mage");
        add("Ледяной маг", "Ice mage");
        add("Пират", "Pirate");
        add("Зомби", "Zombie");
        add("Робот", "Robot");
        add("Самурай", "Samurai");
        add("Лесник", "Ranger");
        add("Повар", "Chef");
        add("Панда", "Panda");
        add("Лис", "Fox");
        add("Скелет", "Skeleton");
        add("Костюм", "Suit");
        add("Хотбар клиента", "Client hotbar");
        add("Карточки", "Cards");
        add("Минимал", "Minimal");
        add("Моушен блюр", "Motion blur");
        add("Без дождя", "No rain");
        add("Скрыть боссбар", "Hide boss bar");
        add("Осторожно, бездна", "Void warning");
        add("Стрелы и свободные слоты", "Arrows and free slots");
        add("Сила", "Strength");
        add("§cОсторожно: под вами бездна", "§cCareful: void below");
        add("Спираль вокруг игрока", "Spiral around player");
        add("Кольца-гироскоп", "Gyro rings");
        add("Метеоры в небе", "Sky meteors");
        add("Радужная полоса сверху", "Rainbow top line");
        add("Светящиеся следы", "Glowing footprints");
        add("Молния при убийстве", "Kill lightning");
        add("Метка на месте смерти", "Death waypoint");
        add("Напоминание отдохнуть", "Break reminder");
        add("Смерть", "Death");
        add("§bВы играете уже час, сделайте перерыв", "§bAn hour of play, take a break");
        add("Орбита кристаллов", "Orbiting crystals");
        add("Аура под ногами", "Feet aura");
        add("Свечение хотбара", "Hotbar glow");
        add("Киношные полосы", "Cinematic bars");
        add("Где спавнятся мобы", "Mob spawn spots");
        add("Время в чате", "Chat timestamps");
        add("Конец зелья", "Potion ending alert");
        add("Свет и день", "Light and day");
        add("Помощник стройки", "Build helper");
        add("Зельеварка (простая)", "Simple brewer");
        add("Схемы", "Schematics");
        add("Повернуть", "Rotate");
        add("Слои", "Layers");
        add("Поставить", "Place");
        add("Убрать", "Remove");
        add("все", "all");
        add("Ваш файл", "Your file");
        add("Файл не открылся", "Could not open the file");
        add("Авто-зельеварка", "Auto brewer");
        add("Авто-печь", "Auto furnace");
        add("Ферма кактуса", "Cactus farm");
        add("Ферма мобов и опыта", "Mob and XP farm");
        add("Грядка 9x9", "9x9 crop field");
        add("Ферма тростника", "Sugar cane farm");
        add("Тыквы и арбузы", "Pumpkins and melons");
        add("Стол зачарований 30", "Level 30 enchanting");
        add("Стена склада", "Storage wall");
        add("Убежище", "Shelter");
        add("Верх: ингредиент. Бок: порошок и бутылки. Рычаг вкл - варит, выкл - забирает.", "Top: ingredient. Side: powder and bottles. Lever on brews, off collects.");
        add("Верхний сундук: что плавить. Боковой: топливо. Нижний: готовое.", "Top chest: input. Side: fuel. Bottom: output.");
        add("Кактус растёт, ломается о забор, вода несёт его в воронку.", "Cactus grows, breaks on the fence, water carries it to the hopper.");
        add("Стройте в воздухе. Мобы падают с 1 HP, бейте через щель над сундуком.", "Build in the sky. Mobs land with 1 HP, hit them through the gap.");
        add("Один источник воды в центре поливает всё поле.", "One water source in the middle hydrates the field.");
        add("Ломайте верхние блоки, нижний вырастет заново.", "Break the upper blocks, the bottom one regrows.");
        add("Плоды растут на крайних грядках из земли.", "Fruit grows on the outer dirt rows.");
        add("15 полок дают максимальный уровень.", "15 shelves give the maximum level.");
        add("12 двойных сундуков. Подпишите их рамками.", "12 double chests. Label them with item frames.");
        add("Дом 7x7 с кроватью, печью, верстаком и сундуком.", "A 7x7 house with bed, furnace, table and chest.");
        add("Вкл", "On");
        add("Выкл", "Off");
        add("вкл", "on");
        add("выкл", "off");
        add("Ванильные", "Vanilla");
        add("Кастомные", "Custom");
        add("Свои файлы: колёсико - дальше", "Your files: scroll for more");
        add("Открыть папку", "Open folder");
        add("Громкость", "Volume");
        add("Высота", "Pitch");
        add("Назад", "Back");
        add("Интерфейс", "HUD");
        add("Визуалы", "Visuals");
        add("Утилиты", "Utility");
        add("Метки", "Marks");
        add("Бинды", "Binds");
        add("Настройки", "Settings");
        add("Название", "Name");
        add("Поиск...", "Search...");
        add("⚙ Настроить", "⚙ Settings");
        add("Добавить", "Add");
        add("+ Метка там, где я стою (в игре клавиша B)", "+ Mark where I stand (key B in game)");
        add("Ватермарка", "Watermark");
        add("Счётчик FPS", "FPS counter");
        add("Пинг", "Ping");
        add("Часы", "Clock");
        add("Координаты", "Coordinates");
        add("Скорость (блоки/с)", "Speed (blocks/s)");
        add("Время сессии", "Session time");
        add("Список функций", "Module list");
        add("Броня и прочность", "Armor and durability");
        add("Инвентарь на экране", "Inventory on screen");
        add("Эффекты зелий", "Potion effects");
        add("Клавиши и CPS", "Keys and CPS");
        add("Тотемы и гэпплы", "Totems and gapples");
        add("Панель цели", "Target panel");
        add("Биом", "Biome");
        add("Компас", "Compass");
        add("Память (ОЗУ)", "Memory (RAM)");
        add("Предмет в руке", "Held item");
        add("Счётчик комбо", "Combo counter");
        add("Уведомления", "Notifications");
        add("Красные края при низком HP", "Red edges on low HP");
        add("Нимб (3 лицо)", "Halo (3rd person)");
        add("Панель /near", "/near panel");
        add("Обычная", "Default");
        add("Авто-обновление /near", "/near auto refresh");
        add("15 с", "15 s");
        add("10 с", "10 s");
        add("30 с", "30 s");
        add("60 с", "60 s");
        add("Секундомер", "Stopwatch");
        add("Клон игрока", "Fake player");
        add("Фрилук (Левый Alt)", "Free look (Left Alt)");
        add("Крылья (3 лицо)", "Wings (3rd person)");
        add("Метки на экране", "Waypoints on screen");
        add("Видимость в воде", "Water visibility");
        add("Видимость в лаве", "Lava visibility");
        add("Квадрат на цели", "Target square");
        add("Скобки", "Brackets");
        add("Ровный", "Solid");
        add("Уголки", "Corners");
        add("Свой прицел", "Custom crosshair");
        add("Крест", "Cross");
        add("Точка", "Dot");
        add("Квадрат", "Square");
        add("Крест с точкой", "Cross dot");
        add("Круг", "Circle");
        add("Круг с точкой", "Circle dot");
        add("Т-образный", "T shape");
        add("Ромб", "Diamond");
        add("Икс", "X");
        add("Шеврон", "Chevron");
        add("Снайпер", "Sniper");
        add("Толстый крест", "Thick cross");
        add("Треугольник", "Triangle");
        add("Четыре штриха", "Four lines");
        add("Мой", "Mine");
        add("Метка попадания", "Hit marker");
        add("Эффект удара", "Hit effect");
        add("Кристаллы", "Crystals");
        add("Искры", "Sparks");
        add("Волна", "Wave");
        add("Эффект убийства", "Kill effect");
        add("Волна при прыжке", "Jump circle");
        add("Одна", "Single");
        add("Двойная", "Double");
        add("Шлейф за игроком", "Player trail");
        add("Лента", "Ribbon");
        add("Две линии", "Two lines");
        add("По земле", "Ground");
        add("Атмосфера вокруг", "Ambient particles");
        add("Светлячки", "Fireflies");
        add("Снег", "Snow");
        add("Кольцо вокруг цели", "Target ring");
        add("Шляпа (3 лицо)", "Hat (3rd person)");
        add("Подсветка блока", "Block overlay");
        add("Заливка", "Fill");
        add("Градиент", "Gradient");
        add("Пульс", "Pulse");
        add("Перелив", "Shimmer");
        add("Полосы", "Stripes");
        add("Сканер", "Scanner");
        add("Клетка", "Checker");
        add("Контур", "Outline");
        add("Огонь", "Fire");
        add("Радуга", "Rainbow");
        add("Вода", "Water");
        add("Лава", "Lava");
        add("Космос", "Galaxy");
        add("Голограмма", "Hologram");
        add("Кристалл", "Crystal");
        add("Время суток", "Time of day");
        add("Закат", "Sunset");
        add("Ночь", "Night");
        add("День", "Day");
        add("Утро", "Morning");
        add("Низкий огонь", "Low fire");
        add("Без тряски камеры", "No hurt cam");
        add("Траектория перла", "Pearl prediction");
        add("Защита от выброса", "Drop lock");
        add("С вещами", "With gear");
        add("Только слоты", "Slots only");
        add("Напоминание о еде", "Food reminder");
        add("Инвентарь заполнен", "Full inventory");
        add("Копировать XYZ (H)", "Copy XYZ (H)");
        add("Буст FPS", "FPS boost");
        add("Мягкий", "Soft");
        add("Сильный", "Strong");
        add("Максимум", "Maximum");
        add("Зум (клавиша C)", "Zoom (key C)");
        add("Авто-спринт", "Auto sprint");
        add("Звук удара", "Hit sound");
        add("Опыт", "XP");
        add("Колокол", "Bell");
        add("Дзынь", "Ding");
        add("Стрела", "Arrow");
        add("Наковальня", "Anvil");
        add("Крит", "Crit");
        add("Удар", "Punch");
        add("Стекло", "Glass");
        add("Уровень", "Level up");
        add("Ксилофон", "Xylophone");
        add("Щелчок", "Click");
        add("Тотем", "Totem");
        add("Гром", "Thunder");
        add("Фейерверк", "Firework");
        add("Звук крита", "Crit sound");
        add("Полоска заряда удара", "Attack cooldown bar");
        add("Сигнал о поломке", "Durability alert");
        add("Координаты смерти", "Death coordinates");
        add("Прицелы", "Crosshairs");
        add("Свой: ЛКМ рисует, ПКМ стирает", "Own: LMB draws, RMB erases");
        add("Скопировать выбранный", "Copy selected");
        add("Очистить", "Clear");
        add("Цвет и размер", "Color and size");
        add("включён", "enabled");
        add("выключен", "disabled");
        add("Как в игре", "In-game view");
        add("Палитра", "Color picker");
        add("Готово", "Done");
        add("Код цвета можно напечатать", "You can type the color code");
        add("Тяните блоки мышкой. Колёсико над блоком меняет размер.", "Drag blocks with the mouse. Scroll over a block to resize.");
        add("Инвентарь", "Inventory");
        add("Ю", "S");
        add("ЮЗ", "SW");
        add("З", "W");
        add("СЗ", "NW");
        add("С", "N");
        add("СВ", "NE");
        add("В", "E");
        add("ЮВ", "SE");
        add("Цель", "Target");
        add("ЛКМ", "LMB");
        add("СКМ", "MMB");
        add("ПКМ", "RMB");
        add("/near: нажмите N", "/near: press N");
        add("ждём ответ...", "waiting...");
        add("сервер не прислал список", "no list from server");
        add("Свои команды", "Commands");
        add("Бинды: нажмите клавишу, затем выберите функцию или команду", "Binds: press a key, then pick a module or command");
        add("← Меню", "← Menu");
        add("Клавиша не выбрана", "No key selected");
        add("Сначала выберите клавишу", "Pick a key first");
        add("Нажмите сюда и напишите, например /spawn", "Click here and type, e.g. /spawn");
        add("Сохранить", "Save");
        add("Размер", "Size");
        add("Скорость", "Speed");
        add("Видимость", "Opacity");
        add("Количество", "Amount");
        add("Вариант", "Style");
        add("только один", "only one");
        add("выбирается в галерее прицелов", "picked in the crosshair gallery");
        add("Слоты", "Slots");
        add("Цвет  (T - тема, R - радуга, + - свой)", "Color  (T - theme, R - rainbow, + - own)");
        add("Нажмите клавишу... (Delete - убрать)", "Press a key... (Delete - clear)");
        add("нет", "none");
        add("Сбросить", "Reset");
        add("Бабл", "Bubble");
        add("Клик", "Tap");
        add("Неон", "Neon");
        add("Монета", "Coin");
        add("Лазер", "Laser");
        add("Бас", "Bass");
        add("Хрусталь", "Glassy");
        add("Поп", "Pop");
        add("Кибер", "Cyber");
        add("Клинок", "Blade");
        add("Металл", "Metal");
        add("8-бит", "8-bit");
        add("Капля", "Drop");
        add("Хлыст", "Whip");
        add("Гонг", "Gong");
        add("[MinusVisual] Метка поставлена", "[MinusVisual] Waypoint set");
        add("[MinusVisual] Координаты скопированы", "[MinusVisual] Coordinates copied");
        add("§6Пора поесть", "§6Time to eat");
        add("§eИнвентарь заполнен", "§eInventory is full");
        add("§cВыброс заблокирован", "§cDrop blocked");
        add("Язык меню", "Menu language");
        add("Сбросить положение блоков на экране", "Reset HUD positions");
        add("Меню открывается правым Shift", "Right Shift opens the menu");
    }

    private static void add(String ru, String en) {
        EXACT.put(ru, en);
    }

    public static String t(String s) {
        return Config.english ? en(s) : s;
    }

    public static String en(String s) {
        String exact = EXACT.get(s);
        if (exact != null) return exact;
        if (s.startsWith("♪ ")) return "♪ " + en(s.substring(2));
        for (String end : new String[]{": вкл", ": выкл"}) {
            if (s.endsWith(end)) {
                return en(s.substring(0, s.length() - end.length())) + (end.equals(": вкл") ? ": on" : ": off");
            }
        }
        int bracket = s.indexOf(" [");
        if (bracket > 0 && s.endsWith("]")) return en(s.substring(0, bracket)) + en(s.substring(bracket));
        for (String[] part : PARTS) {
            if (s.contains(part[0])) s = s.replace(part[0], part[1]);
        }
        return s;
    }
}
