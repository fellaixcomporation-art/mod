package ru.rwvisual;

import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Т9 команд: ".рщьу" и "/рщьу" превращаются в "/home". */
public final class CommandFix {
    /** Частые команды серверов на случай, если сервер не прислал свой список. */
    private static final List<String> COMMON = List.of("home", "sethome", "delhome", "spawn", "tpa", "tpaccept",
            "tpahere", "tpdeny", "back", "warp", "warps", "rtp", "hub", "lobby", "ah", "shop", "sell", "pay",
            "balance", "money", "bal", "kit", "kits", "msg", "tell", "w", "r", "near", "ec", "enderchest",
            "trade", "clan", "cases", "menu", "server", "an", "login", "l", "register", "reg", "ignore",
            "list", "help", "report", "craft", "workbench", "feed", "heal", "fly", "gamemode", "seed",
            "time", "weather", "give", "me", "helpop", "find", "f", "ignorelist", "bonus", "daily");

    public static void register() {
        ClientSendMessageEvents.ALLOW_CHAT.register(CommandFix::chat);
        ClientSendMessageEvents.MODIFY_COMMAND.register(CommandFix::command);
    }

    private static Set<String> known() {
        Set<String> names = new HashSet<>();
        var network = MinecraftClient.getInstance().getNetworkHandler();
        if (network != null) {
            network.getCommandDispatcher().getRoot().getChildren().forEach(node -> names.add(node.getName()));
        }
        names.addAll(COMMON);
        return names;
    }

    private static String command(String command) {
        if (!Module.T9.enabled) return command;
        String fixed = Layout.fix(command, known(), Module.T9.option == 1);
        if (fixed == null) return command;
        tell(fixed);
        return fixed;
    }

    /** В русской раскладке клавиша "/" даёт точку, поэтому команда уходит в чат. */
    private static boolean chat(String message) {
        var player = MinecraftClient.getInstance().player;
        if (!Module.T9.enabled || player == null || message.length() < 2 || message.charAt(0) != '.') return true;
        String rest = message.substring(1);
        if (rest.charAt(0) == ' ' || rest.charAt(0) == '.') return true;
        // только кириллица в названии: сообщения вроде ".help" остаются сообщениями
        int first = rest.charAt(0);
        if (Character.UnicodeBlock.of(first) != Character.UnicodeBlock.CYRILLIC) return true;
        String fixed = Layout.fix(rest, known(), Module.T9.option == 1);
        if (fixed == null) return true;
        tell(fixed);
        player.networkHandler.sendChatCommand(fixed);
        return false;
    }

    private static void tell(String fixed) {
        var player = MinecraftClient.getInstance().player;
        if (player == null) return;
        String name = fixed.split(" ")[0];
        player.sendMessage(Text.literal(Lang.t("[MinusVisual] Команда исправлена:") + " /" + name), true);
    }
}
