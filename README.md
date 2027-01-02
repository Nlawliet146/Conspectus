<div align="center">

<img src="docs/images/logo.png" width="128" alt="Conspectus logo: three fanned cards, the front one with a play button">

# Conspectus

**Share an Instagram reel. Find it again later.**

![Android 12 or newer](https://img.shields.io/badge/Android-12%2B-A9B5B4?style=flat-square&labelColor=251913)
![Written in Java](https://img.shields.io/badge/Java-11-D69A7A?style=flat-square&labelColor=251913)
![Gemini is optional](https://img.shields.io/badge/Gemini-optional-E3C77C?style=flat-square&labelColor=251913)

[Install](#install-on-your-phone) · [How it works](#how-it-works) · [Privacy](#privacy) · [Development](#development)

</div>

Conspectus is an Android app that files the reels you share into groups and gives each one a short name you can search.
A reel about going to Shimla becomes **Shimla Trip** in **Travel**, without typing anything.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/screens-dark.webp">
  <img src="docs/images/screens-light.webp" alt="Three screens of the app: all groups, the reels in Travel, and a search for snow">
</picture>

## Features

- **One tap to save.** Choose Conspectus in Instagram's share menu, or paste a reel link on the home screen.
- **Sorted for you.** Every reel gets a name, a group and tags. The app makes the groups itself, and you can change anything.
- **Search.** Look for words in the name, group, tags, caption, cover or summary. Tap a reel to open it again.
- **A to Z.** Slide along the letters at the bottom of the screen to sort reels by name and go to a letter.
- **No doubles.** A reel you already saved isn't saved again. The app tells you where it is.
- **Honest about doubt.** Unsure reels are marked **Check**, and reels with no clear topic wait in **To sort**.
- **Your own AI, if you want.** A free Google Gemini key makes sorting more accurate. Without one, the phone does it.
- **Summaries on request.** With a key, tap **Summarize with AI** on a reel's edit screen.
- **Backup.** Keep your library in a file, for example in Google Drive, and restore it on a new phone.

## Install on your phone

You need Android 12 or newer. Conspectus is not on Google Play, so you install it from an APK file.

1. **Download the app.** On your phone, open [Releases](https://github.com/Nlawliet146/Conspectus/releases) and tap the newest
   `Conspectus-<version>.apk` under **Assets**.
2. **Open it** from your Downloads or Files app.
3. **Allow the install.** If Android asks, turn on **Allow from this source** for the app you opened it with, then go back.
   You can turn it off again afterwards.
4. **Tap Install.** If Google Play Protect says it hasn't seen the app before, choose to scan it. Google does this with new
   apps from outside Google Play, and the message alone doesn't mean it found a problem. If the scan does call the app
   harmful, don't install it, and [report it here](https://github.com/Nlawliet146/Conspectus/issues).
5. **Open Conspectus and connect Gemini, or skip it.** The app links to Google's page for a [free key](https://aistudio.google.com/apikey).
   You can add one later in Settings.

**Save your first reel:** in Instagram, tap the share arrow on a reel, then **Share to…**, then **Conspectus**.
The tutorial in Settings lets you practise this first.

**Update:** open the newer APK and install it over the old app. Your reels stay. Don't uninstall first.

## How it works

```mermaid
flowchart TD
    A["Share a reel or paste its link"] --> B["Saved at once"]
    B --> C["Read the public caption<br/>in the background"]
    C --> D{"Gemini key<br/>connected?"}
    D -- Yes --> E["Gemini looks at the caption,<br/>and the video or cover"]
    D -- No --> F["The phone compares the caption<br/>with the cover"]
    E -. "No answer" .-> F
    E --> G{"Is the topic clear?"}
    F --> G
    G -- Yes --> H["Filed with a name,<br/>group and tags"]
    G -- "Not sure" --> I["Filed and marked Check"]
    G -- No --> J["Waits in To sort"]

    classDef step fill:#A9B5B4,stroke:#251913,color:#251913
    classDef choice fill:#E3C77C,stroke:#251913,color:#251913
    classDef result fill:#D69A7A,stroke:#251913,color:#251913
    class A,B,C,E,F step
    class D,G choice
    class H,I,J result
```

If the phone is offline, the reel is still saved and the rest waits for a connection. When you choose a group yourself,
the app remembers it for similar reels.

## Privacy

- There is no Conspectus account or server. Your library stays on your phone, in the backup file you choose to make,
  and in Android's own backup if that is on.
- The app never asks for your Instagram login. It reads only what Instagram shows publicly, so private reels can't be named automatically.
- Without a Gemini key, covers are read on the phone and not uploaded. Google's ML Kit does this, and sends Google usage and performance figures.
- With a key, each new reel's caption and its video or cover are sent to Google, together with your group names and
  how you filed earlier reels, so that new ones fit in. On the free plan, Google may use what is sent to improve its products.
- Asking for a summary sends that one reel to Google again. Nothing is summarized unless you ask.
- The key is stored encrypted on the phone and is never included in backups.

## Development

### Build

Open the folder in Android Studio, or use Gradle with the Android SDK:

```sh
gradle :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
gradle :app:testDebugUnitTest    # tests
```

A release build is signed with the key named by `CONSPECTUS_KEYSTORE` and `CONSPECTUS_KEYSTORE_PASS`. Keep that key
out of this repository: updates install only when signed with the same key.

### Code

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

### Decisions

The reasons behind the main choices, and their limits:

1. [Read the caption from Instagram's public pages](docs/decisions/0001-reading-captions.md)
2. [Read covers on the phone with ML Kit](docs/decisions/0002-reading-covers.md)
3. [Let users connect their own AI, starting with Gemini](docs/decisions/0003-the-users-own-ai.md)
4. [Back up to a file the user chooses](docs/decisions/0004-backup-to-a-file.md)
5. [The app makes the groups](docs/decisions/0005-groups-made-by-the-app.md)
6. [What keeps saved reels safe](docs/decisions/0006-keeping-reels-safe.md)
7. [How the app stays smooth on slow phones](docs/decisions/0007-smooth-on-slow-phones.md)
8. [One entry per reel](docs/decisions/0008-one-entry-per-reel.md)
9. [Summarize a reel only when asked](docs/decisions/0009-summaries-on-request.md)
10. [Tablets use the same app, upright only](docs/decisions/0010-tablets.md)

### Look

The app follows the phone's dark or light mode unless the user picks one in Settings (`ui/Look.java`). Colours are in
`res/values/colors.xml` and `res/values-night/colors.xml`; each group's own colour is listed in `res/values/group_colors.xml`.

The home screen's anime, cat and Avengers strips are copyrighted pictures meant for personal use. Replace
`strip_luffy`, `strip_politecat` and `strip_doomsday` in `res/drawable-nodpi` before publishing the app. The other
strips are CC BY 2.0, credited in the app under Settings.

---

<sub>Conspectus is a personal project. It is not affiliated with or endorsed by Instagram, Meta or Google.</sub>
