package com.pomodoro.cafe.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.cafe.data.CardCatalog
import com.pomodoro.cafe.data.CardEntity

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
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("收下卡片") }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("获得新卡片！", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .padding(vertical = 12.dp)
                        .background(rarityColor, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        card.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 32.dp)
                    )
                }
                Text(
                    CardCatalog.Rarity.label(card.rarity),
                    color = rarityColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    )
}
