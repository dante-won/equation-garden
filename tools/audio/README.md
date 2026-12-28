# 소리

앱의 소리는 `shared/src/androidMain/res/raw/` 에 OGG(Vorbis)로 들어 있다. 트는 쪽은 `shared/src/androidMain/.../audio/GardenAudio.android.kt` 다(iOS 는 빌드할 때 같은 파일을 .m4a 로 바꿔 쓴다).

## 배경음악

AI 음악 생성기 Mureka(유료 플랜 계정)로 만든 곡이다. 원본 WAV 는 저장소에 없고 PC 의 `Documents\MyLean-release\bgm\` 에 있다.

| 파일 | Mureka 의 곡 이름(길이) | 쓰는 곳 |
| --- | --- | --- |
| `bgm_garden.ogg` | Night Garden Fireflies (2:57) | 정원, 지도, 인벤토리, 정보 |
| `bgm_puzzle_numbers.ogg` | Quiet Numbers (3:07) | 증명 화면 |
| `bgm_puzzle_rain.ogg` | Rain on the Window (2:51) | 증명 화면 |
| `bgm_puzzle_clockwork.ogg` | Clockwork Garden (3:08) | 증명 화면 |
| `bgm_puzzle_study.ogg` | Study Window (3:30) | 증명 화면 |
| `bgm_puzzle_lantern.ogg` | Lantern Glow (2:53) | 증명 화면 |
| `bgm_puzzle_invention.ogg` | Two-Part Invention (2:46) | 증명 화면 |
| `bgm_puzzle_paper.ogg` | Paper Lanterns (2:52) | 증명 화면 |
| `bgm_puzzle_phase.ogg` | Phase Patterns (2:39) | 증명 화면 |
| `bgm_puzzle_morning.ogg` | Morning Proof (2:56) | 증명 화면 |
| `bgm_puzzle_greenhouse.ogg` | Greenhouse Glass (3:01) | 증명 화면 |
| `bgm_puzzle_compass.ogg` | Slow Compass (3:32) | 증명 화면 |
| `bgm_puzzle_chalk.ogg` | Chalk Dust (2:52) | 증명 화면 |
| `bgm_puzzle_axioms.ogg` | Evening Axioms (3:06) | 증명 화면 |
| `bgm_boss_theorem.ogg` | Final Theorem (3:48, 느리게 해서 4:07) | 보스 판 |
| `bgm_boss_lemma.ogg` | Last Lemma (3:26, 느리게 해서 3:41) | 보스 판 |

원본에서 끝의 무음을 잘라내고 소리 크기를 맞춘 뒤(-20 LUFS) 변환했다. `T` 는 끝의 무음이 시작되는 때다.

```sh
ffmpeg -i 원본.wav -t T -af "afade=t=out:st=T-0.25:d=0.25,loudnorm=I=-20:TP=-2:LRA=11" -ar 44100 -ac 2 -c:a libvorbis -q:a 2 bgm_이름.ogg
```

보스 곡 둘은 산만하다는 리뷰(2026-12)를 받고 원본에서 다시 변환했다: 8% 느리게(음높이는 그대로), 높은 소리(2.5kHz 위)를 줄이고, 다른 곡보다 조금 작게(-22 LUFS).
4kHz 위의 에너지가 증명 곡은 0.1% 아래인데 보스 곡은 1% 안팎이던 것을 증명 곡 수준(0.1%)으로 맞췄다. 길이는 3:48 이 4:07 로, 3:26 이 3:41 로 늘었다.

```sh
ffmpeg -t T -i 원본.wav -af "afade=t=out:st=T-0.25:d=0.25,rubberband=tempo=0.92,highshelf=f=2500:g=-10,lowpass=f=8000,loudnorm=I=-22:TP=-2:LRA=11" -ar 44100 -ac 2 -c:a libvorbis -q:a 2 bgm_boss_이름.ogg
```

곡을 바꾸거나 더하면 `shared/src/commonMain/.../audio/GardenTracks.kt` 의 `Track` 과 위 표를 함께 고친다. `Track` 의 `key` 는 설정("증명 화면의 곡")에 저장되는 값이라 바꾸지 않는다.
곡마다 Mureka 가 내준 소유권 인증서(PDF)는 원본과 같은 폴더의 `certificates\` 에 있다.

## 효과음

`make_sfx.py` 가 만든다(사인파를 더해 만든 소리라 외부 음원이 없다). 만드는 방법은 그 파일 머리에 있다.
