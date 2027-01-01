# Conspectus

An Android app that files Instagram reels into groups and gives each one a short name you can search.

Share a reel from Instagram and tap Conspectus. Nothing to type: the app saves it, reads the caption in the
background, and fills in the name, group and tags. A reel about going to Shimla becomes **Shimla Trip** in **Travel**.
You can change any of it later. Tap a reel in the list to open it again.

## How it works

- Captions are read signed out, once per reel. See [the decision](docs/decisions/0001-reading-captions.md) for its limits.
- Sorting uses word lists on the phone (`sorting/Groups.java`). There is no AI service, account or key.
- When you choose a group yourself, the app remembers those words for next time.
- Reels with no caption, or one that says little, wait in **To sort**.
- A reel you saved with Instagram's own Download button can be shared as a video. The app keeps a copy.

## Code

The rules in [ARCHITECTURE.md](ARCHITECTURE.md) apply. Packages in `app/src/main/java/app/conspectus`:

| Package | Job | Knows about |
| --- | --- | --- |
| `sorting` | Picks the group, name and tags | nothing else |
| `instagram` | Links, and where captions come from | nothing else |
| `reels` | What a saved reel is, the rules for filing it, and its database | `sorting`, `instagram` |
| `lookup` | Background job that reads captions | `reels`, `instagram` |
| `capture` | Share menu and edit screen | all above |
| `library` | List, search, opening a reel | all above |
| `ui` | Small shared screen helpers | nothing else |

Needs Android 8 or newer.

## Build

`build.sh` builds without Android Studio; its first lines list what it needs. Android Studio project files are
not included yet. Keep the signing key out of this repository: updates must be signed with the same key.

`test.sh` runs the logic tests without a phone.
