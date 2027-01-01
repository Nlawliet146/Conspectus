# 8. One entry per reel

**Asked for by the owner, 1 January 2027: the same reel, shared once and pasted once, must not be saved twice.**

Instagram's share menu and Copy link can give different links for one reel. A copied link holds the reel's code. A share link
(`/share/reel/…`) holds a token that only Instagram can turn into the code.

- **The code identifies a reel**, not its link (`ReelLink.identity`). `/reel/`, `/reels/`, `/p/` and `/tv/` count as the same.
  The database refuses a second entry with the same code.
- **A share link is saved at once and looked up in the background**, so sharing also works offline. Instagram answers it with a
  redirect, and nothing else is read. If the reel turns out to be here already, the two entries become one.
- **Joining keeps** the latest edit, all tags, the group, a note the user wrote, the cover and the video (`Duplicates`). Of two
  covers, the one of the entry that is kept stays. If both have a video, the other video stays as an entry without a link.
- **Old double entries** are joined when the app is updated. Those behind share links follow at the first start with a connection.
- **The user is told once**: by a notification, or by a message in the app when it is open. Without the permission to notify,
  the app says it at once if it can, or else when it is next opened.
- A link that leads nowhere stays as a reel of its own.
