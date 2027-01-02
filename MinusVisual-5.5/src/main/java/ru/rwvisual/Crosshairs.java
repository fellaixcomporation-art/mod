package ru.rwvisual;

import net.minecraft.client.gui.DrawContext;

/** Все прицелы - картинки 15x15. Последний - нарисованный игроком. */
public final class Crosshairs {
    public static final int N = 15;
    /** Свой прицел: строка из 225 символов, '1' - закрашенная точка. */
    public static final boolean[] custom = new boolean[N * N];

    public static int customIndex() {
        return Module.CROSSHAIR.options.length - 1;
    }

    static {
        for (int i = 3; i <= 11; i++) {
            custom[7 * N + i] = i != 7;
            custom[i * N + 7] = i != 7;
        }
    }

    public static boolean pixel(int type, int col, int row) {
        if (type == customIndex()) return custom[row * N + col];
        int x = col - 7;
        int y = row - 7;
        int ax = Math.abs(x);
        int ay = Math.abs(y);
        double d = Math.sqrt(x * x + y * y);
        boolean cross = (x == 0 && ay >= 3 && ay <= 6) || (y == 0 && ax >= 3 && ax <= 6);
        return switch (type) {
            case 0 -> cross;
            case 1 -> ax <= 1 && ay <= 1;
            case 2 -> Math.max(ax, ay) == 4;
            case 3 -> cross || (x == 0 && y == 0);
            case 4 -> Math.abs(d - 5) < 0.5;
            case 5 -> Math.abs(d - 5) < 0.5 || (ax <= 1 && ay <= 1 && ax + ay < 2);
            case 6 -> (y == 0 && ax >= 2 && ax <= 6) || (x == 0 && y >= 2 && y <= 6);
            case 7 -> ax + ay == 5;
            case 8 -> Math.max(ax, ay) == 6 && Math.min(ax, ay) >= 3;
            case 9 -> ax == ay && ax >= 2 && ax <= 5;
            case 10 -> y >= 1 && y <= 5 && (y == ax + 1 || y == ax);
            case 11 -> Math.abs(d - 6) < 0.5 || (x == 0 && ay >= 2) || (y == 0 && ax >= 2);
            case 12 -> (ax <= 1 && ay >= 3 && ay <= 6) || (ay <= 1 && ax >= 3 && ax <= 6);
            case 13 -> (y == 4 && ax <= 5) || (y >= -5 && y < 4 && ax == (y + 5) / 2);
            default -> (x == 0 && y == 0) || (ax == 4 && ay <= 1) || (ay == 4 && ax <= 1);
        };
    }

    public static void draw(DrawContext ctx, int type, int x, int y, int cell, int color) {
        for (int row = 0; row < N; row++) {
            for (int col = 0; col < N; col++) {
                if (pixel(type, col, row)) {
                    ctx.fill(x + col * cell, y + row * cell, x + (col + 1) * cell, y + (row + 1) * cell, color);
                }
            }
        }
    }

    public static String encode() {
        StringBuilder s = new StringBuilder();
        for (boolean b : custom) s.append(b ? '1' : '0');
        return s.toString();
    }

    public static void decode(String s) {
        for (int i = 0; i < custom.length && i < s.length(); i++) custom[i] = s.charAt(i) == '1';
    }
}
