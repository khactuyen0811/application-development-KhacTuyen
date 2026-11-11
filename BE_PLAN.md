# BE_PLAN.md — AI Study Mentor: Full Backend Development Plan
> **Stack**: Node.js + Express.js + MongoDB + Gemini API  
> **Agent**: Read this file top-to-bottom and implement each phase in order. Mark tasks `[x]` when done.

---

## 1. Tech Stack & Project Setup

| Layer | Technology |
|---|---|
| Runtime | Node.js 20 LTS |
| Framework | Express.js 4.x |
| Database | MongoDB 7 (via Mongoose ODM) |
| Auth | JWT (jsonwebtoken) + bcrypt |
| AI | Google Gemini API (`@google/generative-ai`) |
| Image Storage | Firebase Storage (or Cloudinary free tier) |
| Validation | express-validator |
| Env config | dotenv |
| Testing | Jest + Supertest |
| Dev tools | nodemon, ESLint, Prettier |

### 1.1 Folder Structure
```
backend/
├── src/
│   ├── config/
│   │   ├── db.js            # MongoDB connection
│   │   ├── gemini.js        # Gemini client init
│   │   └── firebase.js      # Firebase Storage init (optional)
│   ├── middleware/
│   │   ├── auth.js          # JWT verify middleware
│   │   ├── upload.js        # Multer image upload
│   │   ├── validate.js      # express-validator error handler
│   │   └── errorHandler.js  # Global error handler
│   ├── models/
│   │   ├── User.js
│   │   ├── Question.js
│   │   ├── Bookmark.js
│   │   ├── Quiz.js
│   │   ├── QuizAttempt.js
│   │   └── Notification.js
│   ├── routes/
│   │   ├── auth.routes.js
│   │   ├── user.routes.js
│   │   ├── question.routes.js
│   │   ├── bookmark.routes.js
│   │   ├── quiz.routes.js
│   │   ├── progress.routes.js
│   │   ├── gamification.routes.js
│   │   └── notification.routes.js
│   ├── controllers/
│   │   ├── auth.controller.js
│   │   ├── user.controller.js
│   │   ├── question.controller.js
│   │   ├── bookmark.controller.js
│   │   ├── quiz.controller.js
│   │   ├── progress.controller.js
│   │   ├── gamification.controller.js
│   │   └── notification.controller.js
│   ├── services/
│   │   ├── gemini.service.js   # All AI calls go here
│   │   ├── auth.service.js
│   │   └── xp.service.js       # XP & level calculation
│   └── app.js                  # Express app setup
├── tests/
│   ├── auth.test.js
│   ├── question.test.js
│   └── quiz.test.js
├── .env.example
├── .gitignore
├── package.json
└── server.js                   # Entry point
```

---

## 2. Environment Variables (`.env.example`)
```
PORT=3000
MONGO_URI=mongodb://localhost:27017/ai_study_mentor
JWT_SECRET=your_jwt_secret_here
JWT_EXPIRES_IN=7d
GEMINI_API_KEY=your_gemini_api_key_here
FIREBASE_SERVICE_ACCOUNT=./firebase-service-account.json
FIREBASE_STORAGE_BUCKET=your_bucket.appspot.com
```

---

## 3. MongoDB Schemas

### 3.1 User
```js
{
  _id: ObjectId,
  email: String (unique, required),
  password: String (hashed, required),
  name: String,
  avatar: String (URL),
  educationLevel: Enum ['middle_school', 'high_school', 'university'],
  subjects: [String],
  explanationStyle: Enum ['short', 'detailed', 'step_by_step'],
  twoFactorEnabled: Boolean (default: false),
  twoFactorSecret: String,
  xp: Number (default: 0),
  level: Number (default: 1),
  badges: [{ id: String, earnedAt: Date }],
  theme: String (default: 'default'),
  createdAt: Date,
  updatedAt: Date
}
```

### 3.2 Question
```js
{
  _id: ObjectId,
  userId: ObjectId (ref: User),
  text: String,
  imageUrl: String (optional),
  subject: String,           // AI-detected
  difficultyLevel: String,   // AI-detected: 'easy' | 'medium' | 'hard'
  answer: {
    text: String,
    simplifiedExplanation: String,
    alternativeApproaches: [String],
    keyConceptsSummary: String,
    commonMistakes: [String],
    followUpQuestions: [String]
  },
  isBookmarked: Boolean (default: false),
  createdAt: Date
}
```

### 3.3 Bookmark
```js
{
  _id: ObjectId,
  userId: ObjectId (ref: User),
  questionId: ObjectId (ref: Question),
  note: String (optional),
  createdAt: Date
}
```

### 3.4 Quiz
```js
{
  _id: ObjectId,
  userId: ObjectId (ref: User),
  basedOnQuestions: [ObjectId],  // source question IDs
  subject: String,
  questions: [{
    questionText: String,
    type: Enum ['multiple_choice', 'short_answer', 'fill_in_blank'],
    options: [String],           // for multiple_choice
    correctAnswer: String,
    explanation: String
  }],
  generatedAt: Date
}
```

### 3.5 QuizAttempt
```js
{
  _id: ObjectId,
  userId: ObjectId (ref: User),
  quizId: ObjectId (ref: Quiz),
  answers: [{ questionIndex: Number, userAnswer: String, isCorrect: Boolean }],
  score: Number,
  totalQuestions: Number,
  completedAt: Date
}
```

### 3.6 Notification
```js
{
  _id: ObjectId,
  userId: ObjectId (ref: User),
  type: Enum ['reminder', 'mistake_alert', 'motivational', 'summary'],
  message: String,
  isRead: Boolean (default: false),
  createdAt: Date
}
```

---

## 4. API Endpoints

### 4.1 Auth — `/api/auth`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/register` | ❌ | Register new user |
| POST | `/login` | ❌ | Login, return JWT |
| POST | `/logout` | ✅ | Invalidate token (client-side) |
| POST | `/2fa/setup` | ✅ | Generate 2FA QR |
| POST | `/2fa/verify` | ✅ | Verify 2FA OTP |
| POST | `/refresh` | ❌ | Refresh JWT (optional) |

**POST /register — Request body:**
```json
{
  "email": "student@example.com",
  "password": "StrongPass123!",
  "name": "Nguyen Van A",
  "educationLevel": "university",
  "subjects": ["math", "physics"],
  "explanationStyle": "step_by_step"
}
```
**POST /register — Response 201:**
```json
{ "token": "<jwt>", "user": { "id": "...", "email": "...", "name": "...", "xp": 0, "level": 1 } }
```

**POST /login — Request body:**
```json
{ "email": "student@example.com", "password": "StrongPass123!" }
```
**POST /login — Response 200:**
```json
{ "token": "<jwt>", "user": { ... } }
```

---

### 4.2 User — `/api/user`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/me` | ✅ | Get current user profile |
| PUT | `/me` | ✅ | Update profile (name, subjects, style, educationLevel) |
| PUT | `/me/password` | ✅ | Change password |
| PUT | `/me/avatar` | ✅ | Upload new avatar image |

**GET /me — Response 200:**
```json
{
  "id": "...", "email": "...", "name": "...",
  "educationLevel": "university", "subjects": ["math"],
  "explanationStyle": "step_by_step", "xp": 150, "level": 3,
  "badges": [], "theme": "default"
}
```

---

### 4.3 Questions — `/api/questions`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/` | ✅ | Submit a new question (text or image) |
| GET | `/` | ✅ | Get paginated question history |
| GET | `/:id` | ✅ | Get a single question with full answer |
| DELETE | `/:id` | ✅ | Delete a question |
| GET | `/search` | ✅ | Search questions by keyword |
| GET | `/trending` | ✅ | Get frequently asked topics |

**POST / — Request (multipart/form-data):**
```
text: "Giải phương trình x² + 5x + 6 = 0"
image: <file> (optional)
```

**POST / — Response 201:**
```json
{
  "questionId": "...",
  "text": "...",
  "imageUrl": null,
  "subject": "math",
  "difficultyLevel": "medium",
  "answer": {
    "text": "x = -2 hoặc x = -3",
    "simplifiedExplanation": "...",
    "alternativeApproaches": ["Phương pháp đồ thị..."],
    "keyConceptsSummary": "Phương trình bậc 2...",
    "commonMistakes": ["Quên dấu âm khi tính delta"],
    "followUpQuestions": ["Phương trình bậc 3?"]
  },
  "xpEarned": 10
}
```

**GET / — Query params:** `?page=1&limit=20&subject=math&sortBy=createdAt`

**GET /search — Query:** `?q=phương+trình&subject=math`

---

### 4.4 Bookmarks — `/api/bookmarks`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/` | ✅ | Bookmark a question |
| GET | `/` | ✅ | List all bookmarks (paginated) |
| DELETE | `/:questionId` | ✅ | Remove bookmark |
| PUT | `/:questionId/note` | ✅ | Add/edit note on bookmark |

**POST / — Request:**
```json
{ "questionId": "...", "note": "Review before exam" }
```

---

### 4.5 Quiz (Practice) — `/api/quiz`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/generate` | ✅ | Generate quiz from recent questions |
| GET | `/` | ✅ | List user's quizzes |
| GET | `/:id` | ✅ | Get a specific quiz |
| POST | `/:id/attempt` | ✅ | Submit quiz answers, get instant feedback |
| GET | `/attempts` | ✅ | List all quiz attempts |

**POST /generate — Request:**
```json
{
  "basedOnSubject": "math",
  "questionCount": 5,
  "types": ["multiple_choice", "short_answer"]
}
```

**POST /:id/attempt — Request:**
```json
{
  "answers": [
    { "questionIndex": 0, "userAnswer": "B" },
    { "questionIndex": 1, "userAnswer": "x = 3" }
  ]
}
```

**POST /:id/attempt — Response 200:**
```json
{
  "score": 4,
  "totalQuestions": 5,
  "accuracy": 80,
  "feedback": [
    { "questionIndex": 0, "isCorrect": true, "explanation": "..." },
    { "questionIndex": 1, "isCorrect": false, "correctAnswer": "x = -3", "explanation": "..." }
  ],
  "xpEarned": 20
}
```

---

### 4.6 Progress — `/api/progress`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/dashboard` | ✅ | Full dashboard stats |
| GET | `/insights` | ✅ | AI-generated learning insights |

**GET /dashboard — Response 200:**
```json
{
  "totalQuestions": 42,
  "subjectBreakdown": { "math": 20, "physics": 10, "history": 12 },
  "quizAccuracy": 75.5,
  "timeSpentMinutes": 320,
  "streak": 5,
  "xp": 310,
  "level": 4
}
```

**GET /insights — Response 200:**
```json
{
  "insights": [
    "Bạn thường hỏi về phương trình đại số.",
    "Độ chính xác trong câu hỏi vật lý đã cải thiện tháng này."
  ]
}
```

---

### 4.7 Gamification — `/api/gamification`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/me` | ✅ | My XP, level, badges, theme |
| GET | `/leaderboard` | ✅ | Global leaderboard (top 20) |
| POST | `/theme` | ✅ | Unlock/set avatar theme |

**GET /leaderboard — Response 200:**
```json
{
  "leaderboard": [
    { "rank": 1, "name": "Nguyen Van A", "xp": 500, "level": 7, "avatar": "..." }
  ]
}
```

---

### 4.8 Notifications — `/api/notifications`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/` | ✅ | List user notifications |
| PUT | `/:id/read` | ✅ | Mark as read |
| PUT | `/read-all` | ✅ | Mark all as read |
| DELETE | `/:id` | ✅ | Delete a notification |

---

## 5. Gemini Service — `src/services/gemini.service.js`

All AI interactions go through this single service. Use `gemini-1.5-flash` (free tier).

### Functions to implement:

```js
// Analyze a question and return structured answer
async function answerQuestion({ text, imageBase64, educationLevel, explanationStyle })
// Returns: { subject, difficultyLevel, answer: { text, simplifiedExplanation, ... } }

// Generate quiz questions from a subject/history
async function generateQuiz({ subject, recentQuestions, count, types })
// Returns: [{ questionText, type, options, correctAnswer, explanation }]

// Generate AI learning insights
async function generateInsights({ subjectBreakdown, weakSubjects, recentMistakes })
// Returns: [String insights]
```

**Prompt engineering rules:**
- Always include the student's `educationLevel` in the system prompt.
- For step-by-step style, force numbered steps in the response.
- Ask Gemini to return JSON (use `responseMimeType: 'application/json'`).
- Validate the JSON structure before saving — if Gemini returns invalid JSON, retry once.

---

## 6. Authentication Middleware — `src/middleware/auth.js`

```js
// Verify JWT from Authorization: Bearer <token> header
// Attach req.user = { id, email, educationLevel } on success
// Return 401 if missing/expired/invalid
```

---

## 7. XP & Level System — `src/services/xp.service.js`

| Action | XP Reward |
|---|---|
| Ask a question | +10 XP |
| Bookmark an answer | +5 XP |
| Complete a quiz (any score) | +15 XP |
| Quiz score ≥ 80% | +10 XP bonus |
| Daily login streak (each day) | +5 XP |

**Level thresholds:**
```
Level 1: 0 XP
Level 2: 100 XP
Level 3: 250 XP
Level 4: 500 XP
Level 5: 900 XP
...formula: level_n = 100 * n * (n-1) / 2
```

**Badge triggers:**
| Badge | Condition |
|---|---|
| `first_question` | First question asked |
| `bookworm` | 10+ bookmarks |
| `quiz_master` | 5 quizzes with ≥ 80% |
| `streak_7` | 7-day streak |
| `level_5` | Reach level 5 |

---

## 8. Security Implementation

- [ ] Password hashing: bcrypt with salt rounds = 12
- [ ] JWT: sign with RS256 or HS256 (HS256 for simplicity), expiry = 7d
- [ ] Rate limiting: `express-rate-limit` — 100 req/15min per IP
- [ ] Helmet.js: set secure HTTP headers
- [ ] Input validation: `express-validator` on all POST/PUT routes
- [ ] Image upload: validate MIME type (image/jpeg, image/png only), max 5 MB
- [ ] Abuse detection: block if >50 questions/hour per user
- [ ] CORS: allow only the app's origin in production

---

## 9. Implementation Phases & Task List

### Phase 0 — Project Bootstrap
- [ ] `npm init`, install all dependencies
- [ ] Setup ESLint + Prettier
- [ ] Create `.env.example` and `.gitignore`
- [ ] Setup `server.js` and `src/app.js` with Express boilerplate
- [ ] Connect MongoDB via `src/config/db.js`
- [ ] Init Gemini client via `src/config/gemini.js`
- [ ] Setup global error handler middleware

### Phase 1 — Auth System (Priority: HIGH)
- [ ] Create `User` Mongoose model
- [ ] `POST /api/auth/register` — validate, hash password, save, return JWT
- [ ] `POST /api/auth/login` — verify credentials, return JWT
- [ ] `auth.js` middleware — protect all subsequent routes
- [ ] `POST /api/auth/2fa/setup` — generate TOTP secret + QR code
- [ ] `POST /api/auth/2fa/verify` — verify OTP
- [ ] **Test**: auth.test.js — register, login, invalid creds, 401 on protected routes

### Phase 2 — User Profile
- [ ] `GET /api/user/me`
- [ ] `PUT /api/user/me` — update profile fields
- [ ] `PUT /api/user/me/password` — change password (verify old password)
- [ ] `PUT /api/user/me/avatar` — Multer upload → Firebase/Cloudinary → save URL
- [ ] **Test**: user.test.js

### Phase 3 — Question & AI Answer (Priority: HIGH)
- [ ] Create `Question` Mongoose model
- [ ] Implement `gemini.service.js` → `answerQuestion()`
- [ ] `POST /api/questions` — accept text + optional image, call Gemini, save Question, award XP
- [ ] `GET /api/questions` — paginated list with filters
- [ ] `GET /api/questions/:id`
- [ ] `DELETE /api/questions/:id`
- [ ] `GET /api/questions/search` — MongoDB text search
- [ ] `GET /api/questions/trending` — aggregate most common subjects
- [ ] **Test**: question.test.js — mock Gemini service

### Phase 4 — Bookmarks
- [ ] Create `Bookmark` model
- [ ] `POST /api/bookmarks`
- [ ] `GET /api/bookmarks` — paginated
- [ ] `DELETE /api/bookmarks/:questionId`
- [ ] `PUT /api/bookmarks/:questionId/note`
- [ ] Award +5 XP on bookmark

### Phase 5 — Quiz Generation (Priority: HIGH)
- [ ] Create `Quiz` and `QuizAttempt` models
- [ ] Implement `gemini.service.js` → `generateQuiz()`
- [ ] `POST /api/quiz/generate` — call Gemini, save Quiz
- [ ] `GET /api/quiz` — list quizzes
- [ ] `GET /api/quiz/:id`
- [ ] `POST /api/quiz/:id/attempt` — grade answers, save attempt, award XP
- [ ] `GET /api/quiz/attempts`
- [ ] **Test**: quiz.test.js

### Phase 6 — Progress & Insights
- [ ] `GET /api/progress/dashboard` — aggregate stats from Question, QuizAttempt
- [ ] `GET /api/progress/insights` — call `gemini.service.js` → `generateInsights()`
- [ ] Calculate streak from daily login events

### Phase 7 — Gamification
- [ ] Implement `xp.service.js` — `awardXP()`, `checkLevelUp()`, `checkBadges()`
- [ ] Hook `awardXP()` into question submit, quiz attempt, bookmark endpoints
- [ ] `GET /api/gamification/me`
- [ ] `GET /api/gamification/leaderboard` — query top 20 users sorted by XP
- [ ] `POST /api/gamification/theme` — unlock/set theme

### Phase 8 — Notifications
- [ ] Create `Notification` model
- [ ] Background job (cron / setInterval) to generate:
  - Daily review reminders for bookmarked answers
  - Mistake alerts when same subject fails repeatedly
  - Weekly summary
- [ ] `GET /api/notifications`
- [ ] `PUT /api/notifications/:id/read`
- [ ] `PUT /api/notifications/read-all`
- [ ] `DELETE /api/notifications/:id`

### Phase 9 — Polish & Testing
- [ ] Write Jest unit tests for all services
- [ ] Write Supertest integration tests for all route groups
- [ ] Add request logging (Morgan)
- [ ] API documentation (Swagger / Postman collection)
- [ ] Security audit: check all validators, rate limits, CORS

---

## 10. Android ↔ Backend Integration Notes (for Kotlin agent)

| Feature | Android Side | Backend Endpoint |
|---|---|---|
| Register/Login | `AuthRepository` → Retrofit | `POST /api/auth/register` / `POST /api/auth/login` |
| Store JWT | `DataStore<Preferences>` (encrypted) | — |
| Ask Question | Camera/Gallery → compress → multipart POST | `POST /api/questions` |
| View History | `QuestionHistoryViewModel` + `RecyclerView` | `GET /api/questions?page=1` |
| Bookmarks | Swipe-to-bookmark or FAB | `POST /api/bookmarks` |
| Practice Quiz | Quiz Fragment + countdown timer | `POST /api/quiz/generate` → `POST /api/quiz/:id/attempt` |
| Dashboard | `ProgressViewModel` → charts (MPAndroidChart) | `GET /api/progress/dashboard` |
| Leaderboard | `RecyclerView` with rank badges | `GET /api/gamification/leaderboard` |
| Notifications | Local push via WorkManager + poll API | `GET /api/notifications` |

---

## 11. Response Format Convention
All API responses follow this envelope:

**Success:**
```json
{
  "success": true,
  "data": { ... },
  "message": "optional message"
}
```

**Error:**
```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Email is required",
    "details": [...]
  }
}
```

---

## 12. Definition of Done
- [ ] All Phase 1–8 endpoints implemented and manually tested via Postman
- [ ] All Jest tests pass (`npm test`)
- [ ] `npm run lint` passes with 0 errors
- [ ] `.env.example` updated with all required variables
- [ ] Android app can successfully call every endpoint from an emulator
- [ ] README.md documents: setup, run commands, endpoint list

