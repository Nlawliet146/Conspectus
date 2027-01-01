# 7. How the app stays smooth on slow phones

**Asked for by the owner, 2 January 2027: smooth even on the weakest phone that runs Android 12.**

- **Opening and searching the library never make the screen wait.** Lists, searches, the photo strips and the lines behind every screen are
  made on another thread (`ui/Background`) and appear when they are ready. A newer request replaces an older one, so fast typing
  never piles up work.
- **Lists read only what they show** (`ListedReel`, not `Reel`). It is its own type so that a reel without its caption can never
  be saved over the real one.
- **The release build is shrunk by R8.** Names are kept, so crash reports stay readable. Unit tests run on the build that is not
  shrunk, so try a release build on a phone before sharing it.
- **Reading reels gives way to the screen**, by running at a lower priority.

Not done: the cover models stay inside the app (decision 2), and 32-bit phones stay supported, because the weakest phones often are.
