package com.glitchik.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import com.glitchik.app.ai.AiProviderClient
import com.glitchik.app.ai.AiProviderConfig
import com.glitchik.app.ai.AiProviderStore
import com.glitchik.app.ai.AiProvidersPanel
import com.glitchik.app.lyrics.LrcLineUi
import com.glitchik.app.lyrics.SynchronizedLyricsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import org.json.JSONObject

enum class GdExtraModule(val title: String) {
    UI_BUILDER("UI Builder"),
    AI_HUB("AI Hub"),
    LYRICS("Текст (LRC)")
}

/**
 * Shared tools surface for the alternative GdShell.
 *
 * UI Builder edits the same UiBuilderConfig that MainActivity persists.
 * AI Hub and AI Studio share one encrypted provider configuration.
 * Lyrics are parsed from user-selected local LRC files and can seek the player.
 */
@Composable
fun GdShellToolsSheet(
    uiBuilderConfig: UiBuilderConfig,
    onUiBuilderChange: (UiBuilderConfig) -> Unit,
    currentTrackTitle: String,
    currentArtist: String,
    trackKey: String,
    lyrics: List<LrcLineUi>,
    onLyricsChange: (List<LrcLineUi>) -> Unit,
    currentPositionMs: Long,
    onSeekTo: (Long) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val aiStore = remember(context) { AiProviderStore(context.applicationContext) }
    var aiConfig by remember(aiStore) {
        mutableStateOf(runCatching { aiStore.load() }.getOrNull())
    }
    var activeTabIndex by rememberSaveable { mutableStateOf(GdExtraModule.UI_BUILDER.ordinal) }
    val activeTab = GdExtraModule.entries[activeTabIndex.coerceIn(0, GdExtraModule.entries.lastIndex)]

    Column(
        modifier = Modifier.fillMaxWidth().heightIn(min = 380.dp, max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        PrimaryTabRow(selectedTabIndex = activeTab.ordinal) {
            GdExtraModule.entries.forEach { module ->
                Tab(
                    selected = activeTab == module,
                    onClick = { activeTabIndex = module.ordinal },
                    text = { Text(module.title) },
                    icon = {
                        Icon(
                            imageVector = when (module) {
                                GdExtraModule.UI_BUILDER -> Icons.Rounded.Tune
                                GdExtraModule.AI_HUB -> Icons.Rounded.AutoAwesome
                                GdExtraModule.LYRICS -> Icons.Rounded.Lyrics
                            },
                            contentDescription = null
                        )
                    }
                )
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                GdExtraModule.UI_BUILDER -> Column(
                    modifier = Modifier.fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UiBuilderStudioPanel(
                        config = uiBuilderConfig,
                        onConfigChange = onUiBuilderChange
                    )
                    HorizontalDivider()
                    UiBuilderAiStudioPanel(
                        currentConfig = uiBuilderConfig,
                        aiConfig = aiConfig,
                        onConfigApplied = onUiBuilderChange
                    )
                }

                GdExtraModule.AI_HUB -> Column(
                    modifier = Modifier.fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    AiProvidersPanel(
                        store = aiStore,
                        initialConfig = aiConfig,
                        onConfigChanged = { aiConfig = it }
                    )
                }

                GdExtraModule.LYRICS -> SynchronizedLyricsScreen(
                    trackTitle = currentTrackTitle,
                    artistName = currentArtist,
                    trackKey = trackKey,
                    lines = lyrics,
                    onLinesChanged = onLyricsChange,
                    currentPositionMs = currentPositionMs,
                    onSeekTo = onSeekTo,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun UiBuilderStudioPanel(
    config: UiBuilderConfig,
    onConfigChange: (UiBuilderConfig) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    UiBuilderPanel(
        config = config,
        accent = scheme.primary,
        surfaceColor = scheme.surfaceVariant,
        textColor = scheme.onSurface,
        mutedColor = scheme.onSurfaceVariant,
        borderColor = scheme.outlineVariant,
        onChange = onConfigChange
    )
}

@Composable
fun UiBuilderAiStudioPanel(
    currentConfig: UiBuilderConfig,
    aiConfig: AiProviderConfig?,
    onConfigApplied: (UiBuilderConfig) -> Unit
) {
    val scope = rememberCoroutineScope()
    var request by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("Опиши, как должен выглядеть интерфейс.") }
    var busy by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("AI Studio", style = MaterialTheme.typography.titleLarge)
        Text(
            if (aiConfig == null) {
                "Сначала подключи модель во вкладке AI Hub. AI Studio применяет только проверенные параметры интерфейса."
            } else {
                "Модель: ${aiConfig.name} · ${aiConfig.model}. Результат будет проверен и ограничен допустимыми значениями."
            },
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = request,
            onValueChange = { request = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 5,
            label = { Text("Например: компактный интерфейс с круглыми обложками") }
        )
        Button(
            enabled = !busy && aiConfig != null && request.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val provider = aiConfig ?: return@Button
                val userRequest = request.trim()
                val baseline = currentConfig
                scope.launch {
                    busy = true
                    status = "AI подготавливает параметры…"
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            val response = AiProviderClient(provider).complete(
                                prompt = """
                                    Настрой параметры оригинального музыкального приложения Glitchik.
                                    Запрос пользователя: $userRequest

                                    Верни только один JSON-объект без Markdown и пояснений.
                                    Поля:
                                    cornerRadiusDp: число от 8 до 36;
                                    densityScale: число от 0.82 до 1.22;
                                    navigationStyle: MATERIAL_BAR, FLOATING_DOCK или MINIMAL;
                                    artworkShape: ROUNDED, CIRCLE или SQUARE;
                                    compactMiniPlayer: boolean;
                                    showMascot: boolean.
                                    Не добавляй другие поля.
                                """.trimIndent(),
                                system = "Ты настраиваешь только параметры интерфейса. Не возвращай код, команды, ссылки или секреты. Ответ — валидный JSON."
                            )
                            parseUiBuilderConfig(response, baseline)
                        }
                    }
                    result.onSuccess {
                        onConfigApplied(it)
                        status = "Настройки применены и переданы в основное хранилище."
                    }
                    result.onFailure {
                        status = "Не удалось применить ответ: ${it.message ?: "неверный формат"}"
                    }
                    busy = false
                }
            }
        ) {
            if (busy) CircularProgressIndicator()
            else Text("Создать и применить")
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
}

private fun parseUiBuilderConfig(response: String, baseline: UiBuilderConfig): UiBuilderConfig {
    val start = response.indexOf('{')
    val end = response.lastIndexOf('}')
    require(start >= 0 && end > start) { "Модель не вернула JSON-объект" }
    val json = JSONObject(response.substring(start, end + 1))

    val navigation = UiNavigationStyle.entries.firstOrNull {
        it.name.equals(json.optString("navigationStyle"), ignoreCase = true)
    } ?: baseline.navigationStyle
    val artwork = UiArtworkShape.entries.firstOrNull {
        it.name.equals(json.optString("artworkShape"), ignoreCase = true)
    } ?: baseline.artworkShape

    return baseline.copy(
        cornerRadiusDp = json.optDouble("cornerRadiusDp", baseline.cornerRadiusDp.toDouble())
            .toFloat().coerceIn(8f, 36f),
        densityScale = json.optDouble("densityScale", baseline.densityScale.toDouble())
            .toFloat().coerceIn(0.82f, 1.22f),
        navigationStyle = navigation,
        artworkShape = artwork,
        compactMiniPlayer = json.optBoolean("compactMiniPlayer", baseline.compactMiniPlayer),
        showMascot = json.optBoolean("showMascot", baseline.showMascot)
    )
}
