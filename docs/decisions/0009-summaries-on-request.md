# 9. Summaries only when asked for

**Chosen by the owner, 2 January 2027: like Drive's "summarize" button, not for every reel.**

- **Nothing is summarised by itself.** Each tap is one request to the user's own Gemini key, and sends that reel's caption and its
  video or cover to Google again (`lookup/Summary`).
- **A summary is kept with the reel**, found by search and part of backups, so it is asked for once. Backups without summaries still
  restore, and restoring never replaces a summary that is there.
- **Only `SqliteReels.setSummary` writes it**, because it can arrive while the user is editing the reel. Changing a reel's link removes it.
- **The limit is shared with sorting.** When it is reached, both wait, with the same warning. Without a key nothing is sent.
