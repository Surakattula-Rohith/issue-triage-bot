package com.surakattula.triage.answerkey;

import com.surakattula.triage.github.GitHubComment;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds which issue a duplicate points to, from what the maintainers wrote,
 * e.g. "Duplicate of #13196" or "This is a duplicate of #20343".
 */
public final class DuplicateParser {

    private static final Set<String> MAINTAINERS = Set.of("MEMBER", "OWNER", "COLLABORATOR");

    // "duplicate", up to 30 non-digit characters, then "#1234".
    // (?<![\w/]) skips links to other repos, like "spring-projects/spring-framework#1234".
    private static final Pattern DUPLICATE_OF =
            Pattern.compile("duplicate\\D{0,30}?(?<![\\w/])#(\\d+)", Pattern.CASE_INSENSITIVE);

    private DuplicateParser() {
    }

    /**
     * The number of the original issue, or empty if no maintainer named one.
     * Comments are read newest first, so the maintainers' latest word wins.
     */
    public static Optional<Integer> findOriginal(List<GitHubComment> comments) {
        for (GitHubComment comment : comments.reversed()) {
            if (!MAINTAINERS.contains(comment.authorAssociation()) || comment.body() == null) {
                continue;
            }
            Matcher match = DUPLICATE_OF.matcher(comment.body());
            if (match.find()) {
                return Optional.of(Integer.parseInt(match.group(1)));
            }
        }
        return Optional.empty();
    }
}
