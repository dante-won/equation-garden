# Equation Garden (등식 정원)

A puzzle game where you put real math proofs together with cards. Every move is checked by
[Lean 4](https://lean-lang.org), a proof checker that runs on the phone itself. No network, no account.

- Android: [Google Play](https://play.google.com/store/apps/details?id=org.comseung.mylean)
- iOS: the same screens and the same Lean server, built from this repository (`iosApp/`)

수학 증명을 카드로 맞추는 퍼즐 게임입니다. 모든 수는 폰 안에서 도는 Lean 4 가 판정합니다.
의견과 기여를 환영합니다. 기여 방법은 [CONTRIBUTING.md](CONTRIBUTING.md) 에 있습니다.

## How it works

- `lean-exp2/garden/` is a Lean package: the worlds and levels (`Garden/World/*.lean`), the game's own
  tactics, and a small server that keeps the proof state and answers JSON requests. Lean is pinned to 4.33.0.
  Mathlib is not used.
- The app (Kotlin, Compose Multiplatform) draws what the server says. It never decides whether a move is right.
  `shared/` holds the screens for both platforms, `core/` the model, game rules and storage,
  `engine/` the layer that talks to the Lean server.
- `protocol/` describes the JSON between Kotlin and Lean, with recorded sessions that both sides are tested against.

[CLAUDE.md](CLAUDE.md) has the full map of the repository and the usual build order. Most documents are in Korean.

| Topic | Document |
| --- | --- |
| Adding or changing levels and worlds, text rules, translations | [docs/CONTENT.md](docs/CONTENT.md) |
| Building on Windows (WSL) and checking on the Android emulator | [docs/WINDOWS-VERIFY.md](docs/WINDOWS-VERIFY.md) |
| Building the Lean runtime for Android / iOS | [native/BUILD.md](native/BUILD.md), [native/ios/README.md](native/ios/README.md) |
| iOS app and shared screens | [iosApp/README.md](iosApp/README.md) |
| Lean package commands | [lean-exp2/garden/README.md](lean-exp2/garden/README.md) |
| Roadmap | [docs/ROADMAP.md](docs/ROADMAP.md) |

## Quick start (levels only)

You can work on levels with nothing but Lean installed ([elan](https://github.com/leanprover/elan)):

```sh
cd lean-exp2/garden
lake build
lake exe garden-repl                    # talk to the game server in JSON lines
lake exe export-content --out export    # checks every level and rewrites export/worlds.json
```

Building the app also needs the Lean runtime built for the phone (`libgarden.so`, `gardendata.zip`).
These are not in the repository; `tools/windows/android.sh` builds them.

## Contributing

Bug reports, level ideas, translation fixes and pull requests are all welcome.
See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

The code, the levels, the scripts and the documents are under the [Apache License 2.0](LICENSE).

The name "Equation Garden" / "등식 정원", the app icon, the background music and the store materials
are **not** covered by that license. If you publish your own version, use a different name, icon and
application id, and leave out the music. The details and the third-party software list are in [NOTICE](NOTICE).

Much of the code and the drawings in this project were made with Claude, and the background music with Mureka (AI-generated).
