# Brag Plan: Lumi

## What is this app?
Lumi is an intelligent, privacy-first, offline-first cycle and fertility tracker for Android built with Jetpack Compose, Room + SQLCipher 256-bit encryption, and hardware-backed biometric lock.

## The angle
Reproductive health data belongs exclusively to the user — never on a third-party cloud. Lumi pairs clinical-grade cycle & hormone intelligence (rolling averages, adaptive phase layouts, BBT & LH tracking) with zero-knowledge local encryption and a warm, calming editorial UI.

## Hook (first 2-3 seconds)
A quiet, confident statement on warm organic cream (`#FBF9F7`): "Your cycle data shouldn't live on someone else's server." Followed by a crisp transition into **Lumi** in deep plum-rose (`#733E59`) Literata serif type.

## Key moments (the middle)
- **Adaptive Cycle Ring & Phase Intelligence**: The real Lumi Home Screen in an Android frame — Cycle Day 14, animated Cycle Ring arc, 7-day forecast strip, and the Lumi Insight card.
- **Biomarker Logging & Hormone Chart**: Simulated tap on "Log BBT" (`98.2°F`) and "LH Surge: Peak" selection, followed by the multi-hormone & BBT trend curve drawing smoothly.
- **Zero-Knowledge Local Security**: Offline-first Room SQLite + SQLCipher 256-bit encryption + Android BiometricPrompt lock.

## Outro / punchline
Three privacy pillars lock in, resolving to the **Lumi** emblem, wordmark, and tagline: "Intelligent, privacy-first cycle & fertility tracking."

## User flow worth showing
Cycle Ring Home (`Day 14 · Fertile Window`) → tap `Log BBT` / `LH Peak` quick action → updated daily log & hormone trend chart. (Using fictional placeholder name "Maya" — zero real user data.)

## Tone
- Preset: `polished`
- Creative direction: quiet premium product film
- Interpretation: Calm, confident pacing with 4–6s scenes, generous editorial whitespace, warm organic rose/cream palette, and subtle, restrained motion-matched SFX.

## Format: landscape — 1920x1080
## Duration: 20s

## Visual identity (from the project)
- Background: `#FBF9F7` (warm organic cream), `#FAF7F5` (SurfaceWarm), `#FFFFFF` (cards)
- Accent: `#733E59` (Primary plum-rose), `#B54876` (RoseAccent), `#FDE8EF` (RoseTintLight), `#1E65D8` (Estrogen), `#E67E22` (LH), `#D32F2F` (FSH)
- Text: `#26181F` (TextPrimary), `#5E4E57` (TextSecondary), `#7A6A73` (TextMuted)
- Display font: `Literata`
- Body font: `Manrope`
- Strongest visual element: The signature **Cycle Ring** widget, warm rose-tinted phase cards, and multi-line hormone/BBT chart.

## Share copy (draft)
Built Lumi — an offline-first, SQLCipher-encrypted cycle & fertility tracker for Android where your health data never leaves your device.

## Audio direction
- Role: warm bed with sparse professional accents
- Music: `happy-beats-business-moves-vol-12-by-ende-dot-app.mp3` (steady and clean, 109.96 BPM)
- Music treatment: Start at 0s, volume 0.30, gentle 0.6s fade-in, smooth 1.2s fade-out at 20s.
- Music cue guidance: Preset cue file read (`happy-beats-business-moves-vol-12-by-ende-dot-app.music-cues.md`, 109.96 BPM). Target strong cues at `8.74s` (Insight card reveal), `13.11s` (Hormone chart peak), and `17.47s` (Final Lumi lockup). Beat-grid windows at `4.39–8.74s` and `9.29–14.20s` for sequential UI cards.
- Audio-reactive treatment: subtle; use music RMS/bass to let the soft rose ambient halo and Android device card shadow breathe gently. No waveform or equalizer bars.
- SFX posture: minimal but present; motion-matched soft drops, subtle UI click, and one warm bell accent on the final lockup.
- Audio-coupled moments: soft drop on Cycle Ring reveal, crisp UI click on simulated BBT tap, subtle card landing on hormone chart, soft resonant bell on final Lumi lockup.
- Restraint rule: Never overwhelm the calm, clinical-warmth mood with loud punches, glitches, or dense rapid-fire hits.

## Storyboard

### Scene 1 — The Privacy Hook — 4.0s (0.0s – 4.0s)
Warm cream canvas (`#FBF9F7`) with a soft rose radial glow. Headline in Literata serif (`#26181F`): "Your cycle data shouldn't live on someone else's server." (holds ~2.2s settled). Sub-line fades in cleanly: "Meet Lumi." with the plum-rose (`#733E59`) emblem.
Sequential/interaction: none (clean two-beat editorial typography reveal).
Audio intent: Calm, grounded opening that earns attention without noise.
Audio-coupled idea: Soft drop (`interface/drop_001`) as "Meet Lumi." settles.
Music: `happy-beats-business-moves-vol-12-by-ende-dot-app.mp3` (steady, clean).
Transition mood: soft crossfade (0.5s) → Scene 2

### Scene 2 — Adaptive Home & Cycle Ring — 5.0s (4.0s – 9.0s)
Split editorial layout: Left side features concise copy ("Adapts to every phase." / "From menstruation to peak fertility, your home screen reshapes around your biology."). Right side shows a crisp Android device mockup running Lumi's `CycleRingHomeScreen`: Top bar ("Good morning, Maya" — fictional placeholder), 7-day forecast strip, animated **Cycle Ring** (`Day 14`, `Fertile Window`), and the **Lumi Insight** card sliding in near the `8.74s` strong cue.
Sequential/interaction: yes — 7-day forecast strip pills appear, Cycle Ring arc sweeps smoothly to Day 14, then Lumi Insight card lands at ~8.6s.
Audio intent: Quiet precision and organic warmth.
Audio-coupled idea: Soft drop as the phone frame settles; gentle selection accent as the Insight card lands near `8.74s`.
Transition mood: clean slide/crossfade (0.5s) → Scene 3

### Scene 3 — Biomarker Logging & Hormone Chart — 6.0s (9.0s – 15.0s)
Focuses on Lumi's working-app logging flow (`FertilityDashboardHomeScreen`). Left/right composition: the Android UI shows "High Fertility Today" card with `Log BBT` and `LH Test` action buttons. A subtle simulated tap hits `Log BBT`, revealing `98.2°F` logged, followed by `LH Surge: Peak` pill highlighting, and the 30-day **Hormone & BBT Trend** card drawing its Estrogen (`#1E65D8`), LH (`#E67E22`), and FSH (`#D32F2F`) curves smoothly across the chart, peaking near `13.11s`.
Sequential/interaction: yes — simulated tap on `Log BBT`, `98.2°F` badge confirms, `LH Peak` chip highlights, then hormone curves draw in.
Audio intent: Tactile, responsive product demonstration.
Audio-coupled idea: Crisp UI click (`ui/click2` or `interface/click_002`) on simulated `Log BBT` tap; soft drop when `98.2°F` confirms.
Transition mood: soft crossfade (0.5s) → Scene 4

### Scene 4 — Zero-Knowledge Privacy & Outro — 5.0s (15.0s – 20.0s)
Three clean privacy pills appear sequentially on the warm cream canvas: `Offline-First Room SQLite`, `SQLCipher 256-Bit Encrypted`, `Biometric App Lock`. At `17.47s` (strong cue), they resolve into the **Lumi** emblem, Literata wordmark, and tagline: "Intelligent, privacy-first cycle & fertility tracking." with "Built for Android · Open Source" sub-label.
Sequential/interaction: yes — 3 privacy pills settle cleanly, then resolve to the Lumi lockup.
Audio intent: Confident, reassuring resolution.
Audio-coupled idea: Soft resonant bell (`interface/bong_001`) at the `17.47s` Lumi lockup, followed by music fade-out.
Transition mood: fade to hold → end

**Music mood for this video:** polished (steady, clean)
**Audio summary:** A steady, warm music bed at 0.30 volume with 3–4 restrained, motion-matched UI/drop accents and a single soft bell on the final Lumi lockup.
