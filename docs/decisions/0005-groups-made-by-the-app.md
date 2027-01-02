# 5. The app makes the groups

**Asked for by the owner, 2 January 2027: no built-in groups.**

- A new library has no groups. Each reel goes to a group that fits, or the app makes one, such as Meme or Anime.
- **Gemini** sees the groups there are and is told to prefer them, and otherwise to name a broad new one.
- **The phone alone** can only make groups for topics in its word lists (`sorting/Groups.java`). It also finds an existing
  group when the reel mentions the group's name.
- `GroupNames` keeps "Memes" and "Funny memes" in "Meme", and remembers renames, so a renamed Travel does not come back as Travel.
- A group only appears once its reel has been read completely, so it does not flash up and vanish.
- **To sort** holds the reels whose topic is not clear, and shows only while there are any.
- Deleting a group moves its reels to To sort. The app may make that group again later.

## Later change: no more "even loosely"

The AI was told to use an existing group if a reel fits "even loosely", to keep the number of groups small. With only Travel, Food, Meme, Anime and
Movies there, it filed sad and serious reels under Meme and was sure of it. It now uses a group only if the user would look there, and makes a broad new one otherwise.
The price is more groups. On the phone, "Life" catches personal looks back at a year, but any clearer topic wins.
