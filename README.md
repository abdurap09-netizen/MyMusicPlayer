# My Music Player (Android, Kotlin)

Offline local music player with Equalizer and lyrics (.lrc) support.

## Features
- Scans the phone's storage for music (MediaStore)
- Play / Pause / Next / Previous
- Equalizer (band-level control)
- Lyrics shown from a matching `.lrc` file next to the song

## Files
- `Song.kt` — song data model
- `MusicScanner.kt` — finds music on the device
- `PlayerService.kt` — background playback + Equalizer
- `LyricsHelper.kt` — reads `.lrc` lyrics files
- `SongAdapter.kt` — song list UI
- `MainActivity.kt` — main screen, permissions, controls

## Next step (on your PC)
1. Push this folder to GitHub from Termux (see commands below).
2. On your PC, open Android Studio → `Get from VCS` → paste your GitHub repo URL.
3. Let Gradle sync (downloads the SDK build tools automatically).
4. Click Run ▶ with your phone connected (USB debugging on), or Build → Build APK.

## Push to GitHub from Termux
```bash
pkg install git -y
cd ~/MyMusicPlayer
git init
git add .
git commit -m "Initial music player project"
git branch -M main
git remote add origin https://github.com/<your-username>/MyMusicPlayer.git
git push -u origin main
```
