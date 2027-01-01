# Conspectus

An Android app that files Instagram reels into groups and gives each one a short name you can search.

Share a reel from Instagram and tap Conspectus. Nothing to type: the app saves it, reads the caption in the
background, and fills in the name, group and tags. A reel about going to Shimla becomes **Shimla Trip** in **Travel**.
You can change any of it later. Tap a reel in the list to open it again. You can also paste a reel link on the home screen.

## How it works

- **Save first.** Sharing stores the reel at once. Everything else happens in the background, and waits if the phone is offline.
- **Caption.** Read signed out, once per reel. See [the decision](docs/decisions/0001-reading-captions.md) for its limits.
  Sentences count more than hashtags, and captions that look like copied "amazing facts" raise a doubt.
- **Cover.** The phone reads the words on the cover picture and recognises rough things such as food or a beach.
  Without a connected AI, the picture is not uploaded anywhere.
- **Compare.** If both agree, the reel is filed. If they disagree, it follows the cover's words and is marked **Check**.
  If nothing helps, it waits in **To sort**. It is never put in a random group.
- **Groups.** There are none at first. The app makes one when a reel needs it. See [the decision](docs/decisions/0005-groups-made-by-the-app.md).
- **Your own AI, if you want.** Connect a Google Gemini key and Gemini decides instead, from the caption and cover together.
  See [the decision](docs/decisions/0003-the-users-own-ai.md).
- Without a key, sorting uses word lists on the phone (`sorting/Groups.java`), with no account.
- When you choose a group yourself, the app remembers those words for next time.
- **Backup.** The library can be kept in a file, for example in Google Drive, and restored on a new phone.
  See [the decision](docs/decisions/0004-backup-to-a-file.md).
- A reel you saved with Instagram's own Download button can be shared as a video. The app keeps a copy.

## Code

The rules in [ARCHITECTURE.md](ARCHITECTURE.md) apply. Packages in `app/src/main/java/app/conspectus`:

| Package | Job | Knows about |
| --- | --- | --- |
| `sorting` | Picks the group, name and tags, and compares the clues | nothing else |
| `instagram` | Links, and where captions come from | nothing else |
| `reels` | What a saved reel is, the rules for filing it, and its database | `sorting`, `instagram` |
| `cover` | Reads the cover picture on the phone | nothing else |
| `ai` | Asks the AI that the user connected | nothing else |
| `tutorial` | Teaches the app on practice screens, without touching saved reels | `ui` |
| `settings` | The settings screens: dark or light, the AI key, and the way to the tutorial | `ai`, `tutorial`, `ui` |
| `lookup` | Background job that gathers the clues | `reels`, `instagram`, `cover`, `ai`, `settings` |
| `backup` | Saves the library to a file the user chose, and restores it | `reels`, `lookup` |
| `capture` | Share menu and edit screen | all above |
| `library` | Home screen, groups, search, opening a reel | all above |
| `ui` | Shared look: background, group colours, small screen helpers | nothing else |

Needs Android 12 or newer.

## Build

Open the folder in Android Studio, or run `gradle :app:assembleDebug`. Tests: `gradle :app:testDebugUnitTest`.

A release build is signed with the key named by `CONSPECTUS_KEYSTORE` and `CONSPECTUS_KEYSTORE_PASS`. Keep that key
out of this repository: updates install only when signed with the same key.

The cover is read with Google's ML Kit. ML Kit keeps pictures on the phone, but sends Google usage and performance figures.

## Look

The app follows the phone's dark or light mode unless the user picks one in Settings (`ui/Look.java`). Colours are in `res/values/colors.xml` and `res/values-night/colors.xml`;
each group's own colour is listed in `res/values/group_colors.xml`.

The home screen's anime, cat and Avengers strips are copyrighted pictures meant for personal use. Replace
`strip_luffy`, `strip_politecat` and `strip_doomsday` in `res/drawable-nodpi` before publishing the app. The other
strips are CC BY 2.0, credited in the app under Settings.
