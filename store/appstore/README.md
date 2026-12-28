# App Store 등록 문구

App Store Connect 의 "앱 정보"와 버전 페이지에 넣는 글이다. 폴더 이름은 App Store 의 언어 코드다.
`store/listing`(Play 용)에서 옮겨 만들었다(2026-12-23). 같은 날 App Store Connect 에 초안으로 넣었다.

| 파일 | App Store Connect 항목 | 길이 제한 |
| --- | --- | --- |
| `name.txt` | 이름 | 30자 |
| `subtitle.txt` | 부제 | 30자 |
| `promotional_text.txt` | 프로모션 텍스트 | 170자 |
| `description.txt` | 설명 | 4000자 |
| `keywords.txt` | 키워드(쉼표로 구분, 이름과 부제에 있는 말은 넣지 않는다) | 100자 |

- 이름은 Play 의 `title.txt` 그대로다.
- 설명은 Play 의 `full_description.txt` 에서 숫자를 지금 것으로(월드 26, 판 518) 고치고, "지원 언어" 줄을 열 언어로 맞춘 것이다.
- 부제, 프로모션 텍스트, 키워드는 App Store 용으로 새로 썼다.

언어와 상관없는 항목은 이렇다.

| 항목 | 값 |
| --- | --- |
| 번들 ID | `org.comseung.mylean` |
| SKU | `equation-garden-ios` |
| 지원 URL | https://sites.google.com/view/equation-garden-help (Google Sites, 2026-12-23 에 만듦) |
| 가격과 판매 지역 | 무료, 175개 국가와 지역 전체 |
| 개인정보 처리방침 URL | https://sites.google.com/view/equation-garden-privacy-policy |
| 앱이 수집하는 데이터 | 없음(계정 없음, 기록은 기기에만 저장) |
| 연령 등급 | 4+ (설문의 모든 항목 "없음") |
| 카테고리 | 기본: 게임(퍼즐, 카드), 추가: 교육 |
| 기본 언어 | 영어(미국) |
| 저작권 | 2026 SeungJu Won |
| 버전 출시 | 수동 |

화면 캡처는 아직 없다. Play 용 그림(`store/listing/*/phone`)은 안드로이드 화면(1080x1920)이라 쓸 수 없다.
아이폰 6.9형(1320x2868 또는 1290x2796) 캡처가 언어마다 있어야 한다. 앱이 아이폰 전용(`iosApp/Info.plist` 의 `UIDeviceFamily` 가 1)이라 iPad 캡처는 필요 없다.
