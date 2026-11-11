# AI Study Mentor (ASMDong)

Ứng dụng học tập Android Native (Kotlin) + backend Node.js/Express + MongoDB nhúng cho demo.
Sinh viên đăng ký/đăng nhập, hỏi AI (Gemini), luyện quiz, theo dõi tiến độ, thành tích và bảng xếp hạng.

## Công nghệ

| Thành phần | Công nghệ |
|---|---|
| Android | Kotlin, XML + Material 3, MVVM, Navigation Component, Retrofit + OkHttp, DataStore |
| Backend | Node.js 20+, Express 4, Mongoose 8, JWT, Jest + Supertest |
| Database | MongoDB nhúng (`mongodb-memory-server`) — không cần cài MongoDB |
| AI | Google Gemini API (tuỳ chọn, chỉ cần cho chat/quiz/insights) |
| Lưu ảnh | Cloudinary (tuỳ chọn, chỉ cần cho upload avatar/ảnh) |

## Cấu trúc thư mục

```
ASMDong/
├── app/                      # Module Android (Kotlin)
│   └── src/main/java/com/example/asm_dong/
│       ├── domain/           # model + repository interface
│       ├── data/
│       │   ├── mock/         # dữ liệu mock (offline fallback)
│       │   └── remote/       # Retrofit API, DTO, remote repository
│       ├── presentation/     # 20 màn hình (Fragment + ViewModel)
│       └── di/ServiceLocator.kt
├── backend/                  # Node.js + Express API
│   ├── src/{config,models,controllers,routes,services,middleware,utils}
│   ├── tests/                # Jest + Supertest
│   ├── env/                  # env riêng cho từng dịch vụ ngoài (Gemini, Storage)
│   ├── README.md             # hướng dẫn backend chi tiết
│   └── server.js
├── BE_PLAN.md                # đặc tả backend (API, schema)
└── AGENT.md                  # quy chuẩn code Android
```

## Yêu cầu môi trường

- **Android Studio** (hoặc Android SDK) với compileSdk 37, JDK 17
- **Node.js >= 20** và npm
- Windows/macOS/Linux đều được

## 1. Chạy Backend

```powershell
cd backend
npm install

# (tuỳ chọn) điền API key — không bắt buộc để demo các màn không dùng AI
#   env/gemini.env  -> GEMINI_API_KEY=...
#   env/storage.env -> CLOUDINARY_CLOUD_NAME=..., CLOUDINARY_API_KEY=..., CLOUDINARY_API_SECRET=...

npm run dev
```

Server chạy tại `http://localhost:3000`:

```powershell
curl http://localhost:3000/health
# {"success":true,"data":{"status":"ok",...}}
```

- Lần chạy đầu tiên sẽ tự tải MongoDB binary (~600 MB) vào `backend/.cache` và lưu dữ liệu tại `backend/.data` (chỉ tải một lần).
- Muốn dùng MongoDB/Atlas riêng: đặt `LOCAL_DB=false` và `MONGO_URI=...` trong `backend/.env`.
- Không có `GEMINI_API_KEY`: các endpoint AI trả `503 AI_NOT_CONFIGURED`; phần còn lại vẫn chạy bình thường.
- Test backend:

```powershell
npm test      # 62 tests (Jest + Supertest, không cần MongoDB)
npm run lint
```

Chi tiết API/schema xem [`backend/README.md`](backend/README.md) và [`BE_PLAN.md`](BE_PLAN.md).

## 2. Chạy Android

```powershell
# build APK debug
.\gradlew.bat assembleDebug

# APK: app\build\outputs\apk\debug\app-debug.apk
```

Cài lên thiết bị/emulator đang kết nối:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### Địa chỉ backend

- **Emulator**: mặc định `http://10.0.2.2:3000/api/` (đã cấu hình sẵn trong `BuildConfig.BASE_URL`).
- **Máy thật**: build lại với IP LAN của máy chạy backend:

```powershell
.\gradlew.bat assembleDebug -PasmBaseUrl=http://192.168.1.10:3000/api/
```

Điện thoại và máy tính phải cùng mạng Wi-Fi; mở firewall cho cổng 3000.
HTTP (không phải HTTPS) đã được bật `usesCleartextTraffic` cho môi trường demo.

### Test Android

```powershell
.\gradlew.bat testDebugUnitTest
```

## 3. Luồng demo

1. Chạy backend (`npm run dev`).
2. Mở app → **Register** tạo tài khoản → xác thực 2FA (demo: nhập 6 số bất kỳ) → chọn Education/Subjects/Style.
3. **Home**: số câu hỏi, độ chính xác, XP, level, streak lấy từ backend.
4. **Chat**: gửi câu hỏi → backend gọi Gemini → hiển thị đáp án + các bước giải (cần `GEMINI_API_KEY`).
5. **Practice**: tạo quiz theo môn → làm bài → nộp → điểm/độ chính xác/XP.
6. **Progress / Achievements / Leaderboard / Profile / Settings** đọc dữ liệu thật từ API.

Tài khoản demo có thể tạo mới bất kỳ (email + mật khẩu >= 8 ký tự, có chữ hoa/thường/số).

## 4. Chế độ offline (mock)

Không chạy backend vẫn xem được UI với dữ liệu mock: đặt `ServiceLocator.useMocks = true`
(`app/src/main/java/com/example/asm_dong/di/ServiceLocator.kt`) rồi build lại.

## 5. Lưu ý bảo mật

Các file sau **không** được commit (đã nằm trong `.gitignore`):

- `backend/.env`, `backend/env/*.env` (chứa JWT secret/API key)
- `local.properties` (đường dẫn SDK máy cá nhân)
- `backend/.data`, `backend/.cache`, `node_modules`, `build/`

Khi deploy thật: đổi `JWT_SECRET`, dùng HTTPS, cấu hình `CORS_ORIGIN` và không bật `usesCleartextTraffic`.
