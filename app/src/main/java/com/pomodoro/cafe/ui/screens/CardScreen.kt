package com.pomodoro.cafe.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pomodoro.cafe.data.CardCatalog
import com.pomodoro.cafe.data.CardEntity
import com.pomodoro.cafe.data.PlayerEntity
import com.pomodoro.cafe.ui.MainViewModel
import com.pomodoro.cafe.ui.components.CardArtwork
import com.pomodoro.cafe.ui.theme.CreamBg
import com.pomodoro.cafe.ui.theme.TextSecondary
import com.pomodoro.cafe.ui.theme.TomatoRed

private const val PAGE_SIZE = 6

@Composable
fun CardScreen(viewModel: MainViewModel) {
    val cards by viewModel.cards.collectAsState()
    val customCards by viewModel.customCards.collectAsState()
    val player by viewModel.player.collectAsState()
    val progress by viewModel.cardProgress.collectAsState()

    val obtainedCount = progress.first
    val totalCount = progress.second

    var tab by remember { mutableIntStateOf(0) }

    // 当前正在设置卡面的卡片
    var editingCard by remember { mutableStateOf<CardEntity?>(null) }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = editingCard
        if (uri != null && target != null) {
            viewModel.importCardImage(target, uri)
        }
        editingCard = null
    }

    // 自制卡卡面选择
    var creatingCustom by remember { mutableStateOf(false) }
    var customImageUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val customImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> customImageUri = uri }

    // 仓库排序：已获得排最前（按获得时间倒序），未获得按 cardId 升序
    val sortedCards = remember(cards) {
        cards.sortedWith(
            compareByDescending<CardEntity> { it.obtained }
                .thenByDescending { it.obtainedAt }
                .thenBy { it.cardId }
        )
    }
    val totalPages = (sortedCards.size + PAGE_SIZE - 1) / PAGE_SIZE
    var page by remember { mutableIntStateOf(0) }
    LaunchedEffect(totalPages) {
        if (totalPages > 0 && page >= totalPages) page = totalPages - 1
    }

    // 已解锁的作品 IP：抽到过该 IP 任意一张内置卡，或用户自己创建的自制卡 IP（始终可查）
    val unlockedSeries = remember(cards) {
        cards.filter { it.obtained || it.isCustom }
            .map { CardCatalog.seriesOfCard(it) }
            .filter { it.isNotBlank() }
            .toSet()
    }
    val knownSeriesCount = remember(cards) {
        (CardCatalog.ALL_SERIES + cards.map { CardCatalog.seriesOfCard(it) })
            .filter { it.isNotBlank() }.toSet().size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
    ) {
        Text(
            "卡牌仓库",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)
        )

        TabRow(
            selectedTabIndex = tab,
            containerColor = CreamBg,
            contentColor = TomatoRed
        ) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("仓库") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("查卡器") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("自制UR") })
        }

        when (tab) {
            0 -> WarehouseTab(
                sortedCards = sortedCards,
                page = page,
                totalPages = totalPages,
                player = player,
                obtainedCount = obtainedCount,
                totalCount = totalCount,
                onPageChange = { page = it.coerceIn(0, (totalPages - 1).coerceAtLeast(0)) },
                onDraw = { viewModel.drawCard() },
                onCardClick = { editingCard = it }
            )
            1 -> FinderTab(
                cards = cards,
                unlockedSeries = unlockedSeries,
                knownSeriesCount = knownSeriesCount,
                onCardClick = { editingCard = it }
            )
            2 -> CustomCardTab(
                customCards = customCards,
                onCreate = { creatingCustom = true },
                onCardClick = { editingCard = it },
                onDelete = { viewModel.deleteCustomCard(it) }
            )
        }
    }

    // 卡面设置弹窗
    editingCard?.let { card ->
        CardImageDialog(
            card = card,
            onPickImage = { imagePicker.launch(arrayOf("image/*")) },
            onReset = {
                viewModel.resetCardImage(card)
                editingCard = null
            },
            onDismiss = { editingCard = null }
        )
    }

    // 新建自制 UR 卡弹窗
    if (creatingCustom) {
        CustomCardDialog(
            imageUri = customImageUri,
            onPickImage = { customImagePicker.launch(arrayOf("image/*")) },
            onCreate = { name, series, genre ->
                viewModel.addCustomCard(name, series, genre, customImageUri)
                creatingCustom = false
                customImageUri = null
            },
            onDismiss = {
                creatingCustom = false
                customImageUri = null
            }
        )
    }
}

/** 分页仓库页：每页 6 张，已获得优先 */
@Composable
private fun WarehouseTab(
    sortedCards: List<CardEntity>,
    page: Int,
    totalPages: Int,
    player: PlayerEntity,
    obtainedCount: Int,
    totalCount: Int,
    onPageChange: (Int) -> Unit,
    onDraw: () -> Unit,
    onCardClick: (CardEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        // 收集进度
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "收集进度",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "$obtainedCount / $totalCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (totalCount > 0) obtainedCount.toFloat() / totalCount else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "还有 ${totalCount - obtainedCount} 张卡未抽到",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        // 抽卡按钮
        Button(
            onClick = onDraw,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                "抽卡（剩余卡包 ×${player.cardPacks}）",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "已获得的卡排在最前 · 每页 6 张 · 点已获得的卡可换卡面",
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))

        // 当前页卡片（3 × 2 固定网格，带平滑翻页过渡）
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally(animationSpec = tween(260)) { it / 5 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(260)) { -it / 5 } + fadeOut(tween(260)))
                } else {
                    (slideInHorizontally(animationSpec = tween(260)) { -it / 5 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(260)) { it / 5 } + fadeOut(tween(260)))
                }
            },
            label = "cardPage"
        ) { p ->
            val items = sortedCards.drop(p * PAGE_SIZE).take(PAGE_SIZE)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (row in 0 until 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (col in 0 until 3) {
                            val idx = row * 3 + col
                            Box(Modifier.weight(1f)) {
                                if (idx < items.size) {
                                    val card = items[idx]
                                    CardItem(
                                        card = card,
                                        onClick = { if (card.obtained) onCardClick(card) }
                                    )
                                } else {
                                    Spacer(Modifier.fillMaxWidth().aspectRatio(3f / 4f))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 翻页控件
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = { onPageChange(page - 1) },
                enabled = page > 0
            ) { Text("‹ 上一页", fontSize = 13.sp) }
            Text(
                "第 ${page + 1} / ${totalPages.coerceAtLeast(1)} 页",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary
            )
            TextButton(
                onClick = { onPageChange(page + 1) },
                enabled = page < totalPages - 1
            ) { Text("下一页 ›", fontSize = 13.sp) }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** 查卡器页：按题材 / 作品 / 稀有度 / 获得状态 / 角色名检索，仅可搜已解锁 IP */
@Composable
private fun FinderTab(
    cards: List<CardEntity>,
    unlockedSeries: Set<String>,
    knownSeriesCount: Int,
    onCardClick: (CardEntity) -> Unit
) {
    var genre by remember { mutableStateOf("全部") }
    var series by remember { mutableStateOf("全部") }
    var rarity by remember { mutableIntStateOf(0) } // 0=全部
    var obtained by remember { mutableIntStateOf(0) } // 0=全部 1=已获得 2=未获得
    var keyword by remember { mutableStateOf("") }

    // 仅在已解锁 IP 范围内检索（未解锁 IP 完全隐藏，保留盲盒惊喜）
    val pool = remember(cards, unlockedSeries) {
        cards.filter { CardCatalog.seriesOfCard(it) in unlockedSeries }
    }
    val genreOptions = remember(pool) {
        (CardCatalog.Genre.ALL + pool.map { CardCatalog.genreOfCard(it) }).distinct()
    }
    val seriesOptions = remember(pool, genre) {
        pool.filter { genre == "全部" || CardCatalog.genreOfCard(it) == genre }
            .map { CardCatalog.seriesOfCard(it) }
            .distinct()
            .sorted()
    }
    val results = remember(pool, genre, series, rarity, obtained, keyword) {
        val kw = keyword.trim()
        pool.filter { c ->
            (genre == "全部" || CardCatalog.genreOfCard(c) == genre) &&
                (series == "全部" || CardCatalog.seriesOfCard(c) == series) &&
                (rarity == 0 || c.rarity == rarity) &&
                (obtained == 0 || (obtained == 1) == c.obtained) &&
                (kw.isBlank() || c.name.contains(kw, ignoreCase = true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        // 解锁说明
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFF5EDE2),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔍 查卡器", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        "已解锁 ${unlockedSeries.size} / $knownSeriesCount 个作品",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "抽到某作品任意一张卡后，才能检索该作品的角色，保留盲盒惊喜",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = keyword,
            onValueChange = { keyword = it },
            placeholder = { Text("输入角色名，如：后藤一里", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(Modifier.height(8.dp))
        FilterChipRow(
            label = "题材",
            options = listOf("全部") + genreOptions,
            selected = genre
        ) { genre = it; series = "全部" }
        FilterChipRow(
            label = "作品",
            options = listOf("全部") + seriesOptions,
            selected = series
        ) { series = it }
        FilterChipRow(
            label = "稀有度",
            options = listOf("全部", "UR", "SSR", "SR", "R", "N"),
            selected = when (rarity) {
                5 -> "UR"; 4 -> "SSR"; 3 -> "SR"; 2 -> "R"; 1 -> "N"; else -> "全部"
            }
        ) {
            rarity = when (it) {
                "UR" -> 5; "SSR" -> 4; "SR" -> 3; "R" -> 2; "N" -> 1; else -> 0
            }
        }
        FilterChipRow(
            label = "状态",
            options = listOf("全部", "已获得", "未获得"),
            selected = when (obtained) {
                1 -> "已获得"; 2 -> "未获得"; else -> "全部"
            }
        ) {
            obtained = when (it) {
                "已获得" -> 1; "未获得" -> 2; else -> 0
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            "找到 ${results.size} 位角色",
            fontSize = 12.sp,
            color = TextSecondary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))

        if (unlockedSeries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "还没有解锁任何作品\n抽到第一张卡后即可使用查卡器",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 12.dp)
            ) {
                items(results, key = { it.cardId }) { card ->
                    FinderResultItem(
                        card = card,
                        onClick = { if (card.obtained) onCardClick(card) }
                    )
                }
            }
        }
    }
}

/** 自制 UR 卡管理页 */
@Composable
private fun CustomCardTab(
    customCards: List<CardEntity>,
    onCreate: () -> Unit,
    onCardClick: (CardEntity) -> Unit,
    onDelete: (CardEntity) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<CardEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFF5EDE2),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    "✦ 自制 UR 传说卡",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(CardCatalog.Rarity.color(CardCatalog.Rarity.UR))
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "自己填写角色名、作品、题材并选卡面，加入卡池参与抽卡。" +
                        "UR 权重最低（约 1%），是最稀有的传说卡。",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onCreate,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("＋ 新建自制 UR 卡", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "已创建 ${customCards.size} 张自制卡 · 点已获得的卡可换卡面",
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))

        if (customCards.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "还没有自制卡\n点上方按钮创建第一张 UR 传说卡吧",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 12.dp)
            ) {
                items(customCards, key = { it.cardId }) { card ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (card.obtained) Color.White else Color(0xFFF2ECE4))
                            .clickable(onClick = { if (card.obtained) onCardClick(card) })
                            .padding(10.dp)
                    ) {
                        if (card.obtained) {
                            CardArtwork(
                                card = card,
                                modifier = Modifier.size(width = 46.dp, height = 60.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(width = 46.dp, height = 60.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFC9C4BC)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("?", color = Color(0xFF9A938A), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                card.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                            Text(
                                "${CardCatalog.seriesOfCard(card)} · ${CardCatalog.genreOfCard(card)}",
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1
                            )
                            Text(
                                "UR · ${if (card.obtained) "已获得（点此换卡面）" else "在卡池中待抽取"}",
                                fontSize = 10.sp,
                                color = Color(CardCatalog.Rarity.color(CardCatalog.Rarity.UR)),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = { pendingDelete = card }) {
                            Text("删除", fontSize = 11.sp, color = TomatoRed)
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除自制卡") },
            text = { Text("确定要删除自制 UR 卡「${target.name}」吗？此操作不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target)
                    pendingDelete = null
                }) { Text("删除", color = TomatoRed) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消") }
            }
        )
    }
}

/** 新建自制 UR 卡表单：角色名 / 作品IP / 题材 / 卡面均由用户填写 */
@Composable
private fun CustomCardDialog(
    imageUri: android.net.Uri?,
    onPickImage: () -> Unit,
    onCreate: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var series by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf(CardCatalog.Genre.CUSTOM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "✦ 新建自制 UR 卡",
                fontWeight = FontWeight.Bold,
                color = Color(CardCatalog.Rarity.color(CardCatalog.Rarity.UR))
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("角色名 *") },
                    placeholder = { Text("如：我自己的原创角色", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = series,
                    onValueChange = { series = it },
                    label = { Text("作品 / IP") },
                    placeholder = { Text("如：我的原创世界（可留空）", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("题材（可直接输入，或点下方快捷选择）", fontSize = 11.sp, color = TextSecondary)
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (listOf(CardCatalog.Genre.CUSTOM) + CardCatalog.Genre.ALL.dropLast(1)).forEach { g ->
                        FilterChip(
                            selected = genre == g,
                            onClick = { genre = g },
                            label = { Text(g, fontSize = 11.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (imageUri != null) {
                        AsyncImage(
                            model = imageUri,
                            contentDescription = null,
                            modifier = Modifier
                                .size(width = 40.dp, height = 52.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    TextButton(onClick = onPickImage) {
                        Text(if (imageUri == null) "＋ 选择卡面图片（可选）" else "更换卡面图片")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "创建后即进入抽卡池；抽中后可在仓库点开这张卡换卡面",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name, series, genre) },
                enabled = name.isNotBlank()
            ) { Text("加入卡池") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun FilterChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, fontSize = 11.sp, color = TextSecondary, modifier = Modifier.width(40.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { opt ->
                FilterChip(
                    selected = opt == selected,
                    onClick = { onSelect(opt) },
                    label = { Text(opt, fontSize = 11.sp) }
                )
            }
        }
    }
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun FinderResultItem(card: CardEntity, onClick: () -> Unit) {
    val series = CardCatalog.seriesOfCard(card)
    val genre = CardCatalog.genreOfCard(card)
    val rarityColor = Color(CardCatalog.Rarity.color(card.rarity))

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (card.obtained) Color.White else Color(0xFFF2ECE4),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, enabled = card.obtained)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            if (card.obtained) {
                CardArtwork(
                    card = card,
                    modifier = Modifier.size(width = 46.dp, height = 60.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 46.dp, height = 60.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFC9C4BC)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("?", color = Color(0xFF9A938A), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    card.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    "$series · $genre",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${CardCatalog.Rarity.label(card.rarity)} · ${
                        if (card.obtained) "已获得（点此换卡面）" else "未获得"
                    }",
                    fontSize = 10.sp,
                    color = rarityColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CardItem(card: CardEntity, onClick: () -> Unit) {
    val rarityColor = Color(CardCatalog.Rarity.color(card.rarity))
    val series = CardCatalog.seriesOfCard(card)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (card.obtained) Color.White else Color(0xFFEEEAE3))
            .clickable(onClick = onClick)
            .padding(8.dp)
            .animateContentSize()
    ) {
        // 卡面
        if (card.obtained) {
            CardArtwork(
                card = card,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFC9C4BC)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "?",
                    color = Color(0xFF9A938A),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            if (card.obtained) card.name else "未获得",
            fontSize = 10.sp,
            color = if (card.obtained) MaterialTheme.colorScheme.onSurface else TextSecondary,
            maxLines = 1
        )
        Text(
            if (card.obtained && series.isNotBlank()) "$series · ${CardCatalog.Rarity.label(card.rarity)}"
            else CardCatalog.Rarity.label(card.rarity),
            fontSize = 9.sp,
            color = rarityColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun CardImageDialog(
    card: CardEntity,
    onPickImage: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("设置「${card.name}」的卡面", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                CardArtwork(
                    card = card,
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .aspectRatio(3f / 4f)
                )
                Spacer(Modifier.height(10.dp))
                val series = CardCatalog.seriesOfCard(card)
                val genre = CardCatalog.genreOfCard(card)
                Text(
                    if (series.isNotBlank()) "$series · $genre · ${CardCatalog.Rarity.label(card.rarity)}"
                    else CardCatalog.Rarity.label(card.rarity),
                    color = Color(CardCatalog.Rarity.color(card.rarity)),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "提前截好该角色的图片，从相册选择后即为这张卡换上卡面",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onPickImage) { Text("从相册选择截图") }
        },
        dismissButton = {
            Row {
                if (!CardCatalog.isDefaultImage(card.imagePath)) {
                    TextButton(onClick = onReset) { Text("恢复默认") }
                }
                TextButton(onClick = onDismiss) { Text("关闭") }
            }
        }
    )
}
