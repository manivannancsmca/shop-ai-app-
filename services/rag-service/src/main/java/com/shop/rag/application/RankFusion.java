package com.shop.rag.application;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Makes one list from two search results (Reciprocal Rank Fusion).
 * We cannot compare the scores of two different searches, so we compare only the places:
 * place 1 gives 1/61 points, place 2 gives 1/62 points, and so on. Who is in both lists gets points twice.
 */
public class RankFusion {

    private static final double K = 60;

    private RankFusion() {
    }

    public static List<String> fuse(List<String> firstIds, List<String> secondIds) {
        Map<String, Double> points = new HashMap<>();
        addPoints(points, firstIds);
        addPoints(points, secondIds);
        return points.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey())) // same points: always the same order
                .map(Map.Entry::getKey)
                .toList();
    }

    private static void addPoints(Map<String, Double> points, List<String> ids) {
        for (int i = 0; i < ids.size(); i++) {
            int place = i + 1;
            points.merge(ids.get(i), 1 / (K + place), Double::sum);
        }
    }
}
