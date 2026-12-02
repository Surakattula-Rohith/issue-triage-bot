package com.surakattula.triage.answerkey;

import com.surakattula.triage.github.GitHubClient;
import com.surakattula.triage.github.GitHubClient.RateLimit;
import com.surakattula.triage.storage.IssueRepository;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * Job: for every issue labelled "status: duplicate", read its comments, find which issue
 * a maintainer said it duplicates, and store the pair in the duplicate_of table.
 * Each issue is an independent request, so 8 threads work through them side by side.
 */
@Component
public class AnswerKeyBuilder {

    private static final int THREADS = 8; // small enough to stay polite to GitHub

    private final GitHubClient gitHub;
    private final IssueRepository repository;

    public AnswerKeyBuilder(GitHubClient gitHub, IssueRepository repository) {
        this.gitHub = gitHub;
        this.repository = repository;
    }

    public void run() throws Exception {
        RateLimit rateLimit = gitHub.rateLimit();
        System.out.println("GitHub requests left: " + rateLimit);
        List<Integer> duplicates = repository.duplicateNumbers();
        if (rateLimit.remaining() < duplicates.size()) { // one request per duplicate: stop now rather than halfway
            System.out.println("Not enough GitHub requests: need " + duplicates.size() + ", have "
                    + rateLimit.remaining() + ". Try again after " + rateLimit.resetTime() + ".");
            return;
        }
        long start = System.currentTimeMillis();
        AtomicInteger checked = new AtomicInteger();
        AtomicInteger found = new AtomicInteger();

        try (ExecutorService pool = Executors.newFixedThreadPool(THREADS)) {
            List<Future<?>> results = duplicates.stream()
                    .<Future<?>>map(number -> pool.submit(() -> {
                        DuplicateParser.findOriginal(gitHub.comments("spring-projects", "spring-boot", number))
                                .filter(original -> original.intValue() != number) // an issue can't duplicate itself
                                .ifPresent(original -> {
                                    repository.saveDuplicate(number, original);
                                    found.incrementAndGet();
                                });
                        int done = checked.incrementAndGet();
                        if (done % 100 == 0) { // progress every 100 issues
                            long seconds = (System.currentTimeMillis() - start) / 1000;
                            System.out.println("Checked " + done + " of " + duplicates.size()
                                    + ", originals found: " + found.get() + " (" + seconds + " s)");
                        }
                    }))
                    .toList();
            for (Future<?> result : results) {
                result.get(); // if a task crashed, this throws its error instead of hiding it
            }
        }

        long seconds = (System.currentTimeMillis() - start) / 1000;
        System.out.println("Done in " + seconds + " s. Originals found for " + found.get()
                + " of " + duplicates.size() + " duplicates.");
        System.out.println("GitHub requests left: " + gitHub.rateLimit());
    }
}
