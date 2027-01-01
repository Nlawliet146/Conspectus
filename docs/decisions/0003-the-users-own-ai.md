# 3. Let users connect their own AI, starting with Gemini

**Asked for by the owner, 2 January 2027. Priorities: accuracy, then efficiency.**

- The user pastes their own Google Gemini key. It is encrypted with the Android Keystore, never shown again, and left out of backups and logs.
- With a key, Gemini gets the caption and cover of each new reel in one request and decides the name, group and tags.
  It prefers the user's groups and may make a new one, and it marks the reel **Check** when it is unsure.
- Without a key, or when Gemini does not answer, the phone sorts the reel as before. Nothing waits for the AI.
- On Google's free plan, Google may use what is sent to improve its products. The screen says so.
- Claude and Gemini *subscriptions* cannot be used: neither company lets other apps use them. A Claude API key could be a second `Analyst`.
- No key of ours is ever shipped. A paid version would need a server and billing.

## The video

Every new reel's video goes along in the same request, if Instagram's public embed offers one of at most 13 MB. The owner chose
this on 2 January 2027: with real Gemini, misleading covers gave 2 of his 4 test reels a wrong title, and the video corrected both.
Instagram offers it for some reels only, 3 of those 4 and about 1 in 6 in an earlier check. Otherwise the caption and cover decide.
When there is a video, the cover is left out, because an unrelated cover still won some of the time.
The video is held in memory for that one request and never written to the phone.

## When the free limit runs out

Google's documents say the daily limit starts again at midnight in California, but don't guarantee it. So the app never
shows that time and points to the user's limits page instead. A real answer from Gemini is the proof: the app tries one waiting reel every two hours, just after the expected time,
and when the user opens the app. A refusal that names no daily limit is treated as a passing problem, without a warning. Meanwhile the phone sorts new reels. The user gets one notification
if the app is closed, or a warning box if it is open. Afterwards Gemini looks again at the reels that ended in **Check** or **To sort**,
unless the user edited them.
