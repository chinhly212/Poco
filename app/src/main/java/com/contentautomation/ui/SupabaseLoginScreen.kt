// Lucian UX/UI Prompt #403 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#403
package com.contentautomation.ui

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contentautomation.data.remote.SupabaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@Composable
fun SupabaseLoginScreen(
    auth: SupabaseAuth,
    onSignedIn: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val page = colors.background
    val surface = colors.surface
    val ink = colors.onSurface
    val muted = colors.onSurfaceVariant
    val accent = colors.primary
    val danger = MaterialTheme.colorScheme.error
    val mint = Color(0xFF119C72)
    val line = colors.outline.copy(alpha = 0.32f)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val passwordFocusRequester = remember { FocusRequester() }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var emailFocused by remember { mutableStateOf(false) }
    var passwordFocused by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val motionEnabled = remember {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled()
    }
    val buttonWidth by animateDpAsState(
        targetValue = if (busy || success) 48.dp else 280.dp,
        animationSpec = tween(if (motionEnabled) 550 else 1),
        label = "login-button-width"
    )
    val buttonRadius by animateDpAsState(
        targetValue = if (busy || success) 24.dp else 14.dp,
        animationSpec = tween(if (motionEnabled) 450 else 1),
        label = "login-button-radius"
    )
    val emailUnderline by animateFloatAsState(
        targetValue = if (emailError) 1f else 0f,
        animationSpec = tween(if (motionEnabled) 500 else 1),
        label = "email-error-underline"
    )
    val passwordUnderline by animateFloatAsState(
        targetValue = if (passwordError) 1f else 0f,
        animationSpec = tween(if (motionEnabled) 500 else 1),
        label = "password-error-underline"
    )

    fun showAuthError(error: Throwable): String {
        val cause = generateSequence(error) { it.cause }.toList()
        if (cause.any { it is UnknownHostException || it is ConnectException || it is SocketTimeoutException || it is IOException }) {
            return "Vui lòng kết nối Internet rồi thử lại."
        }
        val raw = cause.mapNotNull { it.message }.joinToString(" ").lowercase()
        return when {
            raw.contains("invalid login credentials") ||
                raw.contains("invalid credentials") ||
                raw.contains("invalid password") ->
                "Email hoặc mật khẩu không chính xác."
            raw.contains("email not confirmed") ->
                "Email chưa được xác nhận. Vui lòng kiểm tra hộp thư."
            raw.contains("user already registered") ->
                "Email này đã được đăng ký. Hãy đăng nhập."
            raw.contains("password should be") || raw.contains("password is too short") ->
                "Mật khẩu chưa đáp ứng yêu cầu. Vui lòng kiểm tra lại."
            raw.contains("rate limit") || raw.contains("too many requests") ->
                "Bạn thao tác quá nhanh. Vui lòng chờ một lúc rồi thử lại."
            raw.contains("network") || raw.contains("connection") || raw.contains("timeout") ->
                "Không thể kết nối máy chủ. Vui lòng kiểm tra Internet."
            else -> "Không thể xác thực tài khoản lúc này. Vui lòng thử lại."
        }
    }

    fun submit() {
        if (busy || success) return
        val cleanEmail = email.trim()
        emailError = !Regex("""\S+@\S+\.\S+""").matches(cleanEmail)
        passwordError = password.isBlank()
        if (emailError || passwordError) {
            message = if (emailError) "Vui lòng nhập địa chỉ email hợp lệ." else "Vui lòng nhập mật khẩu."
            return
        }
        focusManager.clearFocus()
        message = ""
        busy = true
        emailError = false
        passwordError = false
        scope.launch {
            val result = runCatching {
                if (isSignUp) auth.signUp(cleanEmail, password)
                else auth.signIn(cleanEmail, password)
            }.getOrElse { Result.failure(it) }
            busy = false
            result.onSuccess { session ->
                if (session != null) {
                    success = true
                    if (!motionEnabled) {
                        onSignedIn()
                    } else {
                        delay(550)
                        onSignedIn()
                    }
                } else {
                    message = "Đã tạo tài khoản. Vui lòng kiểm tra email để xác nhận, sau đó đăng nhập."
                }
            }.onFailure { error ->
                message = showAuthError(error)
                val isEmailIssue = message.contains("email", ignoreCase = true) &&
                    !message.contains("mật khẩu", ignoreCase = true)
                if (isEmailIssue) emailError = true else passwordError = true
                if (motionEnabled) {
                    shake.snapTo(0f)
                    shake.animateTo(
                        targetValue = 0f,
                        animationSpec = keyframes {
                            durationMillis = 450
                            -7f at 68
                            6f at 158
                            -4f at 248
                            2f at 338
                            0f at 450
                        }
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(page).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isSignUp) "Tạo tài khoản MuChi" else "Đăng nhập MuChi",
            color = ink,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(9.dp))
        Text(
            text = if (isSignUp) "Đăng ký bằng email của bạn" else "Đăng nhập để tiếp tục sử dụng MuChi",
            color = muted,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(28.dp))

        Column(
            modifier = Modifier.width(280.dp).graphicsLayer { translationX = shake.value }
        ) {
            AuthInputField(
                value = email,
                onValueChange = { email = it; emailError = false; message = "" },
                label = "Email",
                focused = emailFocused,
                onFocusChanged = { emailFocused = it },
                isError = emailError,
                underlineScale = emailUnderline,
                surface = surface,
                ink = ink,
                muted = muted,
                line = line,
                danger = danger,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                visualTransformation = VisualTransformation.None,
                contentDescription = "Địa chỉ email",
                motionEnabled = motionEnabled,
                onImeAction = { passwordFocusRequester.requestFocus() }
            )
            Spacer(Modifier.height(10.dp))
            AuthInputField(
                value = password,
                onValueChange = { password = it; passwordError = false; message = "" },
                label = "Mật khẩu",
                focused = passwordFocused,
                onFocusChanged = { passwordFocused = it },
                isError = passwordError,
                underlineScale = passwordUnderline,
                surface = surface,
                ink = ink,
                muted = muted,
                line = line,
                danger = danger,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                contentDescription = "Mật khẩu",
                motionEnabled = motionEnabled,
                focusRequester = passwordFocusRequester,
                trailing = {
                    Box(
                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(9.dp))
                            .clickable(
                                role = androidx.compose.ui.semantics.Role.Button,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { showPassword = !showPassword }
                            .semantics {
                                contentDescription = if (showPassword) "Ẩn mật khẩu" else "Hiện mật khẩu"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                onImeAction = { submit() }
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                color = danger,
                fontSize = 12.sp,
                modifier = Modifier.height(if (message.isBlank()) 24.dp else 40.dp)
                    .padding(start = 4.dp, top = 5.dp)
                    .semantics { if (message.isNotBlank()) error(message) }
            )
            Box(
                modifier = Modifier.width(buttonWidth).height(48.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(buttonRadius))
                    .background(if (success) mint else ink)
                    .clickable(
                        enabled = !busy && !success,
                        role = androidx.compose.ui.semantics.Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { submit() }
                    .semantics {
                        contentDescription = when {
                            success -> "Đăng nhập thành công"
                            busy -> "Đang xác thực"
                            else -> if (isSignUp) "Đăng ký" else "Đăng nhập"
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = surface,
                        strokeWidth = 2.dp
                    )
                } else if (success) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = if (isSignUp) "Đăng ký" else "Đăng nhập",
                        color = colors.surface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        TextButton(
            enabled = !busy && !success,
            onClick = {
                isSignUp = !isSignUp
                message = ""
                emailError = false
                passwordError = false
                showPassword = false
            }
        ) {
            Text(
                text = if (isSignUp) "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký",
                color = accent
            )
        }
    }
}

@Composable
private fun AuthInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    focused: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    isError: Boolean,
    underlineScale: Float,
    surface: Color,
    ink: Color,
    muted: Color,
    line: Color,
    danger: Color,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    visualTransformation: VisualTransformation,
    contentDescription: String,
    motionEnabled: Boolean,
    focusRequester: FocusRequester? = null,
    trailing: (@Composable () -> Unit)? = null,
    onImeAction: (() -> Unit)? = null
) {
    val focusColor = MaterialTheme.colorScheme.primary
    val up = focused || value.isNotEmpty()
    val labelScale by animateFloatAsState(
        targetValue = if (up) 0.76f else 1f,
        animationSpec = tween(if (motionEnabled) 400 else 1),
        label = "floating-label-scale"
    )
    val labelOffset by animateFloatAsState(
        targetValue = if (up) -10f else 0f,
        animationSpec = tween(if (motionEnabled) 400 else 1),
        label = "floating-label-offset"
    )
    val borderColor = when {
        isError -> danger.copy(alpha = 0.7f)
        focused -> focusColor
        else -> line
    }
    Box(
        modifier = Modifier.fillMaxWidth().height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(surface)
            .border(if (focused) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxSize()
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .onFocusChanged { onFocusChanged(it.isFocused) }
                .padding(
                start = 15.dp,
                end = if (trailing != null) 48.dp else 15.dp,
                top = 20.dp,
                bottom = 5.dp
            ).semantics {
                this.contentDescription = contentDescription
                if (isError) error("Kiểm tra lại thông tin")
            },
            singleLine = true,
            textStyle = TextStyle(color = ink, fontSize = 14.sp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onNext = { onFocusChanged(false) }, onDone = { onImeAction?.invoke() }),
            visualTransformation = visualTransformation,
            onTextLayout = {}
        )
        Text(
            text = label,
            color = when {
                isError -> danger
                focused -> focusColor
                else -> muted
            },
            fontSize = 14.sp,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 15.dp, top = 17.dp)
                .graphicsLayer {
                    scaleX = labelScale
                    scaleY = labelScale
                    translationY = labelOffset
                    transformOrigin = TransformOrigin(0f, 0f)
                }
        )
        if (trailing != null) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)) { trailing() }
        }
        Box(
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 12.dp)
                .fillMaxWidth(underlineScale).height(2.dp)
                .background(danger, RoundedCornerShape(2.dp))
        )
    }
}
