# 6. What keeps saved reels safe

**Asked for by the owner, 2 January 2027: find and fix anything that can lose data.**

- **A damaged database is set aside, not deleted.** Android deletes it by default. The app starts a new list, offers to restore
  the backup, and leaves the backup file alone until the user restored or made a new backup. The damaged file stays in the app's
  `no_backup` folder, for a possible rescue.
- **Every text and link in the library has a length limit** (`Reel.MAX_TEXT`, `ReelLink`). One row above 2 MB cannot be read
  back, and the app would stop opening. Links shared by other apps and backup files are cut or refused the same way.
- **Saving an edit changes only what the user changed.** A caption or cover that arrived meanwhile stays.
- **One odd reel cannot crash the app.** Whatever fails while looking it up counts as a failed try.
- **Uninstalling asks first** whether to keep the app's data (`hasFragileUserData`).

Accepted: the backup file is not encrypted, so it is as private as the place the user keeps it. Shared video files are in no backup.
