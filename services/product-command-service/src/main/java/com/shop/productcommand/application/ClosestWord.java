package com.shop.productcommand.application;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/** Finds the word that somebody wanted to type: "tomatto" and "tomatt" are both close to "tomatoes". */
final class ClosestWord {

    private static final int MIN_LETTERS = 3;
    private static final int LETTERS_FOR_TWO_MISTAKES = 5;

    private ClosestWord() {
    }

    /**
     * Empty if no word is close enough. The first letter must be right.
     * Only words with letters: with one other digit, a model number is another product.
     * @param texts for example product names. We look at each word of them
     * @param otherWords the right words of the same search. The text must have them too: "priya shrma" is Priya Sharma
     */
    static Optional<String> find(String typed, Collection<String> texts, List<String> otherWords) {
        String wanted = simplify(typed);
        if (wanted.length() < MIN_LETTERS || !wanted.matches("[\\p{L}\\p{M}]+")) { // letters of all languages
            return Optional.empty();
        }
        int allowed = wanted.length() < LETTERS_FOR_TWO_MISTAKES ? 1 : 2;
        List<String> others = otherWords.stream().map(ClosestWord::simplify).toList();
        return texts.stream()
                .map(ClosestWord::simplify)
                .filter(text -> others.stream().allMatch(text::contains))
                .flatMap(text -> Stream.of(text.split("[^\\p{L}\\p{M}]+")))
                .filter(word -> word.length() >= MIN_LETTERS && word.charAt(0) == wanted.charAt(0))
                .distinct()
                .filter(word -> countMistakes(wanted, word, true) <= allowed)
                .min(Comparator.comparingInt((String word) -> countMistakes(wanted, word, true))
                        // for "pirya", the whole word "priya" is better than the beginning of "piran"
                        .thenComparingInt(word -> countMistakes(wanted, word, false))
                        .thenComparing(Comparator.naturalOrder()));
    }

    /** Small letters without accents. MySQL also finds "Álvarez" with "alvarez". */
    private static String simplify(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    /**
     * How many letters are wrong, missing, too many or swapped with the next one ("mlik").
     *
     * mistakes[i][j] = the mistakes between the first i letters of "typed" and the first j letters of "word".
     * Each number comes from the smaller ones before it. This is the usual way (Levenshtein distance).
     * @param onlyBeginning true: the word can be longer without a mistake, because the admin may still be typing
     */
    static int countMistakes(String typed, String word, boolean onlyBeginning) {
        int[][] mistakes = new int[typed.length() + 1][word.length() + 1];
        for (int j = 0; j <= word.length(); j++) {
            mistakes[0][j] = j;
        }
        for (int i = 1; i <= typed.length(); i++) {
            mistakes[i][0] = i;
            for (int j = 1; j <= word.length(); j++) {
                boolean same = typed.charAt(i - 1) == word.charAt(j - 1);
                int wrongLetter = mistakes[i - 1][j - 1] + (same ? 0 : 1);
                int tooMany = mistakes[i - 1][j] + 1;
                int missing = mistakes[i][j - 1] + 1;
                mistakes[i][j] = Math.min(wrongLetter, Math.min(tooMany, missing));

                boolean swapped = i > 1 && j > 1 && typed.charAt(i - 1) == word.charAt(j - 2)
                        && typed.charAt(i - 2) == word.charAt(j - 1);
                if (swapped) {
                    mistakes[i][j] = Math.min(mistakes[i][j], mistakes[i - 2][j - 2] + 1);
                }
            }
        }
        int[] last = mistakes[typed.length()];
        return onlyBeginning ? Arrays.stream(last).min().getAsInt() : last[word.length()];
    }
}
