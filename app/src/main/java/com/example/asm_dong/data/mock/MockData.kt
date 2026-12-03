package com.example.asm_dong.data.mock

import com.example.asm_dong.domain.model.Badge
import com.example.asm_dong.domain.model.BadgeCategory
import com.example.asm_dong.domain.model.ChatMessage
import com.example.asm_dong.domain.model.ChatSender
import com.example.asm_dong.domain.model.DailyStudy
import com.example.asm_dong.domain.model.DashboardStats
import com.example.asm_dong.domain.model.EducationLevel
import com.example.asm_dong.domain.model.ExplanationStyle
import com.example.asm_dong.domain.model.LeaderboardEntry
import com.example.asm_dong.domain.model.ProgressStats
import com.example.asm_dong.domain.model.QuestionFeedback
import com.example.asm_dong.domain.model.Quiz
import com.example.asm_dong.domain.model.QuestionType
import com.example.asm_dong.domain.model.QuizQuestion
import com.example.asm_dong.domain.model.QuizResult
import com.example.asm_dong.domain.model.ScanResult
import com.example.asm_dong.domain.model.Subject
import com.example.asm_dong.domain.model.SubjectShare
import com.example.asm_dong.domain.model.User

/**
 * Central static dataset shared by all screens. Replace with real repositories
 * when the backend (BE_PLAN.md) is integrated.
 */
object MockData {

    val currentUser: User = User(
        id = "u001",
        name = "Minh Nguyen",
        email = "minh.nguyen@student.edu.vn",
        educationLevel = EducationLevel.HIGH_SCHOOL,
        subjects = listOf("math", "physics", "english"),
        explanationStyle = ExplanationStyle.DETAILED,
        xp = 310,
        level = 3,
        xpToNextLevel = 500,
        streakDays = 6,
        avatarUrl = null
    )

    val subjects: List<Subject> = listOf(
        Subject("math", "Math", "calculate", 20),
        Subject("physics", "Physics", "science", 10),
        Subject("chemistry", "Chemistry", "experiment", 8),
        Subject("english", "English", "translate", 12),
        Subject("literature", "Literature", "auto_stories", 6),
        Subject("history", "History", "history_edu", 4)
    )

    val sampleChatMessages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "m001",
            sender = ChatSender.USER,
            text = "Giải phương trình x² + 5x + 6 = 0",
            timestamp = "14:02"
        ),
        ChatMessage(
            id = "m002",
            sender = ChatSender.AI,
            text = "Đây là phương trình bậc 2, ta có thể phân tích thành nhân tử hoặc dùng công thức nghiệm.",
            timestamp = "14:02",
            confidence = 98,
            finalAnswer = "x = -2 hoặc x = -3",
            steps = listOf(
                "Nhận diện: x² + 5x + 6 = 0 với a = 1, b = 5, c = 6.",
                "Tính delta: Δ = b² - 4ac = 25 - 24 = 1 > 0 ⇒ có 2 nghiệm phân biệt.",
                "Tính nghiệm: x = (-5 ± 1) / 2 ⇒ x = -2 hoặc x = -3.",
                "Kiểm tra lại bằng cách thay vào phương trình gốc."
            ),
            suggestions = listOf(
                "Phương trình bậc 3?",
                "Giải bằng đồ thị",
                "Áp dụng vào bài tập tương tự"
            )
        )
    )

    val mockAiReply: ChatMessage = ChatMessage(
        id = "m999",
        sender = ChatSender.AI,
        text = "Mình đã phân tích câu hỏi của bạn. Đây là lời giải theo từng bước nhé!",
        timestamp = "14:05",
        confidence = 95,
        finalAnswer = "Đáp án: x = -2 hoặc x = -3",
        steps = listOf(
            "Xác định dạng bài và phương pháp phù hợp.",
            "Thực hiện biến đổi từng bước theo trình tự.",
            "Kết luận và kiểm tra kết quả."
        ),
        suggestions = listOf("Giải thích đơn giản hơn", "Cho thêm ví dụ", "Bài tập tương tự")
    )

    val sampleQuiz: Quiz = Quiz(
        id = "q001",
        subjectName = "Math",
        difficulty = "Medium",
        timerSeconds = 600,
        xpReward = 45,
        questions = listOf(
            QuizQuestion(
                index = 0,
                type = QuestionType.MULTIPLE_CHOICE,
                text = "Nghiệm của phương trình x² + 5x + 6 = 0 là?",
                options = listOf("x = 2; x = 3", "x = -2; x = -3", "x = 2; x = -3", "x = -2; x = 3"),
                correctIndex = 1,
                explanation = "Δ = 25 - 24 = 1 > 0, x = (-5 ± 1)/2 ⇒ x = -2 hoặc x = -3."
            ),
            QuizQuestion(
                index = 1,
                type = QuestionType.MULTIPLE_CHOICE,
                text = "Đạo hàm của f(x) = 3x² - 4x + 1 là?",
                options = listOf("6x - 4", "3x - 4", "6x² - 4x", "x² - 4"),
                correctIndex = 0,
                explanation = "Quy tắc lũy thừa: (axⁿ)' = n·a·xⁿ⁻¹ ⇒ 6x - 4."
            ),
            QuizQuestion(
                index = 2,
                type = QuestionType.MULTIPLE_CHOICE,
                text = "Nếu sin(x) = 1/2 với 0° < x < 90° thì x bằng?",
                options = listOf("30°", "45°", "60°", "90°"),
                correctIndex = 0,
                explanation = "sin(30°) = 1/2 theo bảng giá trị lượng giác đặc biệt."
            ),
            QuizQuestion(
                index = 3,
                type = QuestionType.MULTIPLE_CHOICE,
                text = "Tập xác định của hàm số y = √(x - 2) là?",
                options = listOf("x ≥ 2", "x > 2", "x ≤ 2", "R"),
                correctIndex = 0,
                explanation = "Biểu thức trong căn không âm: x - 2 ≥ 0 ⇒ x ≥ 2."
            ),
            QuizQuestion(
                index = 4,
                type = QuestionType.MULTIPLE_CHOICE,
                text = "Tích phân ∫₀¹ 2x dx bằng?",
                options = listOf("1", "2", "1/2", "0"),
                correctIndex = 0,
                explanation = "∫2x dx = x², thay cận: 1² - 0² = 1."
            )
        )
    )

    val sampleQuizResult: QuizResult = QuizResult(
        correctCount = 4,
        totalQuestions = 5,
        subjectName = "Math",
        accuracyPercent = 80,
        timeSpentSeconds = 522,
        xpEarned = 45,
        currentStreakDays = 6,
        breakdown = listOf(
            QuestionFeedback(0, true, "x = -2; x = -3", "x = -2; x = -3", "Chính xác! Δ = 1 > 0."),
            QuestionFeedback(1, true, "6x - 4", "6x - 4", "Đúng theo quy tắc lũy thừa."),
            QuestionFeedback(2, true, "30°", "30°", "sin(30°) = 1/2."),
            QuestionFeedback(3, true, "x ≥ 2", "x ≥ 2", "Điều kiện trong căn không âm."),
            QuestionFeedback(4, false, "2", "1", "Quên thay cận trên: x² tại x = 1 là 1, không phải 2.")
        )
    )

    val dashboardStats: DashboardStats = DashboardStats(
        questionsAsked = 42,
        quizAccuracyPercent = 78,
        minutesToday = 45,
        bookmarks = 12
    )

    val progressStats: ProgressStats = ProgressStats(
        weeklyStudyMinutes = listOf(
            DailyStudy("Mon", 32),
            DailyStudy("Tue", 45),
            DailyStudy("Wed", 28),
            DailyStudy("Thu", 50),
            DailyStudy("Fri", 38),
            DailyStudy("Sat", 62),
            DailyStudy("Sun", 25)
        ),
        totalStudyMinutes = 280,
        weeklyGoalMinutes = 900,
        goalPercent = 31,
        subjectBreakdown = listOf(
            SubjectShare("Math", 40),
            SubjectShare("Physics", 25),
            SubjectShare("English", 20),
            SubjectShare("Other", 15)
        ),
        quizAccuracyPercent = 78
    )

    val scanResult: ScanResult = ScanResult(
        id = "s001",
        subjectName = "Math",
        ocrText = "Giải phương trình x² + 5x + 6 = 0",
        finalAnswer = "x = -2 hoặc x = -3",
        steps = listOf(
            "Phân tích nhân tử: x² + 5x + 6 = (x + 2)(x + 3) = 0.",
            "Suy ra x + 2 = 0 ⇒ x = -2 hoặc x + 3 = 0 ⇒ x = -3."
        ),
        commentary = "Phương trình có 2 nghiệm phân biệt vì Δ = 1 > 0. Bé kiểm tra bằng cách thay ngược lại kết quả nhé!",
        confidencePercent = 96
    )

    val badges: List<Badge> = listOf(
        Badge("early_bird", "Early Bird", "Complete your first study session", "wb_sunny", BadgeCategory.ACHIEVEMENT, true, 1, 1),
        Badge("streak_5", "5-Day Streak", "Study 5 days in a row", "local_fire_department", BadgeCategory.STREAK, true, 5, 5),
        Badge("calculus_novice", "Calculus Novice", "Finish 10 calculus questions", "functions", BadgeCategory.SUBJECT, true, 10, 10),
        Badge("speed_demon", "Speed Demon", "Finish a quiz under 5 minutes", "bolt", BadgeCategory.SPEED, true, 1, 1),
        Badge("exam_ready", "Exam Ready", "Score 80%+ on 5 mock exams", "verified", BadgeCategory.ACHIEVEMENT, false, 4, 5),
        Badge("night_owl", "Night Owl", "Study after 10 PM three times", "dark_mode", BadgeCategory.STREAK, false, 1, 3),
        Badge("perfect_100", "Perfect 100", "Get a full-score quiz", "emoji_events", BadgeCategory.ACHIEVEMENT, false, 0, 1),
        Badge("bookworm", "Bookworm", "Bookmark 10 answers", "menu_book", BadgeCategory.ACHIEVEMENT, false, 6, 10)
    )

    val leaderboard: List<LeaderboardEntry> = listOf(
        LeaderboardEntry(1, "Le Quang Minh", 500, 7, "face"),
        LeaderboardEntry(2, "Bao Tran", 480, 6, "sentiment_satisfied"),
        LeaderboardEntry(3, "Hoang Nam", 455, 6, "mood"),
        LeaderboardEntry(4, "Thuy Linh", 440, 5, "sentiment_very_satisfied"),
        LeaderboardEntry(5, "Duc Anh", 420, 5, "face_2"),
        LeaderboardEntry(6, "Gia Huy", 400, 5, "mood"),
        LeaderboardEntry(7, "Ngoc Mai", 385, 4, "sentiment_satisfied"),
        LeaderboardEntry(8, "Trong Nghia", 370, 4, "face"),
        LeaderboardEntry(9, "Ha Vy", 355, 4, "sentiment_very_satisfied"),
        LeaderboardEntry(10, "Khanh Duy", 340, 4, "face_2"),
        LeaderboardEntry(12, "Minh Nguyen", 310, 3, "person", true)
    )
}
