# QUY TẮC PHÁT TRIỂN DỰ ÁN MUCHI (ANDROID)

## 1. Tech Stack & Kiến trúc
- Ngôn ngữ: Kotlin
- Giao diện: Jetpack Compose (Material 3)
- Build System: Gradle (Kotlin DSL - `.kts`)
- Database: Quản lý trong package `data.db` (sử dụng Entity `SourceVideo`).

## 2. Quy trình làm việc bắt buộc (6 bước)
Trước khi chỉnh sửa hoặc tạo mới mã nguồn, AI bắt buộc phải thực hiện tuần tự:
1. **Phân tích yêu cầu:** Đọc kỹ các file liên quan trong repo, không đoán mò tên hàm hay cấu trúc dữ liệu.
2. **Lập kế hoạch:** Trình bày ngắn gọn danh sách các file sẽ tạo mới hoặc chỉnh sửa.
3. **Bảo toàn code cũ:** Tuyệt đối không xóa hoặc rút gọn các tính năng đang hoạt động nếu không được yêu cầu.
4. **Viết code chuẩn Compose:** Tách nhỏ các Composable, quản lý State rõ ràng, tối ưu hiệu năng cho thiết bị cấu hình tầm trung.
5. **Kiểm tra logic & Import:** Đảm bảo đầy đủ thư viện import, đúng tên package và không có lỗi cú pháp Kotlin.
6. **Tóm tắt thay đổi:** Liệt kê những gì đã sửa sau khi hoàn tất.
