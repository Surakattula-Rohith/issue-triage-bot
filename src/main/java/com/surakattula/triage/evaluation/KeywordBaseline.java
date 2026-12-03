package com.surakattula.triage.evaluation;

import com.surakattula.triage.search.KeywordSearch;
import com.surakattula.triage.storage.IssueRepository;
import com.surakattula.triage.storage.IssueRepository.DuplicatePair;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Job: measure how often keyword search finds a duplicate's real original.
 * For every pair in the answer key, search the older issues with the duplicate's title and check
 * whether the original comes back first (top 1) or anywhere in the first 5 results (top 5).
 * Title only: adding the body was tested (3 Dec) and made results worse and far slower.
 */
@Component
public class KeywordBaseline {

    private final KeywordSearch search;
    private final IssueRepository repository;

    public KeywordBaseline(KeywordSearch search, IssueRepository repository) {
        this.search = search;
        this.repository = repository;
    }

    public void run() {
        long start = System.currentTimeMillis();
        List<DuplicatePair> pairs = repository.testPairs();
        int top1 = 0;
        int top5 = 0;

        for (DuplicatePair pair : pairs) {
            List<Integer> results = search.similarOlderIssues(pair.number(), pair.title(), 5);
            if (!results.isEmpty() && results.getFirst() == pair.original()) {
                top1++;
            }
            if (results.contains(pair.original())) {
                top5++;
            }
        }

        long seconds = (System.currentTimeMillis() - start) / 1000;
        System.out.println("Keyword search, title only, " + pairs.size() + " duplicates, " + seconds + " s:");
        System.out.println("  Original ranked 1st:  " + top1 + " (" + percent(top1, pairs.size()) + ")");
        System.out.println("  Original in top 5:    " + top5 + " (" + percent(top5, pairs.size()) + ")");
    }

    private static String percent(int part, int whole) {
        return Math.round(100.0 * part / whole) + "%";
    }
}
