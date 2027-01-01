// Lucian UX/UI Prompt #448 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#448
package com.contentautomation.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.contentautomation.ui.LunoLanguage

@Composable
fun LunoLanguagePicker(
    selected: LunoLanguage,
    onSelected: (LunoLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    val accessibilityDescription = when (selected) {
        LunoLanguage.VIETNAMESE -> "Ngôn ngữ: Tiếng Việt. Mở danh sách ngôn ngữ"
        LunoLanguage.ENGLISH -> "Language: English. Open language choices"
        LunoLanguage.CHINESE -> "语言：简体中文。打开语言选项"
    }
    val selectedLabel = when (selected) {
        LunoLanguage.VIETNAMESE -> "Đã chọn"
        LunoLanguage.ENGLISH -> "Selected"
        LunoLanguage.CHINESE -> "已选择"
    }
    var expanded by remember { mutableStateOf(false) }
    var spinCount by remember { mutableStateOf(0) }
    val rotation by animateFloatAsState(
        targetValue = spinCount * 360f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "languageGlobeRotation"
    )

    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        Row(
            modifier = Modifier
                .animateContentSize(
                    animationSpec = if (reduceMotion) snap()
                    else spring(dampingRatio = 0.72f, stiffness = 360f)
                )
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFFF1F3F5))
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics {
                    contentDescription = accessibilityDescription
                }
                .padding(start = 9.dp, end = 11.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Outlined.Language,
                contentDescription = null,
                tint = Color(0xFF3986C8),
                modifier = Modifier.size(19.dp).graphicsLayer { rotationZ = rotation }
            )
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    if (reduceMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith
                            (fadeOut() + scaleOut(targetScale = 0.92f)) using SizeTransform(clip = false)
                    }
                },
                label = "languageLabel"
            ) { language ->
                Text(
                    language.nativeName,
                    fontSize = 11.sp,
                    color = Color(0xFF18181B),
                    maxLines = 1
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            LunoLanguage.values().forEach { language ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(language.nativeName, modifier = Modifier.weight(1f))
                            if (language == selected) {
                                Icon(Icons.Outlined.Check, contentDescription = selectedLabel, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        if (language != selected) spinCount++
                        onSelected(language)
                    }
                )
            }
        }
    }
}
