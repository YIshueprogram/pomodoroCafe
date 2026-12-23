package com.pomodoro.cafe.data

/**
 * 内置卡池：对应现实中已登场的热门动漫 / 二次元游戏角色。
 * 稀有度按角色人气分配（人气越高稀有度越高）：SSR / SR / R / N。
 * 卡图默认使用按稀有度区分的占位卡面，可在「卡牌仓库」点任意已获得的卡，
 * 从相册选择该角色的截图替换，替换后的图片保存在应用私有目录，离线可用。
 *
 * 注意：cardId 1~24 与旧版保持一致，新增角色从 25 起顺延，保证已有抽卡进度与自定义卡图不丢失。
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
    fun placeholderImage(@Suppress("UNUSED_PARAMETER") cardId: Int, rarity: Int): String {
        return "cards/placeholder_${Rarity.label(rarity).lowercase()}.png"
    }

    /** 判断是否为未导入自定义卡图的默认路径 */
    fun isDefaultImage(path: String): Boolean = path.startsWith("cards/")

    private data class Def(val id: Int, val name: String, val rarity: Int, val series: String)

    /** 全角色定义：按 IP 分组，稀有度按人气由高到低 */
    private val DEFS: List<Def> = listOf(
        // ===== 热门日漫 / 二游混合（1~24，与旧版一致）=====
        Def(1, "五条悟", Rarity.SSR, "咒术回战"),
        Def(2, "雷电将军", Rarity.SSR, "原神"),
        Def(3, "灶门炭治郎", Rarity.SR, "鬼灭之刃"),
        Def(4, "胡桃", Rarity.SR, "原神"),
        Def(5, "艾伦·耶格尔", Rarity.SR, "进击的巨人"),
        Def(6, "流萤", Rarity.SR, "崩坏：星穹铁道"),
        Def(7, "灶门祢豆子", Rarity.R, "鬼灭之刃"),
        Def(8, "我妻善逸", Rarity.R, "鬼灭之刃"),
        Def(9, "虎杖悠仁", Rarity.R, "咒术回战"),
        Def(10, "伏黑惠", Rarity.R, "咒术回战"),
        Def(11, "甘雨", Rarity.R, "原神"),
        Def(12, "钟离", Rarity.R, "原神"),
        Def(13, "三月七", Rarity.R, "崩坏：星穹铁道"),
        Def(14, "丹恒", Rarity.R, "崩坏：星穹铁道"),
        Def(15, "嘴平伊之助", Rarity.N, "鬼灭之刃"),
        Def(16, "栗花落香奈乎", Rarity.N, "鬼灭之刃"),
        Def(17, "钉崎野蔷薇", Rarity.N, "咒术回战"),
        Def(18, "禅院真希", Rarity.N, "咒术回战"),
        Def(19, "派蒙", Rarity.N, "原神"),
        Def(20, "香菱", Rarity.N, "原神"),
        Def(21, "行秋", Rarity.N, "原神"),
        Def(22, "姬子", Rarity.N, "崩坏：星穹铁道"),
        Def(23, "瓦尔特·杨", Rarity.N, "崩坏：星穹铁道"),
        Def(24, "黑塔", Rarity.N, "崩坏：星穹铁道"),

        // ===== 女神异闻录 3 Reload（25~39）=====
        Def(25, "结城理", Rarity.SSR, "P3R"),
        Def(26, "埃癸斯", Rarity.SSR, "P3R"),
        Def(27, "岳羽由加莉", Rarity.SR, "P3R"),
        Def(28, "桐条美鹤", Rarity.SR, "P3R"),
        Def(29, "荒垣真次郎", Rarity.SR, "P3R"),
        Def(30, "伊织顺平", Rarity.R, "P3R"),
        Def(31, "真田明彦", Rarity.R, "P3R"),
        Def(32, "山岸风花", Rarity.R, "P3R"),
        Def(33, "天田乾", Rarity.R, "P3R"),
        Def(34, "虎狼丸", Rarity.R, "P3R"),
        Def(35, "伊莉莎白", Rarity.R, "P3R"),
        Def(36, "汐见琴音", Rarity.R, "P3R"),
        Def(37, "望月绫时", Rarity.N, "P3R"),
        Def(38, "法洛斯", Rarity.N, "P3R"),
        Def(39, "神贵隆哉", Rarity.N, "P3R"),

        // ===== 女神异闻录 4 Revival（40~53）=====
        Def(40, "鸣上悠", Rarity.SSR, "P4R"),
        Def(41, "里中千枝", Rarity.SR, "P4R"),
        Def(42, "天城雪子", Rarity.SR, "P4R"),
        Def(43, "久慈川理世", Rarity.SR, "P4R"),
        Def(44, "白钟直斗", Rarity.SR, "P4R"),
        Def(45, "玛丽", Rarity.SR, "P4R"),
        Def(46, "花村阳介", Rarity.R, "P4R"),
        Def(47, "巽完二", Rarity.R, "P4R"),
        Def(48, "小熊", Rarity.R, "P4R"),
        Def(49, "足立透", Rarity.R, "P4R"),
        Def(50, "玛格丽特", Rarity.R, "P4R"),
        Def(51, "堂岛菜菜子", Rarity.N, "P4R"),
        Def(52, "堂岛辽太郎", Rarity.N, "P4R"),
        Def(53, "小西早纪", Rarity.N, "P4R"),

        // ===== 女神异闻录 5 Royal（54~77）=====
        Def(54, "雨宫莲", Rarity.SSR, "P5R"),
        Def(55, "芳泽霞", Rarity.SSR, "P5R"),
        Def(56, "高卷杏", Rarity.SR, "P5R"),
        Def(57, "新岛真", Rarity.SR, "P5R"),
        Def(58, "佐仓双叶", Rarity.SR, "P5R"),
        Def(59, "明智吾郎", Rarity.SR, "P5R"),
        Def(60, "新岛冴", Rarity.SR, "P5R"),
        Def(61, "丸喜拓人", Rarity.SR, "P5R"),
        Def(62, "坂本龙司", Rarity.R, "P5R"),
        Def(63, "摩尔加纳", Rarity.R, "P5R"),
        Def(64, "喜多川祐介", Rarity.R, "P5R"),
        Def(65, "奥村春", Rarity.R, "P5R"),
        Def(66, "佐仓惣治郎", Rarity.N, "P5R"),
        Def(67, "武见妙", Rarity.N, "P5R"),
        Def(68, "东乡一二三", Rarity.N, "P5R"),
        Def(69, "川上贞代", Rarity.N, "P5R"),
        Def(70, "御船千早", Rarity.N, "P5R"),
        Def(71, "三岛由辉", Rarity.N, "P5R"),
        Def(72, "大宅一子", Rarity.N, "P5R"),
        Def(73, "吉田寅之助", Rarity.N, "P5R"),
        Def(74, "岩井宗久", Rarity.N, "P5R"),
        Def(75, "织田信也", Rarity.N, "P5R"),
        Def(76, "拉雯妲", Rarity.N, "P5R"),
        Def(77, "卡萝莉娜&芮丝汀娜", Rarity.N, "P5R"),

        // ===== BanG Dream! 邦多利企划（78~122，九大乐队全员）=====
        // SSR
        Def(78, "高松灯", Rarity.SSR, "邦多利·MyGO!!!!!"),
        Def(79, "丰川祥子", Rarity.SSR, "邦多利·Ave Mujica"),
        Def(80, "凑友希那", Rarity.SSR, "邦多利·Roselia"),
        Def(81, "户山香澄", Rarity.SSR, "邦多利·Poppin'Party"),
        // SR
        Def(82, "千早爱音", Rarity.SR, "邦多利·MyGO!!!!!"),
        Def(83, "要乐奈", Rarity.SR, "邦多利·MyGO!!!!!"),
        Def(84, "长崎爽世", Rarity.SR, "邦多利·MyGO!!!!!"),
        Def(85, "椎名立希", Rarity.SR, "邦多利·MyGO!!!!!"),
        Def(86, "若叶睦", Rarity.SR, "邦多利·Ave Mujica"),
        Def(87, "三角初华", Rarity.SR, "邦多利·Ave Mujica"),
        Def(88, "八幡海铃", Rarity.SR, "邦多利·Ave Mujica"),
        Def(89, "祐天寺若麦", Rarity.SR, "邦多利·Ave Mujica"),
        Def(90, "冰川纱夜", Rarity.SR, "邦多利·Roselia"),
        Def(91, "今井莉莎", Rarity.SR, "邦多利·Roselia"),
        Def(92, "美竹兰", Rarity.SR, "邦多利·Afterglow"),
        Def(93, "和奏蕾", Rarity.SR, "邦多利·RAISE A SUILEN"),
        // R
        Def(94, "花园多惠", Rarity.R, "邦多利·Poppin'Party"),
        Def(95, "牛込里美", Rarity.R, "邦多利·Poppin'Party"),
        Def(96, "山吹沙绫", Rarity.R, "邦多利·Poppin'Party"),
        Def(97, "市谷有咲", Rarity.R, "邦多利·Poppin'Party"),
        Def(98, "青叶摩卡", Rarity.R, "邦多利·Afterglow"),
        Def(99, "上原绯玛丽", Rarity.R, "邦多利·Afterglow"),
        Def(100, "宇田川巴", Rarity.R, "邦多利·Afterglow"),
        Def(101, "羽泽鸫", Rarity.R, "邦多利·Afterglow"),
        Def(102, "丸山彩", Rarity.R, "邦多利·Pastel*Palettes"),
        Def(103, "冰川日菜", Rarity.R, "邦多利·Pastel*Palettes"),
        Def(104, "白鹭千圣", Rarity.R, "邦多利·Pastel*Palettes"),
        Def(105, "宇田川亚子", Rarity.R, "邦多利·Roselia"),
        Def(106, "白金燐子", Rarity.R, "邦多利·Roselia"),
        Def(107, "弦卷心", Rarity.R, "邦多利·Hello, Happy World!"),
        // N
        Def(108, "濑田薰", Rarity.N, "邦多利·Hello, Happy World!"),
        Def(109, "北泽育美", Rarity.N, "邦多利·Hello, Happy World!"),
        Def(110, "松原花音", Rarity.N, "邦多利·Hello, Happy World!"),
        Def(111, "米歇尔", Rarity.N, "邦多利·Hello, Happy World!"),
        Def(112, "大和麻弥", Rarity.N, "邦多利·Pastel*Palettes"),
        Def(113, "若宫伊芙", Rarity.N, "邦多利·Pastel*Palettes"),
        Def(114, "朝日六花", Rarity.N, "邦多利·RAISE A SUILEN"),
        Def(115, "佐藤增姬", Rarity.N, "邦多利·RAISE A SUILEN"),
        Def(116, "鳰原令王那", Rarity.N, "邦多利·RAISE A SUILEN"),
        Def(117, "珠手知由", Rarity.N, "邦多利·RAISE A SUILEN"),
        Def(118, "仓田真白", Rarity.N, "邦多利·Morfonica"),
        Def(119, "桐谷透子", Rarity.N, "邦多利·Morfonica"),
        Def(120, "广町七深", Rarity.N, "邦多利·Morfonica"),
        Def(121, "二叶筑紫", Rarity.N, "邦多利·Morfonica"),
        Def(122, "八潮瑠唯", Rarity.N, "邦多利·Morfonica"),

        // ===== Fate 系列（123~146）=====
        // SSR
        Def(123, "阿尔托莉雅·潘德拉贡", Rarity.SSR, "Fate"),
        Def(124, "卫宫（Archer）", Rarity.SSR, "Fate"),
        Def(125, "远坂凛", Rarity.SSR, "Fate"),
        Def(126, "吉尔伽美什", Rarity.SSR, "Fate"),
        // SR
        Def(127, "伊莉雅斯菲尔", Rarity.SR, "Fate"),
        Def(128, "库丘林", Rarity.SR, "Fate"),
        Def(129, "卫宫切嗣", Rarity.SR, "Fate"),
        Def(130, "亚历山大大帝", Rarity.SR, "Fate"),
        Def(131, "间桐樱", Rarity.SR, "Fate"),
        Def(132, "言峰绮礼", Rarity.SR, "Fate"),
        Def(133, "卫宫士郎", Rarity.SR, "Fate"),
        Def(134, "阿尔托莉雅·Alter", Rarity.SR, "Fate"),
        Def(135, "尼禄·克劳狄乌斯", Rarity.SR, "Fate"),
        Def(136, "贞德", Rarity.SR, "Fate"),
        // R
        Def(137, "美杜莎", Rarity.R, "Fate"),
        Def(138, "赫拉克勒斯", Rarity.R, "Fate"),
        Def(139, "美狄亚", Rarity.R, "Fate"),
        Def(140, "佐佐木小次郎", Rarity.R, "Fate"),
        Def(141, "韦伯·维尔维特", Rarity.R, "Fate"),
        Def(142, "爱丽丝菲尔", Rarity.R, "Fate"),
        Def(143, "间桐雁夜", Rarity.R, "Fate"),
        // N
        Def(144, "莫德雷德", Rarity.N, "Fate"),
        Def(145, "贞德·Alter", Rarity.N, "Fate"),
        Def(146, "安哥拉曼纽", Rarity.N, "Fate"),
    )

    /** 角色所属作品 / 企划（供卡面展示） */
    private val SERIES: Map<Int, String> = DEFS.associate { it.id to it.series }

    fun seriesOf(cardId: Int): String = SERIES[cardId] ?: ""

    /** 内置卡池（146 张真实角色） */
    val CARD_POOL: List<CardEntity> = DEFS.map {
        CardEntity(it.id, it.name, it.rarity, placeholderImage(it.id, it.rarity))
    }
}
