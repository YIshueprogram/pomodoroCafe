package com.pomodoro.cafe.data

/**
 * 内置卡池：对应现实中已登场的热门动漫 / 二次元游戏角色。
 * 卡图默认使用按稀有度区分的占位卡面，可在「卡牌仓库」点任意已获得的卡，
 * 从相册选择该角色的截图替换，替换后的图片保存在应用私有目录，离线可用。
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

    /** 默认占位卡面路径（assets 相对路径）；以 "cards/" 开头表示尚未导入自定义卡图 */
    fun placeholderImage(cardId: Int, rarity: Int): String {
        return "cards/placeholder_${Rarity.label(rarity).lowercase()}.png"
    }

    /** 判断是否为未导入自定义卡图的默认路径 */
    fun isDefaultImage(path: String): Boolean = path.startsWith("cards/")

    /** 角色所属作品（供卡面展示） */
    private val SERIES: Map<Int, String> = mapOf(
        1 to "咒术回战", 2 to "原神",
        3 to "鬼灭之刃", 4 to "原神", 5 to "进击的巨人", 6 to "崩坏：星穹铁道",
        7 to "鬼灭之刃", 8 to "鬼灭之刃", 9 to "咒术回战", 10 to "咒术回战",
        11 to "原神", 12 to "原神", 13 to "崩坏：星穹铁道", 14 to "崩坏：星穹铁道",
        15 to "鬼灭之刃", 16 to "鬼灭之刃", 17 to "咒术回战", 18 to "咒术回战",
        19 to "原神", 20 to "原神", 21 to "原神",
        22 to "崩坏：星穹铁道", 23 to "崩坏：星穹铁道", 24 to "崩坏：星穹铁道",
    )

    fun seriesOf(cardId: Int): String = SERIES[cardId] ?: ""

    /** 内置卡池（24 张真实角色，SSR×2 / SR×4 / R×8 / N×10） */
    val CARD_POOL: List<CardEntity> = listOf(
        // SSR x2
        CardEntity(1, "五条悟", Rarity.SSR, placeholderImage(1, Rarity.SSR)),
        CardEntity(2, "雷电将军", Rarity.SSR, placeholderImage(2, Rarity.SSR)),
        // SR x4
        CardEntity(3, "灶门炭治郎", Rarity.SR, placeholderImage(3, Rarity.SR)),
        CardEntity(4, "胡桃", Rarity.SR, placeholderImage(4, Rarity.SR)),
        CardEntity(5, "艾伦·耶格尔", Rarity.SR, placeholderImage(5, Rarity.SR)),
        CardEntity(6, "流萤", Rarity.SR, placeholderImage(6, Rarity.SR)),
        // R x8
        CardEntity(7, "灶门祢豆子", Rarity.R, placeholderImage(7, Rarity.R)),
        CardEntity(8, "我妻善逸", Rarity.R, placeholderImage(8, Rarity.R)),
        CardEntity(9, "虎杖悠仁", Rarity.R, placeholderImage(9, Rarity.R)),
        CardEntity(10, "伏黑惠", Rarity.R, placeholderImage(10, Rarity.R)),
        CardEntity(11, "甘雨", Rarity.R, placeholderImage(11, Rarity.R)),
        CardEntity(12, "钟离", Rarity.R, placeholderImage(12, Rarity.R)),
        CardEntity(13, "三月七", Rarity.R, placeholderImage(13, Rarity.R)),
        CardEntity(14, "丹恒", Rarity.R, placeholderImage(14, Rarity.R)),
        // N x10
        CardEntity(15, "嘴平伊之助", Rarity.N, placeholderImage(15, Rarity.N)),
        CardEntity(16, "栗花落香奈乎", Rarity.N, placeholderImage(16, Rarity.N)),
        CardEntity(17, "钉崎野蔷薇", Rarity.N, placeholderImage(17, Rarity.N)),
        CardEntity(18, "禅院真希", Rarity.N, placeholderImage(18, Rarity.N)),
        CardEntity(19, "派蒙", Rarity.N, placeholderImage(19, Rarity.N)),
        CardEntity(20, "香菱", Rarity.N, placeholderImage(20, Rarity.N)),
        CardEntity(21, "行秋", Rarity.N, placeholderImage(21, Rarity.N)),
        CardEntity(22, "姬子", Rarity.N, placeholderImage(22, Rarity.N)),
        CardEntity(23, "瓦尔特·杨", Rarity.N, placeholderImage(23, Rarity.N)),
        CardEntity(24, "黑塔", Rarity.N, placeholderImage(24, Rarity.N)),
    )
}
