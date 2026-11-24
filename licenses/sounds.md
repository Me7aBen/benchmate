# Sound effects

The feedback sounds in `shared/src/commonMain/composeResources/files/sounds/` were generated on 2026-11-24 by
Benjamín Pareja with the ElevenLabs Sound Effects API (`POST /v1/sound-generation`) on his paid ElevenLabs plan,
which allows commercial use without attribution. They were then trimmed, peak-normalized to -3 dBFS and saved as
16-bit mono 44.1 kHz PCM WAV.

| File | Prompt |
|---|---|
| `correct.wav` | Short bright positive confirmation chime, two quick rising notes on a soft wooden marimba, clean and dry, UI sound |
| `error.wav` | Short soft low bonk on a hollow wooden block, gentle and friendly, not harsh, dry UI wrong-answer sound |
| `critical.wav` | Two quick low buzzes like a muted electrical buzzer on a workbench, serious but not alarming, dry UI warning |
| `hint.wav` | Soft single bell ding with a tiny sparkle, like a light bulb idea, quiet and warm, UI hint sound |
| `step-complete.wav` | Satisfying mechanical click of a connector snapping into place, followed by a soft bright chime, workshop UI |
| `practice-complete.wav` | Short cheerful success jingle on marimba and light percussion, three ascending notes and a sparkle, no voice |
| `tick.wav` | Single tiny crisp dry click, like one ratchet tooth or a dial detent, then silence |
| `in-range.wav` | Short soft rising blip, a needle entering the correct zone on a gauge, gentle electronic UI |

ElevenLabs terms: <https://elevenlabs.io/sound-effects-terms>. If a file is missing, the app plays its own synthesized tone.
