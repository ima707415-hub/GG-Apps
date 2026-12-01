package com.ggapps.ai

import android.app.ActivityManager
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val SDXS_FILE = "sdxs-512-tinySDdistilled_Q8_0.gguf"
private const val SDXS_URL = "https://huggingface.co/concedo/sdxs-512-tinySDdistilled-GGUF/resolve/3144d898d61492f8382ffcabec055733fc5b2a0e/sdxs-512-tinySDdistilled_Q8_0.gguf?download=true"

@Composable
internal fun ImageGeneratorScreen(
    onTranslatePrompt: (suspend (String) -> String)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val green = Color(0xFF42D392)
    val ink = Color(0xFFEAF4EF)
    val muted = Color(0xFF91A69B)
    val panel = Color(0xFF202C27)
    val modelFile = remember(context) {
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), SDXS_FILE)
    }
    val downloadManager = remember(context) {
        context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    }
    var prompt by remember { mutableStateOf("") }
    var modelReady by remember { mutableStateOf(modelFile.exists() && modelFile.length() > 500_000_000L) }
    var downloadId by remember { mutableLongStateOf(-1L) }
    var completedId by remember { mutableLongStateOf(-1L) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(if (modelReady) "SDXS готова · генерация офлайн" else "Модель SDXS · около 683 МБ · загрузка один раз") }
    var resultPath by remember { mutableStateOf<String?>(null) }
    var resultBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                if (id > 0L) completedId = id
            }
        }
        context.registerReceiver(receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), Context.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }

    LaunchedEffect(completedId, downloadId) {
        if (completedId > 0L && completedId == downloadId) {
            val cursor = downloadManager.query(DownloadManager.Query().setFilterById(downloadId))
            val ok = try {
                cursor.moveToFirst() && cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) == DownloadManager.STATUS_SUCCESSFUL
            } finally { cursor.close() }
            if (ok && modelFile.exists() && modelFile.length() > 500_000_000L) {
                modelReady = true
                status = "SDXS скачана · можно создавать изображения офлайн"
            } else {
                status = "Загрузка не завершилась. Проверь интернет и свободное место."
                downloadId = -1L
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("✦", color = green, fontSize = 42.sp)
        Text("Генерация изображений", color = ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text("SDXS-512 Tiny · локальная модель 683 МБ · без API", color = muted, fontSize = 11.sp)
        Text(status, color = muted, fontSize = 11.sp)
        if (!modelReady) {
            Button(
                enabled = !busy && downloadId < 0L,
                onClick = {
                    try {
                        val request = DownloadManager.Request(Uri.parse(SDXS_URL))
                            .setTitle("GG AI · SDXS Image Model")
                            .setDescription("Загрузка модели генерации изображений · около 683 МБ")
                            .setAllowedOverMetered(false)
                            .setAllowedOverRoaming(false)
                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, SDXS_FILE)
                        downloadId = downloadManager.enqueue(request)
                        status = "Загрузка началась. Нужен Wi-Fi; можно свернуть приложение."
                    } catch (e: Exception) {
                        status = "Не удалось начать загрузку: ${e.message ?: "ошибка"}"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = green, contentColor = Color(0xFF0B1110))
            ) { Text(if (downloadId > 0L) "Загрузка…" else "Загрузить SDXS · 683 МБ") }
        }
        if (modelReady) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(panel).padding(14.dp)
            ) {
                BasicTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp),
                    textStyle = TextStyle(color = ink, fontSize = 14.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(green),
                    decorationBox = { inner ->
                        Box {
                            if (prompt.isEmpty()) Text("Опиши изображение, которое хочешь создать…", color = muted, fontSize = 13.sp)
                            inner()
                        }
                    }
                )
            }
            Button(
                enabled = !busy && prompt.isNotBlank(),
                onClick = {
                    val text = prompt.trim()
                    busy = true
                    status = if (onTranslatePrompt != null) {
                        "Перевожу описание на английский…"
                    } else {
                        "Создаю изображение на телефоне…"
                    }
                    resultBitmap = null
                    scope.launch {
                        try {
                            val imagePrompt = onTranslatePrompt?.invoke(text)?.ifBlank { text } ?: text
                            status = "Генерирую изображение на телефоне. Это может занять несколько минут…"
                            val output = withContext(Dispatchers.IO) {
                                val memory = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                                val memoryInfo = ActivityManager.MemoryInfo()
                                memory.getMemoryInfo(memoryInfo)
                                if (memoryInfo.availMem < 900L * 1024L * 1024L) {
                                    throw IllegalStateException("Мало свободной оперативной памяти. Закрой другие приложения и повтори.")
                                }
                                val nativeDir = context.applicationInfo.nativeLibraryDir
                                val executable = File(nativeDir, "libsd.so")
                                if (!executable.exists()) throw IllegalStateException("В этой сборке ещё нет движка SDXS. Нужна сборка с native-модулем.")
                                val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "GG-AI")
                                outDir.mkdirs()
                                val out = File(outDir, "ggai_${System.currentTimeMillis()}.png")
                                val process = ProcessBuilder(
                                    executable.absolutePath,
                                    "-m", modelFile.absolutePath,
                                    "-p", imagePrompt,
                                    "-n", buildString {
                                        append("extra people, duplicate subjects, extra limbs, distorted anatomy, blurry, text, watermark")
                                        val lowerPrompt = imagePrompt.lowercase()
                                        if (lowerPrompt.contains("adult man") || lowerPrompt.contains("male person") || lowerPrompt.contains("man walking")) {
                                            append(", woman, girl, female person")
                                        } else if (lowerPrompt.contains("adult woman") || lowerPrompt.contains("female person") || lowerPrompt.contains("woman walking")) {
                                            append(", man, boy, male person")
                                        }
                                    },
                                    "--cfg-scale", "1",
                                    "--steps", "1",
                                    "-W", "512",
                                    "-H", "512",
                                    "-o", out.absolutePath
                                ).redirectErrorStream(true).start()
                                val log = process.inputStream.bufferedReader().use { it.readText() }
                                val code = process.waitFor()
                                if (code != 0 || !out.exists() || out.length() == 0L) {
                                    throw IllegalStateException(log.takeLast(700).ifBlank { "Код ошибки: $code" })
                                }
                                out
                            }
                            resultPath = output.absolutePath
                            resultBitmap = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(output.absolutePath) }
                            status = "Готово · сохранено в папке GG AI"
                        } catch (e: Exception) {
                            status = "Не получилось создать картинку: ${e.message ?: "ошибка"}"
                        } finally {
                            busy = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = green, contentColor = Color(0xFF0B1110))
            ) { Text(if (busy) "Создаю…" else "Создать изображение") }
            if (busy) {
                CircularProgressIndicator(color = green)
                Text("Не закрывай GG AI во время генерации.", color = muted, fontSize = 11.sp)
            }
        }
        resultBitmap?.let { bitmap ->
            Image(bitmap.asImageBitmap(), contentDescription = "Созданное изображение", modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)))
            Text("Файл: ${resultPath ?: ""}", color = muted, fontSize = 9.sp)
        }
        Text("Модель скачивается отдельно от APK. После загрузки интернет не нужен. Скорость и возможность запуска на Tecno Spark 20 ещё предстоит проверить.", color = muted, fontSize = 10.sp)
    }
}
