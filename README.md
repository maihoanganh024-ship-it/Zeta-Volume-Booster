# Zeta Volume Booster

Ứng dụng tăng âm lượng toàn hệ thống cho Android (Android 8.0+ / API 26+), xây dựng bằng **Kotlin** và **Jetpack Compose**.

## Tính năng chính

- **Khuếch đại âm lượng toàn hệ thống chạy nền**: Sử dụng `LoudnessEnhancer` kết hợp Foreground Service (`mediaPlayback`), duy trì âm lượng lớn khi dùng YouTube, Spotify, TikTok hoặc tắt màn hình.
- **Điều khiển nhanh trên thanh thông báo**: Hiển thị mức khuếch đại hiện tại (`+%` / `+dB`) và nút **Tắt Boost** 1 chạm.
- **Giao diện Obsidian Glass 3 tab (UI Remake v1.3.0)**: Thanh điều hướng nổi (Floating Pill Bottom Nav) gồm **Boost**, **Sóng nhạc** và **Cài đặt**, bộ icon vector đồng nhất, typography tabular numerals không giật số, đồng hồ đo kèm vòng sóng FFT và nút chọn nhanh tối ưu vùng chạm `48dp`.
- **Tùy chỉnh hình nền (Custom Theme)**: Chọn ảnh từ thư viện điện thoại hoặc dùng ảnh nền Zeta có sẵn toàn màn hình, tùy chỉnh độ tối lớp phủ, độ mờ (Blur), độ trong suốt thẻ kính (Glass) và màu nhấn giao diện.
- **Sóng nhạc trực tiếp & Avatar Zeta nhún nhảy (Live Visualizer)**: Bắt nhịp tần số âm thanh hệ thống theo thời gian thực với 24 cột sóng có đỉnh peak rơi mượt, vòng sóng tỏa tròn quanh đồng hồ và Avatar Zeta nảy + lắc theo nhịp bass.
- **Đồng bộ âm lượng Media 2 chiều**: Tự động cập nhật theo nút tăng/giảm âm lượng vật lý trên điện thoại.
- **Tự cập nhật qua GitHub Releases**: Tự kiểm tra bản mới khi mở ứng dụng, tải file APK có thanh tiến trình và hỗ trợ cài đè giữ nguyên cài đặt cũ.

## Tải & Cài đặt

1. Vào mục [Releases](https://github.com/maihoanganh024-ship-it/Zeta-Volume-Booster/releases/latest) và tải file `ZetaVolumeBooster-v*.apk` mới nhất.
2. Mở file `.apk` trên điện thoại Android và cho phép *Cài đặt ứng dụng từ nguồn này*.
3. Các phiên bản sau chỉ cần mở app để tự kiểm tra và cập nhật trực tiếp trong ứng dụng.

## Phát hành phiên bản mới (cho nhà phát triển)

1. Tăng `versionCode` và `versionName` trong `app/build.gradle.kts`.
2. Chạy `.\build-release.ps1` để chạy unit test và đóng gói bản Release APK đã ký sẵn bằng keystore cục bộ (`keystore/zeta-release.jks`).
3. Đăng file `.apk` lên GitHub Releases với tag tương ứng (ví dụ `v1.1.0`).
