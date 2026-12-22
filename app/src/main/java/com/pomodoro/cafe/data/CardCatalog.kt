package com.pomodoro.cafe.data

/**
 * 内置卡池定义。
 * 占位图先使用 assets/cards/ 下的占位图（按稀有度区分颜色），
 * 后续你只需把二次元卡图截图，替换到对应 assets/cards/ 路径即可。
 */
object CardCatalog {

    /** 稀有度 */
    object Rarity {
        const val N = 1
        const val R = 2
        const val SR = 3
        const val SSR = 4

        fun label(r: Int) = when (r) {
            N -> "N"
            R -> "R"
            SR -> "SR"
            SSR -> "SSR"
            else -> "N"
        }

        fun color(r: Int) = when (r) {
            N -> 0xFF9E9E9E
            R -> 0xFF7FA98B
            SR -> 0xFF7C9BE8
            SSR -> 0xFFE8B84B
            else -> 0xFF9E9E9E
        }

        fun weight(r: Int) = when (r) {
            N -> 60
            R -> 28
            SR -> 10
            SSR -> 2
            else -> 60
        }
    }

    /** 占位图路径（assets 相对路径），替换成你的二次元截图即可 */
    fun placeholderImage(cardId: Int, rarity: Int): String {
        return "cards/placeholder_${Rarity.label(rarity).lowercase()}.png"
    }

    /** 内置卡池（示例 24 张），占位名称，可自行修改 */
    val CARD_POOL: List<CardEntity> = listOf(
        // SSR x2
        CardEntity(1, "传说·晨曦女神", Rarity.SSR, "cards/placeholder_ssr.png"),
        CardEntity(2, "传说·星穹魔女", Rarity.SSR, "cards/placeholder_ssr.png"),
        // SR x4
        CardEntity(3, "剑姬·风花", Rarity.SR, "cards/placeholder_sr.png"),
        CardEntity(4, "魔导·霜语", Rarity.SR, "cards/placeholder_sr.png"),
        CardEntity(5, "歌姬·月华", Rarity.SR, "cards/placeholder_sr.png"),
        CardEntity(6, "游侠·疾风", Rarity.SR, "cards/placeholder_sr.png"),
        // R x8
        CardEntity(7, "骑士·晨曦", Rarity.R, "cards/placeholder_r.png"),
        CardEntity(8, "药师·青柠", Rarity.R, "cards/placeholder_r.png"),
        CardEntity(9, "忍者·影", Rarity.R, "cards/placeholder_r.png"),
        CardEntity(10, "学者·墨", Rarity.R, "cards/placeholder_r.png"),
        CardEntity(11, "猎手·鹰眼", Rarity.R, "cards/placeholder_r.png"),
        CardEntity(12, "占卜师·星", Rarity.R, "cards/placeholder_r.png"),
        CardEntity(13, "铁匠·锤", Rarity.R, "cards/placeholder_r.png"),
        CardEntity(14, "舞者·羽", Rarity.R, "cards/placeholder_r.png"),
        // N x10
        CardEntity(15, "学徒·小豆", Rarity.N, "cards/placeholder_n.png"),
        CardEntity(16, "厨师·小勺", Rarity.N, "cards/placeholder_n.png"),
        CardEntity(17, "园丁·小芽", Rarity.N, "cards/placeholder_n.png"),
        CardEntity(18, "邮差·小鸽", Rarity.N, "cards/placeholder_n.png"),
        CardEntity(19, "渔夫·小舟", Rarity.N, "cards/placeholder_n.png"),
        CardEntity(20, "牧童·小笛", Rarity.N, "cards/placeholder_n.png"),
        CardEntity(21, "商人·小秤", Rarity.N, "cards/placeholder_n.png"),
        CardEntity(22, "画师·小笔", Rarity.N, "cards/placeholder_n.png"),
        CardEntity(23, "乐师·小琴", Rarity.N, "cards/placeholder_n.png"),
        CardEntity(24, "旅人·小伞", Rarity.N, "cards/placeholder_n.png"),
    )
}
