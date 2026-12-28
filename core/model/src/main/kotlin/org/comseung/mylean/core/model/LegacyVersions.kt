package org.comseung.mylean.core.model

/**
 * 스테이지별 버전([stageVersion])을 쓰기 전에 남은 클리어 기록은 전체 [Worlds.contentVersion] 을 적어 두었다.
 * 그 값은 월드를 하나 더하기만 해도 바뀌어서, 그대로 두면 멀쩡한 옛 증명이 "다시 확인하지 못했다"로 보인다.
 *
 * 그래서 그때의 전체 버전마다, 그 콘텐츠에 들어 있던 스테이지들의 스테이지별 버전을 여기 적어 둔다.
 * 옛 기록은 "그때 그 스테이지의 버전"으로 읽고, 지금 값과 같을 때만 최신으로 본다.
 * 그 뒤에 정리나 손패가 바뀐 스테이지는 값이 달라지므로 제대로 낡은 것으로 나온다.
 *
 * 전체 버전을 기록에 적던 콘텐츠는 아래 하나뿐이다(지금은 언제나 스테이지별 버전을 적는다). 줄을 더할 일은 없다.
 */
internal object LegacyVersions {

    private val tables: Map<String, Map<StageId, String>> = mapOf(
        // 입문·씨앗·덧셈 20판 (곱셈 월드를 더하기 전)
        "ee9df491cc7018bb" to mapOf(
            "intro.1" to "7d143bf141648b6d",
            "intro.2" to "a3935adaa9e3b0d0",
            "intro.3" to "341b77c5f45d4382",
            "intro.4" to "825de4ae028aaceb",
            "intro.5" to "66e5edc974b8d1fd",
            "seed.1" to "7e2a2ec84028a194",
            "seed.2" to "829d1f602774b6ab",
            "seed.3" to "f069137d6f3a5e8e",
            "seed.4" to "33183743164ab36a",
            "seed.5" to "956cd01893e727c0",
            "add.1" to "c3e632e4dcc5205e",
            "add.2" to "7c5e9ec607d89e17",
            "add.3" to "68f4193fb5683752",
            "add.4" to "24c9693f4d81d304",
            "add.5" to "6ec54f641859c171",
            "add.6" to "eef54eafaaf3dce1",
            "add.7" to "514a6e3794e04631",
            "add.8" to "ca66173899d924f6",
            "add.9" to "a89d917d122a16db",
            "add.c1" to "76b36972ff49dea4",
        ),
    )

    /** 전체 버전 [contentVersion] 으로 적힌 기록이 [stage] 를 검사했을 때의 스테이지별 버전. 모르는 값이면 null. */
    fun stageVersion(contentVersion: String, stage: StageId): String? = tables[contentVersion]?.get(stage)
}
