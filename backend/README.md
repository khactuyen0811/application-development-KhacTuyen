# AI Study Mentor — Backend

REST API for the AI Study Mentor Android app. Built with Node.js, Express 4, MongoDB (Mongoose 8) and Google Gemini.

## Prerequisites

- Node.js 20+ (Node 26 LTS recommended)
- MongoDB 7, either locally installed or run through Docker
- A Google Gemini API key
- A Cloudinary account (avatar and question image uploads)

## Setup

```bash
cp .env.example .env
cp env/gemini.env.example env/gemini.env      # fill GEMINI_API_KEY
cp env/storage.env.example env/storage.env    # fill CLOUDINARY_* keys
npm install
```

Start MongoDB, then run the API:

```bash
docker compose up -d          # MongoDB 7 on localhost:27017
# OR use a locally installed mongod instead
npm run dev                   # nodemon + http://localhost:3000
```

Production-style start:

```bash
npm start
```

## Base URLs

| Client | Base URL |
|---|---|
| Desktop / Postman / curl | `http://localhost:3000` |
| Android emulator | `http://10.0.2.2:3000` |

Health check: `GET /health`.

## Endpoints

All protected routes require `Authorization: Bearer <jwt>`. Paths below are shown without the `/api` prefix used by the mount point.

### Auth — `/api/auth`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/register` | No | Register a new user and return a JWT |
| POST | `/login` | No | Log in and return a JWT |
| POST | `/logout` | Yes | Invalidate the token client-side |
| POST | `/2fa/setup` | Yes | Generate a 2FA secret and QR code |
| POST | `/2fa/verify` | Yes | Verify a 2FA OTP |
| POST | `/refresh` | No | Refresh an existing JWT |

### User — `/api/user`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/me` | Yes | Get the current user profile |
| PUT | `/me` | Yes | Update name, subjects, style, education level |
| PUT | `/me/password` | Yes | Change the password |
| PUT | `/me/avatar` | Yes | Upload a new avatar image |

### Questions — `/api/questions`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/` | Yes | Submit a question with text and optional image |
| GET | `/` | Yes | Paginated question history |
| GET | `/:id` | Yes | Get one question with its answer |
| DELETE | `/:id` | Yes | Delete a question |
| GET | `/search` | Yes | Search questions by keyword |
| GET | `/trending` | Yes | Frequently asked topics |

### Bookmarks — `/api/bookmarks`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/` | Yes | Bookmark a question |
| GET | `/` | Yes | List bookmarks (paginated) |
| DELETE | `/:questionId` | Yes | Remove a bookmark |
| PUT | `/:questionId/note` | Yes | Add or edit a bookmark note |

### Quiz — `/api/quiz`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/generate` | Yes | Generate a quiz from recent questions |
| GET | `/` | Yes | List the user's quizzes |
| GET | `/:id` | Yes | Get a specific quiz |
| POST | `/:id/attempt` | Yes | Submit answers and receive feedback |
| GET | `/attempts` | Yes | List all quiz attempts |

### Progress — `/api/progress`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/dashboard` | Yes | Full dashboard statistics |
| GET | `/insights` | Yes | AI-generated learning insights |

### Gamification — `/api/gamification`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/me` | Yes | XP, level, badges and theme |
| GET | `/leaderboard` | Yes | Global leaderboard (top 20) |
| POST | `/theme` | Yes | Unlock or set an avatar theme |

### Notifications — `/api/notifications`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/` | Yes | List notifications (`?unread=true` supported) |
| PUT | `/read-all` | Yes | Mark all notifications as read |
| PUT | `/:id/read` | Yes | Mark one notification as read |
| DELETE | `/:id` | Yes | Delete a notification |

A background sweep runs every six hours (and on startup outside tests) to create review reminders, mistake alerts and Monday weekly summaries.

## Response Envelope

Success:

```json
{
  "success": true,
  "data": { "...": "..." },
  "message": "optional message"
}
```

Error:

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Email is required",
    "details": []
  }
}
```

Paginated data:

```json
{
  "success": true,
  "data": {
    "items": [],
    "pagination": { "page": 1, "limit": 20, "total": 0, "totalPages": 0 }
  }
}
```

## Tests and Lint

```bash
npm test          # Jest + Supertest, runs offline with mocked models
npm run lint      # ESLint over src and tests
npm run format    # Prettier
```

The Postman collection is at `postman/AI-Study-Mentor.postman_collection.json` and uses the `{{baseUrl}}` and `{{token}}` variables.

## Project Structure

```
backend/
├── src/
│   ├── config/            # env, database and third-party clients
│   ├── controllers/       # request handlers
│   ├── middleware/        # auth, upload, validation, error handling
│   ├── models/            # Mongoose schemas
│   ├── routes/            # route groups mounted under /api
│   ├── services/          # business logic, AI and background jobs
│   ├── utils/             # ApiError, asyncHandler, response helpers
│   └── app.js             # Express application
├── tests/                 # Jest + Supertest suites
├── env/                   # per-integration env examples
├── postman/               # API collection
├── .env.example
├── docker-compose.yml
├── eslint.config.js
├── package.json
└── server.js              # entry point
```

## Android Integration

- Send the JWT on every protected call: `Authorization: Bearer <jwt>`.
- Register/login responses contain `token`; persist it in encrypted `DataStore`.
- Question images use `multipart/form-data` with the file field named `image`.
- Avatar uploads use `multipart/form-data` with the file field named `avatar`.
- From the Android emulator use `http://10.0.2.2:3000`; cleartext HTTP must be allowed for local development.
