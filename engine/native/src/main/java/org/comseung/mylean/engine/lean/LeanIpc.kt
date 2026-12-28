package org.comseung.mylean.engine.lean

import android.os.IBinder

/**
 * UI 프로세스와 `:lean` 프로세스 사이의 Binder 약속. 호출은 셋뿐이고 오가는 것은 문자열이다.
 * 새 요청은 JSON 에만 더해지므로 이 약속은 바뀌지 않는다.
 *
 * 모든 응답은 `상태(Int)`, `세대(Int)`, `글(String)` 순서다.
 */
internal object LeanIpc {
    const val DESCRIPTOR = "org.comseung.mylean.engine.lean.LeanService"

    /** 아무 상태도 없는 서버를 마련한다. 응답의 글은 서버의 `ready` 줄. */
    const val OPEN = IBinder.FIRST_CALL_TRANSACTION

    /** 보내는 것: 세대, 기다릴 시간(ms), 요청 줄. 응답의 글은 응답 줄. */
    const val EXCHANGE = IBinder.FIRST_CALL_TRANSACTION + 1

    /** 응답의 글은 진단 정보 JSON([LeanDiagnostics]). */
    const val INFO = IBinder.FIRST_CALL_TRANSACTION + 2

    const val OK = 0

    /** 서버가 시간 안에 답하지 않아 죽였다. */
    const val TIMEOUT = 1

    /** 서버가 죽었거나, 그 사이에 새 서버로 바뀌었다(세대가 다름). */
    const val LOST = 2

    /** 서버를 띄우지 못했다. */
    const val FAILED = 3
}
