package com.mybudget.widget;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns a typed or spoken sentence into a command. Plain Java, no network. */
class Brain {
    enum Do { ADD, CUSTOM, UNDO, RESET, BUDGET, AFFORD, BALANCE, TODAY, ADVICE, RECENT, OPEN, CURRENCY, HELLO, HELP }

    static class Command {
        final Do what;
        int index = -1, count = 1;
        String word = "";
        double amount;
        Command(Do what) { this.what = what; }
    }

    private static boolean has(String s, String regex) { return Pattern.compile("\\b(" + regex + ")\\b").matcher(s).find(); }

    static Command read(String said, String[] names) {
        String s = said.toLowerCase(Locale.ROOT).replace("₹", " ").replaceAll("(?<=\\d),(?=\\d)", "").replaceAll("[?!,]", " ").trim().replaceAll("\\s+", " ");
        Matcher m = Pattern.compile("\\d+(\\.\\d+)?").matcher(s);
        double n = m.find() ? Double.parseDouble(m.group()) : 0;
        int name = -1;
        for (int i = 0; i < names.length; i++)
            if (has(s, Pattern.quote(names[i].toLowerCase(Locale.ROOT)) + "s?")) name = i;

        if (has(s, "don't|dont|do not|never")) return new Command(Do.HELP);
        boolean question = has(s, "how|what|show|tell|did|is|why|when");
        if (!question && has(s, "undo|remove last|delete last")) return new Command(Do.UNDO);
        if (!question && has(s, "reset|clear")) return new Command(Do.RESET);
        if (has(s, "set|change") && has(s, "budget|limit") && n > 0) { Command c = new Command(Do.BUDGET); c.amount = n; return c; }
        if (has(s, "can i|afford") && (n > 0 || name >= 0)) { Command c = new Command(Do.AFFORD); c.amount = n; c.index = name; return c; }
        if (has(s, "advice|advise|tip|tips|suggest|save money|how am i")) return new Command(Do.ADVICE);
        if (has(s, "today")&& !has(s, "add|spent|paid|bought")) return new Command(Do.TODAY);
        if (has(s, "recent|history|last|expenses")) return new Command(Do.RECENT);
        for (String site : new String[]{"instagram", "youtube", "github"})
            if (has(s, "open " + site)) { Command c = new Command(Do.OPEN); c.word = site; return c; }
        if (has(s, "currency|switch to|use") && has(s, "omr|rial|riyal|inr|rupee|rupees")) {
            Command c = new Command(Do.CURRENCY); c.word = has(s, "omr|rial|riyal") ? "OMR" : "INR"; return c;
        }
        if (question || has(s, "balance|left|remaining")) return new Command(question || n == 0 ? Do.BALANCE : Do.HELP);

        boolean verb = s.matches("^(please )?(add|spent|spend|paid|pay|bought|log|i spent|i paid|i bought)\\b.*");
        boolean bare = name >= 0 && s.replaceAll("\\d+(\\.\\d+)?", "").trim().split(" ").length == 1;
        if (verb || bare) {
            if (name >= 0) {
                Command c = new Command(Do.ADD);
                c.index = name;
                // "add 2 chai" means two of them; any other number is the price paid
                boolean counted = n >= 2 && n <= 10 && n == Math.floor(n)
                        && has(s, (int) n + " " + Pattern.quote(names[name].toLowerCase(Locale.ROOT)) + "s?");
                if (counted) c.count = (int) n; else c.amount = n;
                return c;
            }
            if (n > 0) {
                Command c = new Command(Do.CUSTOM);
                c.amount = n;
                String rest = s.replaceAll("\\d+(\\.\\d+)?", " ")
                        .replaceAll("\\b(please|add|spent|spend|paid|pay|bought|log|i|on|for|a|an|the|of|rs|rupees?|rials?|omr|inr)\\b", " ").trim().replaceAll("\\s+", " ");
                c.word = rest.isEmpty() ? "Other" : Character.toUpperCase(rest.charAt(0)) + rest.substring(1);
                return c;
            }
        }
        if (has(s, "hi|hello|hey|zora")) return new Command(Do.HELLO);
        return new Command(Do.HELP);
    }
}
