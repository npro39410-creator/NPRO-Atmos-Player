NPRO Atmos Player v1.1 ANDROID
Package: com.npro.atmosplayer (installs alongside NPRO Simple Player / NPRO Player)

Screens (from your 5 reference images + tablet spec):
- Library: search + All / Videos (MP4) / Audio (MP3) / Dolby Atmos chips,
  Recently Played strip (real play history), Browse Downloads / Local Imports /
  Playlists (Favorites) / Folders with real counts, mini-player above tab bar.
- Player: Video (MP4) / Audio (MP3) segmented switch (engine keeps playing),
  16:9 video with resolution overlay, PiP, CC subtitles (load SRT), fullscreen,
  artwork view for MP3, real metadata pills (format / resolution / bitrate /
  Spatial Audio), shuffle, -skip, prev, big white play, next, +skip, repeat,
  favorite, lyrics (load .lrc/.txt), queue, sleep timer, volume, output pill.
- Equalizer: Dolby Atmos Spatial Audio master switch, Reset, Dynamic / Music /
  Cinema / Voice / Custom modes, draggable 10-band EQ curve
  (32 64 125 250 500 1k 2k 4k 8k 16k, -12..+12 dB, drag = Custom),
  Headphone Spatialization, Speaker Virtualization, Audio Sync / Delay
  (offsets subtitle timing), Passthrough, dynamic decoder status.
- Settings: Playback / Video & Subtitles / Audio & Dolby Atmos /
  Library & Storage / About, all saved.
- Tablet landscape (>=840dp): left rail 78dp, player two-pane 65/35 with
  Up Next / Audio / Subtitles inspector. Phone: bottom 4-tab bar.
- Design tokens: bg #0B0D10, rail #101217, card #15181E, elevated #1E222B,
  border #262B36, active pill #3A3F4B, text #FFFFFF / #8E95A2. Vector icons only.

Honest limits:
- Real Dolby Atmos needs a licensed device decoder + Atmos media. The app
  detects the decoder and otherwise uses software binaural spatial processing
  (Android Virtualizer + EQ). It does not fake "Hardware Atmos Active".
- Native Kotlin + MediaPlayer (no Compose/Media3 in this build environment).
- Hardware Decoding toggle: native engine keeps the device decoder.

Build: ./build-apk.sh  (manual aapt2 + kotlinc + d8 + apksigner)
Test: install APK, allow media permission, Library shows your MP4/MP3,
tap a file, check Player / Equalizer / Settings, rotate tablet landscape
for two-pane. Badge: Settings > Version 1.1.0.

v1.1 fix: video now uses TextureView and waits for the surface before
prepare (v1.0 could start on an invalid SurfaceView surface = black /
cannot play), aspect-fit transform, one clean retry, readable error
dialog with codec reason, professional redrawn vector icon set
(24-unit grid, consistent stroke), ripple touch feedback, placeholder
thumbnails, and a real launcher icon. Installs over v1.0 keeping data.

v1.2 crash fix (video jumped out of app on his phone): surface is now
attached only when the texture actually changes (v1.1 re-set a new
Surface wrapper on every UI refresh, which can native-crash some
devices), old surface wrapper released, TextureView destroy returns
false, wake-mode call removed, audio effects applied 1.2s after start
instead of before, onPrepared fully guarded, recents saved with commit,
"<unknown>" artist hidden, long titles ellipsized. Crash handler +
playback breadcrumbs: if it ever closes during play again, next launch
shows a Crash report dialog naming the exact stage - screenshot it.
Installs over v1.1 keeping data. Version 1.2.0.

v1.3 icon-size fix: his screenshot showed transport/utility icons
giant (glyph filled the whole touch target). Icon glyph now renders
at its exact dp size centered inside the touch target (transport
24-28dp, utility 22dp, nav 24dp, center overlay 28dp in 62dp circle),
side transport icons gray like the reference, prev/next white.
Installs over v1.2 keeping data. Version 1.3.0.

v1.4 professional icon set v2: bold filled transport, thicker
consistent strokes (2.35-3.4 units), filled gear/library/folder,
curved shuffle/repeat with filled arrowheads, bigger glyphs
(transport 27-31dp, utility 26dp, nav 27dp, browse 26dp), subtle
small placeholder thumbnails. Tablet player fits one screen
(285dp video, utility/volume/output moved to inspector side),
inspector queue refreshes after library scan. Video playback
confirmed working on his device in v1.3 screenshots (fullscreen +
00:07/01:12, 1080p pill). Installs over v1.3. Version 1.4.0.

v1.5: his crops showed the -10 icon as a broken blob arc and the
music placeholder still cheap. Rewind/forward redrawn as clean
circular arrow with chevron head at top pointing the right way,
shuffle/repeat chevron heads, placeholder is now a minimal dark
gradient with a small centered glyph and no ring. Installs over
v1.4 keeping data. Version 1.5.0.

v1.6: repeat icon redrawn Lucide-style rounded arrows, browse icons
28dp, folder stronger, artwork music overlay hidden when real cover
art loads (was giant note over picture) and shrunk to 44dp.
REALTIME UPDATE POPUP: app checks GitHub Releases latest of
npro39410-creator/NPRO-Atmos-Player on every open (+ Settings >
Check for Update). Newer tag + APK asset = Software Update popup
with What's new from release notes, Update Now downloads APK,
Later dismisses. Owner: create that repo, publish Release tag
v1.7 (next) with APK attached; users on v1.6 get popup auto.
Installs over v1.5 keeping data. Version 1.6.0.

v1.7 lockscreen controls: MediaSession + media notification like
his Spotify screenshots - artwork, title, artist, progress on
lockscreen/notification center, Previous / Play-Pause / Next with
system professional icons, seek from lockscreen, tap opens app,
swipe away pauses. MP4 and MP3 both keep playing on lockscreen /
outside app (Background Audio ON default). Asks notification
permission once. Repo verified live (empty, no release yet):
publish Release tag v1.7 with this APK to test update popup from
v1.6. Installs over v1.6 keeping data. Version 1.7.0.
