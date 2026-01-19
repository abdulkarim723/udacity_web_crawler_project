package com.udacity.webcrawler;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.stream.Collectors;

final class WordCounts {
  /**
   * Given an unsorted map of word counts, returns a new map whose word counts are sorted according
   * to the provided {@link WordCountComparator}, and includes only the top
   * {@param popluarWordCount} words and counts.
   * @param wordCounts       the unsorted map of word counts.
   * @param popularWordCount the number of popular words to include in the result map.
   * @return a map containing the top {@param popularWordCount} words and counts in the right order.
   */
  static Map<String, Integer> sort(Map<String, Integer> wordCounts, int popularWordCount) {
    Comparator<Map.Entry<String, Integer>> comparator =
      Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
               .thenComparing(e -> e.getKey().length(), Comparator.reverseOrder())
               .thenComparing(Map.Entry::getKey);

    return wordCounts.entrySet()
                     .stream()
                     .sorted(comparator)
                     .limit(popularWordCount)
                     .collect(Collectors.toMap(Map.Entry::getKey,
                                               Map.Entry::getValue,
                                               (a, b) -> a,
                                               LinkedHashMap::new));
  }

  private WordCounts() {
    // This class cannot be instantiated
  }
}