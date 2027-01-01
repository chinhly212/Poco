# QUY TẮC BẮT BUỘC CHO AI KHI SỬA CODE MUCHI

## 1. Cấm "viết cho có" & Cấm xóa code cũ
- **Bắt buộc kết nối UI:** Mọi màn hình hoặc nút bấm mới tạo BẮT BUỘC phải được gắn vào luồng điều hướng chính (`MainActivity` hoặc `NavGraph`) để người dùng mở app lên là thấy và bấm được ngay. Không được tạo file lẻ rồi để không.
- **Cấm dùng comment rút gọn:** Tuyệt đối KHÔNG được viết các dòng như `// ... code cũ giữ nguyên ...` hay `// TODO`. Khi sửa file nào, phải giữ nguyên 100% logic và các tính năng đã có của file đó.
- **Đối chiếu trước khi báo cáo:** Trước khi trả lời "đã xong", phải tự đọc lại file trên GitHub để xác nhận hàm đã được gọi và code không bị mất.

## 2. Kiểm soát dung lượng APK (Giữ app nhẹ dưới 30MB)
- **Không tự ý thêm thư viện nặng:** Tuyệt đối không thêm các thư viện native nặng (như FFmpeg bản full, thư viện AI/OCR đóng gói sẵn) vào `build.gradle.kts` nếu chưa hỏi ý kiến.
- **Lọc kiến trúc CPU (ABI Filters):** Trong file `app/build.gradle.kts` (khối `defaultConfig`), luôn đảm bảo chỉ đóng gói cho chip điện thoại thực tế để giảm 70% dung lượng:
  ```kotlin
  ndk {
      abiFilters += listOf("arm64-v8a")
  }
  ```
- **Dọn dẹp tài nguyên:** Không lưu trữ file video, âm thanh mẫu hay file nén dung lượng lớn bên trong thư mục `app/src/main/assets` hoặc `res/raw`.
