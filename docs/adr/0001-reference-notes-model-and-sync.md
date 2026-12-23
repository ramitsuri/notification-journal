---
status: accepted
---

# Separate Reference Note model with free-form Topics, LWW sync, and single-file Desktop export

**Reference Notes** (ongoing items like gift ideas or playbooks not tied to a calendar date) are modeled as a separate entity with `(topic, text, createdAt, updatedAt, deleted, uploaded)` rather than reusing `JournalEntry`, `Tag`, or `EntryConflict`. Each **Reference Note** belongs to a required, free-form **Topic** (trimmed, matched case-insensitively to existing casing, with no separate **Topic** table so empty **Topics** disappear automatically and bulk rename updates the matching notes).

Sync uses the existing encrypted WebSocket relay with soft-delete and last-write-wins based on `updatedAt` (no conflict-resolution UI). On Desktop (JVM), changes and received sync batches rewrite a single `<baseDir>/reference-notes.md` file (`# Reference Notes`, `## <Topic>`, `- <text>` with 2-space indentation for continuation lines), while Android stays export-free.

## Considered Options

- **Flag on `JournalEntry`:** Rejected because editing an evergreen item would leak into past **Day Groups**, **Reconcile**, and `EntryConflict` workflows.
- **`(title, body)` document model:** Rejected in favor of `(Topic, text)` to match the existing entry shape and support grouping multiple short items (e.g. gift ideas) under one heading.
- **Reusing the managed `Tag` table:** Rejected to avoid polluting daily **Tags** and **Reconcile Checks** with ad-hoc reference headings.
- **Per-Topic Markdown files or Reconcile-triggered export:** Rejected because **Reference Notes** are never reconciled and a single file mirrors the ongoing reference view cleanly.

## Consequences

- `GLOSSARY.md` defines **Topic** separately from **Tag**; future code and UI should avoid overloading **Tag** for **Reference Notes**.
- Main `Search`, daily `Reconcile`, `Import`, Android share/notification capture, `wearos`, and `work-mac` remain scoped to **Journal Entries** in v1.
- Simultaneous offline edits to the same **Reference Note** silently resolve via `updatedAt` (including soft-deletes).
