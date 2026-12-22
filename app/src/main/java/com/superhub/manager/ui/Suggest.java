package com.superhub.manager.ui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Подсказки команд Minecraft. */
final class Suggest {
    static final class Hint {
        final String label, result;

        Hint(String label, String result) {
            this.label = label;
            this.result = result;
        }
    }

    private static final String[][] COMMANDS = {
            {"give", "выдать предмет"}, {"gamemode", "режим игры"}, {"gamerule", "правило мира"}, {"tp", "телепорт"},
            {"op", "выдать оператора"}, {"deop", "снять оператора"}, {"ban", "забанить"}, {"ban-ip", "бан по IP"},
            {"pardon", "разбанить"}, {"kick", "выгнать"}, {"whitelist", "белый список"}, {"list", "кто онлайн"},
            {"say", "сообщение всем"}, {"msg", "личное сообщение"}, {"stop", "остановить сервер"},
            {"save-all", "сохранить мир"}, {"time", "время суток"}, {"weather", "погода"}, {"difficulty", "сложность"},
            {"effect", "эффект"}, {"enchant", "зачарование"}, {"xp", "опыт"}, {"kill", "убить"}, {"clear", "очистить инвентарь"},
            {"summon", "призвать"}, {"seed", "сид мира"}, {"plugins", "список плагинов"}, {"version", "версия ядра"},
            {"reload", "перезагрузить конфиги"}, {"tps", "нагрузка (Paper)"}, {"lp", "LuckPerms"}};
    private static final Pattern JOIN = Pattern.compile(": (\\.?\\w{2,16}) (joined|left) the game");
    private static final String PLAYER = "<игрок>";

    static void track(Collection<String> players, String line) {
        Matcher m = JOIN.matcher(line);
        if (!m.find()) return;
        if (m.group(2).equals("joined")) players.add(m.group(1));
        else players.remove(m.group(1));
    }

    private static String[] options(String[] words) {
        String cmd = words[0].toLowerCase(Locale.ROOT);
        int n = words.length - 1;
        switch (cmd) {
            case "gamemode": return n == 1 ? new String[]{"survival", "creative", "adventure", "spectator"} : n == 2 ? new String[]{PLAYER} : null;
            case "difficulty": return n == 1 ? new String[]{"peaceful", "easy", "normal", "hard"} : null;
            case "weather": return n == 1 ? new String[]{"clear", "rain", "thunder"} : null;
            case "time": return n == 1 ? new String[]{"set", "add"} : n == 2 ? new String[]{"day", "noon", "night", "midnight"} : null;
            case "whitelist": return n == 1 ? new String[]{"add", "remove", "list", "on", "off", "reload"} : n == 2 ? new String[]{PLAYER} : null;
            case "gamerule": return n == 1 ? new String[]{"keepInventory", "doDaylightCycle", "doWeatherCycle", "mobGriefing", "pvp"}
                    : n == 2 ? new String[]{"true", "false"} : null;
            case "give": return n == 1 ? new String[]{PLAYER} : n == 2 ? new String[]{"diamond", "iron_ingot", "gold_ingot", "bread", "elytra", "netherite_ingot", "torch"} : null;
            case "lp": return n == 1 ? new String[]{"user", "group", "editor"} : n == 2 && words[1].equals("user") ? new String[]{PLAYER}
                    : n == 3 ? new String[]{"parent", "permission", "info"} : n == 4 ? new String[]{"add", "remove", "set", "unset"} : null;
            case "op": case "deop": case "kick": case "ban": case "pardon": case "tp": case "kill": case "clear": case "msg": case "xp":
                return n == 1 ? new String[]{PLAYER} : null;
            default: return null;
        }
    }

    static List<Hint> get(String input, Collection<String> players) {
        List<Hint> out = new ArrayList<>();
        String text = input.startsWith("/") ? input.substring(1) : input;
        if (text.trim().isEmpty()) return out;
        String[] words = text.split(" ", -1);
        String typed = words[words.length - 1].toLowerCase(Locale.ROOT);
        String head = text.substring(0, text.length() - typed.length());
        if (words.length == 1) {
            for (String[] c : COMMANDS) {
                if (c[0].startsWith(typed) && !c[0].equals(typed)) out.add(new Hint(c[0] + " — " + c[1], c[0] + " "));
            }
        } else {
            String[] options = options(words);
            if (options == null) return out;
            for (String o : options) {
                Iterable<String> values = o.equals(PLAYER) ? players : java.util.Collections.singletonList(o);
                for (String v : values) {
                    if (v.toLowerCase(Locale.ROOT).startsWith(typed) && !v.equalsIgnoreCase(typed)) out.add(new Hint(v, head + v + " "));
                }
            }
        }
        return out.size() > 8 ? out.subList(0, 8) : out;
    }
}
