package com.pomodoro.cafe.domain

import com.pomodoro.cafe.data.CardCatalog
import com.pomodoro.cafe.data.CardEntity
import kotlin.random.Random

/**
 * 抽卡逻辑：从尚未获得的卡池中，按稀有度权重随机抽取一张（不重复）。
 * 权重：N 60 / R 28 / SR 10 / SSR 2 / UR 1（UR 为用户自制传说卡，最稀有）。
 * 只在「当前未获得卡池实际存在的稀有度」中按权重抽取，避免空稀有度档影响概率。
 */
object GachaEngine {

    /** 抽一张未获得的卡；若已集齐返回 null */
    suspend fun draw(unobtained: List<CardEntity>): CardEntity? {
        if (unobtained.isEmpty()) return null
        val pool = unobtained.map { it.rarity }.distinct()
            .map { it to CardCatalog.Rarity.weight(it) }
        val total = pool.sumOf { it.second }
        var r = Random.nextInt(total)
        var target = pool.last().first
        for ((rarity, w) in pool) {
            if (r < w) {
                target = rarity
                break
            }
            r -= w
        }
        return unobtained.filter { it.rarity == target }.random()
    }
}
