package com.surakattula.triage.answerkey;

import com.surakattula.triage.github.GitHubComment;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds which issue a duplicate points to, from what people wrote in its comments,
 * e.g. "Duplicate of #13196", "This is a duplicate of #20343" or "same as #19660".
 */
public final class DuplicateParser {

    private static final Set<String> MAINTAINERS = Set.of("MEMBER", "OWNER", "COLLABORATOR");

    // A full link to an issue or pull request in this repo counts the same as "#1234"
    private static final Pattern THIS_REPO_LINK =
            Pattern.compile(Pattern.quote("https://github.com/spring-projects/spring-boot/") + "(?:issues|pull)/(\\d+)");

    // "duplicate" or "same as", up to 30 non-digit characters, then "#1234".
    // (?<![\w/]) skips references to other repos, like "spring-projects/spring-framework#1234".
    private static final Pattern DUPLICATE_OF =
            Pattern.compile("(?:duplicate|same as)\\D{0,30}?(?<![\\w/])#(\\d+)", Pattern.CASE_INSENSITIVE);

    private DuplicateParser() {
    }

    /**
     * The number of the original issue, or empty if nobody named one.
     * A maintainer's word wins. If no maintainer named a number, anyone's counts,
     * because a maintainer still applied the "status: duplicate" label.
     */
    public static Optional<Integer> findOriginal(List<GitHubComment> comments) {
        return newestMatch(comments, comment -> MAINTAINERS.contains(comment.authorAssociation()))
                .or(() -> newestMatch(comments, comment -> true));
    }

    /**
     * Reads the comments newest first and returns the first "duplicate of #N" written by {@code author}.
     */
    private static Optional<Integer> newestMatch(List<GitHubComment> comments, Predicate<GitHubComment> author) {
        for (GitHubComment comment : comments.reversed()) {
            if (!author.test(comment) || comment.body() == null) {
                continue;
            }
            String text = THIS_REPO_LINK.matcher(comment.body()).replaceAll("#$1"); // ".../issues/6445" becomes "#6445"
            Matcher match = DUPLICATE_OF.matcher(text);
            if (match.find()) {
                return Optional.of(Integer.parseInt(match.group(1)));
            }
        }
        return Optional.empty();
    }
}
