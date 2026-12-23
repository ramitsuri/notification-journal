# Notification Journal

A personal journaling app for capturing quick entries throughout the day, organizing them by tag, and reviewing and finalizing each day.

## Language

**Tag**:
A user-defined classification assigned to a Journal Entry to group related entries within a day.
_Avoid_: Category, label

**Journal Entry**:
A single timestamped note captured by the user, belonging to at most one Tag.

**Day Group**:
The collection of active Journal Entries for a single calendar date, organized by Tag.

**Reconcile**:
The act of finalizing a Day Group's entries once reviewed, removing that day from the active unreconciled queue.

**Unreconcile**:
Reverting a reconciled Journal Entry or Day Group to unreconciled so changes can be reconciled and finalized again.

**Reconcile Check**:
A user-configured expectation evaluated against a Day Group, surfaced live while viewing the day and as an overridable warning when reconciling.
_Avoid_: Reconcile rule, category check, validation

**Reference Note**:
A persistent, free-text item not tied to any calendar date or Day Group, kept for ongoing reference and never reconciled.
_Avoid_: Long-term note, persistent note, persistent entry

**Topic**:
A free-form grouping name assigned to a Reference Note, independent of daily Tags and suggested from previously used Topics.
_Avoid_: Tag, section, category, label
