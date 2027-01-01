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
    "Phóng to hoặc thu nhỏ ảnh trong khung tròn" to listOf("Phóng to hoặc thu nhỏ ảnh trong khung tròn", "Zoom the photo inside the circular frame", "在圆形框内放大或缩小图片"),

    "Công việc" to listOf("Công việc", "Tasks", "任务"),
    "Theo dõi và quản lý tác vụ tự động" to listOf("Theo dõi và quản lý tác vụ tự động", "Track and manage automated tasks", "跟踪和管理自动化任务"),
    "Chat" to listOf("Chat", "Chat", "聊天"),
    "Trò chuyện và trao đổi trực tiếp" to listOf("Trò chuyện và trao đổi trực tiếp", "Chat and communicate directly", "直接聊天与交流"),
    "Cộng đồng" to listOf("Cộng đồng", "Community", "社区"),
    "Cộng đồng TikTok cập nhật và báo lỗi" to listOf("Cộng đồng TikTok cập nhật và báo lỗi", "TikTok community for updates and bug reports", "TikTok 社区：获取更新并反馈问题"),
    "Nhận dạng và tải video từ liên kết" to listOf("Nhận dạng và tải video từ liên kết", "Analyze and download videos from links", "解析链接并下载视频"),
    "Nhắn tin" to listOf("Nhắn tin", "Message", "发消息"),
    "Tùy chỉnh phòng Chat" to listOf("Tùy chỉnh phòng Chat", "Customize chat", "自定义聊天"),
    "Nhạc nền" to listOf("Nhạc nền", "Background music", "背景音乐"),
    "Làm mờ" to listOf("Làm mờ", "Blur", "模糊"),
    "Logo" to listOf("Logo", "Logo", "标志"),
    "Thuyết minh" to listOf("Thuyết minh", "Voice-over", "配音"),
    "Xuất video" to listOf("Xuất video", "Export video", "导出视频"),
    "Lớp phụ đề: chưa tạo" to listOf("Lớp phụ đề: chưa tạo", "Subtitle track: not created", "字幕轨道：尚未创建"),
    "Lớp phụ đề: đã có bản dịch" to listOf("Lớp phụ đề: đã có bản dịch", "Subtitle track: translated", "字幕轨道：已有译文"),
    "Chọn công cụ bên dưới để bắt đầu." to listOf("Chọn công cụ bên dưới để bắt đầu.", "Choose a tool below to get started.", "选择下方工具以开始。"),
    "Đang nhập video…" to listOf("Đang nhập video…", "Importing video…", "正在导入视频…"),
    "Không đọc được video đã chọn." to listOf("Không đọc được video đã chọn.", "Unable to read the selected video.", "无法读取所选视频。"),
    "Tệp video rỗng hoặc không thể đọc." to listOf("Tệp video rỗng hoặc không thể đọc.", "The video file is empty or unreadable.", "视频文件为空或无法读取。"),
    "Đã nhập video." to listOf("Đã nhập video.", "Video imported.", "视频已导入。"),
    "Không thể nhập video." to listOf("Không thể nhập video.", "Unable to import video.", "无法导入视频。"),
    "Không đọc được tệp nhạc." to listOf("Không đọc được tệp nhạc.", "Unable to read the audio file.", "无法读取音频文件。"),
    "Tệp nhạc rỗng." to listOf("Tệp nhạc rỗng.", "The audio file is empty.", "音频文件为空。"),
    "Đã chọn nhạc nền." to listOf("Đã chọn nhạc nền.", "Background music selected.", "已选择背景音乐。"),
    "Không thể mở nhạc nền." to listOf("Không thể mở nhạc nền.", "Unable to open background music.", "无法打开背景音乐。"),
    "Không đọc được ảnh logo." to listOf("Không đọc được ảnh logo.", "Unable to read the logo image.", "无法读取 Logo 图片。"),
    "Tệp logo rỗng." to listOf("Tệp logo rỗng.", "The logo file is empty.", "Logo 文件为空。"),
    "Đã chọn logo." to listOf("Đã chọn logo.", "Logo selected.", "已选择 Logo。"),
    "Không thể mở logo." to listOf("Không thể mở logo.", "Unable to open the logo.", "无法打开 Logo。"),
    "Đã bật làm mờ toàn khung hình." to listOf("Đã bật làm mờ toàn khung hình.", "Full-frame blur enabled.", "已启用全画面模糊。"),
    "Đã tắt làm mờ." to listOf("Đã tắt làm mờ.", "Blur disabled.", "已关闭模糊。"),
    "Nhạc ✓" to listOf("Nhạc ✓", "Music ✓", "音乐 ✓"),
    "Logo ✓" to listOf("Logo ✓", "Logo ✓", "Logo ✓"),
    "Làm mờ ✓" to listOf("Làm mờ ✓", "Blur ✓", "模糊 ✓"),
    "Phát hoặc tạm dừng" to listOf("Phát hoặc tạm dừng", "Play or pause", "播放或暂停"),
    "Lùi 5 giây" to listOf("Lùi 5 giây", "Rewind 5 seconds", "后退 5 秒"),
    "Tiến 5 giây" to listOf("Tiến 5 giây", "Forward 5 seconds", "前进 5 秒"),
    "Nhận diện lời nói bằng Gemini và dịch sang tiếng Việt bằng DeepSeek, dùng API key đã lưu trong MuChi." to listOf("Nhận diện lời nói bằng Gemini và dịch sang tiếng Việt bằng DeepSeek, dùng API key đã lưu trong LUNO.", "Transcribe speech with Gemini and translate it into Vietnamese with DeepSeek, using the API keys saved in LUNO.", "使用 Gemini 识别语音，并通过 DeepSeek 翻译成越南语，使用保存在 LUNO 中的 API 密钥。"),
    "Tạo giọng đọc tiếng Việt từ bản dịch rồi ghép vào video bằng FFmpeg của MuChi." to listOf("Tạo giọng đọc tiếng Việt từ bản dịch rồi ghép vào video bằng FFmpeg của LUNO.", "Generate Vietnamese voice-over from the translation and merge it into the video using LUNO's FFmpeg.", "根据译文生成越南语配音，并使用 LUNO 的 FFmpeg 合并到视频中。"),
    "Xuất video cùng các tuỳ chọn nhạc nền, logo và làm mờ đã chọn." to listOf("Xuất video cùng các tuỳ chọn nhạc nền, logo và làm mờ đã chọn.", "Export the video with the selected background music, logo, and blur options.", "导出视频，并应用已选择的背景音乐、Logo 和模糊选项。"),
    "Chọn tệp nhạc hoặc logo từ điện thoại. Các tuỳ chọn đã chọn sẽ được áp dụng khi xuất video." to listOf("Chọn tệp nhạc hoặc logo từ điện thoại. Các tuỳ chọn đã chọn sẽ được áp dụng khi xuất video.", "Choose a music or logo file from your phone. Selected options will be applied when exporting.", "从手机选择音乐或 Logo 文件。导出时将应用所选选项。"),
    "Đang tải và kiểm tra bản cập nhật phiên bản " to listOf("Đang tải và kiểm tra bản cập nhật phiên bản ", "Downloading and verifying version ", "正在下载并验证版本 "),
    "Vui lòng chờ." to listOf("Vui lòng chờ.", "Please wait.", "请稍候。"),
    "Sửa lỗi và cải thiện độ ổn định của ứng dụng." to listOf("Sửa lỗi và cải thiện độ ổn định của ứng dụng.", "Bug fixes and app stability improvements.", "修复问题并提升应用稳定性。"),
    "• Cải thiện tính năng kiểm tra và cập nhật phiên bản trực tiếp trong ứng dụng.\n• Tăng độ ổn định khi tải và xác minh tệp cập nhật." to listOf("• Cải thiện tính năng kiểm tra và cập nhật phiên bản trực tiếp trong ứng dụng.\n• Tăng độ ổn định khi tải và xác minh tệp cập nhật.", "• Improved in-app version checks and updates.\n• Improved reliability when downloading and verifying update files.", "• 改进应用内版本检查与更新功能。\n• 提高更新文件下载和验证的稳定性。"),
    "• Khắc phục lỗi HTTP 403 khi sử dụng Chat và đăng xuất tài khoản.\n• Cải thiện xử lý phiên đăng nhập khi mã xác thực hết hạn.\n• Đảm bảo có thể đăng xuất trên thiết bị ngay cả khi máy chủ từ chối yêu cầu." to listOf("• Khắc phục lỗi HTTP 403 khi sử dụng Chat và đăng xuất tài khoản.\n• Cải thiện xử lý phiên đăng nhập khi mã xác thực hết hạn.\n• Đảm bảo có thể đăng xuất trên thiết bị ngay cả khi máy chủ từ chối yêu cầu.", "• Fixed HTTP 403 errors in Chat and account sign-out.\n• Improved login-session handling when authentication tokens expire.\n• Sign-out on the device now remains available even if the server rejects the request.", "• 修复 Chat 和账号退出时的 HTTP 403 错误。\n• 改进身份验证令牌过期时的登录会话处理。\n• 即使服务器拒绝请求，仍可在设备上退出登录。"),

    "Nhạc" to listOf("Nhạc", "Music", "音乐"),
    "Đã nhận diện và dịch nội dung." to listOf("Đã nhận diện và dịch nội dung.", "Transcription and translation completed.", "语音识别与翻译已完成。"),
    "Xử lý phụ đề thất bại." to listOf("Xử lý phụ đề thất bại.", "Subtitle processing failed.", "字幕处理失败。"),
    "Đang tạo giọng đọc tiếng Việt…" to listOf("Đang tạo giọng đọc tiếng Việt…", "Generating Vietnamese voice-over…", "正在生成越南语配音…"),
    "Đang ghép giọng đọc vào video…" to listOf("Đang ghép giọng đọc vào video…", "Merging voice-over into the video…", "正在将配音合并到视频…"),
    "Đã lưu video thuyết minh vào Movies/MuChi." to listOf("Đã lưu video thuyết minh vào Movies/MuChi.", "Voice-over video saved to Movies/MuChi.", "配音视频已保存到 Movies/MuChi。"),
    "Tạo thuyết minh thất bại." to listOf("Tạo thuyết minh thất bại.", "Voice-over generation failed.", "配音生成失败。"),
    "Đang kết xuất video…" to listOf("Đang kết xuất video…", "Rendering video…", "正在渲染视频…"),
    "Đã xuất video vào Movies/MuChi." to listOf("Đã xuất video vào Movies/MuChi.", "Video exported to Movies/MuChi.", "视频已导出到 Movies/MuChi。"),
    "Xuất video thất bại." to listOf("Xuất video thất bại.", "Video export failed.", "视频导出失败。"),
    "Không có tệp video để xuất." to listOf("Không có tệp video để xuất.", "No video file is available to export.", "没有可导出的视频文件。"),
    "Không tạo được tệp trong thư viện video." to listOf("Không tạo được tệp trong thư viện video.", "Unable to create a file in the video library.", "无法在视频库中创建文件。"),
    "Không ghi được video vào thư viện." to listOf("Không ghi được video vào thư viện.", "Unable to write the video to the library.", "无法将视频写入媒体库。"),
    "Chưa lưu Gemini API key. Vào Cài đặt → API." to listOf("Chưa lưu Gemini API key. Vào Cài đặt → API.", "Gemini API key not saved. Go to Settings → API.", "尚未保存 Gemini API 密钥。请前往设置 → API。"),
    "Chưa lưu DeepSeek API key. Vào Cài đặt → API." to listOf("Chưa lưu DeepSeek API key. Vào Cài đặt → API.", "DeepSeek API key not saved. Go to Settings → API.", "尚未保存 DeepSeek API 密钥。请前往设置 → API。"),

    "Tiến trình quét kênh" to listOf("Tiến trình quét kênh", "Channel scan progress", "频道扫描进度"),
    "Quét ngay" to listOf("Quét ngay", "Scan now", "立即扫描"),
    "Tiếp tục tất cả" to listOf("Tiếp tục tất cả", "Resume all", "全部继续"),
    "Chưa có công việc để tiếp tục." to listOf("Chưa có công việc để tiếp tục.", "There are no tasks to resume.", "没有可继续的任务。"),
    "Không có công việc nào đang tạm dừng hoặc bị lỗi có thể tiếp tục." to listOf("Không có công việc nào đang tạm dừng hoặc bị lỗi có thể tiếp tục.", "There are no paused or failed tasks that can be resumed.", "没有可继续的已暂停或失败任务。"),
    "Lọc công việc" to listOf("Lọc công việc", "Filter tasks", "筛选任务"),
    "Chưa có công việc" to listOf("Chưa có công việc", "No tasks yet", "暂无任务"),
    "Không tìm thấy công việc" to listOf("Không tìm thấy công việc", "No tasks found", "未找到任务"),
    "Video được đưa vào xử lý sẽ xuất hiện tại đây" to listOf("Video được đưa vào xử lý sẽ xuất hiện tại đây", "Videos queued for processing will appear here", "提交处理的视频会显示在这里"),
    "Hãy chọn một trạng thái khác để xem công việc." to listOf("Hãy chọn một trạng thái khác để xem công việc.", "Choose another status to view tasks.", "请选择其他状态以查看任务。"),
    "Danh sách công việc" to listOf("Danh sách công việc", "Task list", "任务列表"),
    "Tiếp tục" to listOf("Tiếp tục", "Resume", "继续"),
    "Cần cập nhật quy trình" to listOf("Cần cập nhật quy trình", "Workflow update required", "需要更新工作流程"),
    "Đã đưa công việc trở lại hàng đợi." to listOf("Đã đưa công việc trở lại hàng đợi.", "Tasks have been returned to the queue.", "任务已重新加入队列。"),
    "Chưa cấu hình Gemini API key. Hãy vào Cài đặt để nhập khóa API." to listOf("Chưa cấu hình Gemini API key. Hãy vào Cài đặt để nhập khóa API.", "Gemini API key is not configured. Go to Settings to enter it.", "尚未配置 Gemini API 密钥。请前往设置输入密钥。"),

    "Mở Douyin, Kuaishou, Bilibili… Nhấn Chia sẻ rồi sao chép URL video." to listOf("Mở Douyin, Kuaishou, Bilibili… Nhấn Chia sẻ rồi sao chép URL video.", "Open Douyin, Kuaishou, or Bilibili… Tap Share and copy the video URL.", "打开抖音、快手或哔哩哔哩……点击分享并复制视频链接。"),
    "Dán URL vào ô nhập phía trên, sau đó nhấn “Phân tích link”." to listOf("Dán URL vào ô nhập phía trên, sau đó nhấn “Phân tích link”.", "Paste the URL into the field above, then tap “Analyze link”.", "将 URL 粘贴到上方输入框，然后点击“解析链接”。"),
    "Chọn định dạng hoặc chất lượng phù hợp rồi nhấn tải xuống. Video sẽ được lưu trực tiếp vào máy." to listOf("Chọn định dạng hoặc chất lượng phù hợp rồi nhấn tải xuống. Video sẽ được lưu trực tiếp vào máy.", "Choose a format or quality, then tap Download. The video will be saved directly to your device.", "选择合适的格式或画质，然后点击下载。视频将直接保存到设备。"),
    "Tài khoản này hiện không được phép sử dụng MuChi. Vui lòng liên hệ quản trị viên." to listOf("Tài khoản này hiện không được phép sử dụng LUNO. Vui lòng liên hệ quản trị viên.", "This account is currently not allowed to use LUNO. Please contact the administrator.", "此账号目前无权使用 LUNO。请联系管理员。"),
    "Chưa lấy được UIFID từ phiên Douyin. Hãy tải lại trang, chờ đăng nhập hoàn tất rồi bấm lưu phiên lại. Không thể quét kênh nếu thiếu cookie này." to listOf("Chưa lấy được UIFID từ phiên Douyin. Hãy tải lại trang, chờ đăng nhập hoàn tất rồi bấm lưu phiên lại. Không thể quét kênh nếu thiếu cookie này.", "Could not retrieve UIFID from the Douyin session. Reload the page, wait for sign-in to finish, then save the session again. Channel scanning requires this cookie.", "无法从抖音会话获取 UIFID。请重新加载页面，等待登录完成后再次保存会话。缺少此 Cookie 将无法扫描频道。"),
    "Không đọc được cookie. Hãy đăng nhập lại rồi thử lưu phiên." to listOf("Không đọc được cookie. Hãy đăng nhập lại rồi thử lưu phiên.", "Unable to read cookies. Sign in again and try saving the session.", "无法读取 Cookie。请重新登录后再尝试保存会话。"),
    "Đang tải…" to listOf("Đang tải…", "Loading…", "正在加载…"),

    "Đang nhận dạng liên kết…" to listOf("Đang nhận dạng liên kết…", "Analyzing link…", "正在解析链接…"),
    "Đã nhận dạng video. Bạn có thể tải xuống." to listOf("Đã nhận dạng video. Bạn có thể tải xuống.", "Video analyzed. You can download it now.", "视频解析完成。现在可以下载。"),
    "Không thể nhận dạng liên kết." to listOf("Không thể nhận dạng liên kết.", "Unable to analyze the link.", "无法解析链接。"),
    "Không có định dạng video để tải." to listOf("Không có định dạng video để tải.", "No downloadable video formats found.", "没有可下载的视频格式。"),
    "Đang tải video về thư viện…" to listOf("Đang tải video về thư viện…", "Downloading video to your library…", "正在将视频下载到媒体库…"),
    "Đã lưu video vào thư viện Movies." to listOf("Đã lưu video vào thư viện Movies.", "Video saved to the Movies library.", "视频已保存到 Movies 媒体库。"),
    "Tải video thất bại." to listOf("Tải video thất bại.", "Video download failed.", "视频下载失败。"),

    "Không thể kết nối Chat POCO." to listOf("Không thể kết nối Chat POCO.", "Unable to connect to Chat POCO.", "无法连接到 Chat POCO。"),
    "Không thể đồng bộ Chat." to listOf("Không thể đồng bộ Chat.", "Unable to sync Chat.", "无法同步聊天。"),
    "Có lỗi khi thao tác với Chat." to listOf("Có lỗi khi thao tác với Chat.", "An error occurred while using Chat.", "聊天操作时发生错误。"),
    "Không thể lưu hồ sơ." to listOf("Không thể lưu hồ sơ.", "Unable to save the profile.", "无法保存个人资料。"),

    "Chưa chạy quét kênh." to listOf("Chưa chạy quét kênh.", "No channel scan has run yet.", "尚未扫描频道。"),
    "Đang chờ tải…" to listOf("Đang chờ tải…", "Waiting to download…", "等待下载…"),
    "Đã lưu vào Movies" to listOf("Đã lưu vào Movies", "Saved to Movies", "已保存到 Movies"),
    "Tải thất bại" to listOf("Tải thất bại", "Download failed", "下载失败"),
    "Đã hủy" to listOf("Đã hủy", "Cancelled", "已取消"),
    "Đang chuẩn bị tải…" to listOf("Đang chuẩn bị tải…", "Preparing download…", "正在准备下载…"),
    "Đang chờ lượt tải…" to listOf("Đang chờ lượt tải…", "Waiting for download slot…", "正在等待下载队列…"),
    "Đang quét các kênh..." to listOf("Đang quét các kênh...", "Scanning channels…", "正在扫描频道…"),
    "Đang chờ bắt đầu quét..." to listOf("Đang chờ bắt đầu quét...", "Waiting for scan to start…", "等待开始扫描…"),
    "Lượt quét thất bại. Xem thông báo hệ thống để biết nguyên nhân." to listOf("Lượt quét thất bại. Xem thông báo hệ thống để biết nguyên nhân.", "The scan failed. Check system notifications for details.", "扫描失败。请查看系统通知了解原因。"),
    "Lượt quét đã bị hủy." to listOf("Lượt quét đã bị hủy.", "The scan was cancelled.", "扫描已取消。"),
    "Đang kiểm tra trực tiếp với nhà cung cấp…" to listOf("Đang kiểm tra trực tiếp với nhà cung cấp…", "Checking directly with the provider…", "正在直接向服务提供商验证…"),
    "Nhà cung cấp API chưa được hỗ trợ." to listOf("Nhà cung cấp API chưa được hỗ trợ.", "This API provider is not supported.", "暂不支持此 API 服务提供商。"),
    "API key không được để trống." to listOf("API key không được để trống.", "API key cannot be empty.", "API 密钥不能为空。"),
    "Không xác định được nguyên nhân. Hãy kiểm tra mạng và API key." to listOf("Không xác định được nguyên nhân. Hãy kiểm tra mạng và API key.", "The cause could not be determined. Check your network and API key.", "无法确定原因。请检查网络和 API 密钥。"),
    "Khóa API đã được xóa khỏi vùng lưu trữ mã hóa trên điện thoại." to listOf("Khóa API đã được xóa khỏi vùng lưu trữ mã hóa trên điện thoại.", "The API key was removed from encrypted storage on this phone.", "API 密钥已从此手机的加密存储中删除。"),
    "Phiên đăng nhập đã được lưu mã hóa trên điện thoại." to listOf("Phiên đăng nhập đã được lưu mã hóa trên điện thoại.", "The login session was saved in encrypted storage on this phone.", "登录会话已加密保存在此手机上。"),
    "Phiên đăng nhập đã được xóa khỏi điện thoại." to listOf("Phiên đăng nhập đã được xóa khỏi điện thoại.", "The login session was removed from this phone.", "登录会话已从此手机删除。"),
    "Nền tảng không hợp lệ." to listOf("Nền tảng không hợp lệ.", "Invalid platform.", "平台无效。"),
    "Không lấy được phiên đăng nhập từ trang web. Hãy đăng nhập hoàn tất rồi thử lại." to listOf("Không lấy được phiên đăng nhập từ trang web. Hãy đăng nhập hoàn tất rồi thử lại.", "Could not retrieve the website login session. Complete sign-in and try again.", "无法获取网页登录会话。请完成登录后重试。"),
    "Chỉ hỗ trợ tài khoản Douyin hoặc Kuaishou." to listOf("Chỉ hỗ trợ tài khoản Douyin hoặc Kuaishou.", "Only Douyin and Kuaishou accounts are supported.", "仅支持抖音和快手账号。"),
    "ID tài khoản không được để trống." to listOf("ID tài khoản không được để trống.", "Account ID cannot be empty.", "账号 ID 不能为空。"),
    "Không đọc được ID từ đường dẫn tài khoản." to listOf("Không đọc được ID từ đường dẫn tài khoản.", "Could not read an ID from the account link.", "无法从账号链接中读取 ID。"),
    "Bộ đọc hồ sơ của nền tảng chưa được hỗ trợ." to listOf("Bộ đọc hồ sơ của nền tảng chưa được hỗ trợ.", "This platform's profile reader is not supported yet.", "暂不支持此平台的个人资料读取器。"),
    "Không thể thay đổi trạng thái tài khoản." to listOf("Không thể thay đổi trạng thái tài khoản.", "Unable to change the account status.", "无法更改账号状态。"),
    "Không thể xóa tài khoản nguồn." to listOf("Không thể xóa tài khoản nguồn.", "Unable to delete the source account.", "无法删除来源账号。"),
    "Hãy dán liên kết trang cá nhân đầy đủ, bắt đầu bằng https://" to listOf("Hãy dán liên kết trang cá nhân đầy đủ, bắt đầu bằng https://", "Paste the full profile URL beginning with https://", "请粘贴以 https:// 开头的完整个人主页链接"),
    "Đang kết nối Douyin và chuẩn bị lấy trang video đầu tiên…" to listOf("Đang kết nối Douyin và chuẩn bị lấy trang video đầu tiên…", "Connecting to Douyin and preparing to fetch the first video page…", "正在连接抖音并准备获取第一个视频页面…"),
    "Không tìm thấy kênh Douyin." to listOf("Không tìm thấy kênh Douyin.", "Douyin channel not found.", "未找到抖音频道。"),
    "Chức năng này chỉ dành cho kênh Douyin." to listOf("Chức năng này chỉ dành cho kênh Douyin.", "This feature is only available for Douyin channels.", "此功能仅适用于抖音频道。"),
    "Phiên Douyin chưa kết nối. Hãy đăng nhập Douyin trong Cài đặt." to listOf("Phiên Douyin chưa kết nối. Hãy đăng nhập Douyin trong Cài đặt.", "Douyin session is not connected. Sign in to Douyin in Settings.", "抖音会话尚未连接。请在设置中登录抖音。"),
    "Bạn chưa chọn video nào." to listOf("Bạn chưa chọn video nào.", "You haven't selected any videos.", "你尚未选择任何视频。"),
    "Đang đưa video đã chọn vào hàng đợi tải…" to listOf("Đang đưa video đã chọn vào hàng đợi tải…", "Adding selected videos to the download queue…", "正在将所选视频加入下载队列…"),
    "Không thể tạo hàng đợi tải video." to listOf("Không thể tạo hàng đợi tải video.", "Unable to create the video download queue.", "无法创建视频下载队列。"),
    "Không thể đưa video vào hàng đợi." to listOf("Không thể đưa video vào hàng đợi.", "Unable to add the video to the queue.", "无法将视频加入队列。"),
    "Chưa có nguồn đang bật. Hãy thêm tài khoản tại Cài đặt trước khi quét." to listOf("Chưa có nguồn đang bật. Hãy thêm tài khoản tại Cài đặt trước khi quét.", "No sources are enabled. Add an account in Settings before scanning.", "尚未启用任何来源。请先在设置中添加账号再扫描。"),
    "Không thể tạo tác vụ quét." to listOf("Không thể tạo tác vụ quét.", "Unable to create the scan task.", "无法创建扫描任务。"),
    "lỗi không xác định" to listOf("lỗi không xác định", "unknown error", "未知错误"),
    "Công đoạn chưa được hỗ trợ tiếp tục tự động." to listOf("Công đoạn chưa được hỗ trợ tiếp tục tự động.", "This stage cannot be resumed automatically.", "此阶段暂不支持自动继续。"),
    "Không thể đưa công việc trở lại hàng đợi." to listOf("Không thể đưa công việc trở lại hàng đợi.", "Unable to return the task to the queue.", "无法将任务重新加入队列。"),
    "Không thể dừng công việc." to listOf("Không thể dừng công việc.", "Unable to stop the task.", "无法停止任务。"),
    "Không thể bật hoặc tắt dịch vụ nền." to listOf("Không thể bật hoặc tắt dịch vụ nền.", "Unable to enable or disable the background service.", "无法启用或停用后台服务。"),
    "Không thể thay đổi hệ thống." to listOf("Không thể thay đổi hệ thống.", "Unable to change the system state.", "无法更改系统状态。"),
    "Không thể khôi phục trạng thái hệ thống" to listOf("Không thể khôi phục trạng thái hệ thống", "Unable to restore system state", "无法恢复系统状态"),
    "Không thể lưu trạng thái hệ thống" to listOf("Không thể lưu trạng thái hệ thống", "Unable to save system state", "无法保存系统状态"),
    "Không thể thay đổi trạng thái hệ thống" to listOf("Không thể thay đổi trạng thái hệ thống", "Unable to change system state", "无法更改系统状态"),

    "Đã hiểu" to listOf("Đã hiểu", "Got it", "知道了"),
    "Kiểm tra đăng nhập" to listOf("Kiểm tra đăng nhập", "Check sign-in", "检查登录"),
    "Không xác định được nguyên nhân." to listOf("Không xác định được nguyên nhân.", "The cause could not be determined.", "无法确定原因。"),
    "Không tìm thấy tài khoản nguồn." to listOf("Không tìm thấy tài khoản nguồn.", "Source account not found.", "未找到来源账号。"),
    "Không thể quét kênh Douyin." to listOf("Không thể quét kênh Douyin.", "Unable to scan the Douyin channel.", "无法扫描抖音频道。"),
    "Không thể kết nối tài khoản" to listOf("Không thể kết nối tài khoản", "Unable to connect account", "无法连接账号"),
    "Không thể cập nhật tài khoản" to listOf("Không thể cập nhật tài khoản", "Unable to update account", "无法更新账号"),
    "Không thể xóa tài khoản" to listOf("Không thể xóa tài khoản", "Unable to delete account", "无法删除账号"),
    "Không thể bắt đầu quét" to listOf("Không thể bắt đầu quét", "Unable to start scan", "无法开始扫描"),
    "Không thể tiếp tục công đoạn này" to listOf("Không thể tiếp tục công đoạn này", "Unable to resume this stage", "无法继续此阶段"),
    "Không thể tiếp tục công việc" to listOf("Không thể tiếp tục công việc", "Unable to resume task", "无法继续任务"),
    "Không thể tạm dừng" to listOf("Không thể tạm dừng", "Unable to pause", "无法暂停"),
    "Thử tải lại thất bại" to listOf("Thử tải lại thất bại", "Retry download failed", "重试下载失败"),
    "Lỗi khởi chạy tải video" to listOf("Lỗi khởi chạy tải video", "Video download could not start", "视频下载启动失败"),
    "Không thể tải video" to listOf("Không thể tải video", "Unable to download video", "无法下载视频"),

    "Tải video Douyin" to listOf("Tải video Douyin", "Douyin video download", "抖音视频下载"),
    "Không tìm thấy tài khoản Douyin." to listOf("Không tìm thấy tài khoản Douyin.", "Douyin account not found.", "未找到抖音账号。"),
    "Đang chuẩn bị tải video Douyin…" to listOf("Đang chuẩn bị tải video Douyin…", "Preparing to download Douyin video…", "正在准备下载抖音视频…"),
    "Đang tải trực tiếp từ Douyin về điện thoại…" to listOf("Đang tải trực tiếp từ Douyin về điện thoại…", "Downloading directly from Douyin to your phone…", "正在从抖音直接下载到手机…"),
    "Đang phân giải video trên điện thoại…" to listOf("Đang phân giải video trên điện thoại…", "Resolving the video on this phone…", "正在此手机上解析视频…"),
    "Bộ tải video trên điện thoại chưa sẵn sàng. Hãy thử lại." to listOf("Bộ tải video trên điện thoại chưa sẵn sàng. Hãy thử lại.", "The video downloader on this phone is not ready. Try again.", "此手机上的视频下载器尚未就绪。请重试。"),
    "Phiên Douyin đã hết hạn. Hãy đăng nhập lại trong Cài đặt." to listOf("Phiên Douyin đã hết hạn. Hãy đăng nhập lại trong Cài đặt.", "The Douyin session has expired. Sign in again in Settings.", "抖音会话已过期。请在设置中重新登录。"),
    "Phiên Douyin không có cookie hợp lệ." to listOf("Phiên Douyin không có cookie hợp lệ.", "The Douyin session has no valid cookies.", "抖音会话没有有效的 Cookie。"),
    "Douyin không trả file video hợp lệ về điện thoại." to listOf("Douyin không trả file video hợp lệ về điện thoại.", "Douyin did not return a valid video file to this phone.", "抖音未向此手机返回有效的视频文件。"),
    "Đã tải trực tiếp · đang lưu vào Movies…" to listOf("Đã tải trực tiếp · đang lưu vào Movies…", "Downloaded directly · saving to Movies…", "已直接下载 · 正在保存到 Movies…"),
    "Android chưa xác nhận vị trí video đã lưu." to listOf("Android chưa xác nhận vị trí video đã lưu.", "Android has not confirmed where the video was saved.", "Android 尚未确认视频保存位置。"),
    "Đã lưu video vào Movies" to listOf("Đã lưu video vào Movies", "Video saved to Movies", "视频已保存到 Movies"),
    "Chưa có kênh Kuaishou nào được bật để quét tự động." to listOf("Chưa có kênh Kuaishou nào được bật để quét tự động.", "No Kuaishou channels are enabled for automatic scanning.", "没有启用可自动扫描的快手频道。"),
    "LUNO · Tải Douyin" to listOf("LUNO · Tải Douyin", "LUNO · Douyin download", "LUNO · 抖音下载"),

    "Video không còn trong danh sách tải." to listOf("Video không còn trong danh sách tải.", "This video is no longer in the download list.", "此视频已不在下载列表中。"),
    "Bộ máy tải và xử lý video chưa sẵn sàng." to listOf("Bộ máy tải và xử lý video chưa sẵn sàng.", "The video download and processing engine is not ready.", "视频下载与处理引擎尚未就绪。"),
    "Không thể tối ưu video nguồn." to listOf("Không thể tối ưu video nguồn.", "Unable to optimize the source video.", "无法优化源视频。"),
    "Lỗi không xác định." to listOf("Lỗi không xác định.", "Unknown error.", "未知错误。"),
    "Tải video thất bại: không tìm thấy tệp video hợp lệ." to listOf("Tải video thất bại: không tìm thấy tệp video hợp lệ.", "Video download failed: no valid video file was found.", "视频下载失败：未找到有效的视频文件。"),
    "Video tải về rỗng." to listOf("Video tải về rỗng.", "The downloaded video is empty.", "下载的视频文件为空。"),
    "Không tìm thấy video gốc đã tải." to listOf("Không tìm thấy video gốc đã tải.", "Downloaded source video not found.", "未找到已下载的源视频。"),
    "Không tìm thấy video đã tối ưu để nhận diện lời nói." to listOf("Không tìm thấy video đã tối ưu để nhận diện lời nói.", "Optimized video not found for speech recognition.", "未找到用于语音识别的优化视频。"),
    "Chưa có Gemini API để nhận diện lời nói và tài khoản nguồn cũng không có tiêu đề/mô tả. Hãy kết nối Gemini trong Cài đặt → API." to listOf("Chưa có Gemini API để nhận diện lời nói và tài khoản nguồn cũng không có tiêu đề/mô tả. Hãy kết nối Gemini trong Cài đặt → API.", "Gemini API is unavailable for speech recognition, and the source account has no title or description. Connect Gemini in Settings → API.", "无法使用 Gemini API 识别语音，来源账号也没有标题或描述。请在设置 → API 中连接 Gemini。"),
    "Không có lời thoại hoặc nội dung nguồn để dịch sang tiếng Việt." to listOf("Không có lời thoại hoặc nội dung nguồn để dịch sang tiếng Việt.", "There is no speech or source text to translate into Vietnamese.", "没有可翻译成越南语的语音或源文本。"),
    "Không tìm thấy bản dịch tiếng Việt để tạo giọng đọc." to listOf("Không tìm thấy bản dịch tiếng Việt để tạo giọng đọc.", "Vietnamese translation not found for voice-over generation.", "未找到用于生成配音的越南语译文。"),
    "Không tìm thấy video đã ghép tiếng Việt để xuất." to listOf("Không tìm thấy video đã ghép tiếng Việt để xuất.", "Vietnamese-dubbed video not found for export.", "未找到可导出的越南语配音视频。"),
    "Kiểm tra sau xuất thất bại: tệp đầu ra không tồn tại hoặc rỗng." to listOf("Kiểm tra sau xuất thất bại: tệp đầu ra không tồn tại hoặc rỗng.", "Post-export verification failed: the output file is missing or empty.", "导出后验证失败：输出文件不存在或为空。"),
    "Đã tải video không logo và lưu vào điện thoại." to listOf("Đã tải video không logo và lưu vào điện thoại.", "Downloaded the watermark-free video and saved it to the phone.", "已下载无水印视频并保存到手机。"),
    "Đã tối ưu video không logo và lưu vào điện thoại." to listOf("Đã tối ưu video không logo và lưu vào điện thoại.", "Optimized the watermark-free video and saved it to the phone.", "已优化无水印视频并保存到手机。"),
    "Chưa cấu hình Gemini: dùng tiêu đề/mô tả nguồn thay cho lời thoại." to listOf("Chưa cấu hình Gemini: dùng tiêu đề/mô tả nguồn thay cho lời thoại.", "Gemini is not configured: using the source title and description instead of speech.", "尚未配置 Gemini：使用来源标题和描述代替语音内容。"),
    "Đã nhận diện lời nói bằng Gemini." to listOf("Đã nhận diện lời nói bằng Gemini.", "Speech recognized with Gemini.", "已使用 Gemini 完成语音识别。"),
    "Đã dịch nội dung. Chờ tạo giọng đọc tiếng Việt." to listOf("Đã dịch nội dung. Chờ tạo giọng đọc tiếng Việt.", "Content translated. Waiting to generate Vietnamese voice-over.", "内容已翻译。等待生成越南语配音。"),
    "Đã tạo giọng đọc tiếng Việt." to listOf("Đã tạo giọng đọc tiếng Việt.", "Vietnamese voice-over generated.", "越南语配音已生成。"),
    "Đã ghép giọng đọc tiếng Việt vào video." to listOf("Đã ghép giọng đọc tiếng Việt vào video.", "Vietnamese voice-over merged into the video.", "越南语配音已合并到视频。"),

    "Máy chủ chưa sẵn sàng." to listOf("Máy chủ chưa sẵn sàng.", "The server is not ready.", "服务器尚未就绪。"),
    "Nội dung tin nhắn đang trống." to listOf("Nội dung tin nhắn đang trống.", "The message is empty.", "消息内容为空。"),
    "Gemini trả về dữ liệu JSON không hợp lệ." to listOf("Gemini trả về dữ liệu JSON không hợp lệ.", "Gemini returned invalid JSON data.", "Gemini 返回了无效的 JSON 数据。"),
    "Gemini đã nhận yêu cầu nhưng không trả về nội dung văn bản." to listOf("Gemini đã nhận yêu cầu nhưng không trả về nội dung văn bản.", "Gemini accepted the request but returned no text content.", "Gemini 已接受请求，但未返回文本内容。"),
    "Máy chủ không trả về nội dung nhận diện." to listOf("Máy chủ không trả về nội dung nhận diện.", "The server returned no transcription.", "服务器未返回识别文本。"),
    "Máy chủ không trả lời." to listOf("Máy chủ không trả lời.", "The server did not respond.", "服务器没有响应。"),
    "GenDownload trả dữ liệu JSON không hợp lệ." to listOf("GenDownload trả dữ liệu JSON không hợp lệ.", "GenDownload returned invalid JSON data.", "GenDownload 返回了无效的 JSON 数据。"),
    "GenDownload không trả danh sách định dạng tải xuống." to listOf("GenDownload không trả danh sách định dạng tải xuống.", "GenDownload returned no downloadable formats.", "GenDownload 未返回可下载格式列表。"),
    "Không tìm thấy định dạng video có thể tải." to listOf("Không tìm thấy định dạng video có thể tải.", "No downloadable video formats were found.", "未找到可下载的视频格式。"),
    "GenDownload trả dữ liệu rỗng." to listOf("GenDownload trả dữ liệu rỗng.", "GenDownload returned empty data.", "GenDownload 返回了空数据。"),
    "GenDownload không trả về tệp media hợp lệ." to listOf("GenDownload không trả về tệp media hợp lệ.", "GenDownload did not return a valid media file.", "GenDownload 未返回有效的媒体文件。"),
    "Tệp tải xuống bị rỗng." to listOf("Tệp tải xuống bị rỗng.", "The downloaded file is empty.", "下载文件为空。"),
    "Không xác định được thư mục lưu video." to listOf("Không xác định được thư mục lưu video.", "Unable to determine the video save folder.", "无法确定视频保存文件夹。"),
    "Không thể tạo thư mục lưu video." to listOf("Không thể tạo thư mục lưu video.", "Unable to create the video save folder.", "无法创建视频保存文件夹。"),
    "Máy chủ không trả về đường dẫn video hợp lệ." to listOf("Máy chủ không trả về đường dẫn video hợp lệ.", "The server did not return a valid video path.", "服务器未返回有效的视频路径。"),
    "Máy chủ trả dữ liệu video rỗng." to listOf("Máy chủ trả dữ liệu video rỗng.", "The server returned empty video data.", "服务器返回了空的视频数据。"),
    "Video tải về bị rỗng." to listOf("Video tải về bị rỗng.", "The downloaded video is empty.", "下载的视频为空。"),
    "Không xác minh được file video sau khi tải." to listOf("Không xác minh được file video sau khi tải.", "Unable to verify the video file after download.", "下载后无法验证视频文件。"),
    "Âm thanh vượt giới hạn gửi trực tiếp Gemini. Hãy dùng video ngắn hơn." to listOf("Âm thanh vượt giới hạn gửi trực tiếp Gemini. Hãy dùng video ngắn hơn.", "The audio exceeds Gemini's direct-upload limit. Use a shorter video.", "音频超过 Gemini 直接上传限制。请使用更短的视频。"),
    "Máy chủ AI không trả về bản dịch." to listOf("Máy chủ AI không trả về bản dịch.", "The AI server returned no translation.", "AI 服务器未返回译文。"),
    "Nội dung lỗi không được để trống." to listOf("Nội dung lỗi không được để trống.", "The issue description cannot be empty.", "问题描述不能为空。"),
    "Nội dung hỗ trợ không được để trống." to listOf("Nội dung hỗ trợ không được để trống.", "The support message cannot be empty.", "支持内容不能为空。"),
    "Phiên MuChi đã hết hạn. Hãy đăng nhập lại." to listOf("Phiên LUNO đã hết hạn. Hãy đăng nhập lại.", "Your LUNO session has expired. Please sign in again.", "LUNO 会话已过期。请重新登录。"),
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
    val directDownloadEta = Regex("""Đang tải trực tiếp · (\d+)% · còn khoảng (\d+)s""").matchEntire(source)
    if (directDownloadEta != null) {
        val percent = directDownloadEta.groupValues[1]
        val seconds = directDownloadEta.groupValues[2]
        return when (language) {
            LunoLanguage.ENGLISH -> "Downloading directly · $percent% · about $seconds s remaining"
            LunoLanguage.CHINESE -> "正在直接下载 · $percent% · 约剩余 $seconds 秒"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val directDownload = Regex("""Đang tải trực tiếp · (\d+)%""").matchEntire(source)
    if (directDownload != null) {
        val percent = directDownload.groupValues[1]
        return when (language) {
            LunoLanguage.ENGLISH -> "Downloading directly · $percent%"
            LunoLanguage.CHINESE -> "正在直接下载 · $percent%"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val savedDownload = Regex("""Đã lưu video vào Movies · (.+)""").matchEntire(source)
    if (savedDownload != null) {
        val size = savedDownload.groupValues[1]
        return when (language) {
            LunoLanguage.ENGLISH -> "Video saved to Movies · $size"
            LunoLanguage.CHINESE -> "视频已保存到 Movies · $size"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val channelCheck = Regex("""Đang kiểm tra kênh (\d+)/(\d+): (.+)""").matchEntire(source)
    if (channelCheck != null) {
        val current = channelCheck.groupValues[1]
        val total = channelCheck.groupValues[2]
        val name = channelCheck.groupValues[3]
        return when (language) {
            LunoLanguage.ENGLISH -> "Checking channel $current/$total: $name"
            LunoLanguage.CHINESE -> "正在检查频道 $current/$total：$name"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val channelProgress = Regex("""Đã kiểm tra (\d+)/(\d+) kênh · (\d+) video mới hôm nay""").matchEntire(source)
    if (channelProgress != null) {
        val current = channelProgress.groupValues[1]
        val total = channelProgress.groupValues[2]
        val videos = channelProgress.groupValues[3]
        return when (language) {
            LunoLanguage.ENGLISH -> "Checked $current/$total channels · $videos new videos today"
            LunoLanguage.CHINESE -> "已检查 $current/$total 个频道 · 今天新增 $videos 个视频"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val channelSummary = Regex("""Đã kiểm tra (\d+) kênh; tìm thấy (\d+) video đăng hôm nay; đã tạo (\d+) công việc; (\d+) kênh lỗi\.""").matchEntire(source)
    if (channelSummary != null) {
        val scanned = channelSummary.groupValues[1]
        val found = channelSummary.groupValues[2]
        val queued = channelSummary.groupValues[3]
        val failed = channelSummary.groupValues[4]
        return when (language) {
            LunoLanguage.ENGLISH -> "Checked $scanned channels; found $found videos posted today; created $queued tasks; $failed channel errors."
            LunoLanguage.CHINESE -> "已检查 $scanned 个频道；发现今天发布的 $found 个视频；创建 $queued 个任务；$failed 个频道出错。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Bắt đầu kiểm tra video Kuaishou đăng hôm nay: ")) {
        val date = source.removePrefix("Bắt đầu kiểm tra video Kuaishou đăng hôm nay: ")
        return when (language) {
            LunoLanguage.ENGLISH -> "Starting today's Kuaishou video check: $date"
            LunoLanguage.CHINESE -> "开始检查快手今天发布的视频：$date"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Chưa đăng nhập ") && source.endsWith(". Hãy đăng nhập nền tảng trước khi quét.")) {
        val platform = source.removePrefix("Chưa đăng nhập ").removeSuffix(". Hãy đăng nhập nền tảng trước khi quét.")
        return when (language) {
            LunoLanguage.ENGLISH -> "Not signed in to $platform. Sign in to the platform before scanning."
            LunoLanguage.CHINESE -> "尚未登录 $platform。请先登录该平台再扫描。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Quét thất bại · ")) {
        val account = source.removePrefix("Quét thất bại · ")
        return when (language) {
            LunoLanguage.ENGLISH -> "Scan failed · $account"
            LunoLanguage.CHINESE -> "扫描失败 · $account"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val completedScan = Regex("""Hoàn tất: (\d+) kênh · (\d+) video mới · (\d+) công việc\.""").matchEntire(source)
    if (completedScan != null) {
        val channels = completedScan.groupValues[1]
        val videos = completedScan.groupValues[2]
        val tasks = completedScan.groupValues[3]
        return when (language) {
            LunoLanguage.ENGLISH -> "Completed: $channels channels · $videos new videos · $tasks tasks."
            LunoLanguage.CHINESE -> "已完成：$channels 个频道 · $videos 个新视频 · $tasks 个任务。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val pageScan = Regex("""Đã lấy được (\d+) video · đang (quét trang tiếp theo|hoàn tất danh sách)…""").matchEntire(source)
    if (pageScan != null) {
        val count = pageScan.groupValues[1]
        val nextPage = pageScan.groupValues[2] == "quét trang tiếp theo"
        return when (language) {
            LunoLanguage.ENGLISH -> if (nextPage) "Retrieved $count videos · scanning the next page…" else "Retrieved $count videos · finishing the list…"
            LunoLanguage.CHINESE -> if (nextPage) "已获取 $count 个视频 · 正在扫描下一页…" else "已获取 $count 个视频 · 正在完成列表…"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val libraryDone = Regex("""Hoàn tất: (\d+) video · lưu mới (\d+) video\. Hãy chọn video muốn tải\.""").matchEntire(source)
    if (libraryDone != null) {
        val total = libraryDone.groupValues[1]
        val saved = libraryDone.groupValues[2]
        return when (language) {
            LunoLanguage.ENGLISH -> "Completed: $total videos · $saved new videos saved. Choose videos to download."
            LunoLanguage.CHINESE -> "已完成：共 $total 个视频 · 新保存 $saved 个视频。请选择要下载的视频。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val queuedVideos = Regex("""Đã xác nhận (\d+) video để tải trực tiếp về điện thoại(?: · (\d+) video đang tải hoặc đã lưu nên được bỏ qua)?\.""").matchEntire(source)
    if (queuedVideos != null) {
        val queued = queuedVideos.groupValues[1]
        val skipped = queuedVideos.groupValues[2]
        return when (language) {
            LunoLanguage.ENGLISH -> if (skipped.isBlank()) "$queued videos queued for direct download to your phone." else "$queued videos queued for direct download; $skipped already downloading or saved videos were skipped."
            LunoLanguage.CHINESE -> if (skipped.isBlank()) "已将 $queued 个视频加入队列，直接下载到手机。" else "已将 $queued 个视频加入直接下载队列；跳过了 $skipped 个正在下载或已保存的视频。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Đã gửi lệnh quét ") && source.endsWith(" nguồn. Kết quả sẽ xuất hiện trong Công việc.")) {
        val count = source.removePrefix("Đã gửi lệnh quét ").removeSuffix(" nguồn. Kết quả sẽ xuất hiện trong Công việc.")
        return when (language) {
            LunoLanguage.ENGLISH -> "Scan started for $count sources. Results will appear in Tasks."
            LunoLanguage.CHINESE -> "已开始扫描 $count 个来源。结果将显示在任务页面。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Không thể bắt đầu quét: ")) {
        val detail = source.removePrefix("Không thể bắt đầu quét: ")
        return when (language) {
            LunoLanguage.ENGLISH -> "Unable to start scan: $detail"
            LunoLanguage.CHINESE -> "无法开始扫描：$detail"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Bạn chưa đăng nhập ") && source.contains(". Hãy đăng nhập ") && source.endsWith(" trước khi thêm tài khoản theo dõi.")) {
        val platform = source.removePrefix("Bạn chưa đăng nhập ").substringBefore(". Hãy đăng nhập ")
        return when (language) {
            LunoLanguage.ENGLISH -> "You are not signed in to $platform. Sign in to $platform before adding a followed account."
            LunoLanguage.CHINESE -> "你尚未登录 $platform。请先登录 $platform，再添加关注账号。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Liên kết này không thuộc nền tảng ") && source.endsWith(" đã chọn.")) {
        val platform = source.removePrefix("Liên kết này không thuộc nền tảng ").removeSuffix(" đã chọn.")
        return when (language) {
            LunoLanguage.ENGLISH -> "This link does not belong to the selected $platform platform."
            LunoLanguage.CHINESE -> "此链接不属于所选的 $platform 平台。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Đã xác minh hồ sơ ") && source.contains(" trên ")) {
        val profile = source.removePrefix("Đã xác minh hồ sơ ").substringBefore(" trên ")
        val platform = source.substringAfter(" trên ").removeSuffix(".")
        return when (language) {
            LunoLanguage.ENGLISH -> "Verified $profile's profile on $platform."
            LunoLanguage.CHINESE -> "已在 $platform 上验证 $profile 的个人资料。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Đã kết nối thành công: ")) {
        val name = source.removePrefix("Đã kết nối thành công: ")
        return when (language) {
            LunoLanguage.ENGLISH -> "Successfully connected: $name"
            LunoLanguage.CHINESE -> "连接成功：$name"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Đã ngắt phiên ")) {
        val platform = source.removePrefix("Đã ngắt phiên ")
        return when (language) {
            LunoLanguage.ENGLISH -> "Session disconnected · $platform"
            LunoLanguage.CHINESE -> "已断开会话 · $platform"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Đã kết nối tài khoản ")) {
        val account = source.removePrefix("Đã kết nối tài khoản ")
        return when (language) {
            LunoLanguage.ENGLISH -> "Account connected · $account"
            LunoLanguage.CHINESE -> "账号已连接 · $account"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Đã xóa API · ")) {
        val provider = source.removePrefix("Đã xóa API · ")
        return when (language) {
            LunoLanguage.ENGLISH -> "API removed · $provider"
            LunoLanguage.CHINESE -> "已删除 API · $provider"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Công đoạn ") && source.endsWith(" chưa được hỗ trợ tiếp tục tự động.")) {
        val stage = source.removePrefix("Công đoạn ").removeSuffix(" chưa được hỗ trợ tiếp tục tự động.")
        return when (language) {
            LunoLanguage.ENGLISH -> "The $stage stage cannot be resumed automatically."
            LunoLanguage.CHINESE -> "$stage 阶段暂不支持自动继续。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Đang tải và kiểm tra bản cập nhật phiên bản ") && source.endsWith(". Vui lòng chờ.")) {
        val version = source.removePrefix("Đang tải và kiểm tra bản cập nhật phiên bản ").removeSuffix(". Vui lòng chờ.")
        return when (language) {
            LunoLanguage.ENGLISH -> "Downloading and verifying update version $version. Please wait."
            LunoLanguage.CHINESE -> "正在下载并验证更新版本 $version，请稍候。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    val availableFormats = Regex("""(\d+) định dạng khả dụng""").matchEntire(source)?.groupValues?.get(1)
    if (availableFormats != null) {
        return when (language) {
            LunoLanguage.ENGLISH -> "$availableFormats available formats"
            LunoLanguage.CHINESE -> "$availableFormats 种可用格式"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Đã đưa ") && source.endsWith(" công việc trở lại hàng đợi.")) {
        val count = source.removePrefix("Đã đưa ").removeSuffix(" công việc trở lại hàng đợi.")
        return when (language) {
            LunoLanguage.ENGLISH -> "$count tasks have been returned to the queue."
            LunoLanguage.CHINESE -> "已将 $count 个任务重新加入队列。"
            LunoLanguage.VIETNAMESE -> source
        }
    }
    if (source.startsWith("Tải video Douyin · ") && source.endsWith(" tác vụ đang hoạt động")) {
        val count = source.removePrefix("Tải video Douyin · ").removeSuffix(" tác vụ đang hoạt động")
        return when (language) {
            LunoLanguage.ENGLISH -> "Douyin video downloads · $count active tasks"
            LunoLanguage.CHINESE -> "抖音视频下载 · $count 个活动任务"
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
        Triple("Công đoạn hiện tại: ", "Current stage: ", "当前阶段："),
        Triple("Tạo nhóm (", "Create group (", "创建群组（"),
        Triple("Bản dịch: ", "Translation: ", "译文："),
        Triple("Định dạng khả dụng: ", "Available formats: ", "可用格式："),
        Triple("Gemini chưa thể phản hồi. Chi tiết: ", "Gemini could not respond. Details: ", "Gemini 暂时无法回复。详情："),
        Triple("Đang thực hiện: ", "In progress: ", "正在执行："),
        Triple("GenDownload không phân tích được liên kết: ", "GenDownload could not analyze the link: ", "GenDownload 无法解析链接："),
        Triple("GenDownload tải video thất bại: ", "GenDownload video download failed: ", "GenDownload 视频下载失败："),
        Triple("Máy chủ không tìm được video: ", "The server could not find the video: ", "服务器未找到视频："),
        Triple("Không thể nhận video qua máy chủ: ", "Unable to receive the video from the server: ", "无法从服务器接收视频："),
        Triple("Không thể tải video qua máy chủ: ", "Unable to download the video through the server: ", "无法通过服务器下载视频："),
        Triple("Ghép giọng Việt vào video thất bại: ", "Failed to merge Vietnamese voice-over into the video: ", "将越南语配音合并到视频失败："),
        Triple("Đã xuất video vào thư viện: ", "Video exported to library: ", "视频已导出到媒体库："),
        Triple("Đã lưu video: ", "Video saved: ", "视频已保存：")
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
