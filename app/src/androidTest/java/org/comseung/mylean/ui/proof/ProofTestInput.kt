package org.comseung.mylean.ui.proof

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick

/**
 * 입력줄은 기본으로 접혀 있다. 글자 칸이 없으면 "택틱" 줄의 ⌨ 버튼을 눌러 편다.
 * 이미 펴져 있으면 아무것도 하지 않는다(다시 누르면 접히므로).
 */
fun ComposeContentTestRule.openInput() {
    if (onAllNodesWithTag(ProofTags.INPUT).fetchSemanticsNodes().isEmpty()) {
        onNodeWithTag(ProofTags.TYPE_TOGGLE).performClick()
        waitForIdle()
    }
}
