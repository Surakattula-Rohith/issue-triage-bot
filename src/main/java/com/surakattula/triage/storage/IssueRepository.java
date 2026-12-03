package com.surakattula.triage.storage;

import com.surakattula.triage.github.GitHubIssue;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Saves issues into the "issues" table and reads them back.
 */
@Repository
public class IssueRepository {

    private final JdbcClient jdbc;

    public IssueRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Insert the issue, or update it if we already have that number.
     */
    public void save(GitHubIssue issue) {
        jdbc.sql("""
                        INSERT INTO issues (number, title, body, state, labels, created_at, html_url)
                        VALUES (:number, :title, :body, :state, :labels, :createdAt, :htmlUrl)
                        ON CONFLICT (number) DO UPDATE SET
                            title    = EXCLUDED.title,
                            body     = EXCLUDED.body,
                            state    = EXCLUDED.state,
                            labels   = EXCLUDED.labels,
                            html_url = EXCLUDED.html_url
                        """)
                .param("number", issue.number())
                .param("title", issue.title())
                .param("body", issue.body())
                .param("state", issue.state())
                .param("labels", issue.labels().stream().map(GitHubIssue.Label::name).toArray(String[]::new))
                .param("createdAt", issue.createdAt().atOffset(ZoneOffset.UTC))
                .param("htmlUrl", issue.htmlUrl())
                .update();
    }

    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM issues")
                .query(Long.class)
                .single();
    }

    /**
     * Numbers of the issues maintainers labelled "status: duplicate", oldest first.
     */
    public List<Integer> duplicateNumbers() {
        return jdbc.sql("SELECT number FROM issues WHERE 'status: duplicate' = ANY (labels) ORDER BY number")
                .query(Integer.class)
                .list();
    }

    /**
     * Record that {@code number} is a duplicate of {@code original} (or update it if already recorded).
     */
    public void saveDuplicate(int number, int original) {
        jdbc.sql("""
                        INSERT INTO duplicate_of (number, original) VALUES (:number, :original)
                        ON CONFLICT (number) DO UPDATE SET original = EXCLUDED.original
                        """)
                .param("number", number)
                .param("original", original)
                .update();
    }

    /**
     * One test case for duplicate search: an issue, its title, and the older issue it duplicates.
     */
    public record DuplicatePair(int number, String title, int original) {
    }

    /**
     * The fair test set: pairs whose original is an issue (not a pull request) that is OLDER than
     * the duplicate, because the bot only ever searches back in time.
     */
    public List<DuplicatePair> testPairs() {
        return jdbc.sql("""
                        SELECT d.number, i.title, d.original
                        FROM duplicate_of d
                        JOIN issues i ON i.number = d.number
                        JOIN issues o ON o.number = d.original
                        WHERE d.original < d.number
                        ORDER BY d.number
                        """)
                .query(DuplicatePair.class)
                .list();
    }
}
