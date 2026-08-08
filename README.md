# Smart Dialer — Android source project

A native Android dialer app (Kotlin) implementing:

- **Call priority management** — mark contacts VIP / Normal / Low (`ContactsFragment`)
- **Call recording for all calls** — foreground service, visible "Recording" notification (`CallRecordingService`)
- **Missed call reminders** — high-priority notification per unread missed call; contacts flagged `alertOnMissedCall` get a repeating, full-screen-style critical alert every 5 min until acknowledged (`MissedCallMonitorService`)
- **Call analytics dashboard** — 30-day incoming/outgoing/missed counts, avg duration, top callers, bar chart (`AnalyticsFragment`)
- **Silent mode for specific contacts** — per-contact ringer suppression without changing system-wide ringer mode (`SilentModeManager`)
- **Contact groups** — built-in Family / Best Friends / Business / Emergency, plus custom groups with a chosen color (`ContactGroupEntity`, `GroupManagementFragment`)
- **Group ringtones** — assign a distinct ringtone per group via the system ringtone picker (`GroupRingtoneManager`)
- **Group / "parallel" calling** — dial-queue screen for calling through a group (`GroupCallActivity`) — see the real limitation noted below
- **Color theme option** — light/dark/system + accent color picker, persisted across launches (`ThemeManager`, `SettingsFragment`)
- **Loud caller-name announcement** — text-to-speech reads the caller's name aloud on ring, with an optional volume boost for high-priority contacts; automatically skipped for silenced contacts (`CallerAnnouncerManager`)
- **In-call screen** — mute, speaker, elapsed timer, and end-call, shown automatically once a call connects (`CallInProgressActivity`)

## Group calling — an honest limitation, not a bug

A third-party Android app **cannot** create a real multi-party conference bridge — merging two live calls into one audio stream is a carrier-network feature exposed only to the phone's own Telecom/InCallService, and only where the carrier supports conference calling (VoLTE/Wi-Fi calling conference). `GroupCallActivity` is a dial-queue: it calls the first group member, then lets you dial the next one (which the system offers to hold-and-add, same as manually starting a 3-way call) — if your carrier supports merging, the *system's own* in-call screen's "Merge" button combines them. This app has no ability to do that merge itself. True "ring everyone simultaneously into one room" calling needs a VoIP backend (e.g. Twilio Conference, WebRTC) instead of the cellular network — a different architecture than a native dialer.

## This is source code, not a compiled APK

I can't produce a signed `.apk` from this chat environment — there's no Android SDK, emulator, or Gradle distribution access here. To get an installable APK:

1. Open this folder in **Android Studio** (Koala or newer). It will auto-generate the missing `gradlew` wrapper jar on first sync.
2. Or, on a machine with the Android SDK + JDK 17 installed: `./gradlew assembleDebug` (run `gradle wrapper` first if `gradlew` isn't executable).
3. The debug APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

If you want an AI to actually run the build and iterate on compile errors for you, **Claude Code** (desktop, VS Code, or terminal) can do that against your real SDK — this chat interface can't.

## Before this can work on a real phone

- **Default dialer role**: `RECORD_AUDIO`-based call recording (`MediaRecorder.AudioSource.VOICE_CALL`) and call-log writes only work if the user sets this as their **default dialer app** (Settings → Apps → Default apps → Phone app). `MainActivity` already prompts for the `RoleManager.ROLE_DIALER` role on Android 10+.
- **VOICE_CALL audio source is restricted on many OEMs and blocked entirely on Android 10+ for non-system apps.** Expect `startRecording()` to fail silently (caught and handled) on stock Pixel/Samsung/etc. This is a real, current Android platform limitation — not a bug in this code. Some manufacturers only allow recording via `VOICE_COMMUNICATION` mixed with speakerphone, which is fainter but more reliably accessible.

## Legal considerations — read before enabling "record all calls" by default

Call-recording consent law varies by country and, in the US, by state — some are one-party consent, many require **all-party consent**. Recording every call by default, with the other party unaware, can be illegal depending on where either party is located. This project mitigates but does not solve that:

- `CallRecordingService` shows a persistent, non-dismissible notification while recording so the *device owner* always sees it's active — don't remove that.
- Consider adding a recorded-line announcement/beep audible to the other party, and/or making recording opt-in per contact (`ContactSettingsEntity.autoRecord` already supports this — flip the default in `PhoneStateReceiver.maybeStartRecording` from `true` to `false`).
- You are responsible for how you configure and distribute this, not this code.

## Google Play policy — read before publishing

- Play's Restricted Permissions policy requires apps using `READ_CALL_LOG` / `RECORD_AUDIO` for call recording to be **core-use** apps for that function, and requires a Permissions Declaration Form in Play Console justifying each restricted permission.
- Play has separately restricted call-recording APIs to apps whose *primary* purpose is call recording. A general dialer with recording as one of several features (like this one) has a real risk of rejection regardless of how the declaration is filled out. Check Google's current Play Console policy center for "Call Log permission" and "Call recording" before investing further — this can block the feature outright, not just add paperwork.
- Permissions to declare/justify: `READ_CALL_LOG`, `WRITE_CALL_LOG`, `RECORD_AUDIO`, `READ_PHONE_STATE`, `ANSWER_PHONE_CALLS`, `PROCESS_OUTGOING_CALLS`.

## Project structure

```
app/src/main/java/com/smartdialer/app/
  data/       Room entities + DAOs (CallRecordEntity, ContactSettingsEntity)
  receiver/   PhoneStateReceiver (call state machine), BootReceiver
  service/    CallRecordingService, MissedCallMonitorService
  ui/         MainActivity + 3 fragments (Dialer, ContactPriority, Analytics) + adapters/viewmodels
  util/       SilentModeManager
```

## Known gaps to fill in before production

- Group call screen is a dial-queue helper, not real simultaneous conferencing (see above).
- Ending a call from `CallInProgressActivity` requires this app to hold the default-dialer role (or `MODIFY_PHONE_STATE`, which third-party apps can't normally get) — without it, `TelecomManager.endCall()` throws and the button just closes the overlay. The system's own in-call UI/notification is always available underneath as a fallback.
- TTS caller announcer uses a fixed 4-second delay to restore ring volume rather than an utterance-completion callback — fine for short names, imprecise for very long ones.
- No unit/instrumentation tests included.
- App icon is a placeholder vector, not real artwork.
