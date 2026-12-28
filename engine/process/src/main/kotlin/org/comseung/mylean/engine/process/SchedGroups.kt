package org.comseung.mylean.engine.process

/**
 * `/proc/<pid>/cgroup` 을 읽어 그 프로세스가 느린 묶음(배경)에 들어 있는지 본다.
 *
 * Android 는 앱이 뒤로 가면 그 프로세스를 `background` 묶음으로 옮긴다. 거기서는 작은 코어만 쓰고 몫도 적다.
 * 앱이 앞으로 오면 다시 옮겨 주지만, 옮기는 것은 시스템이 아는 프로세스뿐이다. 앱이 직접 띄운 자식 프로세스는
 * 띄운 순간의 묶음을 물려받고 그 뒤로는 아무도 옮겨 주지 않는다. 그래서 앱이 뒤에 있을 때 뜬 Lean 서버는
 * 앱이 앞으로 와도 느린 묶음에 남는다.
 */
object SchedGroups {

    /** CPU 를 나누는 controller. 메모리나 freezer 의 줄은 보지 않는다. */
    private val CPU_CONTROLLERS = setOf("cpuset", "cpu", "cpuacct", "schedtune")

    /** 느린 묶음의 이름: `background`, `system-background`, `restricted`. */
    private val SLOW = listOf("background", "restricted")

    /** [cgroupText] 는 `/proc/<pid>/cgroup` 의 내용. 줄마다 `번호:controller들:경로` 다. */
    fun isSlow(cgroupText: String): Boolean = cgroupText.lineSequence().any { line ->
        val parts = line.split(":", limit = 3)
        parts.size == 3 &&
            parts[1].split(",").any { it in CPU_CONTROLLERS } &&
            SLOW.any { parts[2].contains(it) }
    }

    /**
     * 자식이 부모보다 느린 묶음에 남아 있는가. 부모도 느린 묶음이면(앱이 뒤에 있다) 그대로 둔다.
     * 읽지 못한 쪽이 있으면(null) 모르는 것이므로 false.
     */
    fun childHeldBack(parentCgroup: String?, childCgroup: String?): Boolean =
        parentCgroup != null && childCgroup != null && isSlow(childCgroup) && !isSlow(parentCgroup)
}
