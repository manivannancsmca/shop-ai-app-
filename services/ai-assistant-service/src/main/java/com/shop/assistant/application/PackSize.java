package com.shop.assistant.application;

import java.math.BigDecimal;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** "500 g" is 0.5 kg. With the same unit we can say which pack is really cheaper. */
record PackSize(BigDecimal amount, String unit) {

    private static final Pattern SIZE = Pattern.compile("(\\d+(?:\\.\\d+)?) ?([a-z]+)", Pattern.CASE_INSENSITIVE);
    private static final BigDecimal SMALL = new BigDecimal("0.001");

    /** Only units that say how much you get. The "26 cm" of a pan are not here. */
    private static final Map<String, String> UNITS = Map.ofEntries(
            Map.entry("kg", "kg"), Map.entry("g", "kg"), Map.entry("l", "L"), Map.entry("ml", "L"),
            Map.entry("piece", "piece"), Map.entry("bag", "bag"), Map.entry("slice", "slice"),
            Map.entry("stick", "stick"), Map.entry("sheet", "sheet"), Map.entry("pack", "pack"),
            Map.entry("cup", "cup"));

    /** Returns null if the text is missing or has no size that we know. */
    static PackSize find(String text) {
        Matcher size = SIZE.matcher(text == null ? "" : text.strip());
        if (!size.matches()) {
            return null;
        }
        String word = size.group(2).toLowerCase().replaceAll("s$", "");
        BigDecimal amount = new BigDecimal(size.group(1));
        if (word.equals("g") || word.equals("ml")) {
            amount = amount.multiply(SMALL);
        }
        return UNITS.containsKey(word) && amount.signum() > 0 ? new PackSize(amount, UNITS.get(word)) : null;
    }
}
