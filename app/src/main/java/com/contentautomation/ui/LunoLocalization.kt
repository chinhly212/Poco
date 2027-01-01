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
    "Chưa có tài khoản? Đăng ký" to listOf("Chưa có tài khoản? Đăng ký", "No account? Sign up", "没有账号？注册"),
"Tài khoản đã bị khóa" to listOf("Tài khoản đã bị khóa", "Account locked", "账号已锁定"),
    "Không thể đăng xuất. Hãy thử lại." to listOf("Không thể đăng xuất. Hãy thử lại.", "Unable to sign out. Try again.", "无法退出登录，请重试。"),
    "Không tìm thấy cookie đăng nhập. Hãy hoàn tất đăng nhập trên trang web rồi thử lại." to listOf("Không tìm thấy cookie đăng nhập. Hãy hoàn tất đăng nhập trên trang web rồi thử lại.", "Login cookie not found. Complete sign-in on the website and try again.", "未找到登录 Cookie。请先在网页完成登录，然后重试。"),
    "Không thể lưu phiên đăng nhập." to listOf("Không thể lưu phiên đăng nhập.", "Unable to save login session.", "无法保存登录会话。"),
    "Chọn nền tảng" to listOf("Chọn nền tảng", "Choose platform", "选择平台"),
    "Link trang cá nhân" to listOf("Link trang cá nhân", "Profile link", "个人主页链接"),
    "Lưu và xác minh" to listOf("Lưu và xác minh", "Save and verify", "保存并验证"),
    "Đã đăng nhập – lưu phiên" to listOf("Đã đăng nhập – lưu phiên", "Signed in – save session", "已登录 – 保存会话"),
    "Cập nhật" to listOf("Cập nhật", "Update", "更新"),
    "Bỏ qua" to listOf("Bỏ qua", "Skip", "跳过"),
    "Đang cập nhật" to listOf("Đang cập nhật", "Updating", "正在更新"),
    "Cập nhật chưa hoàn tất" to listOf("Cập nhật chưa hoàn tất", "Update incomplete", "更新未完成"),
    "Thử lại" to listOf("Thử lại", "Retry", "重试"),
    "MUCHI STUDIO" to listOf("LUNO STUDIO", "LUNO STUDIO", "LUNO 工作室"),
    "Đang suy nghĩ…" to listOf("Đang suy nghĩ…", "Thinking…", "正在思考…"),
    "Nhắn tin hoặc dán link..." to listOf("Nhắn tin hoặc dán link...", "Message or paste a link...", "输入消息或粘贴链接…"),
    "Gửi tin nhắn" to listOf("Gửi tin nhắn", "Send message", "发送消息"),
    "Lưu khóa" to listOf("Lưu khóa", "Save key", "保存密钥"),
    "Sao chép ID" to listOf("Sao chép ID", "Copy ID", "复制 ID"),
    "Thêm bạn hoặc tạo nhóm" to listOf("Thêm bạn hoặc tạo nhóm", "Add friend or create group", "添加好友或创建群组"),
    "Tìm ID, tên hoặc username..." to listOf("Tìm ID, tên hoặc username...", "Search ID, name or username...", "搜索 ID、姓名或用户名…"),
    "Tên nhóm" to listOf("Tên nhóm", "Group name", "群组名称"),
    "Chọn thành viên" to listOf("Chọn thành viên", "Select members", "选择成员"),
    "Kết quả tìm kiếm" to listOf("Kết quả tìm kiếm", "Search results", "搜索结果"),
    "Không tìm thấy người dùng." to listOf("Không tìm thấy người dùng.", "No users found.", "未找到用户。"),
    "Cuộc trò chuyện" to listOf("Cuộc trò chuyện", "Conversation", "对话"),
    "Mở cuộc trò chuyện" to listOf("Mở cuộc trò chuyện", "Open conversation", "打开对话"),
    "Quay lại" to listOf("Quay lại", "Back", "返回"),
    "Sửa biệt danh" to listOf("Sửa biệt danh", "Edit nickname", "编辑昵称"),
    "Tùy chỉnh phòng chat" to listOf("Tùy chỉnh phòng chat", "Customize chat", "自定义聊天"),
    "Ảnh nền phòng chat" to listOf("Ảnh nền phòng chat", "Chat background", "聊天背景"),
    "Nhắn tin..." to listOf("Nhắn tin...", "Message...", "发送消息…"),
    "Gửi" to listOf("Gửi", "Send", "发送"),
    "Màu bong bóng tin nhắn của bạn" to listOf("Màu bong bóng tin nhắn của bạn", "Your message bubble color", "你的消息气泡颜色"),
    "Chọn ảnh nền từ điện thoại" to listOf("Chọn ảnh nền từ điện thoại", "Choose a background from your phone", "从手机选择背景图片"),
    "Ảnh chỉ lưu trên thiết bị này" to listOf("Ảnh chỉ lưu trên thiết bị này", "Image is stored only on this device", "图片仅保存在此设备上"),
    "Xóa ảnh nền" to listOf("Xóa ảnh nền", "Remove background", "移除背景"),
    "Đặt biệt danh" to listOf("Đặt biệt danh", "Set nickname", "设置昵称"),
    "Biệt danh" to listOf("Biệt danh", "Nickname", "昵称"),
    "Lưu" to listOf("Lưu", "Save", "保存"),
    "Đổi ảnh" to listOf("Đổi ảnh", "Change photo", "更换照片"),
    "ID MuChi:" to listOf("ID LUNO:", "LUNO ID:", "LUNO ID："),
    "Đang lưu và đồng bộ…" to listOf("Đang lưu và đồng bộ…", "Saving and syncing…", "正在保存并同步…"),
    "Dán liên kết video tại đây…" to listOf("Dán liên kết video tại đây…", "Paste video link here…", "在此粘贴视频链接…"),
    "Bộ nhớ tạm không có liên kết hợp lệ." to listOf("Bộ nhớ tạm không có liên kết hợp lệ.", "Clipboard has no valid link.", "剪贴板中没有有效链接。"),
    "Dán link" to listOf("Dán link", "Paste link", "粘贴链接"),
    "Phân tích lại" to listOf("Phân tích lại", "Analyze again", "重新解析"),
    "Đang phân tích link…" to listOf("Đang phân tích link…", "Analyzing link…", "正在解析链接…"),
    "THÔNG TIN VIDEO" to listOf("THÔNG TIN VIDEO", "VIDEO DETAILS", "视频信息"),
    "Ảnh xem trước video" to listOf("Ảnh xem trước video", "Video preview", "视频预览"),
    "Video không có tiêu đề" to listOf("Video không có tiêu đề", "Untitled video", "无标题视频"),
    "CHỌN CHẤT LƯỢNG" to listOf("CHỌN CHẤT LƯỢNG", "CHOOSE QUALITY", "选择画质"),
    "Đã chọn" to listOf("Đã chọn", "Selected", "已选择"),
    "Đang tải video…" to listOf("Đang tải video…", "Downloading video…", "正在下载视频…"),
    "Tải video về máy" to listOf("Tải video về máy", "Download video to device", "下载视频到设备"),
    "Giữ MuChi mở trong khi video đang được lưu." to listOf("Giữ LUNO mở trong khi video đang được lưu.", "Keep LUNO open while the video is being saved.", "保存视频时请保持 LUNO 运行。"),
    "＋ Tạo mới" to listOf("＋ Tạo mới", "＋ Create new", "＋ 新建"),
    "Đổi video" to listOf("Đổi video", "Change video", "更换视频"),
    "Xuất" to listOf("Xuất", "Export", "导出"),
    "Nhập video" to listOf("Nhập video", "Import video", "导入视频"),
    "DÒNG THỜI GIAN" to listOf("DÒNG THỜI GIAN", "TIMELINE", "时间轴"),
    "Chưa có video" to listOf("Chưa có video", "No video yet", "暂无视频"),
    "Phụ đề" to listOf("Phụ đề", "Subtitles", "字幕"),
    "Nhận diện & dịch" to listOf("Nhận diện & dịch", "Transcribe & translate", "识别与翻译"),
    "Tạo thuyết minh" to listOf("Tạo thuyết minh", "Generate voice-over", "生成旁白"),
    "Lưu video" to listOf("Lưu video", "Save video", "保存视频"),
    "Căn chỉnh ảnh đại diện" to listOf("Căn chỉnh ảnh đại diện", "Adjust profile picture", "调整头像"),
    "Điều chỉnh tỷ lệ ảnh" to listOf("Điều chỉnh tỷ lệ ảnh", "Adjust image scale", "调整图片比例"),
    "Dùng ảnh này" to listOf("Dùng ảnh này", "Use this photo", "使用此图片"),

    "MuChi AI" to listOf("LUNO AI", "LUNO AI", "LUNO AI"),
    "Tôi có thể giúp gì cho bạn hôm nay?" to listOf("Tôi có thể giúp gì cho bạn hôm nay?", "How can I help you today?", "今天我能为你做些什么？"),
    "Tải video từ đường dẫn" to listOf("Tải video từ đường dẫn", "Download a video from a link", "通过链接下载视频"),
    "Kiểm tra trạng thái quét" to listOf("Kiểm tra trạng thái quét", "Check scan status", "检查扫描状态"),
    "Giúp tôi sử dụng MuChi" to listOf("Giúp tôi sử dụng LUNO", "Help me use LUNO", "教我使用 LUNO"),
    "Nhấn vào đây để lấy key" to listOf("Nhấn vào đây để lấy key", "Tap here to get an API key", "点击此处获取 API 密钥"),
    "Đã lưu khóa" to listOf("Đã lưu khóa", "Key saved", "密钥已保存"),
    "Chưa lưu khóa" to listOf("Chưa lưu khóa", "No key saved", "尚未保存密钥"),
    "Quay lại" to listOf("Quay lại", "Back", "返回"),
    "Lớp phủ tối nhẹ giúp nội dung tin nhắn luôn dễ đọc." to listOf("Lớp phủ tối nhẹ giúp nội dung tin nhắn luôn dễ đọc.", "A subtle dark overlay keeps messages readable.", "轻微暗色遮罩让消息内容保持清晰易读。"),
    "Chưa có tin nhắn. Tìm ID MuChi, tên hoặc username để bắt đầu." to listOf("Chưa có tin nhắn. Tìm ID LUNO, tên hoặc username để bắt đầu.", "No messages yet. Search a LUNO ID, name, or username to get started.", "还没有消息。搜索 LUNO ID、姓名或用户名以开始。"),
    "Tải video nguồn" to listOf("Tải video nguồn", "Download source video", "下载源视频"),
    "Tối ưu video" to listOf("Tối ưu video", "Optimize video", "优化视频"),
    "Nhận diện lời nói tiếng Trung" to listOf("Nhận diện lời nói tiếng Trung", "Recognize Chinese speech", "识别中文语音"),
    "Dịch tiêu đề và mô tả nguồn" to listOf("Dịch tiêu đề và mô tả nguồn", "Translate source title and description", "翻译来源标题和描述"),
    "Tạo giọng đọc từ bản dịch" to listOf("Tạo giọng đọc từ bản dịch", "Generate voice-over from translation", "根据译文生成配音"),
    "Phụ đề (chưa bật)" to listOf("Phụ đề (chưa bật)", "Subtitles (not enabled)", "字幕（未启用）"),
    "Ghép giọng Việt vào video" to listOf("Ghép giọng Việt vào video", "Merge Vietnamese voice-over into video", "将越南语配音合并到视频"),
    "Lưu vào điện thoại" to listOf("Lưu vào điện thoại", "Save to phone", "保存到手机"),
    "Sao lưu (chưa bật)" to listOf("Sao lưu (chưa bật)", "Backup (not enabled)", "备份（未启用）"),
    "Kiểm tra tệp" to listOf("Kiểm tra tệp", "Verify file", "验证文件"),
    "Đang chạy" to listOf("Đang chạy", "Running", "运行中"),
    "Đang chờ" to listOf("Đang chờ", "Pending", "等待中"),
    "Hoàn thành" to listOf("Hoàn thành", "Completed", "已完成"),
    "Thất bại" to listOf("Thất bại", "Failed", "失败"),
    "Tạm dừng" to listOf("Tạm dừng", "Paused", "已暂停"),
    "Tất cả" to listOf("Tất cả", "All", "全部"),
    "Tên hiển thị" to listOf("Tên hiển thị", "Display name", "显示名称"),
    "Phóng to hoặc thu nhỏ ảnh trong khung tròn" to listOf("Phóng to hoặc thu nhỏ ảnh trong khung tròn", "Zoom the photo inside the circular frame", "在圆形框内放大或缩小图片"),
    "Chọn lại" to listOf("Chọn lại", "Choose again", "重新选择")

)

fun translateLunoText(source: String, language: LunoLanguage): String {
    val languageIndex = when (language) { LunoLanguage.VIETNAMESE -> 0; LunoLanguage.ENGLISH -> 1; LunoLanguage.CHINESE -> 2 }
    val exact = translations[source]?.get(languageIndex)
    if (exact != null) return exact
    if (source.startsWith("Đã lưu phiên ") && source.endsWith(" trên điện thoại.")) {
        val platform = source.removePrefix("Đã lưu phiên ").removeSuffix(" trên điện thoại.")
        return when (language) {
            LunoLanguage.ENGLISH -> "Session saved for $platform on this phone."
            LunoLanguage.CHINESE -> "已在此手机保存 $platform 会话。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Đang hiển thị tối đa ") && source.endsWith(" công việc.")) {
        val count = source.removePrefix("Đang hiển thị tối đa ").removeSuffix(" công việc.")
        return when (language) {
            LunoLanguage.ENGLISH -> "Showing up to $count tasks."
            LunoLanguage.CHINESE -> "最多显示 $count 个任务。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val prefixes = listOf(
        Triple("Biệt danh: ", "Nickname: ", "昵称："),
        Triple("ID: ", "ID: ", "ID："),
        Triple("Phiên đăng nhập ", "Login session ", "登录会话 "),
        Triple("Video: ", "Videos: ", "视频："),
        Triple("Follower: ", "Followers: ", "粉丝："),
        Triple("Following: ", "Following: ", "关注："),
        Triple("Nguồn: ", "Source: ", "来源："),
        Triple("Đã lưu video: ", "Video saved: ", "视频已保存："),
        Triple("Đã tải: ", "Downloaded: ", "已下载："),
        Triple("Thử lại: ", "Retries: ", "重试次数："),
        Triple("Đang hiển thị tối đa ", "Showing up to ", "最多显示 "),
        Triple("Số lượng: ", "Count: ", "数量："),
        Triple("ID MuChi: ", "LUNO ID: ", "LUNO ID："),
        Triple("Đăng nhập ", "Sign in ", "登录 "),
        Triple("Đã lưu phiên ", "Session saved for ", "已保存会话："),
        Triple("Phiên bản ", "Version ", "版本 "),
        Triple("Video · ", "Video · ", "视频 · "),
        Triple("Ảnh đại diện ", "Profile picture ", "头像 "),
        Triple("Video ", "Video ", "视频 "),
        Triple("Chọn tất cả (", "Select all (", "全选（"),
        Triple("Đã chọn ", "Selected ", "已选择 "),
        Triple("Xác nhận tải (", "Confirm download (", "确认下载（"),
        Triple("Công đoạn hiện tại: ", "Current stage: ", "当前阶段：")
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
