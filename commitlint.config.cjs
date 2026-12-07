// Conventional commits: <type>: <description>, subject <= 72 chars (rules/00-core, docs/04-platform.md 14.6).
module.exports = {
  extends: ["@commitlint/config-conventional"],
  rules: {
    "type-enum": [2, "always", ["feat", "fix", "refactor", "docs", "test", "chore", "perf", "ci"]],
    "header-max-length": [2, "always", 72],
  },
};
