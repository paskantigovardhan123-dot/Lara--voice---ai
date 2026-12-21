<div align="center">

# LARA

### Personal Multilingual Voice AI Assistant for Android

**English · తెలుగు · हिन्दी**

[![Build & Release APK](https://img.shields.io/badge/APK-Download%20Latest-FF4F17?style=for-the-badge&logo=android&logoColor=white)](https://github.com/YOUR_USERNAME/lara-voice-assistant/releases/latest/download/lara-debug.apk)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-141417?style=for-the-badge&logo=android&logoColor=F4F2ED)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-141417?style=for-the-badge&logo=kotlin&logoColor=F4F2ED)](https://kotlinlang.org)
[![AI](https://img.shields.io/badge/Brain-Gemini%20%2B%20Firebase%20AI-141417?style=for-the-badge&logo=google&logoColor=F4F2ED)](https://firebase.google.com/docs/ai-logic)

**[⬇ Direct APK Download](https://github.com/YOUR_USERNAME/lara-voice-assistant/releases/latest/download/lara-debug.apk)** · **[📦 All Releases](https://github.com/YOUR_USERNAME/lara-voice-assistant/releases)** · **[⚡ Actions Builds](https://github.com/YOUR_USERNAME/lara-voice-assistant/actions)**

</div>

> **First-time GitHub setup:** Replace `YOUR_USERNAME` in the links above with your GitHub username. The first push to `main` automatically runs GitHub Actions and publishes **`lara-debug.apk`** to **Releases → latest** so the direct download button works right away.

---

## Why Lara?

**Lara** is a fast, distraction-free personal voice assistant built natively for Android. Most assistant apps feel slow, cluttered, or locked into a single language. Lara combines a tactile, matte-carbon studio-hardware interface with instant on-device command execution, multilingual voice support (**English, Telugu, and Hindi**), persistent memory, custom command macros, and self-developing sandboxed skills.

No bloated feeds. No unnecessary confirmations. Speak naturally and Lara acts immediately.

---

## Install APK on Android

1. Tap **[Download Latest APK](https://github.com/YOUR_USERNAME/lara-voice-assistant/releases/latest/download/lara-debug.apk)** (or open the **Releases** tab on the right side of this repo and pick `lara-debug.apk`).
2. Open the downloaded file on your Android phone (enable **Install unknown apps** if asked).
3. Launch **Lara**, grant Microphone and Notification permissions, and tap the acoustic dial to talk.

*(No APK visible yet? Push this repo to GitHub once—the included workflow builds and attaches `lara-debug.apk` automatically.)*

---

## Key Features

### 🎛️ Precision Acoustic Dial
Instead of a generic glowing ball, Lara features a machined **60-tick chronograph dial** with four live hardware states:
- **Standby** — Matte graphite cap with a pulsing vermilion LED dot.
- **Listening (`REC`)** — Live **Signal Vermilion** 32-bar radial equalizer reacting directly to your mic volume.
- **Thinking (`PROCESSING`)** — **Tungsten Amber** rotating aperture sweep.
- **Speaking (`OUTPUT`)** — **Phosphor Mint** harmonic waveform animation.

### 🌍 Multilingual Voice Loop (EN · తెలుగు · हिन्दी)
- **Tap-to-talk** via Android `SpeechRecognizer` with live partial transcripts.
- Optional **Always listening** toggle with wake word detection (`"Lara"`, `"లారా"`, `"लारा"`).
- **Replies aloud** in the exact language you spoke using `TextToSpeech` (prefers female voices matching your language), plus a **Voice Picker** and test button inside Settings.

### ⚡ Hybrid Speed Architecture
- **Instant Local Fast-Path (0 ms network wait):** Common actions—opening apps, YouTube searches, Google searches, timers, phone calls, and quick notes—execute immediately on-device.
- **Ultra-Fast Gemini Brain:** Complex, natural, or multilingual commands stream to **`gemini-3.5-flash-lite`** (minimal thinking) with automatic failover to **`gemini-4-hydrogen`** on timeouts or transient errors.

### 📱 Phone Actions & Deep Links
Works smoothly with Android intents and safe URI links:
- **Apps:** YouTube, WhatsApp, Instagram, Google Maps, Spotify, Gmail
- **Communication:** Phone Dialer (`tel:`), SMS (`sms:`), WhatsApp message (`wa.me`)
- **Search:** YouTube Search, Google Search
- **Multi-step commands:** e.g. *"Open YouTube and search Telugu comedy"*
- **Confirm Mode:** **OFF by default** so commands run immediately—turn it ON in Settings if you want a confirmation prompt before external apps launch.

### ⏱️ Timers, Reminders & Notes
- Live ticking countdown timers with progress bars and start/pause/reset controls.
- Scheduled reminders powered by `AlarmManager` local notifications (`setAndAllowWhileIdle`).
- Quick notes saved locally inside the app.

### 🧠 Persistent Local Memory
- Save your **name**, **habits**, **daily routines**, and **preferences** on-device.
- Automatically included on every Gemini request so Lara remembers context across sessions.
- Dedicated **Memory** screen to filter, add, and delete items anytime.

### 🔁 Custom Command Language (Routines)
- Map a short phrase to an ordered multi-step sequence—for example, `"start work"` → open YouTube + set a 25-minute Focus timer.
- Dedicated **Routines** screen to add, edit, toggle, delete, and run macros with one tap.

### 🧩 Self-Developing Sandboxed Skills
- Say *"Lara, develop this skill: <description>"* or use the **Skills** screen.
- Gemini writes a pure JavaScript function, Lara **backs up all previous skills first**, checks static safety rules, runs the test input in an **isolated zero-bridge WebView sandbox** (3s timeout, no network/file/storage access), and activates it only if testing passes.
- If anything fails, Lara **automatically rolls back** to your previous backup and tells you why.

---

## Example Commands

| Language | Command | What Lara Does |
| :--- | :--- | :--- |
| **English** | `"Open YouTube and search Telugu comedy"` | Launches YouTube search immediately |
| **English** | `"Start work"` | Runs routine: opens YouTube + starts 25-min Focus timer |
| **English** | `"Set a 10 minute timer"` | Starts instant on-device timer + schedules alert |
| **English** | `"Remember that I prefer morning workouts"` | Saves to local Memory (`HABIT`) |
| **English** | `"Develop this skill: Convert Celsius to Fahrenheit"` | Backs up skills, writes JS, tests in sandbox, activates |
| **English** | `"Note: Call Ravi at 6 PM"` | Saves quick note locally |
| **తెలుగు** | `"యూట్యూబ్ ఓపెన్ చేసి తెలుగు కామెడీ వెతుకు"` | Opens YouTube search and replies in Telugu |
| **हिन्दी** | `"15 मिनट का टाइमर लगाओ"` | Sets a 15-minute timer and replies in Hindi |

---

## How It Works (End-to-End Flow)

```mermaid
flowchart TD
    U[Voice or Text\nEN · TE · HI] --> V[VoiceEngine\nSpeechRecognizer + Wake Word]
    V --> VM[LaraViewModel]
    VM --> R{Saved Routine\nMatch?}
    R -- Yes --> EX[Execute Actions]
    R -- No --> S{Develop Skill?}
    S -- Yes --> SK[Backup → Gemini JS Code\n→ Sandbox Test]
    SK -- Pass --> DB[(Room & DataStore)]
    SK -- Fail --> RB[Auto Rollback]
    S -- No --> FP{Local Fast-Path\n0ms On-Device}
    FP -- Match --> EX
    FP -- No --> AI[Firebase AI Logic\ngemini-3.5-flash-lite]
    AI -. Fallback .-> G2[gemini-4-hydrogen]
    AI --> EX
    G2 --> EX
    EX --> DL[Deep Links & Intents]
    EX --> NT[Timers, Reminders & Notes]
    EX --> SB[Isolated WebView Sandbox]
    EX --> TTS[TextToSpeech Reply]
```

---

## Security & Privacy

- **Local-First Data:** Memory, notes, timers, reminders, routines, skills, and preferences stay on your device (Room SQLite + DataStore).
- **No Hardcoded Gemini API Key:** Cloud AI connects through **Firebase AI Logic** with **App Check** attestation.
- **Safe Deep Links:** Explicit scheme allowlist (`https`, `http`, `tel`, `sms`, `mailto`, `geo`) and sanitized phone inputs.
- **Isolated Skill Sandbox:** Zero Android JS bridges, disabled file/content/DOM/network/popup access, static forbidden-API blocklist, 3-second timeout, and automatic backup rollback.

---

## Screenshots & Demo Video

Drop your real device captures into `docs/media/` to display them here:

| Home Dial | Tasks & Timers | Memory | Skills | Routines |
| :---: | :---: | :---: | :---: | :---: |
| `docs/media/home.png` | `docs/media/tasks.png` | `docs/media/memory.png` | `docs/media/skills.png` | `docs/media/routines.png` |

Capture quickly over `adb`:
```bash
mkdir -p docs/media
adb exec-out screencap -p > docs/media/home.png
adb shell screenrecord --time-limit 20 /sdcard/lara_demo.mp4
adb pull /sdcard/lara_demo.mp4 docs/media/lara_demo.mp4
```

---

## Tech Stack

- **UI:** Jetpack Compose · Material 3 · Custom Canvas Acoustic Dial
- **Design System:** Matte Carbon (`#0A0A0B`), Warm Alabaster (`#F4F2ED`), Signal Vermilion (`#FF4F17`), Tungsten Amber (`#F5A524`), Phosphor Mint (`#3BD17F`)
- **Fonts (bundled locally):** Space Grotesk · Plus Jakarta Sans · JetBrains Mono
- **Architecture:** MVVM · Kotlin Coroutines & StateFlow · Room · DataStore Preferences
- **AI:** Firebase AI Logic (`gemini-3.5-flash-lite` + `gemini-4-hydrogen`) + Firebase App Check
- **Voice:** Android `SpeechRecognizer` · `TextToSpeech`
- **CI/CD:** GitHub Actions automatic debug APK build & Release publishing

---

## Build Locally

```bash
git clone https://github.com/YOUR_USERNAME/lara-voice-assistant.git
cd lara-voice-assistant
./gradlew :app:assembleDebug
```

Generated APK path:
```text
app/build/outputs/apk/debug/app-debug.apk
```

> Requirements: JDK 21, Android SDK 36/37, and your Firebase `app/google-services.json` (with AI Logic enabled) for cloud Gemini requests.

---

## Roadmap

- [ ] Real device screenshots & short demo reel in `docs/media/`
- [ ] Optional home-screen quick-launch widget
- [ ] Export / import Memory, Routines, and Skills as JSON
- [ ] More Telugu & Hindi instant on-device fast-path phrases

---

## License

Add your preferred license (for example, MIT) in a `LICENSE` file.
