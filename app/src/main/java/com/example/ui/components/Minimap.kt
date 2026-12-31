package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.engine.MapData
import com.example.game.MinimapBlip
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.BajariGold
import com.example.ui.theme.HighwayGo
import com.example.ui.theme.MafiaCrimson
import com.example.ui.theme.PoliceBlue

/**
 * Live 2D radar minimap drawing the real Rajouri roads, river, mission route target,
 * checkposts, diesel pumps, dhaba, garage, police units, and player heading arrow.
 */
@Composable
fun RajouriMinimap(
    mapData: MapData,
    playerX: Float,
    playerZ: Float,
    playerYawRad: Float,
    targetX: Float?,
    targetZ: Float?,
    blips: List<MinimapBlip>,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .size(116.dp)
            .clip(shape)
            .background(AsphaltDark.copy(alpha = 0.82f))
            .border(1.5.dp, BajariGold.copy(alpha = 0.7f), shape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val scale = 0.16f // ~360m radius view

            fun toScreen(wx: Float, wz: Float): Offset = Offset(
                cx + (wx - playerX) * scale,
                cy - (wz - playerZ) * scale
            )

            // Rivers
            for (rv in mapData.rivers) {
                if (rv.points.size < 2) continue
                val path = Path()
                val p0 = toScreen(rv.points[0].x, rv.points[0].z)
                path.moveTo(p0.x, p0.y)
                for (i in 1 until rv.points.size) {
                    val pi = toScreen(rv.points[i].x, rv.points[i].z)
                    path.lineTo(pi.x, pi.y)
                }
                drawPath(path, color = PoliceBlue.copy(alpha = 0.42f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = (rv.width * scale).coerceAtLeast(2.5f)))
            }

            // Roads
            for (r in mapData.roads) {
                if (r.points.size < 2) continue
                val path = Path()
                val p0 = toScreen(r.points[0].x, r.points[0].z)
                path.moveTo(p0.x, p0.y)
                for (i in 1 until r.points.size) {
                    val pi = toScreen(r.points[i].x, r.points[i].z)
                    path.lineTo(pi.x, pi.y)
                }
                drawPath(
                    path,
                    color = if (r.width >= 12f) Color(0xFFD5D8DC) else Color(0xFF7D8287),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (r.width >= 12f) 3.2f else 1.8f)
                )
            }

            // Route line to mission target
            if (targetX != null && targetZ != null) {
                val tp = toScreen(targetX, targetZ)
                drawLine(BajariGold.copy(alpha = 0.85f), Offset(cx, cy), tp, strokeWidth = 2.5f)
            }

            // Blips (clamp near rim for far target!)
            for (b in blips) {
                var p = toScreen(b.x, b.z)
                val col = when (b.kind) {
                    0 -> BajariGold
                    1 -> MafiaCrimson
                    2 -> Color(0xFFFF6B6B)
                    3 -> Color(0xFFE67E22)
                    4 -> HighwayGo
                    else -> Color(0xFFF1C40F)
                }
                val radius = when (b.kind) { 0 -> 6f; 1 -> 5.2f; else -> 3.8f }
                if (b.kind == 0) {
                    p = Offset(p.x.coerceIn(7f, w - 7f), p.y.coerceIn(7f, h - 7f))
                }
                if (p.x in 2f..(w - 2f) && p.y in 2f..(h - 2f)) {
                    drawCircle(col, radius = radius, center = p)
                }
            }

            // Player truck heading arrow
            val deg = Math.toDegrees(playerYawRad.toDouble()).toFloat()
            rotate(degrees = deg, pivot = Offset(cx, cy)) {
                val arrow = Path().apply {
                    moveTo(cx, cy - 8f)
                    lineTo(cx - 5.5f, cy + 6f)
                    lineTo(cx, cy + 3f)
                    lineTo(cx + 5.5f, cy + 6f)
                    close()
                }
                drawPath(arrow, color = Color.White)
            }
        }
    }
}
