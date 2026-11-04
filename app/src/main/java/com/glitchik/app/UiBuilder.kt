package com.glitchik.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

enum class UiNavigationStyle(val title: String) {
    MATERIAL_BAR("Панель"),
    FLOATING_DOCK("Док"),
    MINIMAL("Минимальная")
}

enum class UiArtworkShape(val title: String) {
    ROUNDED("Мягкая"),
    CIRCLE("Круглая"),
    SQUARE("Квадратная")
}

data class UiBuilderConfig(
    val cornerRadiusDp: Float = 24f,
    val densityScale: Float = 1f,
    val navigationStyle: UiNavigationStyle = UiNavigationStyle.FLOATING_DOCK,
    val artworkShape: UiArtworkShape = UiArtworkShape.ROUNDED,
    val compactMiniPlayer: Boolean = false,
    val showMascot: Boolean = true
)

val LocalUiBuilderConfig = staticCompositionLocalOf { UiBuilderConfig() }

/**
 * Original Glitchik design controls. The options describe reusable layout tokens,
 * not branded themes or copied assets from third-party music services.
 */
@Composable
fun UiBuilderPanel(
    config: UiBuilderConfig,
    accent: Color,
    surfaceColor: Color,
    textColor: Color,
    mutedColor: Color,
    borderColor: Color,
    onChange: (UiBuilderConfig) -> Unit
) {
    val context = LocalContext.current
    val panelShape = RoundedCornerShape(24.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(panelShape)
            .background(surfaceColor.copy(alpha = 0.78f))
            .border(1.dp, borderColor, panelShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Palette, contentDescription = null, tint = accent)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("UI-конструктор", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Изменения сразу применяются к интерфейсу", color = mutedColor, fontSize = 10.sp)
            }
        }

        UiBuilderPreview(
            config = config,
            accent = accent,
            surfaceColor = surfaceColor,
            textColor = textColor,
            mutedColor = mutedColor,
            borderColor = borderColor
        )

        Text(
            "Скругление · ${config.cornerRadiusDp.roundToInt()} dp",
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
        Slider(
            value = config.cornerRadiusDp,
            onValueChange = { onChange(config.copy(cornerRadiusDp = it)) },
            valueRange = 8f..36f
        )

        Text(
            "Плотность · ${(config.densityScale * 100).roundToInt()}%",
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
        Slider(
            value = config.densityScale,
            onValueChange = { onChange(config.copy(densityScale = it)) },
            valueRange = 0.82f..1.22f
        )

        Text("Стиль навигации", color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            UiNavigationStyle.entries.forEach { choice ->
                val selected = config.navigationStyle == choice
                Surface(
                    modifier = Modifier.weight(1f).clickable {
                        onChange(config.copy(navigationStyle = choice))
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) accent.copy(alpha = 0.18f) else surfaceColor,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selected) accent else borderColor
                    )
                ) {
                    Text(
                        choice.title,
                        color = textColor,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 11.dp)
                    )
                }
            }
        }

        Text("Форма обложек", color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            UiArtworkShape.entries.forEach { choice ->
                val selected = config.artworkShape == choice
                Surface(
                    modifier = Modifier.weight(1f).clickable {
                        onChange(config.copy(artworkShape = choice))
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) accent.copy(alpha = 0.18f) else surfaceColor,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selected) accent else borderColor
                    )
                ) {
                    Text(
                        choice.title,
                        color = textColor,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 11.dp)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Компактный мини-плеер", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("Уменьшает высоту панели и обложку", color = mutedColor, fontSize = 10.sp)
            }
            Switch(
                checked = config.compactMiniPlayer,
                onCheckedChange = { onChange(config.copy(compactMiniPlayer = it)) }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Показывать Блобби", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("Скрывает маскота на всех экранах", color = mutedColor, fontSize = 10.sp)
            }
            Switch(
                checked = config.showMascot,
                onCheckedChange = { onChange(config.copy(showMascot = it)) }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onChange(UiBuilderConfig()) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = surfaceColor,
                    contentColor = textColor
                )
            ) {
                Text("Сбросить")
            }
            Button(
                onClick = {
                    val json = """{"cornerRadiusDp":${config.cornerRadiusDp},"densityScale":${config.densityScale},"navigationStyle":"${config.navigationStyle.name}","artworkShape":"${config.artworkShape.name}","compactMiniPlayer":${config.compactMiniPlayer},"showMascot":${config.showMascot}}"""
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Glitchik UI theme", json))
                    Toast.makeText(context, "JSON оформления скопирован", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color(0xFF211522)
                )
            ) {
                Text("Экспорт JSON")
            }
        }
    }
}

@Composable
private fun UiBuilderPreview(
    config: UiBuilderConfig,
    accent: Color,
    surfaceColor: Color,
    textColor: Color,
    mutedColor: Color,
    borderColor: Color
) {
    val radiusShape = RoundedCornerShape(config.cornerRadiusDp.dp)
    val artworkShape = when (config.artworkShape) {
        UiArtworkShape.ROUNDED -> radiusShape
        UiArtworkShape.CIRCLE -> CircleShape
        UiArtworkShape.SQUARE -> RoundedCornerShape(4.dp)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = radiusShape,
        color = surfaceColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(if (config.compactMiniPlayer) 38.dp else 46.dp)
                        .clip(artworkShape)
                        .background(Brush.linearGradient(listOf(accent, Color(0xFF77CDBD)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Твой трек", color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Исполнитель · Альбом", color = mutedColor, fontSize = 10.sp)
                }
                Surface(shape = CircleShape, color = accent) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Предпросмотр воспроизведения",
                        tint = Color(0xFF211522),
                        modifier = Modifier.padding(7.dp).size(20.dp)
                    )
                }
            }
            Box(
                Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(borderColor)
            ) {
                Box(Modifier.fillMaxWidth(0.43f).fillMaxHeight().background(accent))
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Главная", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text("Поиск", color = mutedColor, fontSize = 9.sp)
                Text("Медиатека", color = mutedColor, fontSize = 9.sp)
            }
        }
    }
}
