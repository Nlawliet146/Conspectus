# 10. Tablets use the same app, upright only

**Chosen by the owner, 2 January 2027: one APK, and no sideways layout on tablets.**

- **A tablet is any screen at least 600dp wide on its shorter side.** What differs there is in `res/values-sw600dp`: reels in two
  columns and groups in three. `ui/CenteredColumn` keeps fields and buttons narrow in the middle. Phones are unchanged.
- **The app asks Android to stay upright** (`ConspectusApp`), except in the share step, which shows nothing and must not turn Instagram.
  Phones can still turn. On some tablets held sideways, Android then shows the app upright in the middle with black bars beside it.
- **The app must still work when turned.** Android ignores the request in split screen, and normally on tablets too once the app targets
  Android 16 (`targetSdk 36`) or later. It targets 35 now.
- **Two reels share one row of the same list**, not a grid, because a grid can neither scroll with the top of a short home screen nor
  put a letter's first reel below where the list fades. Large text goes back to one column.
