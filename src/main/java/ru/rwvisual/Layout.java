package ru.rwvisual;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Исправление команд, набранных не в той раскладке. Только текст, без игры. */
public final class Layout {
    private static final String RU = "йцукенгшщзхъфывапролджэячсмитьбю.ё";
    private static final String EN = "qwertyuiop[]asdfghjkl;'zxcvbnm,./`";

    /** Команды с перепиской: текст сообщения не трогаем, только ник. */
    private static final Set<String> TELL = Set.of("m", "msg", "tell", "w", "whisper", "pm", "t");
    /** Здесь всё после команды - обычный текст. */
    private static final Set<String> TEXT = Set.of("r", "reply", "me", "say", "ad", "bc", "broadcast",
            "helpop", "report", "mail", "clan", "cc", "pc");

    public static String toEnglish(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            int i = RU.indexOf(Character.toLowerCase(c));
            if (c == '.' || i < 0) {
                out.append(c);
            } else {
                char en = EN.charAt(i);
                out.append(Character.isUpperCase(c) ? Character.toUpperCase(en) : en);
            }
        }
        return out.toString();
    }

    private static boolean cyrillic(String text) {
        return text.chars().anyMatch(c -> Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CYRILLIC);
    }

    /**
     * command - без косой черты. Возвращает исправленную команду или null, если менять нечего.
     * known - команды, которые есть на сервере; typos - чинить ли одну опечатку.
     */
    public static String fix(String command, Collection<String> known, boolean typos) {
        String[] parts = command.split(" ", -1);
        if (parts[0].isEmpty() || known.contains(parts[0])) {
            // команда набрана верно, но, возможно, аргумент в другой раскладке не трогаем
            return null;
        }
        String name = toEnglish(parts[0]).toLowerCase(Locale.ROOT);
        boolean layout = cyrillic(parts[0]);
        if (!known.contains(name)) {
            String close = typos ? closest(name, known) : null;
            if (close == null) return null;
            name = close;
        }
        parts[0] = name;
        // аргументы переводим, только если ошиблись раскладкой
        if (layout && !TEXT.contains(name)) {
            int last = TELL.contains(name) ? Math.min(2, parts.length) : parts.length;
            for (int i = 1; i < last; i++) parts[i] = toEnglish(parts[i]);
        }
        String fixed = String.join(" ", parts);
        return fixed.equals(command) ? null : fixed;
    }

    /** Единственная команда, отличающаяся одной буквой; при нескольких вариантах не угадываем. */
    private static String closest(String name, Collection<String> known) {
        if (name.length() < 4) return null;
        List<String> found = new ArrayList<>();
        for (String other : known) {
            if (oneMistake(name, other) && !found.contains(other)) found.add(other);
        }
        return found.size() == 1 ? found.get(0) : null;
    }

    /** Лишняя, пропущенная, неверная буква или две соседние местами. */
    private static boolean oneMistake(String a, String b) {
        if (a.equals(b) || Math.abs(a.length() - b.length()) > 1) return false;
        int i = 0;
        while (i < a.length() && i < b.length() && a.charAt(i) == b.charAt(i)) i++;
        if (a.length() > b.length()) return a.substring(i + 1).equals(b.substring(i));
        if (a.length() < b.length()) return a.substring(i).equals(b.substring(i + 1));
        if (a.substring(i + 1).equals(b.substring(i + 1))) return true;
        return i + 1 < a.length() && a.charAt(i) == b.charAt(i + 1) && a.charAt(i + 1) == b.charAt(i)
                && a.substring(i + 2).equals(b.substring(i + 2));
    }
}
