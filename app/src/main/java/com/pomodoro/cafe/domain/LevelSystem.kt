package com.pomodoro.cafe.domain

/**
 * 等级系统：专注时长累积经验，升级获得卡包。
 */
object LevelSystem {

    /** 每 1 分钟专注 = 1 经验 */
    const val EXP_PER_MINUTE = 1

    /** 升级所需经验：level 升到 level+1 需要 30 + level*10 */
    fun expToNext(level: Int): Int = 30 + (level - 1) * 10

    /**
     * 累加经验，返回升级次数（可能连升多级）。
     */
    data class LevelUpResult(
        val newLevel: Int,
        val newExp: Int,
        val levelsGained: Int
    )

    fun addExp(level: Int, exp: Int, gained: Int): LevelUpResult {
        var lv = level
        var xp = exp + gained
        var ups = 0
        while (xp >= expToNext(lv)) {
            xp -= expToNext(lv)
            lv++
            ups++
        }
        return LevelUpResult(lv, xp, ups)
    }
}
