package com.surakattula.triage.answerkey;

import static org.assertj.core.api.Assertions.assertThat;

import com.surakattula.triage.github.GitHubComment;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The first four cases are real comments from Spring Boot issues #20364, #43636, #13460 and #34466.
 */
class DuplicateParserTest {

    private static GitHubComment maintainer(String body) {
        return new GitHubComment(body, "MEMBER");
    }

    @Test
    void findsDuplicateOfInASentence() { // #20364
        var comments = List.of(maintainer("Thanks for the report and sorry for the inconvenience. "
                + "This is a duplicate of #20343. Please feel free to add your findings to that issue."));

        assertThat(DuplicateParser.findOriginal(comments)).contains(20343);
    }

    @Test
    void findsShortDuplicateNote() { // #43636
        assertThat(DuplicateParser.findOriginal(List.of(maintainer("Duplicate #22149")))).contains(22149);
    }

    @Test
    void findsDuplicateOf() { // #13460
        assertThat(DuplicateParser.findOriginal(List.of(maintainer("Duplicate of #13196")))).contains(13196);
    }

    @Test
    void noNumberMeansNoOriginal() { // #34466: closed as a duplicate of something outside this repo
        var comments = List.of(maintainer("Thanks. I'm closing it as a duplicate then."));

        assertThat(DuplicateParser.findOriginal(comments)).isEmpty();
    }

    @Test
    void ignoresGuessesFromNonMaintainers() {
        var comments = List.of(new GitHubComment("Maybe a duplicate of #123?", "NONE"));

        assertThat(DuplicateParser.findOriginal(comments)).isEmpty();
    }

    @Test
    void ignoresIssuesInOtherRepos() {
        var comments = List.of(maintainer("Duplicate of spring-projects/spring-framework#33000"));

        assertThat(DuplicateParser.findOriginal(comments)).isEmpty();
    }

    @Test
    void latestMaintainerCommentWins() {
        var comments = List.of(
                maintainer("Duplicate of #100"),
                maintainer("Sorry, wrong issue. This is a duplicate of #200"));

        assertThat(DuplicateParser.findOriginal(comments)).contains(200);
    }
}
