package com.udacity.webcrawler;
import com.udacity.webcrawler.json.CrawlResult;
import com.udacity.webcrawler.parser.PageParser;
import com.udacity.webcrawler.parser.PageParserFactory;
import javax.inject.Inject;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.regex.Pattern;

final class ParallelWebCrawler implements WebCrawler {

  private final Clock clock;
  private final PageParserFactory parserFactory;
  private final Duration timeout;
  private final int popularWordCount;
  private final int maxDepth;
  private final List<Pattern> ignoredUrls;
  private final ForkJoinPool pool;

  @Inject
  ParallelWebCrawler(
      Clock clock,
      PageParserFactory parserFactory,
      @Timeout Duration timeout,
      @PopularWordCount int popularWordCount,
      @MaxDepth int maxDepth,
      @IgnoredUrls List<Pattern> ignoredUrls,
      @TargetParallelism int threadCount) {

    this.clock = clock;
    this.parserFactory = parserFactory;
    this.timeout = timeout;
    this.popularWordCount = popularWordCount;
    this.maxDepth = maxDepth;
    this.ignoredUrls = ignoredUrls;
    this.pool = new ForkJoinPool(Math.min(threadCount, getMaxParallelism()));
  }

  @Override
  public CrawlResult crawl(List<String> startingUrls) {
    Instant deadline = clock.instant().plus(timeout);

    ConcurrentMap<String, Integer> counts = new ConcurrentHashMap<>();
    Set<String> visitedUrls = ConcurrentHashMap.newKeySet();

    CrawlTask subTask = new CrawlTask(startingUrls, deadline, maxDepth, counts, visitedUrls);
    pool.invoke(subTask);

    if (counts.isEmpty()) {
      return new CrawlResult.Builder()
        .setWordCounts(counts)
        .setUrlsVisited(visitedUrls.size())
        .build();
    }

    return new CrawlResult.Builder()
        .setWordCounts(WordCounts.sort(counts, popularWordCount))
        .setUrlsVisited(visitedUrls.size())
        .build();
  }

  @Override
  public int getMaxParallelism() {
    return Runtime.getRuntime().availableProcessors();
  }

  private class CrawlTask extends RecursiveAction {
    private final List<String> urls;
    private final Instant deadline;
    private final int depth;
    private final ConcurrentMap<String, Integer> counts;
    private final Set<String> visitedUrls;

    CrawlTask(List<String> urls, Instant deadline, int depth, ConcurrentMap<String, Integer> counts,
              Set<String> visitedUrls) {
      this.urls = urls;
      this.deadline = deadline;
      this.depth = depth;
      this.counts = counts;
      this.visitedUrls = visitedUrls;
    }

    @Override
    protected void compute() {
      List<CrawlTask> tasks = new ArrayList<>();
      boolean continue_the_loop = false;

      if (depth == 0 || clock.instant().isAfter(deadline)) {
        return;
      }

      for (String url : urls) {
      if (visitedUrls.contains(url)) {
        continue;
      }

      for (Pattern pattern : ignoredUrls) {
        if (pattern.matcher(url).matches()) {
          continue_the_loop = true;
        }
      }

      if(continue_the_loop) {
        continue_the_loop = false;
        continue;
      }

      if (!visitedUrls.add(url)) {
        return;
      }

      PageParser.Result result = parserFactory.get(url).parse();
      result.getWordCounts().forEach((k, v) -> counts.merge(k, v, Integer::sum));
      tasks.add(new CrawlTask(result.getLinks(), deadline, depth - 1, counts, visitedUrls));
      }

      invokeAll(tasks);
    }
  }
}