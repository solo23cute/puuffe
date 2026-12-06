package com.rollorush.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rollorush.game.data.SaveData
import com.rollorush.game.ui.theme.HollowColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StarCoinIcon(size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val r = this.size.minDimension * 0.44f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color = Color(0xFFFFD34A), radius = r, center = c)
        drawCircle(color = Color(0xFFB8791A), radius = r, center = c, style = Stroke(width = 1.4f))
        val star = Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r * 0.62f else r * 0.28f
            val a = (-PI / 2.0 + i * PI / 5.0).toFloat()
            val px = c.x + cos(a) * rad
            val py = c.y + sin(a) * rad
            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
        }
        star.close()
        drawPath(star, color = Color(0xFFFFF6C2))
    }
}

@Composable
fun BlossomIcon(size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val pr = this.size.minDimension * 0.16f
        val dist = this.size.minDimension * 0.23f
        for (i in 0 until 5) {
            val a = (-PI / 2.0 + i * 2.0 * PI / 5.0).toFloat()
            val p = Offset(cx + cos(a) * dist, cy + sin(a) * dist)
            drawCircle(color = Color(0xFFFFB3D9), radius = pr, center = p)
            drawCircle(color = Color(0xFFFF6FA8), radius = pr, center = p, style = Stroke(width = 1.1f))
        }
        drawCircle(color = Color(0xFFFFE27A), radius = pr * 0.72f, center = Offset(cx, cy))
    }
}

@Composable
fun KeyTokenIcon(size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawCircle(
            color = Color(0xFFFFE27A),
            radius = w * 0.24f,
            center = Offset(w * 0.36f, h * 0.42f),
        )
        drawCircle(
            color = Color(0xFFA8741A),
            radius = w * 0.24f,
            center = Offset(w * 0.36f, h * 0.42f),
            style = Stroke(width = 1.4f),
        )
        drawCircle(color = Color(0xFFFFFFFF), radius = w * 0.09f, center = Offset(w * 0.34f, h * 0.40f))
        drawLine(
            color = Color(0xFFFFE27A),
            start = Offset(w * 0.52f, h * 0.56f),
            end = Offset(w * 0.84f, h * 0.84f),
            strokeWidth = w * 0.14f,
        )
    }
}

@Composable
fun WalletChip(
    value: String,
    lightBackground: Boolean = false,
    mini: Boolean = false,
    icon: @Composable () -> Unit,
) {
    val bg = if (lightBackground) HollowColors.PinkSoft else HollowColors.DarkChip
    val border = if (lightBackground) Color.Transparent else Color(0x2EFFFFFF)
    val textColor = if (lightBackground) Color(0xFF8A2F63) else Color.White
    Row(
        modifier = Modifier
            .background(bg, RoundedCornerShape(999.dp))
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .padding(
                start = if (mini) 6.dp else 8.dp,
                end = if (mini) 10.dp else 12.dp,
                top = if (mini) 4.dp else 5.dp,
                bottom = if (mini) 4.dp else 5.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icon()
        Text(
            text = value,
            color = textColor,
            fontSize = if (mini) 13.sp else 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun WalletColumn(save: SaveData) {
    androidx.compose.foundation.layout.Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        WalletChip(value = save.coins.toString()) { StarCoinIcon() }
        WalletChip(value = save.blossoms.toString()) { BlossomIcon() }
        WalletChip(value = save.shards.toString()) {
            Text("⟁", color = Color(0xFFE6D4FF), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        WalletChip(value = save.crystals.toString()) {
            Text("❖", color = Color(0xFF8FF0FF), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        WalletChip(value = save.keys.toString()) { KeyTokenIcon() }
    }
}

@Composable
fun WalletHorizontalRow(save: SaveData, lightBackground: Boolean = true) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        WalletChip(save.coins.toString(), lightBackground = lightBackground, mini = true) { StarCoinIcon(16.dp) }
        WalletChip(save.blossoms.toString(), lightBackground = lightBackground, mini = true) { BlossomIcon(16.dp) }
        WalletChip(save.shards.toString(), lightBackground = lightBackground, mini = true) {
            Text("⟁", color = if (lightBackground) HollowColors.Violet else Color(0xFFE6D4FF), fontSize = 13.sp)
        }
        WalletChip(save.crystals.toString(), lightBackground = lightBackground, mini = true) {
            Text("❖", color = if (lightBackground) Color(0xFF1F8CA8) else Color(0xFF8FF0FF), fontSize = 13.sp)
        }
        WalletChip(save.keys.toString(), lightBackground = lightBackground, mini = true) { KeyTokenIcon(16.dp) }
    }
}
