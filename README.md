<!-- README.md -->

<p align="center">
  <img src="app/src/main/res/drawable/logo.png" alt="Logo AI Object Vocabulary" width="88" />
</p>

<h1 align="center">AI OBJECT VOCABULARY</h1>

<h3 align="center"><em>Ứng dụng nhận diện vật thể bằng AI trực tiếp trên thiết bị và học từ vựng tiếng Anh lặp lại ngắt quãng cho Android</em></h3>

<p align="center">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.2-0F766E?logo=kotlin&logoColor=white" />
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack_Compose-Material_3-0284C7?logo=jetpackcompose&logoColor=white" />
  <img alt="LiteRT" src="https://img.shields.io/badge/LiteRT-YOLOv8_GPU-FF6F00?logo=tensorflow&logoColor=white" />
  <img alt="Firebase" src="https://img.shields.io/badge/Firebase-Auth_%26_Firestore-FFCA28?logo=firebase&logoColor=black" />
  <img alt="Android" src="https://img.shields.io/badge/Android-API_24%2B-3DDC84?logo=android&logoColor=white" />
</p>

<p align="center">
  <img
    src="docs/screenshots/hero_banner.png"
    alt="Giao diện AI Object Vocabulary — Trang chủ, Nhận diện vật thể và Flashcard 3D"
    width="880"
  />
  <br />
  <sub><em>Trang chủ &amp; Ôn tập hôm nay · Nhận diện vật thể YOLOv8 trên thiết bị · Flashcard 3D kèm lịch lặp lại ngắt quãng SM-2</em></sub>
</p>

<p align="center">
  <a href="#giới-thiệu">Giới thiệu</a> •
  <a href="#tính-năng-nổi-bật">Tính năng</a> •
  <a href="#ảnh-giao-diện">Giao diện</a> •
  <a href="#lặp-lại-ngắt-quãng-srs">Ôn tập ngắt quãng</a> •
  <a href="#kiến-trúc">Kiến trúc</a> •
  <a href="#cài-đặt--chạy-dự-án">Cài đặt</a>
</p>

---

## Giới thiệu

**AI Object Vocabulary** biến mọi đồ vật quen thuộc xung quanh thành bài học từ vựng tiếng Anh sinh động. Chỉ cần đưa camera lên chụp hoặc chọn ảnh có sẵn, ứng dụng sẽ tự nhận diện vật thể trực tiếp trên điện thoại bằng mô hình **YOLOv8**, tra cứu nghĩa tiếng Việt kèm phiên âm IPA, câu ví dụ, phát âm chuẩn và giúp bạn ghi nhớ lâu dài qua **Flashcard 3D** kết hợp thuật toán **lặp lại ngắt quãng SM-2**.

Thay vì học vẹt từ những danh sách từ vựng khô khan, ứng dụng gắn trực tiếp hình ảnh đời thực với phương pháp ôn tập chủ động trên nền giao diện **Jetpack Compose** hiện đại, mượt mà.

- **Nhận diện trực tiếp trên máy** — chạy YOLOv8 cục bộ với tăng tốc GPU LiteRT và tự động chuyển về CPU khi cần, hỗ trợ 601 nhóm vật thể
- **Ghi nhớ chủ động** — thuật toán SM-2 tự lên lịch ôn theo mức độ nhớ và đưa các từ khó quay lại cuối buổi học để ôn ngay
- **Phát âm tức thì** — ưu tiên bộ tổng hợp giọng nói trên thiết bị kết hợp Media3 ExoPlayer dự phòng cho phản hồi nhanh
- **Android hiện đại** — 100% Jetpack Compose và Material 3 với bảng màu Teal → Ocean Blue hỗ trợ cả giao diện Sáng & Tối

---

## Tính năng nổi bật

- **Nhận diện vật thể trực tiếp**: Chụp từ camera hoặc chọn ảnh từ thư viện, vẽ khung bounding box kèm độ tin cậy và chạm vào từng từ để xem chi tiết từ điển.
- **Chi tiết từ vựng đầy đủ**: Hiển thị từ tiếng Anh, phiên âm IPA, loại từ, nghĩa tiếng Việt, câu ví dụ song ngữ, từ đồng nghĩa, phát âm một chạm và lưu vào từ vựng cá nhân.
- **Flashcard 3D tương tác**: Hiệu ứng lật thẻ 3D mượt mà cho cả bộ từ theo chủ đề lẫn từ vựng cá nhân, tự động tiếp tục từ thẻ chưa đánh giá gần nhất.
- **Hàng đợi ôn tập hàng ngày**: Thẻ **Ôn tập hôm nay** ngay trên Trang chủ tự gom các từ đến hạn từ mọi chủ đề, chia gọn tối đa 20 từ mỗi lượt.
- **Thống kê & biểu đồ tiến độ**: Theo dõi số từ đã học, số buổi hoàn thành, tổng thời gian học, số từ ôn trong ngày và biểu đồ cột 7 ngày gần nhất.
- **Nhắc nhở ôn tập hàng ngày**: Tùy chỉnh bật/tắt và chọn giờ nhắc ngay trong Hồ sơ, chỉ gửi thông báo cục bộ kèm logo ứng dụng khi có từ đến hạn.
- **Xác thực & đồng bộ đám mây**: Đăng ký có xác thực email, quên mật khẩu, chặn email rác, đo độ mạnh mật khẩu và đồng bộ dữ liệu theo tài khoản qua Cloud Firestore.

---

## Ảnh giao diện

<div align="center">

| Đăng nhập | Trang chủ &amp; Ôn tập hôm nay |
| :---: | :---: |
| <img src="docs/screenshots/01_login.png" width="340" alt="Màn hình Đăng nhập" /> | <img src="docs/screenshots/02_home.png" width="340" alt="Màn hình Trang chủ" /> |

| Kết quả nhận diện vật thể | Chi tiết từ vựng &amp; Phát âm |
| :---: | :---: |
| <img src="docs/screenshots/03_detection_result.png" width="340" alt="Kết quả nhận diện vật thể" /> | <img src="docs/screenshots/04_vocabulary_detail.png" width="340" alt="Chi tiết từ vựng" /> |

| Chủ đề ôn tập | Danh sách buổi học |
| :---: | :---: |
| <img src="docs/screenshots/05_categories.png" width="340" alt="Chủ đề ôn tập" /> | <img src="docs/screenshots/06_sessions.png" width="340" alt="Danh sách buổi học" /> |

| Flashcard 3D — Mặt trước | Flashcard 3D — Mặt sau &amp; SRS |
| :---: | :---: |
| <img src="docs/screenshots/07_flashcard_front.png" width="340" alt="Flashcard mặt trước" /> | <img src="docs/screenshots/08_flashcard_srs.png" width="340" alt="Flashcard mặt sau và SRS" /> |

| Biểu đồ tiến độ 7 ngày | Hồ sơ &amp; Nhắc nhở hàng ngày |
| :---: | :---: |
| <img src="docs/screenshots/09_progress.png" width="340" alt="Theo dõi tiến độ" /> | <img src="docs/screenshots/10_profile.png" width="340" alt="Hồ sơ cá nhân và nhắc nhở" /> |

</div>

---

## Lặp lại ngắt quãng (SRS)

Ứng dụng sử dụng thuật toán **SM-2 cải tiến** trong [`SpacedRepetitionEngine.kt`](app/src/main/java/com/objectvocab/app/utils/SpacedRepetitionEngine.kt) và lưu lịch ôn riêng theo từng người dùng trên Cloud Firestore:

| Đánh giá | Xử lý trong buổi học | Lịch ôn tiếp theo | Hệ số dễ |
| :--- | :--- | :--- | :--- |
| **Khó** | Đưa xuống cuối buổi để ôn lại ngay | 1 ngày | Giảm 0,20 (tối thiểu 1,3) |
| **Thường** | Tính hoàn thành thẻ trong buổi | 1 ngày → 3 ngày → chu kỳ × hệ số dễ | Giữ nguyên |
| **Dễ** | Tính hoàn thành thẻ trong buổi | 4 ngày → 7 ngày → chu kỳ × hệ số dễ × 1,3 | Tăng 0,15 (tối đa 3,0) |

---

## Kiến trúc

Ứng dụng được xây dựng theo mô hình **Single-Activity MVVM** kết hợp luồng dữ liệu một chiều giữa Jetpack Compose, Kotlin StateFlow và các Repository tiêm phụ thuộc bằng Hilt:

```mermaid
graph TD
    subgraph UI["Tầng Giao diện — Jetpack Compose & Material 3"]
        Screens["Màn hình Compose"] -->|StateFlow| VM["Hilt ViewModels"]
    end

    subgraph Data["Tầng Nghiệp vụ & Dữ liệu"]
        VM -->|Coroutines| Repo["Repositories có bộ nhớ đệm"]
        Repo -->|Thị giác máy tính| YOLO["YOLOv8 LiteRT GPU / CPU"]
        Repo -->|Lặp lại ngắt quãng| SRS["Bộ tính lịch SM-2"]
        Repo -->|Đồng bộ đám mây| FB["Firebase Auth · Firestore · Storage"]
        Screens -->|Phát âm tức thì| Audio["Android TTS · Media3 ExoPlayer"]
        WM["WorkManager"] -->|Kiểm tra từ đến hạn mỗi ngày| FB
    end
```

---

## Công nghệ sử dụng

- **Ngôn ngữ & Build**: Kotlin 2.2 · Gradle 8.13 · KSP · Coroutines & StateFlow
- **Giao diện & Điều hướng**: Jetpack Compose · Material 3 · Navigation Compose · Coil Compose
- **DI & Tác vụ nền**: Dagger Hilt · AndroidX WorkManager
- **AI & Âm thanh**: LiteRT 1.4.0 · Media3 ExoPlayer · Android TextToSpeech
- **Backend & Mạng**: Firebase Auth · Cloud Firestore · Firebase Storage · Retrofit 2 · OkHttp 3

<details>
<summary><strong>Cấu trúc thư mục dự án</strong></summary>

```text
app/src/main/
├── assets/
│   ├── yolov8m-oiv7.tflite          # Mô hình YOLOv8m Open Images V7 (601 nhãn)
│   └── labels.txt                   # Danh sách 601 nhãn vật thể
└── java/com/objectvocab/app/
    ├── MainActivity.kt              # Activity duy nhất hỗ trợ edge-to-edge
    ├── MyApplication.kt             # Điểm khởi tạo Hilt
    ├── data/
    │   ├── model/                   # Các mô hình dữ liệu (User, Vocabulary, SrsCard...)
    │   ├── remote/                  # Dịch vụ Firebase & API từ điển
    │   └── repository/              # Các Repository singleton có cache
    ├── di/                          # Các module cấu hình Hilt
    ├── domain/model/                # Mô hình tầng nghiệp vụ
    ├── ui/
    │   ├── theme/                   # Chủ đề Material 3 (Teal & Ocean Blue)
    │   ├── components/              # Các thành phần giao diện dùng chung
    │   ├── navigation/              # Đồ thị điều hướng & thanh điều hướng dưới
    │   ├── auth/                    # Đăng nhập, Đăng ký, Quên mật khẩu
    │   ├── main/                    # Trang chủ & thẻ Ôn tập hôm nay
    │   ├── detection/               # Chụp/chọn ảnh & Kết quả nhận diện
    │   ├── vocabulary/              # Chủ đề, Buổi học, Flashcard 3D, Chi tiết từ
    │   ├── profile/                 # Hồ sơ, Nhắc nhở hàng ngày, Từ vựng cá nhân
    │   └── progress/                # Thống kê & biểu đồ tiến độ 7 ngày
    ├── utils/
    │   ├── YOLOv8ObjectDetector.kt  # Bộ nhận diện LiteRT GPU/CPU & lọc NMS
    │   ├── SpacedRepetitionEngine.kt# Thuật toán lặp lại ngắt quãng SM-2
    │   ├── SrsReminderManager.kt    # Lập lịch WorkManager & thông báo cục bộ
    │   ├── SrsReminderWorker.kt     # Tác vụ nền kiểm tra từ đến hạn
    │   └── AuthValidator.kt         # Kiểm tra hợp lệ email/mật khẩu
    └── viewmodel/                   # Các ViewModel quản lý StateFlow
```

</details>

---

## Cài đặt & Chạy dự án

> [!IMPORTANT]
> **Yêu cầu Git LFS và cấu hình Firebase**
> - Cài đặt [Git LFS](https://git-lfs.com/) (`git lfs install`) trước khi clone để tải đầy đủ mô hình `yolov8m-oiv7.tflite`.
> - File `app/google-services.json` không được lưu trên kho mã nguồn. Hãy tải file cấu hình từ Firebase Console cho package **`com.objectvocab.app`** (tham khảo mẫu tại [`app/google-services.json.example`](app/google-services.json.example)).

> [!TIP]
> **Phiên bản JDK**
> Nên sử dụng **JDK 17 hoặc JDK 21** khi build với Gradle 8.13.

### Các bước build

```bash
# 1. Clone dự án kèm Git LFS
git lfs install
git clone https://github.com/QuocKhanh1326/ai-object-vocabulary-android.git
cd ai-object-vocabulary-android

# 2. Chép file cấu hình Firebase vào app/google-services.json

# 3. Build bản debug APK
./gradlew assembleDebug
```

Hoặc mở trực tiếp thư mục dự án bằng **Android Studio** và nhấn **Run**.
