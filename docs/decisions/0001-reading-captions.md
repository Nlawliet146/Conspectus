# 1. Read the caption from Instagram's public pages

**Decided by the owner, 1 January 2027.**

Sharing must need no typing, but Instagram normally shares only a link. The app therefore reads the reel's public
caption, signed out, once per shared reel.

- First choice: the small public summary at `/api/v1/oembed/`. It is a few KB. It is undocumented and may disappear.
- Fallback when that answer makes no sense, and for copied `share` links: the reel's public page.
- A refusal from Instagram is retried at most three times with growing pauses. The app does not sign in, disguise itself or work around it.
- Meta's rules do not allow automated reading without permission. The owner accepted this for personal use.
  Revisit it before publishing the app.
- The video is not downloaded, except for unsure reels when the user connected an AI. See [decision 3](0003-the-users-own-ai.md).

Captions can be vague or misleading. The cover is the second witness, see [decision 2](0002-reading-covers.md).

`ReelSource` is an interface so that this can be replaced without touching the filing rules.
