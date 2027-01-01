package com.contentautomation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.contentautomation.ui.LunoText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import android.speech.tts.TextToSpeech
import java.util.Locale
import com.contentautomation.ContentAutomationApp
import com.contentautomation.data.db.entity.AiChatMessage
import com.contentautomation.ui.MainViewModel
import com.contentautomation.video.AiVideoServerClient
import com.contentautomation.video.AiChatTurn
import kotlinx.coroutines.launch

private data class AiChatLine(val text: String, val fromUser: Boolean)

/** Removes Markdown decoration and legacy branding from AI text before it is shown or spoken. */
private fun toPlainAiText(value: String): String {
    var text = value.replace("\r\n", "\n").replace("\r", "\n")
    text = text.replace(Regex("(?m)^\\s*[-*_]{3,}\\s*$"), "")
    text = text.replace(Regex("\\[([^\\]]+)]\\([^)]*\\)")) { it.groupValues[1] }
    text = text.replace(Regex("(?m)^\\s{0,3}#{1,6}\\s*"), "")
    text = text.replace(Regex("(?m)^\\s*>\\s?"), "")
    text = text.replace(Regex("(?m)^\\s*[-+*]\\s+"), "")
    text = text.replace(Regex("(?m)^\\s*\\d+[.)]\\s+"), "")
    text = text.replace(Regex("\\*{1,3}|_{1,3}|~~|\\x60{1,3}"), "")
    text = text.replace(Regex("[\\u200B-\\u200D\\uFEFF]"), "")
    text = text.replace(Regex("[ \\t]{2,}"), " ")
    text = text.replace(Regex("\\n[ \\t]+"), "\n")
    text = text.replace(Regex("\\n{3,}"), "\n\n")
    return text.replace(Regex("(?i)mu\\s*chi"), "LUNO").trim()
}

private val AiBg = Color(0xFFF9FAFB)
private val AiInk = Color(0xFF18181B)
private val AiMuted = Color(0xFF71717A)
private val AiLine = Color(0xFFE4E4E7)

@Composable
fun AiScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val speechPreferences = remember(context) {
        context.getSharedPreferences("luno_ai_speech", android.content.Context.MODE_PRIVATE)
    }
    var speechEnabled by remember {
        mutableStateOf(speechPreferences.getBoolean("enabled", false))
    }
    var speechReady by remember { mutableStateOf(false) }
    var pendingSpeech by remember { mutableStateOf<String?>(null) }
    val textToSpeech = remember(context) {
        TextToSpeech(context) { status ->
            speechReady = status == TextToSpeech.SUCCESS
        }
    }
    DisposableEffect(textToSpeech) {
        onDispose {
            textToSpeech.stop()
            textToSpeech.shutdown()
        }
    }
    val server = remember { AiVideoServerClient() }
    val app = context.applicationContext as ContentAutomationApp
    val chatDao = remember { app.database.aiChatDao() }
    val lines = remember { mutableStateListOf<AiChatLine>() }

    suspend fun appendLine(line: AiChatLine) {
        chatDao.insert(AiChatMessage(message = line.text, fromUser = line.fromUser))
        lines.add(line)
    }

    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(speechReady, speechEnabled, pendingSpeech) {
        val queuedReply = pendingSpeech
        if (speechReady && speechEnabled && queuedReply != null) {
            val languageStatus = textToSpeech.setLanguage(Locale.forLanguageTag("vi-VN"))
            if (languageStatus >= TextToSpeech.LANG_AVAILABLE) {
                textToSpeech.speak(
                    queuedReply,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "luno_reply_${System.currentTimeMillis()}"
                )
            }
            pendingSpeech = null
        }
    }

    LaunchedEffect(Unit) {
        val savedMessages = runCatching { chatDao.getAll() }.getOrElse { emptyList() }
        lines.clear()
        val normalizedMessages = savedMessages.map { message ->
            if (message.fromUser) message else message.copy(message = toPlainAiText(message.message))
        }
        normalizedMessages.zip(savedMessages).forEach { (clean, original) ->
            if (clean.message != original.message) {
                chatDao.updateMessageText(original.id, clean.message)
            }
        }
        lines.addAll(normalizedMessages.map { AiChatLine(it.message, it.fromUser) })
    }

    fun submitPrompt() {
        val prompt = input.trim()
        if (prompt.isEmpty() || busy) return
        input = ""
        busy = true
        scope.launch {
            try {
                appendLine(AiChatLine(prompt, true))
                val chatHistory = lines.dropLast(1).takeLast(12).map {
                    AiChatTurn(if (it.fromUser) "user" else "assistant", it.text)
                }
                val geminiKey = vm.getSavedApiKeys()["gemini"]
                    ?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Chưa cấu hình Gemini API key. Hãy vào Cài đặt để nhập khóa API.")
                val reply = toPlainAiText(server.sendGeminiChat(prompt, geminiKey, chatHistory))
                appendLine(AiChatLine(reply, false))
                if (speechEnabled) {
                    if (speechReady) {
                        val languageStatus = textToSpeech.setLanguage(Locale.forLanguageTag("vi-VN"))
                        if (languageStatus >= TextToSpeech.LANG_AVAILABLE) {
                            textToSpeech.speak(
                                reply,
                                TextToSpeech.QUEUE_FLUSH,
                                null,
                                "luno_reply_${System.currentTimeMillis()}"
                            )
                        }
                    } else {
                        pendingSpeech = reply
                    }
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                val diagnostic = error.message ?: error.javaClass.simpleName
                vm.reportAiIssue("Gemini AI gặp sự cố", diagnostic)
                appendLine(
                    AiChatLine(
                        "Gemini chưa thể phản hồi. Chi tiết: ${diagnostic.take(350)}",
                        false
                    )
                )
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(AiBg),
        verticalArrangement = Arrangement.Top
    ) {
        // Header 52dp, trắng, đường phân cách mảnh.
        Box(
            modifier = Modifier.fillMaxWidth().height(52.dp)
                .background(Color.White)
                .border(width = 0.dp, color = Color.Transparent)
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).align(Alignment.BottomCenter).background(AiLine))
            Text(
                text = "LUNO AI",
                modifier = Modifier.align(Alignment.Center),
                color = AiInk,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = {
                    speechEnabled = !speechEnabled
                    speechPreferences.edit().putBoolean("enabled", speechEnabled).apply()
                    if (!speechEnabled) {
                        pendingSpeech = null
                        textToSpeech.stop()
                    }
                },
                modifier = Modifier.align(Alignment.CenterEnd).size(48.dp)
            ) {
                Icon(
                    if (speechEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                    contentDescription = if (speechEnabled) "Tắt giọng nói" else "Bật giọng nói",
                    tint = if (speechEnabled) Color(0xFF16A34A) else AiMuted,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = {
                    if (!busy) scope.launch {
                        runCatching { chatDao.deleteAll() }
                            .onSuccess { lines.clear() }
                            .onFailure {
                                vm.reportAiIssue("Không xóa được lịch sử chat", it.message ?: it.javaClass.simpleName)
                            }
                    }
                },
                enabled = !busy,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 44.dp).size(48.dp)
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Xóa lịch sử chat",
                    tint = AiMuted,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        if (lines.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(54.dp).clip(CircleShape)
                        .background(Color.White).border(1.dp, AiLine, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = AiInk, modifier = Modifier.size(25.dp))
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "Tôi có thể giúp gì cho bạn hôm nay?",
                    color = AiInk,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                listOf("Tải video từ đường dẫn", "Kiểm tra trạng thái quét", "Giúp tôi sử dụng LUNO").forEach { suggestion ->
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(1.dp, AiLine, RoundedCornerShape(8.dp))
                            .clickable(enabled = !busy) {
                                input = when (suggestion) {
                                    "Tải video từ đường dẫn" -> "Tôi muốn tải video từ đường dẫn: "
                                    "Kiểm tra trạng thái quét" -> "Kiểm tra trạng thái quét hiện tại"
                                    else -> "Hướng dẫn tôi sử dụng LUNO"
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(suggestion, color = AiInk, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                lines.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(if (line.fromUser) 0.88f else 0.94f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (line.fromUser) Color(0xFFF1F1F3) else Color.White)
                                .border(1.dp, AiLine, RoundedCornerShape(14.dp))
                                .padding(horizontal = 13.dp, vertical = 11.dp)
                        ) {
                            Text(line.text, color = AiInk, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                }
                if (busy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = AiMuted)
                        Text("Đang suy nghĩ…", color = AiMuted, fontSize = 12.sp)
                    }
                }
            }
        }

        // Thanh nhập liệu tích hợp nút gửi bên trong.
        Row(
            modifier = Modifier.fillMaxWidth().background(AiBg)
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFD4D4D8), RoundedCornerShape(24.dp))
                    .padding(start = 16.dp, end = 7.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (input.isEmpty()) {
                        Text("Nhắn tin hoặc dán link...", color = Color(0xFFA1A1AA), fontSize = 13.sp, maxLines = 1)
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = AiInk, fontSize = 14.sp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.size(32.dp).clip(CircleShape)
                        .background(if (input.isNotBlank() && !busy) AiInk else Color(0xFFA1A1AA))
                        .clickable(enabled = input.isNotBlank() && !busy) { submitPrompt() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Gửi tin nhắn", tint = Color.White, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}
