package com.example.asm_dong.data.remote

import com.example.asm_dong.data.remote.auth.AuthResponse
import com.example.asm_dong.data.remote.chat.QuestionDto
import com.example.asm_dong.data.remote.gamification.GamificationMeDto
import com.example.asm_dong.data.remote.gamification.LeaderboardDto
import com.example.asm_dong.data.remote.progress.DashboardDto
import com.example.asm_dong.data.remote.quiz.AttemptResponse
import com.example.asm_dong.data.remote.quiz.QuizDto
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonContractTest {

    private val gson = Gson()

    private inline fun <reified T> parse(json: String): T =
        gson.fromJson(json, object : TypeToken<T>() {}.type)

    @Test
    fun parses_loginResponse() {
        val json = """
            {
              "success": true,
              "data": {
                "token": "jwt-token",
                "user": {
                  "id": "u1",
                  "email": "ada@example.com",
                  "name": "Ada",
                  "avatar": "https://cdn.example.com/a.png",
                  "educationLevel": "university",
                  "subjects": ["Math", "Physics"],
                  "explanationStyle": "step_by_step",
                  "twoFactorEnabled": false,
                  "xp": 310,
                  "level": 3,
                  "badges": [{"id": "first_question", "earnedAt": "2026-01-01T00:00:00.000Z"}],
                  "theme": "ocean",
                  "streak": 6,
                  "lastStudyDate": "2026-01-02T00:00:00.000Z",
                  "createdAt": "2025-12-01T00:00:00.000Z",
                  "updatedAt": "2026-01-02T00:00:00.000Z"
                }
              },
              "message": "Login successful"
            }
        """.trimIndent()

        val envelope = parse<ApiEnvelope<AuthResponse>>(json)
        val data = envelope.unwrap()

        assertTrue(envelope.success)
        assertEquals("jwt-token", data.token)
        assertEquals("u1", data.user.id)
        assertEquals("ada@example.com", data.user.email)
        assertEquals("Ada", data.user.name)
        assertEquals("https://cdn.example.com/a.png", data.user.avatar)
        assertEquals("university", data.user.educationLevel)
        assertEquals(listOf("Math", "Physics"), data.user.subjects)
        assertEquals("step_by_step", data.user.explanationStyle)
        assertEquals(310, data.user.xp)
        assertEquals(3, data.user.level)
        assertEquals(6, data.user.streak)
        assertEquals("ocean", data.user.theme)
        assertEquals(1, data.user.badges.size)
    }

    @Test
    fun parses_questionsPagedResponse() {
        val json = """
            {
              "success": true,
              "data": {
                "items": [
                  {
                    "_id": "q1",
                    "userId": "u1",
                    "text": "What is 2 + 2?",
                    "imageUrl": null,
                    "subject": "Math",
                    "difficultyLevel": "easy",
                    "answer": {
                      "text": "4",
                      "simplifiedExplanation": "Add the two numbers",
                      "alternativeApproaches": ["Count on your fingers"],
                      "keyConceptsSummary": "Addition",
                      "commonMistakes": ["Forgetting the carry"],
                      "followUpQuestions": ["What is 2 + 3?"]
                    },
                    "isBookmarked": true,
                    "createdAt": "2026-01-01T00:00:00.000Z",
                    "updatedAt": "2026-01-01T00:00:00.000Z",
                    "__v": 0
                  }
                ],
                "pagination": {"page": 1, "limit": 20, "total": 1, "totalPages": 1}
              },
              "message": "Questions fetched"
            }
        """.trimIndent()

        val envelope = parse<ApiEnvelope<PagedData<QuestionDto>>>(json)
        val page = envelope.unwrap()
        val question = page.items.single()

        assertEquals("q1", question.id)
        assertEquals("What is 2 + 2?", question.text)
        assertEquals("Math", question.subject)
        assertTrue(question.isBookmarked)
        assertEquals("4", question.answer?.text)
        assertEquals("Add the two numbers", question.answer?.simplifiedExplanation)
        assertEquals(listOf("What is 2 + 3?"), question.answer?.followUpQuestions)
        assertEquals(1, page.pagination?.total)
    }

    @Test
    fun parses_quizGenerateResponse() {
        val json = """
            {
              "success": true,
              "data": {
                "_id": "quiz1",
                "userId": "u1",
                "basedOnQuestions": ["q1"],
                "subject": "Math",
                "questionCount": 2,
                "questions": [
                  {
                    "questionText": "What is 2 + 2?",
                    "type": "multiple_choice",
                    "options": ["3", "4", "5"],
                    "_id": "q1"
                  },
                  {
                    "questionText": "Explain addition.",
                    "type": "short_answer",
                    "options": []
                  }
                ],
                "generatedAt": "2026-01-02T00:00:00.000Z",
                "createdAt": "2026-01-02T00:00:00.000Z",
                "updatedAt": "2026-01-02T00:00:00.000Z",
                "__v": 0
              },
              "message": "Quiz generated"
            }
        """.trimIndent()

        val quiz = parse<ApiEnvelope<QuizDto>>(json).unwrap()

        assertEquals("quiz1", quiz.id)
        assertEquals("Math", quiz.subject)
        assertEquals(2, quiz.questions.size)
        assertEquals("What is 2 + 2?", quiz.questions[0].questionText)
        assertEquals("multiple_choice", quiz.questions[0].type)
        assertEquals(listOf("3", "4", "5"), quiz.questions[0].options)
        assertEquals("short_answer", quiz.questions[1].type)
    }

    @Test
    fun parses_attemptResponse() {
        val json = """
            {
              "success": true,
              "data": {
                "score": 1,
                "totalQuestions": 2,
                "accuracy": 50,
                "feedback": [
                  {
                    "questionIndex": 0,
                    "isCorrect": true,
                    "correctAnswer": "B",
                    "explanation": "4 is option B"
                  },
                  {
                    "questionIndex": 1,
                    "isCorrect": false,
                    "correctAnswer": "Addition combines values",
                    "explanation": null,
                    "userAnswer": "subtraction"
                  }
                ],
                "xpEarned": 15
              },
              "message": "Attempt submitted"
            }
        """.trimIndent()

        val attempt = parse<ApiEnvelope<AttemptResponse>>(json).unwrap()

        assertEquals(1, attempt.score)
        assertEquals(2, attempt.totalQuestions)
        assertEquals(50, attempt.accuracy)
        assertEquals(15, attempt.xpEarned)
        assertEquals(2, attempt.feedback.size)
        assertTrue(attempt.feedback[0].isCorrect)
        assertEquals(0, attempt.feedback[0].questionIndex)
        assertEquals("B", attempt.feedback[0].correctAnswer)
        assertFalse(attempt.feedback[1].isCorrect)
        assertNull(attempt.feedback[1].explanation)
        assertEquals("Addition combines values", attempt.feedback[1].correctAnswer)
    }

    @Test
    fun parses_dashboard() {
        val json = """
            {
              "success": true,
              "data": {
                "totalQuestions": 12,
                "subjectBreakdown": {"Math": 7, "Physics": 5},
                "quizAccuracy": 83.3,
                "totalQuizzes": 4,
                "timeSpentMinutes": 20,
                "streak": 6,
                "xp": 310,
                "level": 3,
                "weakSubjects": ["Physics"]
              }
            }
        """.trimIndent()

        val dashboard = parse<ApiEnvelope<DashboardDto>>(json).unwrap()

        assertEquals(12, dashboard.totalQuestions)
        assertEquals(7, dashboard.subjectBreakdown["Math"])
        assertEquals(5, dashboard.subjectBreakdown["Physics"])
        assertEquals(83.3, dashboard.quizAccuracy, 0.001)
        assertEquals(4, dashboard.totalQuizzes)
        assertEquals(20, dashboard.timeSpentMinutes)
        assertEquals(6, dashboard.streak)
        assertEquals(310, dashboard.xp)
        assertEquals(3, dashboard.level)
        assertEquals(listOf("Physics"), dashboard.weakSubjects)
    }

    @Test
    fun parses_gamificationMe() {
        val json = """
            {
              "success": true,
              "data": {
                "xp": 310,
                "level": 3,
                "nextLevelAt": 500,
                "progressPercent": 62,
                "badges": [
                  {
                    "id": "first_question",
                    "name": "First Question",
                    "description": "Ask your first question",
                    "icon": "help-circle",
                    "earned": true,
                    "earnedAt": "2026-01-01T00:00:00.000Z"
                  },
                  {
                    "id": "streak_7",
                    "name": "On Fire",
                    "description": "Study for 7 days in a row",
                    "icon": "flame",
                    "earned": false,
                    "earnedAt": null
                  }
                ],
                "theme": "ocean",
                "streak": 6
              }
            }
        """.trimIndent()

        val me = parse<ApiEnvelope<GamificationMeDto>>(json).unwrap()

        assertEquals(310, me.xp)
        assertEquals(3, me.level)
        assertEquals(500, me.nextLevelAt)
        assertEquals(62, me.progressPercent)
        assertEquals(2, me.badges.size)
        assertEquals("first_question", me.badges[0].id)
        assertEquals("First Question", me.badges[0].name)
        assertTrue(me.badges[0].earned)
        assertFalse(me.badges[1].earned)
        assertEquals("ocean", me.theme)
        assertEquals(6, me.streak)
    }

    @Test
    fun parses_leaderboard() {
        val json = """
            {
              "success": true,
              "data": {
                "leaderboard": [
                  {"rank": 1, "name": "Ada", "xp": 900, "level": 5, "avatar": null},
                  {"rank": 2, "name": "Bob", "xp": 500, "level": 4, "avatar": "https://cdn.example.com/b.png"}
                ]
              }
            }
        """.trimIndent()

        val leaderboard = parse<ApiEnvelope<LeaderboardDto>>(json).unwrap()

        assertEquals(2, leaderboard.leaderboard.size)
        assertEquals(1, leaderboard.leaderboard[0].rank)
        assertEquals("Ada", leaderboard.leaderboard[0].name)
        assertEquals(900, leaderboard.leaderboard[0].xp)
        assertNull(leaderboard.leaderboard[0].avatar)
        assertEquals("https://cdn.example.com/b.png", leaderboard.leaderboard[1].avatar)
    }
}
