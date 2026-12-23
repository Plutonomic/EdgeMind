# EdgeMind

A personal assistant AI framework for Android which allows you to integrate third-party LLMs or cloud hosted LLM API and automate your day-to-day activities in your mobile.

EdgeMind rewrites, proofreads and checks your messages, flags important notifications and writes a daily summary. It runs a small language model **on your phone** (offline, private), or any **cloud model** you choose.

## Features

- **Rewrite anywhere.** Select text in any app, then choose *Rephrase*, *Fix spelling* or *Check message*. The result appears in a floating card, and *Replace* puts it back into the text field.
- **Tones and Custom.** Choose Natural, Friendly, Formal, Concise or Apologetic. With **Custom** you type your own instruction, such as "make it more professional".
- **Check before sending.** Warns about a harsh tone, unclear wording and typos, and flags secrets such as OTPs, passwords, card numbers and IBANs. The secret detection uses rules, so it doesn't depend on the model.
- **Important alerts.** Picks out missed calls, payments, security notices, reminders and urgent messages, and never re-shows OTP codes.
- **Daily summary.** A daily digest of what needs your attention, with calendar events if you allow it.
- **Floating button** (*full* build only). A ✨ button appears next to any text field. It uses an Accessibility service, which you must turn on yourself.
- **On-device or cloud.** Choose *On device only*, *Device first*, *Cloud first* or *Cloud only*.

## Install

Download an APK from [Releases](https://github.com/Plutonomic/EdgeMind/releases):

| APK | For |
|---|---|
| `EdgeMind-<version>-full.apk` | Everything, including the floating button. **Recommended for sideloading.** |
| `EdgeMind-<version>.apk` | Play Store-safe build without the floating button. |

Requirements: Android 10 or later, 64-bit (arm64). Allow "Install unknown apps" for your browser or file manager when prompted.

## Getting started

1. **Models** tab: download a model. *Qwen3 0.6B* (~400 MB) runs on any phone. *Qwen3 1.7B* or larger writes noticeably better if you have 6 GB of RAM or more. You can also enter any Ollama model name (for example `gemma3:1b`) or a direct `.gguf` link.
2. Select some text in any app and choose **Rephrase** from the menu.
3. Optional: in **Assistant**, turn on *Read notifications* to get alerts and the daily summary.
4. Optional: in **Settings**, add a cloud endpoint.

### Cloud providers

Any OpenAI-compatible endpoint works. Quick-setup buttons fill in the details for:

- **Ollama** on your computer over Wi-Fi. Start it with `OLLAMA_HOST=0.0.0.0 ollama serve` and enter `http://<your-pc-ip>:11434/v1`.
- **NVIDIA NIM**, **Gemini** (its OpenAI-compatible endpoint) and **OpenRouter**.
- **Claude**, through the Anthropic Messages API.

API keys are stored encrypted with the Android Keystore.

## Privacy

- With *On device only*, no text ever leaves the phone.
- Notification text is stored on the phone and deleted after 3 days, or right away with *Clear stored notifications*. The daily summary uses the cloud only if you turn on *Allow cloud*.
- The floating button only reads the text field you tap it on, and skips password fields.

## Build from source

```bash
git clone --recursive https://github.com/Plutonomic/EdgeMind.git
cd EdgeMind
./gradlew :app:assembleFullDebug        # or :app:assemblePlayDebug
./gradlew :app:testFullDebugUnitTest    # unit tests
```

Needs JDK 17+ and the Android SDK. The NDK (27.0.12077973) and CMake (3.22.1) are installed automatically on the first build.

**Release signing:** release builds are signed when `~/.edgemind/keystore.properties` exists (or a file set by `EDGEMIND_KEYSTORE_PROPS`). The file needs `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Never commit it.

### Project layout

```
app/   Kotlin + Jetpack Compose app
  src/main/java/com/edgemind/
    llm/       providers (OpenAI-compatible, Anthropic, local) and the router
    tasks/     prompts, output cleanup, secret scanner
    assist/    notification listener, alert rules, daily summary
    entry/     text-selection popup
    models/    model catalog, downloads, Ollama registry
    ui/        design system (theme, components) and screens
  src/full/    floating button (Accessibility service)
llm/   llama.cpp (git submodule) and the JNI bridge
docs/  design plan and third-party licenses
```

## Credits

- [llama.cpp](https://github.com/ggml-org/llama.cpp) (MIT) for on-device inference.
- [Inter](https://rsms.me/inter/) typeface (SIL OFL 1.1). See `docs/licenses/`.
- [Haze](https://github.com/chrisbanes/haze) (Apache 2.0) for the frosted-glass blur.

## License

[Apache License 2.0](LICENSE)
