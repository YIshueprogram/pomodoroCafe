package com.pomodoro.cafe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pomodoro.cafe.data.CardCatalog
import com.pomodoro.cafe.data.CardEntity
import java.io.File

/**
 * 卡面显示组件：
 * - 已导入相册截图 → 显示截图（裁剪填满卡面）
 * - 未导入 → 显示稀有度渐变 + 角色名 + 作品名的占位卡面
 */
@Composable
fun CardArtwork(
    card: CardEntity,
    modifier: Modifier = Modifier,
    cornerShape: RoundedCornerShape = RoundedCornerShape(8.dp)
) {
    val rarityColor = Color(CardCatalog.Rarity.color(card.rarity))
    val hasCustom = !CardCatalog.isDefaultImage(card.imagePath) && File(card.imagePath).exists()
    var loadFailed by remember(card.imagePath) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(cornerShape)
            .background(
                if (hasCustom && !loadFailed) {
                    Brush.verticalGradient(listOf(Color(0xFFEEEAE3), Color(0xFFE4DFD6)))
                } else if (card.rarity == CardCatalog.Rarity.UR) {
                    // UR 自制传说卡：紫罗兰 → 金 → 粉紫虹彩渐变
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF9B3FE8),
                            Color(0xFFE8B84B),
                            Color(0xFFC04AE8)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(rarityColor.copy(alpha = 0.96f), rarityColor.copy(alpha = 0.62f))
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (hasCustom && !loadFailed) {
            AsyncImage(
                model = File(card.imagePath),
                contentDescription = card.name,
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val series = CardCatalog.seriesOfCard(card)
            Text(
                text = buildString {
                    append(CardCatalog.Rarity.label(card.rarity))
                    append("\n\n")
                    append(card.name)
                    if (series.isNotBlank()) append("\n").append(series)
                },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(4.dp)
            )
        }
    }
}
