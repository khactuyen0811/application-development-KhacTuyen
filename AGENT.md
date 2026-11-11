# Agent Instructions — AI Study Mentor (Android Native / Kotlin)

## Project Identity
- **App name**: AI Study Mentor
- **Client**: BrightPath Learning
- **Platform**: Android Native
- **Primary language**: **Kotlin** (100% — do NOT write Java)
- **Build system**: Gradle (Kotlin DSL — `build.gradle.kts`, `libs.versions.toml`)
- **Min SDK**: 24 | **Target/Compile SDK**: 37
- **Package**: `com.example.asm_dong`
- **Architecture**: MVVM + Clean Architecture (Repository pattern)
- **UI toolkit**: XML layouts + Material Design 3 components
- **Backend**: Node.js + Express (REST API — see `BE_PLAN.md`)
- **AI provider**: Google Gemini API (free tier)

---

## Mandatory Coding Standards

### Language & Style
- Write **all source files in Kotlin**. Never generate `.java` files.
- Follow [Kotlin Coding Conventions](https://kotlinlang.org/docs/coding-conventions.html).
- Use `camelCase` for variables/functions, `PascalCase` for classes, `SCREAMING_SNAKE_CASE` for constants.
- Prefer `val` over `var` wherever possible.
- Use Kotlin coroutines (`suspend`, `Flow`, `StateFlow`) for all async work — no `AsyncTask`, no `RxJava`.
- Null safety: avoid `!!`. Use `?.`, `?:`, `let`, `run`, `also` instead.

### Architecture Rules
```
app/src/main/java/com/example/asm_dong/
├── data/
│   ├── local/          # Room DB, DAOs, entities
│   ├── remote/         # Retrofit services, DTOs
│   └── repository/     # Repository implementations
├── domain/
│   ├── model/          # Pure Kotlin domain models
│   ├── repository/     # Repository interfaces
│   └── usecase/        # One use-case per file
├── presentation/
│   ├── auth/           # Login, Register screens
│   ├── home/           # Home / Dashboard
│   ├── chat/           # AI Q&A chat screen
│   ├── history/        # Question history
│   ├── practice/       # Practice quiz screen
│   ├── profile/        # Profile, settings, gamification
│   └── common/         # Shared ViewModels, adapters, utils
└── di/                 # Dependency injection (Hilt)
```
- **ViewModel** must extend `androidx.lifecycle.ViewModel` and expose `StateFlow` / `SharedFlow`.
- **Repository** handles both local (Room) and remote (Retrofit) sources.
- **UseCase** classes contain exactly one `operator fun invoke(...)`.
- Fragments communicate with ViewModel only — never directly with each other.

### Dependency Injection
- Use **Hilt** (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`, `@Inject`).
- All Retrofit & Room instances provided via Hilt modules in `di/`.

### Networking
- Use **Retrofit 2** + **OkHttp** + **Gson** (or Moshi) for REST calls to the Express backend.
- Base URL is read from `BuildConfig.BASE_URL` (set in `build.gradle.kts`).
- All API responses wrapped in a sealed class:
  ```kotlin
  sealed class ApiResult<out T> {
      data class Success<T>(val data: T) : ApiResult<T>()
      data class Error(val message: String, val code: Int = -1) : ApiResult<Nothing>()
      object Loading : ApiResult<Nothing>()
  }
  ```

### Local Storage
- **Room** for question history, bookmarks, user profile cache.
- **DataStore (Preferences)** for auth token, user settings, onboarding flag.
- **Never use SharedPreferences** for sensitive data.

### Image Handling
- Use **Glide** for image loading.
- Camera/gallery image for question submission: use `ActivityResultContracts.TakePicture` / `GetContent`.
- Compress images before upload (max 1 MB).

### Authentication
- JWT token from backend stored in **EncryptedSharedPreferences** or `DataStore` with encryption.
- Attach token via OkHttp `Interceptor` on every authenticated request.
- Handle 401 → auto logout and navigate to Login screen.

### UI / UX
- Use **Material Design 3** components: `MaterialCardView`, `MaterialButton`, `TextInputLayout`, etc.
- Support **dark mode** via `AppCompatDelegate` and `?attr/` color tokens.
- Use `Navigation Component` (single-activity, multi-fragment) with Safe Args.
- All string literals must be in `res/values/strings.xml`.
- All dimensions in `res/values/dimens.xml`.
- All colors in `res/values/colors.xml` (reference theme attrs in layouts).

### Testing
- Unit tests: JUnit 4 + MockK for ViewModel and UseCase.
- Integration tests: Hilt + Turbine for Flow testing.
- UI tests: Espresso for critical flows (login, ask question, view history).

---

## Libraries to Add (update `libs.versions.toml` + `build.gradle.kts`)

| Library | Purpose |
|---|---|
| `hilt-android` + `hilt-compiler` | Dependency Injection |
| `retrofit2` + `converter-gson` | REST API client |
| `okhttp3-logging-interceptor` | HTTP logging |
| `room-runtime` + `room-ktx` + `room-compiler` | Local database |
| `androidx-datastore-preferences` | Settings & token storage |
| `lifecycle-viewmodel-ktx` + `lifecycle-runtime-ktx` | ViewModel + coroutines |
| `navigation-fragment-ktx` + `navigation-ui-ktx` | Navigation Component |
| `glide` | Image loading |
| `security-crypto` | EncryptedSharedPreferences |
| `kotlinx-coroutines-android` | Coroutines |
| `mockk` | Unit test mocking |
| `turbine` | Flow testing |

---

## Backend Communication Contract
- Read `BE_PLAN.md` for all API endpoints, request/response schemas, and auth flow.
- Backend base URL: `http://10.0.2.2:3000` (emulator) or configurable via `BuildConfig`.
- All requests include `Authorization: Bearer <jwt_token>` header (except `/auth/*`).

---

## Code Generation Rules for the Agent
1. **Always check existing files** before creating new ones — extend, don't duplicate.
2. When adding a new feature, follow this order:
   - Domain model → Repository interface → UseCase → Repository impl → ViewModel → Fragment + XML layout.
3. Keep each file focused: one class/interface per file.
4. Add `// TODO:` comments for integration points that need a real API key or backend URL.
5. Write KDoc comments on all public classes and functions.
6. Never hardcode API keys, passwords, or secrets — use `local.properties` and `BuildConfig`.
7. Run `./gradlew lint` mentally and fix obvious issues before finalizing code.
8. When generating XML layouts, use `ConstraintLayout` as root unless a simpler layout is clearly better.

---

## Project References
- Assignment requirements: `BE_PLAN.md` (this file also serves as the agent's execution guide)
- ASM docs: `Assignment part 1.docx` and `Assignment part 2.docx` (in the ZIP)
- Submission deadline: 29/10/2026

