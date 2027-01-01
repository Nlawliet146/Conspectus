# Conspectus

An Android app that files Instagram reels into groups and gives each one a short name you can search.

Share a reel from Instagram, type a word or two such as "going to Shimla", and it is saved as
**Shimla Trip** in **Travel**. You can change the name and group. Tap a reel in the list to open it again.

## How it works

- Sorting uses word lists on the phone (`Sorter.java`). There is no AI service, account or key.
- When you choose a group yourself, the app remembers those words for next time.
- The app requests no Android permissions, so it cannot go online. Reels are kept in a database inside the app.
- Instagram shares a link, not what the reel is about. Meta's rules don't allow apps to read reel pages
  automatically, so the app asks for a word or two instead.
- A reel you saved with Instagram's own Download button can be shared as a video. The app keeps a copy.

## Code

| File | Job |
| --- | --- |
| `SaveActivity` | Share menu, Add reel, and editing |
| `MainActivity` | List, groups, search, opening a reel |
| `Sorter` | Picks the group and name |
| `ReelLink` | Finds and cleans the Instagram link |
| `Store` | Database and saved videos |
| `PlayerActivity` | Plays saved videos |

Needs Android 8 or newer.

## Build

`build.sh` builds without Android Studio; its first lines list what it needs. Android Studio project files are
not included yet. Keep the signing key out of this repository: updates must be signed with the same key.

Logic tests: `app/src/test/java/app/conspectus/LogicTest.java` (JUnit 4).
