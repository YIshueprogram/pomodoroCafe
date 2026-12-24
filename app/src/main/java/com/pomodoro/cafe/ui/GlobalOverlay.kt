package com.pomodoro.cafe.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.cafe.data.CardCatalog
import com.pomodoro.cafe.data.CardEntity
import com.pomodoro.cafe.ui.components.CardArtwork
import com.pomodoro.cafe.ui.theme.TextSecondary

/**
 * 全局提示层：显示 toast 和抽卡结果。
 */
@Composable
fun GlobalOverlay(viewModel: MainViewModel) {
    val toast by viewModel.toast.collectAsState()
    val drawResult by viewModel.drawResult.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        // Toast 提示
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            if (toast != null) {
                Card(
                    modifier = Modifier.padding(bottom = 24.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xE63A2E2A)
                    )
                ) {
                    Text(
                        toast!!,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        fontSize = 14.sp
                    )
                }
            }
        }

        // 抽卡结果弹窗
        drawResult?.let { card ->
            DrawResultDialog(card) {
                viewModel.clearDrawResult()
            }
        }
    }
}

@Composable
private fun DrawResultDialog(card: CardEntity, onDismiss: () -> Unit) {
    val rarityColor = Color(CardCatalog.Rarity.color(card.rarity))
    val series = CardCatalog.seriesOfCard(card)
    val isUR = card.rarity == CardCatalog.Rarity.UR
    val isHighRarity = card.rarity >= CardCatalog.Rarity.SR

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("收下卡片") }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    when {
                        isUR -> "✦ 传说 UR 降临！"
                        isHighRarity -> "抽到稀有角色！"
                        else -> "获得新卡片！"
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = rarityColor
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 稀有度光晕 + 卡面渐显
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(320)) + scaleIn(tween(380))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isUR) {
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF9B3FE8).copy(alpha = 0.5f),
                                            Color(0xFFE8B84B).copy(alpha = 0.5f),
                                            Color(0xFFC04AE8).copy(alpha = 0.5f)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        listOf(
                                            rarityColor.copy(alpha = if (isHighRarity) 0.35f else 0.18f),
                                            rarityColor.copy(alpha = if (isHighRarity) 0.35f else 0.18f)
                                        )
                                    )
                                }
                            )
                            .padding(4.dp)
                    ) {
                        CardArtwork(
                            card = card,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(3f / 4f),
                            cornerShape = RoundedCornerShape(16.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    card.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (series.isNotBlank()) {
                    Text(
                        series,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    CardCatalog.Rarity.label(card.rarity),
                    color = rarityColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "在卡牌仓库点这张卡，可从相册换上角色截图",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    )
}
