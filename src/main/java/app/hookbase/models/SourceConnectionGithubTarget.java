package app.hookbase.models;

/**
 * Where a GitHub connection's webhook is ({@link SourceConnection#githubTarget()}).
 *
 * @param kind {@code repo} (with {@code owner} and {@code repo}) or {@code org} (with {@code org})
 * @param owner the repository owner; {@code null} for an organization webhook
 * @param repo the repository name; {@code null} for an organization webhook
 * @param org the organization; {@code null} for a repository webhook
 */
public record SourceConnectionGithubTarget(String kind, String owner, String repo, String org) {}
