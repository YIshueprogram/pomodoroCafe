package com.pomodoro.cafe.data

/**
 * 内置卡池：对应现实中已登场的热门动漫 / 二次元游戏角色。
 * 稀有度按角色人气分配（人气越高稀有度越高）：SSR / SR / R / N。
 * 卡图默认使用按稀有度区分的占位卡面，可在「卡牌仓库」点任意已获得的卡，
 * 从相册选择该角色的截图替换，替换后的图片保存在应用私有目录，离线可用。
 *
 * 注意：cardId 1~146 与旧版保持一致，新增角色从 147 起顺延，保证已有抽卡进度与自定义卡图不丢失。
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

        // ===== 超时空辉夜姬!（147~158）=====
        Def(147, "辉夜", Rarity.SSR, "超时空辉夜姬!"),
        Def(148, "酒寄彩叶", Rarity.SR, "超时空辉夜姬!"),
        Def(149, "月见八千代", Rarity.SR, "超时空辉夜姬!"),
        Def(150, "帝彰", Rarity.SR, "超时空辉夜姬!"),
        Def(151, "驹泽雷", Rarity.R, "超时空辉夜姬!"),
        Def(152, "驹泽乃依", Rarity.R, "超时空辉夜姬!"),
        Def(153, "绫䌷芦花", Rarity.R, "超时空辉夜姬!"),
        Def(154, "谏山真实", Rarity.R, "超时空辉夜姬!"),
        Def(155, "不死", Rarity.R, "超时空辉夜姬!"),
        Def(156, "忠犬宅公", Rarity.N, "超时空辉夜姬!"),
        Def(157, "乙事照琴", Rarity.N, "超时空辉夜姬!"),
        Def(158, "犬狗狗", Rarity.N, "超时空辉夜姬!"),

        // ===== 孤独摇滚!（159~171）=====
        Def(159, "后藤一里", Rarity.SSR, "孤独摇滚!"),
        Def(160, "伊地知虹夏", Rarity.SR, "孤独摇滚!"),
        Def(161, "山田凉", Rarity.SR, "孤独摇滚!"),
        Def(162, "喜多郁代", Rarity.SR, "孤独摇滚!"),
        Def(163, "伊地知星歌", Rarity.R, "孤独摇滚!"),
        Def(164, "PA小姐", Rarity.R, "孤独摇滚!"),
        Def(165, "广井菊里", Rarity.R, "孤独摇滚!"),
        Def(166, "清水伊莱莎", Rarity.N, "孤独摇滚!"),
        Def(167, "岩下志麻", Rarity.N, "孤独摇滚!"),
        Def(168, "大槻悠悠子", Rarity.N, "孤独摇滚!"),
        Def(169, "后藤二里", Rarity.N, "孤独摇滚!"),
        Def(170, "后藤直树", Rarity.N, "孤独摇滚!"),
        Def(171, "后藤美智代", Rarity.N, "孤独摇滚!"),

        // ===== Re:从零开始的异世界生活（172~185）=====
        Def(172, "菜月昴", Rarity.SSR, "Re:从零开始的异世界生活"),
        Def(173, "爱蜜莉雅", Rarity.SSR, "Re:从零开始的异世界生活"),
        Def(174, "雷姆", Rarity.SSR, "Re:从零开始的异世界生活"),
        Def(175, "拉姆", Rarity.SR, "Re:从零开始的异世界生活"),
        Def(176, "碧翠丝", Rarity.SR, "Re:从零开始的异世界生活"),
        Def(177, "艾姬多娜", Rarity.SR, "Re:从零开始的异世界生活"),
        Def(178, "莱茵哈鲁特", Rarity.SR, "Re:从零开始的异世界生活"),
        Def(179, "帕克", Rarity.R, "Re:从零开始的异世界生活"),
        Def(180, "罗兹瓦尔", Rarity.R, "Re:从零开始的异世界生活"),
        Def(181, "加菲尔", Rarity.R, "Re:从零开始的异世界生活"),
        Def(182, "奥托", Rarity.R, "Re:从零开始的异世界生活"),
        Def(183, "菲鲁特", Rarity.R, "Re:从零开始的异世界生活"),
        Def(184, "库珥修", Rarity.R, "Re:从零开始的异世界生活"),
        Def(185, "由里乌斯", Rarity.R, "Re:从零开始的异世界生活"),

        // ===== 咒术回战 死灭回游补充（186~197）=====
        Def(186, "两面宿傩", Rarity.SSR, "咒术回战"),
        Def(187, "乙骨忧太", Rarity.SSR, "咒术回战"),
        Def(188, "秤金次", Rarity.SR, "咒术回战"),
        Def(189, "狗卷棘", Rarity.SR, "咒术回战"),
        Def(190, "东堂葵", Rarity.SR, "咒术回战"),
        Def(191, "夏油杰", Rarity.SR, "咒术回战"),
        Def(192, "鹿紫云一", Rarity.SR, "咒术回战"),
        Def(193, "胖达", Rarity.R, "咒术回战"),
        Def(194, "日车宽见", Rarity.R, "咒术回战"),
        Def(195, "来栖华", Rarity.R, "咒术回战"),
        Def(196, "冥冥", Rarity.R, "咒术回战"),
        Def(197, "七海建人", Rarity.R, "咒术回战"),

        // ===== 葬送的芙莉莲（198~209）=====
        Def(198, "芙莉莲", Rarity.SSR, "葬送的芙莉莲"),
        Def(199, "辛美尔", Rarity.SSR, "葬送的芙莉莲"),
        Def(200, "菲伦", Rarity.SR, "葬送的芙莉莲"),
        Def(201, "休塔尔克", Rarity.SR, "葬送的芙莉莲"),
        Def(202, "伏拉梅", Rarity.SR, "葬送的芙莉莲"),
        Def(203, "赛丽艾", Rarity.SR, "葬送的芙莉莲"),
        Def(204, "海塔", Rarity.R, "葬送的芙莉莲"),
        Def(205, "艾泽", Rarity.R, "葬送的芙莉莲"),
        Def(206, "赞因", Rarity.R, "葬送的芙莉莲"),
        Def(207, "阿乌拉", Rarity.R, "葬送的芙莉莲"),
        Def(208, "克拉夫特", Rarity.N, "葬送的芙莉莲"),
        Def(209, "莉涅尔", Rarity.N, "葬送的芙莉莲"),

        // ===== 【我推的孩子】（210~218）=====
        Def(210, "星野爱", Rarity.SSR, "我推的孩子"),
        Def(211, "星野阿库亚", Rarity.SR, "我推的孩子"),
        Def(212, "星野露比", Rarity.SR, "我推的孩子"),
        Def(213, "有马加奈", Rarity.SR, "我推的孩子"),
        Def(214, "MEM啾", Rarity.SR, "我推的孩子"),
        Def(215, "黑川茜", Rarity.SR, "我推的孩子"),
        Def(216, "姬川大辉", Rarity.R, "我推的孩子"),
        Def(217, "鹫见夕雪", Rarity.R, "我推的孩子"),
        Def(218, "齐藤京子", Rarity.N, "我推的孩子"),

        // ===== BLEACH 千年血战篇（219~230）=====
        Def(219, "黑崎一护", Rarity.SSR, "BLEACH 千年血战篇"),
        Def(220, "蓝染惣右介", Rarity.SSR, "BLEACH 千年血战篇"),
        Def(221, "友哈巴赫", Rarity.SSR, "BLEACH 千年血战篇"),
        Def(222, "朽木白哉", Rarity.SR, "BLEACH 千年血战篇"),
        Def(223, "朽木露琪亚", Rarity.SR, "BLEACH 千年血战篇"),
        Def(224, "山本元柳斋重国", Rarity.SR, "BLEACH 千年血战篇"),
        Def(225, "石田雨龙", Rarity.SR, "BLEACH 千年血战篇"),
        Def(226, "阿散井恋次", Rarity.R, "BLEACH 千年血战篇"),
        Def(227, "井上织姬", Rarity.R, "BLEACH 千年血战篇"),
        Def(228, "茶渡泰虎", Rarity.R, "BLEACH 千年血战篇"),
        Def(229, "涅茧利", Rarity.R, "BLEACH 千年血战篇"),
        Def(230, "碎蜂", Rarity.R, "BLEACH 千年血战篇"),

        // ===== JoJo 的奇妙冒险：飙马野郎（231~243）=====
        Def(231, "乔尼·乔斯达", Rarity.SSR, "JoJo 飙马野郎"),
        Def(232, "杰洛·齐贝林", Rarity.SSR, "JoJo 飙马野郎"),
        Def(233, "法尼·瓦伦泰", Rarity.SSR, "JoJo 飙马野郎"),
        Def(234, "迪亚哥·布兰度", Rarity.SR, "JoJo 飙马野郎"),
        Def(235, "露西·史提尔", Rarity.SR, "JoJo 飙马野郎"),
        Def(236, "史蒂芬·史提尔", Rarity.R, "JoJo 飙马野郎"),
        Def(237, "赫特·潘兹", Rarity.R, "JoJo 飙马野郎"),
        Def(238, "曼登·提姆", Rarity.R, "JoJo 飙马野郎"),
        Def(239, "波克洛克", Rarity.R, "JoJo 飙马野郎"),
        Def(240, "音人", Rarity.N, "JoJo 飙马野郎"),
        Def(241, "林果·罗德艾根", Rarity.N, "JoJo 飙马野郎"),
        Def(242, "威卡毕博", Rarity.N, "JoJo 飙马野郎"),
        Def(243, "布拉克摩亚", Rarity.N, "JoJo 飙马野郎"),

        // ===== 无职转生（244~251）=====
        Def(244, "鲁迪乌斯", Rarity.SSR, "无职转生"),
        Def(245, "艾莉丝", Rarity.SR, "无职转生"),
        Def(246, "希露菲", Rarity.SR, "无职转生"),
        Def(247, "洛琪希", Rarity.SR, "无职转生"),
        Def(248, "扎诺巴", Rarity.R, "无职转生"),
        Def(249, "莉莉娅", Rarity.N, "无职转生"),
        Def(250, "夏珞特", Rarity.N, "无职转生"),
        Def(251, "菲茨", Rarity.N, "无职转生"),

        // ===== 地狱乐（252~263）=====
        Def(252, "画眉丸", Rarity.SSR, "地狱乐"),
        Def(253, "山田浅卫门佐切", Rarity.SR, "地狱乐"),
        Def(254, "亚左吊兵卫", Rarity.R, "地狱乐"),
        Def(255, "山田浅卫门桐马", Rarity.R, "地狱乐"),
        Def(256, "杠", Rarity.R, "地狱乐"),
        Def(257, "民谷岩铁斋", Rarity.R, "地狱乐"),
        Def(258, "山田浅卫门付知", Rarity.N, "地狱乐"),
        Def(259, "山田浅卫门士远", Rarity.N, "地狱乐"),
        Def(260, "山田浅卫门典坐", Rarity.N, "地狱乐"),
        Def(261, "濡亥", Rarity.N, "地狱乐"),
        Def(262, "梅", Rarity.N, "地狱乐"),
        Def(263, "结", Rarity.N, "地狱乐"),

        // ===== 药屋少女的呢喃（264~276）=====
        Def(264, "猫猫", Rarity.SSR, "药屋少女的呢喃"),
        Def(265, "壬氏", Rarity.SR, "药屋少女的呢喃"),
        Def(266, "高顺", Rarity.R, "药屋少女的呢喃"),
        Def(267, "玉叶妃", Rarity.R, "药屋少女的呢喃"),
        Def(268, "梨花妃", Rarity.R, "药屋少女的呢喃"),
        Def(269, "里树妃", Rarity.R, "药屋少女的呢喃"),
        Def(270, "阿多妃", Rarity.R, "药屋少女的呢喃"),
        Def(271, "梅梅", Rarity.N, "药屋少女的呢喃"),
        Def(272, "小兰", Rarity.N, "药屋少女的呢喃"),
        Def(273, "马闪", Rarity.N, "药屋少女的呢喃"),
        Def(274, "罗半", Rarity.N, "药屋少女的呢喃"),
        Def(275, "李白", Rarity.N, "药屋少女的呢喃"),
        Def(276, "陆孙", Rarity.N, "药屋少女的呢喃"),

        // ===== 黑色五叶草（277~286）=====
        Def(277, "阿斯塔", Rarity.SSR, "黑色五叶草"),
        Def(278, "尤诺", Rarity.SR, "黑色五叶草"),
        Def(279, "诺艾尔·希尔巴", Rarity.SR, "黑色五叶草"),
        Def(280, "夜见·介大", Rarity.SR, "黑色五叶草"),
        Def(281, "玛格纳·斯温格", Rarity.R, "黑色五叶草"),
        Def(282, "芬拉尔·卢拉凯伊斯", Rarity.R, "黑色五叶草"),
        Def(283, "夏洛特·罗兹莱", Rarity.R, "黑色五叶草"),
        Def(284, "巴纳莎·艾诺泰卡", Rarity.N, "黑色五叶草"),
        Def(285, "米莫萨·凡米里欧", Rarity.N, "黑色五叶草"),
        Def(286, "拉克·波尔提亚", Rarity.N, "黑色五叶草"),

        // ===== 青春之箱（287~291）=====
        Def(287, "猪股大喜", Rarity.SR, "青春之箱"),
        Def(288, "鹿野千夏", Rarity.SR, "青春之箱"),
        Def(289, "蝶野雏", Rarity.R, "青春之箱"),
        Def(290, "笠原匡", Rarity.N, "青春之箱"),
        Def(291, "保科昴", Rarity.N, "青春之箱"),

        // ===== 碧蓝之海（292~299）=====
        Def(292, "北原伊织", Rarity.SR, "碧蓝之海"),
        Def(293, "今村耕平", Rarity.R, "碧蓝之海"),
        Def(294, "吉原爱菜", Rarity.R, "碧蓝之海"),
        Def(295, "岛田千代", Rarity.R, "碧蓝之海"),
        Def(296, "滨冈梓", Rarity.R, "碧蓝之海"),
        Def(297, "野岛元", Rarity.N, "碧蓝之海"),
        Def(298, "时田信治", Rarity.N, "碧蓝之海"),
        Def(299, "寿龙次郎", Rarity.N, "碧蓝之海"),

        // ===== 乱马1/2（300~310）=====
        Def(300, "早乙女乱马", Rarity.SSR, "乱马1/2"),
        Def(301, "天道茜", Rarity.SR, "乱马1/2"),
        Def(302, "早乙女天道", Rarity.R, "乱马1/2"),
        Def(303, "早乙女玄马", Rarity.R, "乱马1/2"),
        Def(304, "天道靡", Rarity.R, "乱马1/2"),
        Def(305, "天道霞", Rarity.R, "乱马1/2"),
        Def(306, "响良牙", Rarity.R, "乱马1/2"),
        Def(307, "珊璞", Rarity.R, "乱马1/2"),
        Def(308, "八宝斋", Rarity.N, "乱马1/2"),
        Def(309, "沐丝", Rarity.N, "乱马1/2"),
        Def(310, "右京·橘", Rarity.N, "乱马1/2"),

        // ===== 幼女战记（311~314）=====
        Def(311, "谭雅·提古雷查夫", Rarity.SSR, "幼女战记"),
        Def(312, "雷尔·马格纳", Rarity.SR, "幼女战记"),
        Def(313, "埃里希·冯·勒尔根", Rarity.R, "幼女战记"),
        Def(314, "威利巴尔德·冯·尤勒", Rarity.R, "幼女战记"),

        // ===== 擅长逃跑的殿下（315~319）=====
        Def(315, "北畠显家", Rarity.SSR, "擅长逃跑的殿下"),
        Def(316, "斯波海斗", Rarity.SR, "擅长逃跑的殿下"),
        Def(317, "诹访赖重", Rarity.R, "擅长逃跑的殿下"),
        Def(318, "小野禅", Rarity.R, "擅长逃跑的殿下"),
        Def(319, "雫", Rarity.R, "擅长逃跑的殿下"),

        // ===== Fate/strange Fake（320~326）=====
        Def(320, "恩奇都", Rarity.SSR, "Fate"),
        Def(321, "巴泽特·弗拉加·马克雷密斯", Rarity.SR, "Fate"),
        Def(322, "蒂妮·切尔克", Rarity.SR, "Fate"),
        Def(323, "艾梅洛二世", Rarity.R, "Fate"),
        Def(324, "菲莉娅", Rarity.R, "Fate"),
        Def(325, "弗拉德三世", Rarity.R, "Fate"),
        Def(326, "伊斯卡达尔", Rarity.R, "Fate"),

        // ===== 异兽魔都（327~332）=====
        Def(327, "开曼", Rarity.SSR, "异兽魔都"),
        Def(328, "二阶堂", Rarity.SR, "异兽魔都"),
        Def(329, "心", Rarity.R, "异兽魔都"),
        Def(330, "能井", Rarity.R, "异兽魔都"),
        Def(331, "烟", Rarity.R, "异兽魔都"),
        Def(332, "茶屋", Rarity.R, "异兽魔都"),
    )

    /** 角色所属作品 / 企划（供卡面展示） */
    private val SERIES: Map<Int, String> = DEFS.associate { it.id to it.series }

    fun seriesOf(cardId: Int): String = SERIES[cardId] ?: ""

    /** 题材大类：把作品归类，供查卡器按字段筛选 */
    object Genre {
        const val ACTION = "热血战斗"
        const val FANTASY = "奇幻异世界"
        const val SCHOOL = "校园日常"
        const val BAND = "乐队企划"
        const val GAME = "二游"
        const val PERSONA = "女神异闻录"

        val ALL = listOf(ACTION, FANTASY, SCHOOL, BAND, GAME, PERSONA)
    }

    private val SERIES_GENRE: Map<String, String> = mapOf(
        // 热血战斗
        "咒术回战" to Genre.ACTION,
        "鬼灭之刃" to Genre.ACTION,
        "进击的巨人" to Genre.ACTION,
        "BLEACH 千年血战篇" to Genre.ACTION,
        "JoJo 飙马野郎" to Genre.ACTION,
        "地狱乐" to Genre.ACTION,
        "黑色五叶草" to Genre.ACTION,
        "擅长逃跑的殿下" to Genre.ACTION,
        "异兽魔都" to Genre.ACTION,
        // 奇幻异世界
        "Fate" to Genre.FANTASY,
        "超时空辉夜姬!" to Genre.FANTASY,
        "葬送的芙莉莲" to Genre.FANTASY,
        "药屋少女的呢喃" to Genre.FANTASY,
        "幼女战记" to Genre.FANTASY,
        "Re:从零开始的异世界生活" to Genre.FANTASY,
        "无职转生" to Genre.FANTASY,
        // 校园日常
        "我推的孩子" to Genre.SCHOOL,
        "青春之箱" to Genre.SCHOOL,
        "碧蓝之海" to Genre.SCHOOL,
        "乱马1/2" to Genre.SCHOOL,
        // 二游
        "原神" to Genre.GAME,
        "崩坏：星穹铁道" to Genre.GAME,
        // 女神异闻录
        "P3R" to Genre.PERSONA,
        "P4R" to Genre.PERSONA,
        "P5R" to Genre.PERSONA,
    )

    /** 作品所属题材大类；邦多利各乐队与孤独摇滚归入「乐队企划」 */
    fun genreOf(series: String): String = when {
        series.startsWith("邦多利·") || series == "孤独摇滚!" -> Genre.BAND
        else -> SERIES_GENRE[series] ?: Genre.FANTASY
    }

    fun genreOfCard(cardId: Int): String = genreOf(seriesOf(cardId))

    /** 卡池中出现过的全部作品 IP（去重，保持定义顺序） */
    val ALL_SERIES: List<String> = DEFS.map { it.series }.distinct()

    /** 内置卡池（332 张真实角色） */
    val CARD_POOL: List<CardEntity> = DEFS.map {
        CardEntity(it.id, it.name, it.rarity, placeholderImage(it.id, it.rarity))
    }
}
