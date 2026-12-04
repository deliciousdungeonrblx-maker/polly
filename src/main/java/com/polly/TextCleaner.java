package com.polly;

import java.util.regex.Pattern;

/** turns a chat message into something sam can say */
public final class TextCleaner {
    private static final Pattern FORMAT = Pattern.compile("\u00a7.");
    private static final Pattern URL = Pattern.compile("https?://\\S+|www\\.\\S+");
    private static final Pattern BAD = Pattern.compile("[^A-Za-z0-9 .,!?'\\-:;]");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private TextCleaner() {}

    /** returns "" if there is nothing speakable (emoji only, non-english etc) */
    public static String clean(String raw, int maxChars) {
        if (raw == null) return "";
        String s = FORMAT.matcher(raw).replaceAll("");
        s = URL.matcher(s).replaceAll(" link ");
        s = BAD.matcher(s).replaceAll(" ");
        s = SPACES.matcher(s).replaceAll(" ").trim();
        if (s.length() > maxChars) {
            s = s.substring(0, maxChars);
            int sp = s.lastIndexOf(' ');
            if (sp > maxChars / 2) s = s.substring(0, sp); // dont cut a word in half
        }
        // needs at least one letter or digit
        for (int i = 0; i < s.length(); i++) {
            if (Character.isLetterOrDigit(s.charAt(i))) return s;
        }
        return "";
    }
}
