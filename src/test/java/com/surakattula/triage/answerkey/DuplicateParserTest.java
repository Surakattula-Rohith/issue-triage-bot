package com.surakattula.triage.answerkey;

import static org.assertj.core.api.Assertions.assertThat;

import com.surakattula.triage.github.GitHubComment;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Most cases are real comments, copied from the Spring Boot issues named next to each test.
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
    void maintainerWinsOverOthersEvenIfOlder() {
        var comments = List.of(
                maintainer("Duplicate of #456"),
                new GitHubComment("I think it's a duplicate of #123", "NONE"));

        assertThat(DuplicateParser.findOriginal(comments)).contains(456);
    }

    @Test
    void findsFullLinkToThisRepo() { // #38582
        var comments = List.of(maintainer("Duplicates https://github.com/spring-projects/spring-boot/issues/6445."));

        assertThat(DuplicateParser.findOriginal(comments)).contains(6445);
    }

    @Test
    void usesContributorWhenMaintainerOnlyConfirms() { // #31451
        var comments = List.of(
                new GitHubComment("This seems to be a duplicate of "
                        + "https://github.com/spring-projects/spring-boot/issues/31150.", "CONTRIBUTOR"),
                maintainer("Indeed it is, @izeye. Thanks."),
                new GitHubComment("OK thank you", "NONE"));

        assertThat(DuplicateParser.findOriginal(comments)).contains(31150);
    }

    @Test
    void findsSameAs() { // #19715
        var comments = List.of(
                new GitHubComment("Isn't that the same as #19660?", "CONTRIBUTOR"),
                maintainer("Indeed it is. Thanks, @dreis2211."));

        assertThat(DuplicateParser.findOriginal(comments)).contains(19660);
    }

    @Test
    void ignoresIssuesInOtherRepos() {
        assertThat(DuplicateParser.findOriginal(
                List.of(maintainer("Duplicate of spring-projects/spring-framework#33000")))).isEmpty();
        assertThat(DuplicateParser.findOriginal(
                List.of(maintainer("Duplicate of https://github.com/spring-projects/spring-framework/issues/33000"))))
                .isEmpty();
    }

    @Test
    void latestMaintainerCommentWins() {
        var comments = List.of(
                maintainer("Duplicate of #100"),
                maintainer("Sorry, wrong issue. This is a duplicate of #200"));

        assertThat(DuplicateParser.findOriginal(comments)).contains(200);
    }
}
