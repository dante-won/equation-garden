package org.comseung.mylean.engine.process

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SchedGroupsTest {

    private val topApp = "5:schedtune:/top-app\n4:memory:/\n3:cpuset:/top-app\n2:cpu:/\n0::/uid_10234/pid_4242\n"
    private val foreground = "3:cpuset:/foreground\n2:cpu:/foreground\n0::/uid_10234/pid_4242\n"
    private val background = "4:memory:/\n3:cpuset:/background\n2:cpu:/background\n0::/uid_10234/pid_4243\n"

    @Test
    fun backgroundAndRestrictedAreSlow() {
        assertTrue(SchedGroups.isSlow(background))
        assertTrue(SchedGroups.isSlow("3:cpuset:/system-background\n"))
        assertTrue(SchedGroups.isSlow("3:cpuset:/restricted\n"))
        assertTrue(SchedGroups.isSlow("2:cpu,cpuacct:/background\n"))
        assertFalse(SchedGroups.isSlow(topApp))
        assertFalse(SchedGroups.isSlow(foreground))
        assertFalse(SchedGroups.isSlow(""))
    }

    @Test
    fun onlyCpuControllersCount() {
        // 메모리나 freezer 줄의 이름은 속도와 상관없다.
        assertFalse(SchedGroups.isSlow("4:memory:/background\n0::/background/uid_1/pid_2\n3:cpuset:/top-app\n"))
    }

    @Test
    fun childIsHeldBackOnlyWhenParentIsNot() {
        assertTrue(SchedGroups.childHeldBack(topApp, background))
        assertTrue(SchedGroups.childHeldBack(foreground, background))
        // 앱이 뒤에 있으면 둘 다 느린 묶음이다. 다시 띄워도 같으므로 그대로 둔다.
        assertFalse(SchedGroups.childHeldBack(background, background))
        assertFalse(SchedGroups.childHeldBack(background, topApp))
        assertFalse(SchedGroups.childHeldBack(topApp, foreground))
        assertFalse(SchedGroups.childHeldBack(null, background))
        assertFalse(SchedGroups.childHeldBack(topApp, null))
    }
}
