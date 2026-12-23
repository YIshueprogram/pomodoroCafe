package com.pomodoro.cafe.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.cafe.data.CardCatalog
import com.pomodoro.cafe.data.CardEntity
import com.pomodoro.cafe.ui.MainViewModel
import com.pomodoro.cafe.ui.components.CardArtwork
import com.pomodoro.cafe.ui.theme.CreamBg
import com.pomodoro.cafe.ui.theme.TextSecondary

@Composable
fun CardScreen(viewModel: MainViewModel) {
    val cards by viewModel.cards.collectAsState()
    val player by viewModel.player.collectAsState()
    val progress by viewModel.cardProgress.collectAsState()

    val obtainedCount = progress.first
    val totalCount = progress.second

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .padding(20.dp)
    ) {
        Text(
            "卡牌仓库",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            "点已抽到的卡，可从相册选该角色截图替换卡面",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier.padding(top = 2.dp)
        )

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
            onClick = { viewModel.drawCard() },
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

        // 卡片网格
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(cards, key = { it.cardId }) { card ->
                CardItem(
                    card = card,
                    onClick = {
                        if (card.obtained) editingCard = card
                    }
                )
            }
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
}

@Composable
private fun CardItem(card: CardEntity, onClick: () -> Unit) {
    val rarityColor = Color(CardCatalog.Rarity.color(card.rarity))
    val series = CardCatalog.seriesOf(card.cardId)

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
                val series = CardCatalog.seriesOf(card.cardId)
                Text(
                    if (series.isNotBlank()) "$series · ${CardCatalog.Rarity.label(card.rarity)}"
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
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
