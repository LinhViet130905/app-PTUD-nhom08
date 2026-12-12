# Spendly (SpendTogether) — Ứng dụng Quản lý Chi tiêu Cá nhân & Nhóm

> **Đồ án môn học:** Phát triển Ứng dụng (PTUD)  
> **Lớp:** D23CQCI01-N  
> **Nhóm thực hiện:** Nhóm 08  
> **Nền tảng:** Android (Kotlin, Jetpack Compose, Material 3, Haze 2.1.0, Firebase, Gemini AI & MockBank)

---

## Giới thiệu Dự án

**Spendly (SpendTogether)** là ứng dụng di động quản lý tài chính cá nhân và quỹ chi tiêu nhóm theo thời gian thực. Ứng dụng giải quyết trọn vẹn quy trình thu chi nhóm: từ khởi tạo/duyệt thành viên bằng mã QR, ghi nhận thu chi bằng AI quét hóa đơn camera, chia tiền 3 chế độ, đối soát công nợ 2 bước theo thuật toán tối ưu dòng tiền (**Min Cash Flow**), cảnh báo ngân sách 4 cấp độ, đến liên kết ví **MockBank** qua đường hầm **Ngrok HTTPS** để tạo QR nhận tiền về Quỹ chung và giải ngân tự động qua **Trợ lý FinSprout AI**.

---

## Thành viên Nhóm 08 & Phân công

| STT | Họ và Tên | Vai trò | Tính năng phụ trách |
| :---: | :--- | :---: | :--- |
| 1 | **Lê Văn Hùng** | **Trưởng nhóm** | Xác thực người dùng (Firebase Auth), Hồ sơ tài khoản chủ (`EditProfileScreen`), Quản lý thành viên & Đa quỹ nhóm |
| 2 | **Lý Việt Linh** | **Thành viên** | Quản lý Khoản chi (`AddEditExpenseScreen`, AI Quét hóa đơn), Quản lý Khoản thu & Ngân sách 4 cấp độ (`AddIncomeScreen`, `BudgetManagementScreen`) |
| 3 | **Nguyễn Phan Tấn Đạt** | **Thành viên** | Thuật toán chia tiền 3 chế độ (`SplitCalculationEngine`), Đối soát & Quyết toán 2 bước (`SettlementV2Screen`, Min Cash Flow), Giải ngân MockBank |
| 4 | **Lê Trung Bình** | **Thành viên** | Lịch sử & Bộ lọc đa tiêu chí (`TransactionHistoryScreen`), Báo cáo & Biểu đồ Canvas (`FinancialReportScreen`), Splash Video & Animation |

---

## Các Tính năng Nổi bật

### 1. Xác thực, Khởi động & Hồ sơ Tài khoản chủ
- **Splash Video & Onboarding:** Màn hình khởi động phát video nền trắng (`SplashVideoScreen` dùng `MediaPlayer` + `TextureView`) và chuỗi 3 màn hình Onboarding giới thiệu quy trình.
- **Firebase Authentication:** Đăng ký, đăng nhập Email/Mật khẩu, gửi email đặt lại mật khẩu (`ForgotPasswordScreen`) và không tự động đăng nhập tài khoản mặc định khi mới cài đặt.
- **Chỉnh sửa thông tin tài khoản chủ (`EditProfileScreen`):** Tách biệt hoàn toàn khỏi màn sửa thành viên nhóm (`EditMemberScreen`). Cho phép sửa họ tên, số điện thoại, chọn/nén ảnh đại diện lưu cục bộ (`PickVisualMedia` + Coil 3), đồng bộ tức thời lên Firebase Auth (`UserProfileChangeRequest`), Firestore `users/{uid}` và toàn bộ nhóm đã tham gia.

### 2. Đa Quỹ Nhóm, Mã QR Mời Nhóm & Duyệt Thành Viên
- **Quản lý nhiều quỹ (`GroupListScreen`, `CreateGroupScreen`, `GroupDetailScreen`):** Mỗi người dùng có thể tạo hoặc tham gia nhiều quỹ nhóm với giao diện chi tiết 6 tab.
- **Mã QR mời nhóm (CameraX + ZXing):** Sinh ảnh QR sắc nét (`QrImageExporter`), lưu về thư viện máy / chia sẻ qua `FileProvider` và quét QR trực tiếp bằng camera hoặc ảnh thư viện (`QrScannerScreen`, `QrCodeDecoder`).
- **Phê duyệt tham gia (`JoinGroupScreen`):** Thành viên quét QR/nhập mã gửi yêu cầu chờ (`PENDING`), Thủ quỹ duyệt hoặc từ chối ngay trong chi tiết quỹ.

### 3. Sổ cái Thu/Chi, Chia Tiền 3 Chế Độ & Đối Soát 2 Bước
- **Cloud Firestore WriteBatch nguyên tử:** Mọi thao tác tạo/sửa/hủy khoản chi, khoản thu và xác nhận quyết toán đều cập nhật đồng thời chứng từ, phần chia (`participants`), số dư thành viên (`balances`) và nhật ký (`activities`) trong một `WriteBatch` nguyên tử; áp dụng xóa mềm (`ACTIVE` / `CANCELLED`) để giữ dấu vết đối chiếu.
- **Chia tiền 3 chế độ (`SplitCalculationEngine`, `SplitBillV2Screen`):** Chia đều, chia theo tỷ lệ phần trăm (`%`) và chia tùy chỉnh sử dụng `BigDecimal` xử lý đồng lẻ chính xác.
- **Đối soát 2 bước & Min Cash Flow (`SettlementV2Screen`, `FintechAlgorithm`):** Thuật toán `PriorityQueue` tối thiểu hóa số lượt chuyển khoản; người trả gửi yêu cầu (`PENDING`), người nhận xác nhận/từ chối (`CONFIRMED` / `REJECTED`).
- **Ngân sách 4 cấp độ (`BudgetManagementScreen`) & Báo cáo Canvas (`FinancialReportScreen`):** Cảnh báo hạn mức theo 4 ngưỡng, biểu đồ Donut/Bar/Trend tự vẽ bằng Compose Canvas và bộ lọc lịch sử đa tiêu chí (`TransactionHistoryScreen`).

### 4. Trí tuệ Nhân tạo FinSprout AI (Google Gemini)
- **Trợ lý tài chính đa ngữ cảnh (`ChatbotScreen`, `FinSproutChatOverlay`):** Nạp trực tiếp dữ liệu quỹ nhóm thực tế từ Firestore (số dư, thành viên, công nợ, tài khoản ngân hàng đã liên kết) qua **Google Generative AI SDK** (`gemini-3.1-flash-lite`, fallback `gemini-3.6-flash`) kèm bộ xử lý ngoại tuyến dự phòng.
- **Chat là Ghi (`<<<ACTION_EXPENSE>>>`) & Nhắc nợ (`<<<ACTION_REMINDER>>>`):** Tự động bóc tách khoản chi từ câu thoại tự nhiên hoặc soạn tin nhắn nhắc nợ lịch sự kèm nút sao chép nhanh.
- **Quét hóa đơn AI bằng Camera (`ReceiptScannerScreen`, `ReceiptScanParser`):** Chụp/chọn ảnh hóa đơn và gọi trực tiếp **Gemini Vision REST API** (`gemini-3.1-flash-lite` → `gemini-3.6-flash` → `gemini-3.5-flash` → `gemini-3.5-flash-lite`) để trích xuất tên quán, tổng tiền VNĐ, ngày, danh mục (9 loại), danh sách món và đính kèm ảnh hóa đơn vào khoản chi nhóm.
- **Giải ngân quỹ tự động qua Chat (`<<<ACTION_DISBURSEMENT>>>`):** Nhận diện lệnh chia quỹ bằng ngôn ngữ tự nhiên (ví dụ: *"Giải ngân 300k chia đều cả nhóm"* hoặc *"Giải ngân cho Linh 200k và Bình 150k"*), dựng bảng người nhận + số TK ngân hàng và thực thi giải ngân hoặc mở sang bảng chỉnh sửa chỉ với 1 chạm.

### 5. Hệ sinh thái MockBank qua Đường hầm Ngrok HTTPS
- **MockBank Server (`mock-bank-server/server.js`) & App ngân hàng (`mock-bank-app`):** Chạy bằng Node.js (lưu trữ JSON bền vững `db.json`), công khai qua đường hầm **Ngrok HTTPS**, tỷ giá `1 Token = 10 VNĐ`. Hỗ trợ đăng ký/đăng nhập PIN, Faucet nạp Token, quét QR thanh toán (`ML Kit Barcode` + `CameraX`), lịch sử giao dịch và giải ngân hàng loạt nguyên tử (`POST /api/bank/disburse`).
- **Liên kết tài khoản ngân hàng (`LinkBankAccountScreen`):** Xác thực SĐT + PIN tài khoản MockBank ngay trong Spendly, lưu `bankAccountNumber` & `bankOwnerName` lên `users/{uid}` và đồng bộ sang các nhóm đang tham gia; xem số dư Token/VNĐ và lịch sử giao dịch thực.
- **QR nhận tiền Quỹ chung (`FundQrReceiveScreen`):** Nhập số tiền nộp quỹ → sinh QR JSON chuẩn MockBank về tài khoản Quỹ chung (`ACC_STORE_MAIN`), cho phép quét từ `mock-bank-app` và đối soát tự động (`GET /api/bank/orders/:orderId`) để cộng khoản thu (`SpendlyIncome`) lên Firestore.
- **Bảng Giải ngân Quỹ (`FundDisbursementScreen`):** Chọn thành viên nhận cụ thể (hiển thị số TK MockBank đã liên kết), chọn chia đều hoặc nhập số tiền từng người → trừ tiền từ tài khoản Quỹ chung trên MockBank, cộng tiền vào từng tài khoản thành viên và tự động trừ quỹ Spendly trên Firestore.

---

## Kiến trúc & Công nghệ Sử dụng

```mermaid
flowchart TD
    UI["Jetpack Compose UI (Material 3 + Haze 2.1.0)"] --> VM["ViewModels (StateFlow + Coroutines 1.10.1)"]
    VM --> Domain["Domain Layer (SplitCalculationEngine, Min Cash Flow)"]
    VM --> Data["Data & Repositories (SpendlyServiceLocator)"]
    Data --> Firebase["Firebase Auth & Cloud Firestore (WriteBatch)"]
    Data --> Gemini["Google Gemini AI (SDK 0.9.0 & Vision REST API)"]
    Data --> MockBank["MockBankRepository (HTTPS + Ngrok Header)"]
    MockBank --> Ngrok["Ngrok HTTPS Tunnel"]
    Ngrok --> NodeServer["MockBank Node.js Server (Port 3001)"]
    BankApp["MockBank Android App (:mock-bank-app)"] --> Ngrok
```

| Thành phần | Công nghệ / Thư viện | Phiên bản / Thông số (`libs.versions.toml` & `build.gradle.kts`) |
| :--- | :--- | :--- |
| Ngôn ngữ & Build | Kotlin, Android Gradle Plugin (AGP), Gradle Version Catalog | Kotlin `2.4.10`, AGP `9.3.3`, Java `11` |
| SDK Android | `compileSdk` / `targetSdk` / `minSdk` | `37` / `36` / `24` (Android 7.0+) |
| Giao diện UI | Jetpack Compose BOM, Material 3, Icons Extended, Activity Compose | Compose BOM `2026.09.00`, Activity Compose `1.13.0` |
| Điều hướng & Glassmorphism | Navigation Compose, Haze Blur | Navigation `2.10.2`, Haze `2.1.0` |
| Bất đồng bộ & Lifecycle | Kotlinx Coroutines & Flow, Lifecycle ViewModel/Runtime Compose | Coroutines `1.10.1`, Lifecycle `2.10.0` |
| Backend Cloud | Firebase BoM, Firebase Auth, Cloud Firestore, Google Services | Firebase BoM `35.2.0`, Google Services `4.4.2` |
| AI & Vision | Google Generative AI SDK, Gemini Vision REST API (`HttpsURLConnection`) | Generative AI `0.9.0` (`gemini-3.1-flash-lite` / `3.6-flash` / `3.5-flash`) |
| Camera, QR & Media | CameraX, ZXing Core, ML Kit Barcode (`mock-bank-app`), Coil 3, MediaPlayer | CameraX `1.7.0` (`app`) / `1.3.4` (`mock-bank-app`), ZXing `3.5.4`, Coil 3 `3.6.3` |
| MockBank Server & Client | Node.js Built-in HTTP (`server.js`), Ngrok HTTPS, Retrofit2 + Gson (`mock-bank-app`) | Ngrok `3.39.10`, Retrofit `2.11.0` |
| Kiểm thử | JUnit 4, Kotlinx Coroutines Test, Espresso, Compose UI Test | JUnit `4.13.2`, **19 bộ test / 110 Unit Tests** |

---

## Cấu trúc Thư mục Dự án

```text
Nhoms8/
├── app/                                            # Module chính: Spendly Android App
│   ├── src/main/java/com/example/nhoms8/
│   │   ├── algorithm/                              # FintechAlgorithm (Min Cash Flow, định dạng & đọc số VNĐ)
│   │   ├── core/
│   │   │   ├── designsystem/                       # OrganicBackground, GlassCard, GradientCard, SpendlyBottomBar, SpendlyButton
│   │   │   └── navigation/                         # SpendlyRoutes, SpendlyNavHost, SpendlyAnalyticsHelpers
│   │   ├── data/
│   │   │   ├── bank/                               # MockBankRepository (HTTPS client, parser thuần JVM, QR JSON)
│   │   │   ├── firestore/                          # FirestoreSpendlyRepositories (Firestore WriteBatch + In-Memory StateFlow)
│   │   │   ├── FirebaseAuthRepository.kt           # Đăng ký, đăng nhập, đặt lại mật khẩu, đổi displayName
│   │   │   ├── GeminiChatRepository.kt             # FinSprout AI Chatbot & Gemini Vision REST quét hóa đơn
│   │   │   └── SpendlyServiceLocator.kt            # Khởi tạo lười các repository dùng chung
│   │   ├── domain/
│   │   │   ├── model/                              # SpendlyModels (User, Group, Member, Expense, Income, Settlement, Budget)
│   │   │   ├── repository/                         # Các interface User/Group/Transaction/Settlement/BudgetRepository
│   │   │   └── usecase/                            # SplitCalculationEngine (3 chế độ chia tiền, sổ cái, Min Cash Flow)
│   │   ├── feature/
│   │   │   ├── auth/                               # ForgotPasswordScreen
│   │   │   ├── bank/                               # LinkBankAccountScreen, FundQrReceiveScreen, FundDisbursementScreen
│   │   │   ├── budgets/                            # BudgetManagementScreen, BudgetViewModel
│   │   │   ├── chatbot/                            # FinSproutAnimatedAvatar, FinSproutChatOverlay
│   │   │   ├── groups/                             # CreateGroupScreen, JoinGroupScreen, GroupListScreen, GroupDetailScreen, GroupViewModel, qr/
│   │   │   ├── notifications/                      # NotificationsScreen
│   │   │   ├── profile/                            # EditProfileScreen (tách riêng hồ sơ tài khoản chủ)
│   │   │   ├── receipt/                            # ReceiptScannerScreen, ReceiptScannerViewModel, ReceiptImageProcessor, ReceiptScanParser
│   │   │   ├── settlements/                        # SettlementV2Screen, SettlementViewModel
│   │   │   └── transactions/                       # AddEditExpenseScreen, AddIncomeScreen, ExpenseDetailScreen, SplitBillV2Screen, TransactionViewModel
│   │   ├── model/                                  # SpendTogetherData (ChatProposal models & legacy models)
│   │   ├── ui/                                     # Theme (Color, Type, Shape) & Compose Previews
│   │   ├── viewmodel/                              # SpendTogetherViewModel (Chatbot, QR/Disbursement AI, cầu nối Firestore)
│   │   ├── MainActivity.kt, SplashVideoScreen.kt, WelcomeScreen.kt, OnboardingScreen(1-3).kt,
│   │   ├── LoginScreen.kt, SignUpScreen.kt, HomeScreen.kt, ProfileScreen.kt, ChatbotScreen.kt,
│   │   ├── TransactionHistoryScreen.kt, FinancialReportScreen.kt, MembersScreen.kt, EditMemberScreen.kt, ...
│   └── src/test/java/com/example/nhoms8/           # 19 bộ Unit Tests (110 test cases)
├── mock-bank-app/                                  # Module Android client giả lập Ngân hàng (:mock-bank-app)
│   ├── src/main/java/com/example/mockbank/
│   │   ├── MainActivity.kt                         # Điều hướng & xác nhận thanh toán QR
│   │   ├── data/BankApiService.kt                  # Retrofit2 + OkHttp (tự gắn ngrok-skip-browser-warning)
│   │   └── ui/                                     # BankAuthScreens, BankHomeScreen, camera/ (CameraX + ML Kit QR)
│   └── build.gradle.kts
├── mock-bank-server/                               # Backend MockBank chạy cục bộ bằng Node.js
│   ├── server.js                                   # REST API (/health, /auth/*, /faucet, /pay-qr, /disburse, /orders/*)
│   ├── start-server.bat                            # Chạy nhanh server cổng 3001
│   └── start-server-and-ngrok.bat                  # Mở song song Node.js server (3001) + Ngrok HTTPS tunnel
├── lib/                                            # Module JVM bài tập phụ trợ
├── gradle/libs.versions.toml                       # Version Catalog tập trung
├── settings.gradle.kts                             # Khai báo 3 module: :app, :lib, :mock-bank-app
└── README.md
```

---

## Hướng dẫn Cài đặt & Chạy Dự án

### 1. Yêu cầu môi trường
- **Android Studio:** Phiên bản hỗ trợ AGP `9.3.3` & Kotlin `2.4.10` (cài đặt Android SDK `36` & `37`).
- **JDK:** Java `17` hoặc `21` (biên dịch bytecode tương thích Java `11`).
- **Node.js** (để chạy `mock-bank-server`) và **Ngrok CLI** (đã đăng nhập authtoken để mở đường hầm HTTPS).

### 2. Khởi chạy MockBank Server & Ngrok HTTPS
Mở **PowerShell/CMD** tại thư mục gốc dự án và chạy:

```powershell
.\mock-bank-server\start-server-and-ngrok.bat
```

Hoặc chạy thủ công trên 2 cửa sổ terminal:

```powershell
# Terminal 1: Bật MockBank Server tại cổng 3001
node mock-bank-server\server.js

# Terminal 2: Mở đường hầm Ngrok HTTPS công khai
ngrok http 3001
```

Lấy URL HTTPS công khai (dạng `https://xxxx.ngrok-free.dev/`) tại `http://127.0.0.1:4040/` hoặc bằng PowerShell:

```powershell
(Invoke-RestMethod http://127.0.0.1:4040/api/tunnels).tunnels.public_url
```

#### Tài khoản MockBank mẫu (tỷ giá `1 Token = 10 VNĐ`)

| Số tài khoản | Chủ tài khoản | SĐT đăng nhập | Mã PIN | Số dư khởi tạo |
| :--- | :--- | :--- | :---: | :--- |
| `ACC_CUSTOMER_01` | Lê Văn Hùng | `0987654321` | `652001` | `100.000` Token (`1.000.000 đ`) |
| `ACC_CUSTOMER_02` | Lý Việt Linh | `0908224510` | `123456` | `100.000` Token (`1.000.000 đ`) |
| `ACC_CUSTOMER_03` | Nguyễn Phan Tấn Đạt | `0986420115` | `123456` | `100.000` Token (`1.000.000 đ`) |
| `ACC_CUSTOMER_04` | Lê Trung Bình | `0934881902` | `123456` | `100.000` Token (`1.000.000 đ`) |
| `ACC_STORE_MAIN` | Quỹ Chi Tiêu Nhóm 08 | `0900000001` | `000000` | `500.000` Token (`5.000.000 đ`) |

### 3. Cấu hình `local.properties`
Thêm 2 khóa sau vào file `local.properties` ở thư mục gốc *(cùng với `sdk.dir` có sẵn)*:

```properties
GEMINI_API_KEY=AIzaSyYourActualApiKeyHere...
MOCK_BANK_BASE_URL=https://your-ngrok-subdomain.ngrok-free.dev/
```

> *(Ghi chú: Nếu không có `GEMINI_API_KEY`, FinSprout vẫn hỗ trợ trò chuyện bằng bộ xử lý nội bộ; riêng tính năng AI Quét hóa đơn cần API key Gemini hợp lệ. Nếu đổi link Ngrok ở phiên sau, bạn có thể cập nhật trực tiếp trong màn hình Cài đặt Server trên app mà không cần build lại APK.)*

### 4. Kiểm thử, Build APK & Cài đặt lên Thiết bị

```powershell
# 1. Chạy toàn bộ 19 bộ Unit Tests (110 tests)
.\gradlew.bat testDebugUnitTest --no-daemon

# 2. Build 2 file Debug APK (:app và :mock-bank-app)
.\gradlew.bat :app:assembleDebug :mock-bank-app:assembleDebug --no-daemon
```

- File APK xuất ra tại:
  - Spendly: `app\build\outputs\apk\debug\app-debug.apk`
  - MockBank: `mock-bank-app\build\outputs\apk\debug\mock-bank-app-debug.apk`
- Cài đặt nhanh qua ADB (khi điện thoại bật *USB Debugging*):

```powershell
adb install -r "app\build\outputs\apk\debug\app-debug.apk"
adb install -r "mock-bank-app\build\outputs\apk\debug\mock-bank-app-debug.apk"
```

---

## Bản quyền & Giấy phép
Dự án được phát triển phục vụ mục đích học tập và nghiên cứu trong khuôn khổ môn học **Phát triển Ứng dụng (PTUD)** — **Nhóm 08 (Lớp D23CQCI01-N)**.
