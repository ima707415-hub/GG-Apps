package com.ggapps.ai

import android.os.Bundle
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

private val Bg = Color(0xFF0B1110)
private val Panel = Color(0xFF151F1C)
private val Green = Color(0xFF42D392)
private val Ink = Color(0xFFEAF4EF)
private val Muted = Color(0xFF91A69B)

private enum class Mode(val label: String, val hint: String) {
    CHAT("Чат", "Спроси что-нибудь у GG AI..."),
    SEARCH("Поиск", "Что найти в интернете?"),
    IMAGE("Изображения", "Опиши изображение, которое хочешь создать...")
}
private data class ChatMessage(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GGAIApp() }
    }
}

@Composable
private fun GGAIApp() {
    var mode by remember { mutableStateOf(Mode.CHAT) }
    var prompt by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf(ChatMessage("Привет! Я GG AI. Выбери режим и напиши, чем помочь.", false))) }
    var notice by remember { mutableStateOf("Прототип интерфейса · Qwen 3.5 будет подключён через защищённый API") }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Green,
        onPrimary = Bg, onBackground = Ink, onSurface = Ink
    )) {
        Column(
            Modifier.fillMaxSize().background(Bg).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Green), contentAlignment = Alignment.Center) {
                    Text("GG", color = Bg, fontWeight = FontWeight.Black, fontSize = 17.sp)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("GG AI", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text("by 777GDONLINE", color = Muted, fontSize = 11.sp)
                }
                Text("Qwen 3.5", color = Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Mode.values().forEach { item ->
                    val selected = mode == item
                    TextButton(
                        onClick = { mode = item },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = if (selected) Color(0xFF244637) else Color.Transparent,
                            contentColor = if (selected) Green else Muted
                        )
                    ) {
                        Text(item.label, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }

            Card(
                Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(20.dp)
            ) {
                if (mode == Mode.IMAGE) {
                    Column(
                        Modifier.fillMaxSize().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("✦", color = Green, fontSize = 54.sp)
                        Text("Генерация изображений", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Опиши идею в поле ниже. Подключение модели изображений появится в следующей версии.", color = Muted, fontSize = 13.sp)
                    }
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
                                    Text(message.text, color = Ink, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }

            Text(notice, color = Muted, fontSize = 10.sp)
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
                            if (prompt.isEmpty()) Text(mode.hint, color = Muted, fontSize = 13.sp)
                            inner()
                        }
                    }
                )
                Button(
                    onClick = {
                        val text = prompt.trim()
                        if (text.isNotEmpty()) {
                            if (mode == Mode.CHAT) {
                                messages = messages + ChatMessage(text, true) + ChatMessage(
                                    "Это демонстрационный экран. Подключение Qwen 3.5 ещё не настроено — для реальных ответов нужен API и защищённое хранение ключа.",
                                    false
                                )
                            } else {
                                notice = if (mode == Mode.SEARCH) "Поиск будет подключён через поисковый API." else "Генерация будет подключена через модель изображений."
                            }
                            prompt = ""
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Bg),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) { Text(if (mode == Mode.IMAGE) "Создать" else "Отправить", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}