package com.surakattula.triage.github;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One comment on a GitHub issue, with only the fields we need.
 *
 * @param authorAssociation who wrote it: MEMBER, OWNER or COLLABORATOR for maintainers;
 *                          CONTRIBUTOR, NONE and others for everyone else
 */
public record GitHubComment(
        String body,
        @JsonProperty("author_association") String authorAssociation) {
}
