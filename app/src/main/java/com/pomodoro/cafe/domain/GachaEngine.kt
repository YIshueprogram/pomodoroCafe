package com.pomodoro.cafe.domain

import com.pomodoro.cafe.data.CardCatalog
import com.pomodoro.cafe.data.CardEntity
import kotlin.random.Random

/**
 * 抽卡逻辑：从尚未获得的卡池中，按稀有度权重随机抽取一张（不重复）。
 */
object GachaEngine {

    /** 按权重抽取一个稀有度 */
    private fun rollRarity(): Int {
        val pool = listOf(
            CardCatalog.Rarity.N to CardCatalog.Rarity.weight(CardCatalog.Rarity.N),
            CardCatalog.Rarity.R to CardCatalog.Rarity.weight(CardCatalog.Rarity.R),
            CardCatalog.Rarity.SR to CardCatalog.Rarity.weight(CardCatalog.Rarity.SR),
            CardCatalog.Rarity.SSR to CardCatalog.Rarity.weight(CardCatalog.Rarity.SSR),
        )
        val total = pool.sumOf { it.second }
        var r = Random.nextInt(total)
        for ((rarity, w) in pool) {
            if (r < w) return rarity
            r -= w
        }
        return CardCatalog.Rarity.N
    }

    /**
     * 抽一张未获得的卡。
     * 优先在目标稀有度中找未获得卡；若无则从所有未获得卡中随机一张。
     * @return 抽到的卡；若已集齐返回 null
     */
    suspend fun draw(
        unobtained: List<CardEntity>
    ): CardEntity? {
        if (unobtained.isEmpty()) return null

        // 尝试按稀有度权重命中
        repeat(5) {
            val targetRarity = rollRarity()
            val candidates = unobtained.filter { it.rarity == targetRarity }
            if (candidates.isNotEmpty()) {
                return candidates.random()
            }
        }
        // 兜底：从所有未获得卡中随机
        return unobtained.random()
    }
}
