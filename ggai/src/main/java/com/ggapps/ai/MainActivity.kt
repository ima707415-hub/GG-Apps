package com.ggapps.ai

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arm.aichat.AiChat
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val MODEL_FILE = "Qwen3.5-0.8B-Q4_0.gguf"
private const val MODEL_URL = "https://huggingface.co/ggml-org/Qwen3.5-0.8B-GGUF/resolve/main/Qwen3.5-0.8B-Q4_0.gguf?download=true"
private const val SYSTEM_PROMPT = "Ты GG AI — полезный русскоязычный ИИ-ассистент. Отвечай ясно, доброжелательно и по делу."

private val Bg = Color(0xFF0B1110)
private val Panel = Color(0xFF151F1C)
private val Green = Color(0xFF42D392)
private val Ink = Color(0xFFEAF4EF)
private val Muted = Color(0xFF91A69B)

private enum class Mode(val label: String) { CHAT("Чат"), IMAGE("Изображения") }
private data class ChatMessage(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GGAIApp() }
    }
}

@Composable
private fun GGAIApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val engine = remember { AiChat.getInferenceEngine(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf(ChatMessage("Привет! Я GG AI. Сначала загрузи локальную модель Qwen, затем можно общаться без интернета.", false)) }
    var mode by remember { mutableStateOf(Mode.CHAT) }
    var prompt by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("Модель ещё не загружена · около 563 МБ · загрузка по Wi‑Fi") }
    var modelReady by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var downloadId by remember { mutableLongStateOf(-1L) }
    var completedDownloadId by remember { mutableLongStateOf(-1L) }
    val modelFile = remember(context) {
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), MODEL_FILE)
    }
    val downloadManager = remember(context) {
        context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                if (id > 0L) completedDownloadId = id
            }
        }
        context.registerReceiver(
            receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            Context.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    var previousMode by remember { mutableStateOf(Mode.CHAT) }

    LaunchedEffect(mode) {
        val oldMode = previousMode
        previousMode = mode
        if (modelReady && oldMode != mode) {
            if (mode == Mode.IMAGE) {
                withContext(Dispatchers.IO) { engine.cleanUp() }
            } else if (oldMode == Mode.IMAGE) {
                try {
                    withContext(Dispatchers.IO) {
                        engine.loadModel(modelFile.absolutePath)
                        engine.setSystemPrompt(SYSTEM_PROMPT)
                    }
                    notice = "Qwen 3.5 0.8B готова · чат работает офлайн"
                } catch (e: Exception) {
                    notice = "Не удалось снова загрузить Qwen: ${e.message ?: "ошибка"}"
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (modelFile.exists() && modelFile.length() > 100_000_000L) {
            busy = true
            notice = "Найдена модель. Загружаю в память телефона…"
            try {
                engine.loadModel(modelFile.absolutePath)
                engine.setSystemPrompt(SYSTEM_PROMPT)
                modelReady = true
                notice = "Qwen 3.5 0.8B готова · чат работает офлайн"
            } catch (e: Exception) {
                notice = "Не удалось открыть модель: ${e.message ?: "ошибка"}"
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(completedDownloadId, downloadId) {
        if (completedDownloadId > 0L && completedDownloadId == downloadId) {
            val cursor = downloadManager.query(DownloadManager.Query().setFilterById(downloadId))
            val status = try {
                if (cursor.moveToFirst()) cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                else DownloadManager.STATUS_FAILED
            } finally {
                cursor.close()
            }
            if (status == DownloadManager.STATUS_SUCCESSFUL && modelFile.exists()) {
                busy = true
                notice = "Модель скачана. Загружаю Qwen…"
                try {
                    engine.loadModel(modelFile.absolutePath)
                    engine.setSystemPrompt(SYSTEM_PROMPT)
                    modelReady = true
                    notice = "Qwen 3.5 0.8B готова · чат работает офлайн"
                } catch (e: Exception) {
                    notice = "Ошибка загрузки модели: ${e.message ?: "неизвестная ошибка"}"
                } finally {
                    busy = false
                }
            } else {
                notice = "Загрузка модели не завершилась. Проверь интернет и свободное место."
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Green,
        onPrimary = Bg, onBackground = Ink, onSurface = Ink
    )) {
        Column(
            Modifier.fillMaxSize().background(Bg).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Green), contentAlignment = Alignment.Center) {
                    Text("GG", color = Bg, fontWeight = FontWeight.Black, fontSize = 17.sp)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("GG AI", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text("by 777GDONLINE · локальный ИИ", color = Muted, fontSize = 11.sp)
                }
                Text("Qwen 3.5", color = Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Mode.values().forEach { item ->
                    val selected = mode == item
                    TextButton(
                        enabled = !busy,
                        onClick = { mode = item },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = if (selected) Color(0xFF244637) else Color.Transparent,
                            contentColor = if (selected) Green else Muted
                        )
                    ) { Text(item.label, fontSize = 12.sp) }
                }
            }

            Card(
                Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(20.dp)
            ) {
                if (mode == Mode.IMAGE) {
                    ImageGeneratorScreen(
                        onTranslatePrompt = { userText ->
                            if (!modelFile.exists() || modelFile.length() < 100_000_000L) {
                                userText
                            } else {
                                withContext(Dispatchers.IO) {
                                    var loaded = false
                                    try {
                                        engine.loadModel(modelFile.absolutePath)
                                        loaded = true
                                        engine.setSystemPrompt(
                                            "You are a precise Russian-to-English translator for image-generation prompts. " +
                                                "Translate the user's description into clear, natural English. Preserve the exact subject, " +
                                                "gender, number of people and animals, action, objects, and setting. Never change a man into a woman " +
                                                "or a woman into a man. Do not add new subjects. Output only the English prompt, with no explanation."
                                        )
                                        val translated = StringBuilder()
                                        engine.sendUserPrompt(
                                            "Translate this image description into English:\\n$userText",
                                            128
                                        ).collect { token -> translated.append(token) }
                                        translated.toString().trim().ifBlank { userText }
                                    } finally {
                                        if (loaded) engine.cleanUp()
                                    }
                                }
                            }
                        }
                    )
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(messages) { message ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                            ) {
                                Column(
                                    Modifier.widthIn(max = 300.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (message.fromUser) Color(0xFF244637) else Color(0xFF202C27))
                                        .padding(12.dp)
                                ) {
                                    Text(if (message.fromUser) "Ты" else "GG AI", color = if (message.fromUser) Green else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(message.text.ifBlank { "…" }, color = Ink, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(notice, color = Muted, fontSize = 10.sp)
                    Text("Модель хранится на устройстве; сообщения не отправляются на сервер.", color = Muted, fontSize = 9.sp)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = !busy && !modelReady && downloadId < 0L,
                    onClick = {
                        if (modelFile.exists() && modelFile.length() > 100_000_000L) {
                            scope.launch {
                                busy = true
                                notice = "Загружаю модель…"
                                try {
                                    engine.loadModel(modelFile.absolutePath)
                                    engine.setSystemPrompt(SYSTEM_PROMPT)
                                    modelReady = true
                                    notice = "Qwen 3.5 0.8B готова · чат работает офлайн"
                                } catch (e: Exception) {
                                    notice = "Ошибка: ${e.message ?: "не удалось загрузить модель"}"
                                } finally { busy = false }
                            }
                        } else {
                            try {
                                val request = DownloadManager.Request(Uri.parse(MODEL_URL))
                                    .setTitle("GG AI · Qwen 3.5 0.8B")
                                    .setDescription("Загрузка локальной языковой модели, около 563 МБ")
                                    .setAllowedOverMetered(false)
                                    .setAllowedOverRoaming(false)
                                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                    .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, MODEL_FILE)
                                downloadId = downloadManager.enqueue(request)
                                notice = "Загрузка началась. Подключись к Wi‑Fi; можно свернуть приложение."
                            } catch (e: Exception) {
                                notice = "Не удалось начать загрузку: ${e.message ?: "ошибка"}"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Bg),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(if (modelReady) "Готово" else if (busy) "Подожди…" else if (downloadId > 0L) "Загрузка…" else "Загрузить Qwen", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 14.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Green),
                    decorationBox = { inner ->
                        Box {
                            if (prompt.isEmpty()) Text("Напиши сообщение GG AI…", color = Muted, fontSize = 13.sp)
                            inner()
                        }
                    }
                )
                Button(
                    enabled = modelReady && !busy && mode == Mode.CHAT && prompt.isNotBlank(),
                    onClick = {
                        val text = prompt.trim()
                        if (text.isNotEmpty()) {
                            prompt = ""
                            messages.add(ChatMessage(text, true))
                            messages.add(ChatMessage("", false))
                            val answerIndex = messages.lastIndex
                            busy = true
                            scope.launch {
                                try {
                                    engine.sendUserPrompt(text, 256).collect { token ->
                                        val old = messages[answerIndex]
                                        messages[answerIndex] = old.copy(text = old.text + token)
                                    }
                                    if (messages[answerIndex].text.isBlank()) {
                                        messages[answerIndex] = ChatMessage("Модель не вернула текст. Попробуй ещё раз.", false)
                                    }
                                } catch (e: Exception) {
                                    messages[answerIndex] = ChatMessage("Ошибка генерации: ${e.message ?: "неизвестная ошибка"}", false)
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Bg),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) { Text("Отправить", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
