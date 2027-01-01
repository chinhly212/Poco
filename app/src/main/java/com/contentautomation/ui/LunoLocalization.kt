package com.contentautomation.ui

import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

val LocalLunoLanguage = staticCompositionLocalOf { LunoLanguage.VIETNAMESE }

private val translations = mapOf(
    "Trang chủ" to listOf("Trang chủ", "Home", "首页"),
    "Cài đặt" to listOf("Cài đặt", "Settings", "设置"),
    "Thông tin tài khoản" to listOf("Thông tin tài khoản", "Account information", "账户信息"),
    "Chỉnh sửa hồ sơ" to listOf("Chỉnh sửa hồ sơ", "Edit profile", "编辑资料"),
    "Biệt danh:" to listOf("Biệt danh:", "Nickname:", "昵称："),
    "Chưa đặt tên" to listOf("Chưa đặt tên", "No name set", "未设置名称"),
    "Đang tải hồ sơ…" to listOf("Đang tải hồ sơ…", "Loading profile…", "正在加载资料…"),
    "Ảnh đại diện" to listOf("Ảnh đại diện", "Profile picture", "头像"),
    "Tài khoản & Nguồn dữ liệu" to listOf("Tài khoản & Nguồn dữ liệu", "Accounts & data sources", "账号与数据来源"),
    "Thêm tài khoản và nguồn" to listOf("Thêm tài khoản và nguồn", "Add account and source", "添加账号和来源"),
    "+ Thêm" to listOf("+ Thêm", "+ Add", "+ 添加"),
    "Tài khoản nguồn" to listOf("Tài khoản nguồn", "Source accounts", "来源账号"),
    "Quét video" to listOf("Quét video", "Scan videos", "扫描视频"),
    "Xóa" to listOf("Xóa", "Delete", "删除"),
    "Cấu hình API và mô hình AI" to listOf("Cấu hình API và mô hình AI", "API and AI model settings", "API 与 AI 模型设置"),
    "Đăng xuất tài khoản" to listOf("Đăng xuất tài khoản", "Sign out", "退出账号"),
    "Đăng xuất MuChi?" to listOf("Đăng xuất LUNO?", "Sign out of LUNO?", "退出 LUNO？"),
    "Bạn sẽ quay về màn hình đăng nhập. Dữ liệu tài khoản trên máy chủ không bị xóa." to listOf("Bạn sẽ quay về màn hình đăng nhập. Dữ liệu tài khoản trên máy chủ không bị xóa.", "You will return to the sign-in screen. Your account data on the server will not be deleted.", "你将返回登录页面。服务器上的账号数据不会被删除。"),
    "Đăng xuất" to listOf("Đăng xuất", "Sign out", "退出登录"),
    "Hủy" to listOf("Hủy", "Cancel", "取消"),
    "Phiên đăng nhập" to listOf("Phiên đăng nhập", "Login session", "登录会话"),
    "Đã lưu phiên" to listOf("Đã lưu phiên", "Session saved", "会话已保存"),
    "Chưa đăng nhập" to listOf("Chưa đăng nhập", "Not signed in", "未登录"),
    "Đăng nhập lại" to listOf("Đăng nhập lại", "Sign in again", "重新登录"),
    "Đăng nhập" to listOf("Đăng nhập", "Sign in", "登录"),
    "Chọn tất cả" to listOf("Chọn tất cả", "Select all", "全选"),
    "Đã chọn" to listOf("Đã chọn", "Selected", "已选择"),
    "Tiến trình tải" to listOf("Tiến trình tải", "Download progress", "下载进度"),
    "Đang xử lý…" to listOf("Đang xử lý…", "Processing…", "处理中…"),
    "Xác nhận tải" to listOf("Xác nhận tải", "Confirm download", "确认下载"),
    "Quét lại" to listOf("Quét lại", "Scan again", "重新扫描"),
    "Đóng" to listOf("Đóng", "Close", "关闭"),
    "Video của kênh Douyin" to listOf("Video của kênh Douyin", "Douyin channel videos", "抖音频道视频"),
    "Không có ảnh bìa" to listOf("Không có ảnh bìa", "No thumbnail", "没有封面"),
    "Tải video" to listOf("Tải video", "Download video", "下载视频"),
    "Dán liên kết, nhận dạng và tải video về thiết bị." to listOf("Dán liên kết, nhận dạng và tải video về thiết bị.", "Paste a link, analyze it, and download the video to your device.", "粘贴链接、解析并将视频下载到设备。"),
    "LIÊN KẾT VIDEO" to listOf("LIÊN KẾT VIDEO", "VIDEO LINK", "视频链接"),
    "Dán link video công khai" to listOf("Dán link video công khai", "Paste a public video link", "粘贴公开视频链接"),
    "Đã nhận dạng" to listOf("Đã nhận dạng", "Analyzed", "已解析"),
    "Phân tích link" to listOf("Phân tích link", "Analyze link", "解析链接"),
    "HƯỚNG DẪN SỬ DỤNG" to listOf("HƯỚNG DẪN SỬ DỤNG", "HOW TO USE", "使用说明"),
    "Không kiểm tra được cập nhật" to listOf("Không kiểm tra được cập nhật", "Unable to check for updates", "无法检查更新"),
    "Kiểm tra lại" to listOf("Kiểm tra lại", "Check again", "重新检查"),
    "Có bản cập nhật mới" to listOf("Có bản cập nhật mới", "Update available", "发现新版本"),
    "Phiên bản" to listOf("Phiên bản", "Version", "版本"),
    "Tin nhắn" to listOf("Tin nhắn", "Messages", "消息"),
    "Nhập API key" to listOf("Nhập API key", "Enter API key", "输入 API 密钥"),
    "Chỉnh sửa hồ sơ" to listOf("Chỉnh sửa hồ sơ", "Edit profile", "编辑资料"),
    "Tên hiển thị" to listOf("Tên hiển thị", "Display name", "显示名称"),
    "Đổi ảnh" to listOf("Đổi ảnh", "Change photo", "更换照片"),
    "Bật giọng nói" to listOf("Bật giọng nói", "Enable voice", "开启语音"),
    "Tắt giọng nói" to listOf("Tắt giọng nói", "Disable voice", "关闭语音"),
    "Xóa lịch sử chat" to listOf("Xóa lịch sử chat", "Clear chat history", "清除聊天记录"),
    "Không gian sáng tạo của bạn" to listOf("Không gian sáng tạo của bạn", "Your creative space", "你的创作空间"),
    "Tạo tài khoản MuChi" to listOf("Tạo tài khoản LUNO", "Create a LUNO account", "创建 LUNO 账号"),
    "Đăng nhập MuChi" to listOf("Đăng nhập LUNO", "Sign in to LUNO", "登录 LUNO"),
    "Email" to listOf("Email", "Email", "邮箱"),
    "Mật khẩu" to listOf("Mật khẩu", "Password", "密码"),
    "Đăng ký" to listOf("Đăng ký", "Sign up", "注册"),
    "Đã có tài khoản? Đăng nhập" to listOf("Đã có tài khoản? Đăng nhập", "Already have an account? Sign in", "已有账号？登录"),
    "Chưa có tài khoản? Đăng ký" to listOf("Chưa có tài khoản? Đăng ký", "No account? Sign up", "没有账号？注册")
)

fun translateLunoText(source: String, language: LunoLanguage): String {
    val exact = translations[source]?.get(language.ordinal)
    if (exact != null) return exact
    val prefixes = listOf(
        Triple("Biệt danh: ", "Nickname: ", "昵称："),
        Triple("ID: ", "ID: ", "ID："),
        Triple("Phiên đăng nhập ", "Login session ", "登录会话 "),
        Triple("Video: ", "Videos: ", "视频："),
        Triple("Follower: ", "Followers: ", "粉丝："),
        Triple("Following: ", "Following: ", "关注：")
    )
    prefixes.forEach { (vi, en, zh) ->
        if (source.startsWith(vi)) return (if (language == LunoLanguage.ENGLISH) en else if (language == LunoLanguage.CHINESE) zh else vi) + source.removePrefix(vi)
    }
    return source
}

@Composable
fun LunoText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    style: TextStyle = androidx.compose.material3.LocalTextStyle.current
) {
    MaterialText(
        text = translateLunoText(text, LocalLunoLanguage.current),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        style = style
    )
}
