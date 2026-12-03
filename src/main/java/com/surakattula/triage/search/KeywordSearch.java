package com.surakattula.triage.search;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Finds possible duplicates by shared words, using PostgreSQL full-text search.
 * This is the baseline: the simple method any AI search has to beat.
 */
@Component
public class KeywordSearch {

    private final JdbcClient jdbc;

    public KeywordSearch(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * The issues most similar to {@code text}, best first, among issues OLDER than {@code number}
     * (a duplicate can only point back in time, and the bot must not peek at the future).
     */
    public List<Integer> similarOlderIssues(int number, String text, int limit) {
        // plainto_tsquery turns the text into stems joined by AND ("app & fail & start");
        // replacing & with | makes it OR, so an issue matching some of the words still counts.
        // ts_rank then puts the issues sharing the most (and rarest) words first.
        return jdbc.sql("""
                        WITH q AS (SELECT replace(plainto_tsquery('english', :text)::text, '&', '|')::tsquery AS words)
                        SELECT number FROM issues, q
                        WHERE number < :number AND search @@ q.words
                        ORDER BY ts_rank(search, q.words) DESC
                        LIMIT :limit
                        """)
                .param("text", text)
                .param("number", number)
                .param("limit", limit)
                .query(Integer.class)
                .list();
    }
}
