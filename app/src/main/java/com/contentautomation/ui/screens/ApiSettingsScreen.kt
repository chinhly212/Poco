package com.contentautomation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentautomation.ui.MainViewModel

private val ApiInk = Color(0xFF20252B)
private val ApiMuted = Color(0xFF626B75)
private val ApiBorder = Color(0xFFE2E5E8)
private val ApiTeal = Color(0xFF16A6A0)

@Composable
fun ApiSettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val providers = listOf(
        Triple("gemini", "Gemini API", "https://aistudio.google.com/app/apikey"),
        Triple("openrouter", "OpenRouter", "https://openrouter.ai/keys"),
        Triple("deepseek", "DeepSeek", "https://platform.deepseek.com/api_keys")
    )
    val uriHandler = LocalUriHandler.current
    val inputs = remember { mutableStateMapOf<String, String>() }
    val connectionStates by vm.apiConnectionStates.collectAsStateWithLifecycle()

    Column(
        Modifier.fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "Cấu hình API và mô hình AI",
                color = ApiInk,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Quay lại",
                color = ApiMuted,
                modifier = Modifier.clickable(onClick = onBack).padding(6.dp)
            )
        }

        providers.forEach { (id, title, keyUrl) ->
            val state = connectionStates[id]
            val saved = vm.hasSavedApiKey(id)
            val busy = state?.checking == true

            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.82f))
                    .border(1.dp, ApiBorder, RoundedCornerShape(16.dp))
                    .padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(title, color = ApiInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (saved && state?.connected != false) "Đã lưu khóa" else "Chưa lưu khóa",
                    color = if (saved && state?.connected != false) ApiTeal else ApiMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                OutlinedTextField(
                    value = inputs[id].orEmpty(),
                    onValueChange = { inputs[id] = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Nhập API key") },
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp)
                )
                Text(
                    "Nhấn vào đây để lấy key",
                    color = ApiTeal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { uriHandler.openUri(keyUrl) }.padding(vertical = 3.dp)
                )
                Button(
                    onClick = { vm.validateAndSaveApi(id, inputs[id].orEmpty()) },
                    enabled = !inputs[id].isNullOrBlank() && !busy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (busy) CircularProgressIndicator()
                    else Text("Lưu khóa")
                }
                if (state != null && !state.checking && !state.connected && state.message.isNotBlank()) {
                    Text(state.message, color = Color(0xFFB42318), fontSize = 11.sp)
                }
            }
        }
    }
}
