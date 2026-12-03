const Quiz = require('../models/Quiz');
const QuizAttempt = require('../models/QuizAttempt');
const Question = require('../models/Question');
const geminiService = require('../services/gemini.service');
const xpService = require('../services/xp.service');
const ApiError = require('../utils/ApiError');
const asyncHandler = require('../utils/asyncHandler');
const { success, paginated } = require('../utils/response');

const QUIZ_TYPES = ['multiple_choice', 'short_answer', 'fill_in_blank'];
const DEFAULT_TYPES = [...QUIZ_TYPES];
const MAX_RECENT_QUESTIONS = 20;

function toPlain(doc) {
  if (!doc) return doc;
  return typeof doc.toObject === 'function' ? doc.toObject() : { ...doc };
}

function sanitizeQuiz(quiz) {
  const obj = toPlain(quiz);
  const questions = Array.isArray(obj.questions) ? obj.questions : [];
  obj.questionCount = questions.length;
  obj.questions = questions.map((question) => {
    const item = toPlain(question);
    delete item.correctAnswer;
    delete item.explanation;
    return item;
  });
  return obj;
}

function normalizeAnswer(value) {
  return String(value == null ? '' : value)
    .trim()
    .toLowerCase()
    .replace(/\s+/g, ' ');
}

function letterToIndex(value) {
  const normalized = normalizeAnswer(value);
  if (!/^[a-z]$/.test(normalized)) return -1;
  return normalized.charCodeAt(0) - 97;
}

function isCorrectAnswer(question, userAnswer) {
  const normalizedUser = normalizeAnswer(userAnswer);
  if (!normalizedUser) return false;

  const normalizedCorrect = normalizeAnswer(question.correctAnswer);
  const options = Array.isArray(question.options) ? question.options : [];

  if (question.type === 'multiple_choice' && options.length > 0) {
    const correctIndex = letterToIndex(question.correctAnswer);
    const correctOption =
      correctIndex >= 0 && correctIndex < options.length
        ? normalizeAnswer(options[correctIndex])
        : '';
    const userIndex = letterToIndex(userAnswer);
    const userOption =
      userIndex >= 0 && userIndex < options.length
        ? normalizeAnswer(options[userIndex])
        : '';

    const correctMatches = [normalizedCorrect, correctOption].filter(Boolean);
    const userMatches = [normalizedUser, userOption].filter(Boolean);
    return correctMatches.some((correct) => userMatches.includes(correct));
  }

  return normalizedUser === normalizedCorrect;
}

function parsePagination(query) {
  const page = Math.max(1, Number(query.page) || 1);
  const limit = Math.min(100, Math.max(1, Number(query.limit) || 20));
  return { page, limit, skip: (page - 1) * limit };
}

function normalizeGeneratedQuestions(rawQuestions, count) {
  return rawQuestions.slice(0, count).map((question) => ({
    questionText: question.questionText || question.text || '',
    type: QUIZ_TYPES.includes(question.type) ? question.type : 'short_answer',
    options: Array.isArray(question.options) ? question.options.map(String) : [],
    correctAnswer:
      question.correctAnswer == null ? '' : String(question.correctAnswer),
    explanation: question.explanation == null ? '' : String(question.explanation),
  }));
}

/** Generates and stores a quiz from the user's recent questions. */
const generate = asyncHandler(async (req, res) => {
  const userId = req.user.id;
  const subject = typeof req.body.basedOnSubject === 'string' ? req.body.basedOnSubject.trim() : '';
  const count = req.body.questionCount == null ? 5 : Number(req.body.questionCount);
  const types =
    Array.isArray(req.body.types) && req.body.types.length > 0
      ? req.body.types
      : DEFAULT_TYPES;

  const filter = { userId };
  if (subject) filter.subject = subject;

  const recentQuestions = await Question.find(filter)
    .sort({ createdAt: -1 })
    .limit(MAX_RECENT_QUESTIONS);

  let generated;
  try {
    generated = await geminiService.generateQuiz({
      subject,
      recentQuestions,
      count,
      types,
    });
  } catch (error) {
    if (error instanceof ApiError) throw error;
    if (error && error.code === 'AI_NOT_CONFIGURED') {
      throw new ApiError(503, 'AI_NOT_CONFIGURED', error.message || 'AI service is not configured');
    }
    throw new ApiError(
      502,
      'AI_GENERATION_FAILED',
      (error && error.message) || 'Failed to generate quiz'
    );
  }

  const rawQuestions = Array.isArray(generated)
    ? generated
    : generated && Array.isArray(generated.questions)
      ? generated.questions
      : [];

  if (rawQuestions.length === 0) {
    throw new ApiError(502, 'AI_GENERATION_FAILED', 'AI did not return any quiz questions');
  }

  const questions = normalizeGeneratedQuestions(rawQuestions, count);
  const quizSubject =
    subject || (recentQuestions[0] && recentQuestions[0].subject) || '';

  const quiz = await Quiz.create({
    userId,
    basedOnQuestions: recentQuestions
      .map((question) => question._id)
      .filter(Boolean),
    subject: quizSubject,
    questions,
    generatedAt: new Date(),
  });

  return success(res, sanitizeQuiz(quiz), 'Quiz generated', 201);
});

/** Lists the authenticated user's quizzes with answers hidden. */
const list = asyncHandler(async (req, res) => {
  const userId = req.user.id;
  const { page, limit, skip } = parsePagination(req.query);

  const [items, total] = await Promise.all([
    Quiz.find({ userId }).sort({ generatedAt: -1 }).skip(skip).limit(limit),
    Quiz.countDocuments({ userId }),
  ]);

  return paginated(res, items.map(sanitizeQuiz), { page, limit, total });
});

/** Lists the authenticated user's quiz attempts with the quiz subject. */
const listAttempts = asyncHandler(async (req, res) => {
  const userId = req.user.id;
  const { page, limit, skip } = parsePagination(req.query);

  const [attempts, total] = await Promise.all([
    QuizAttempt.find({ userId })
      .sort({ completedAt: -1 })
      .skip(skip)
      .limit(limit)
      .populate('quizId', 'subject'),
    QuizAttempt.countDocuments({ userId }),
  ]);

  const items = attempts.map((attempt) => {
    const obj = toPlain(attempt);
    const quiz = obj.quizId && typeof obj.quizId === 'object' ? toPlain(obj.quizId) : null;
    return {
      ...obj,
      quizId: quiz && quiz._id ? quiz._id : obj.quizId,
      subject: quiz ? quiz.subject : undefined,
    };
  });

  return paginated(res, items, { page, limit, total });
});

/** Returns a single owned quiz with answers hidden. */
const getById = asyncHandler(async (req, res) => {
  const quiz = await Quiz.findOne({
    _id: req.params.id,
    userId: req.user.id,
  });

  if (!quiz) throw ApiError.notFound('Quiz not found');

  return success(res, sanitizeQuiz(quiz));
});

/** Grades an attempt, stores it, awards XP, and returns instant feedback. */
const submitAttempt = asyncHandler(async (req, res) => {
  const userId = req.user.id;

  const quiz = await Quiz.findOne({
    _id: req.params.id,
    userId,
  });

  if (!quiz) throw ApiError.notFound('Quiz not found');

  const quizQuestions = Array.isArray(quiz.questions) ? quiz.questions : [];
  const submittedAnswers = req.body.answers;

  const seenIndexes = new Set();
  const graded = [];
  submittedAnswers.forEach(({ questionIndex, userAnswer }) => {
    if (seenIndexes.has(questionIndex)) return;
    seenIndexes.add(questionIndex);
    const question = quizQuestions[questionIndex];
    const correct = Boolean(question) && isCorrectAnswer(question, userAnswer);
    graded.push({
      questionIndex,
      userAnswer: userAnswer == null ? '' : String(userAnswer),
      isCorrect: correct,
      correctAnswer: question ? question.correctAnswer : undefined,
      explanation: question ? question.explanation : undefined,
    });
  });

  const totalQuestions = quizQuestions.length;
  const score = graded.filter((answer) => answer.isCorrect).length;
  const accuracy = totalQuestions > 0 ? Math.round((score / totalQuestions) * 100) : 0;

  await QuizAttempt.create({
    userId,
    quizId: quiz._id,
    answers: graded.map(({ questionIndex, userAnswer, isCorrect }) => ({
      questionIndex,
      userAnswer,
      isCorrect,
    })),
    score,
    totalQuestions,
    completedAt: new Date(),
  });

  const xpAmount = 15 + (accuracy >= 80 ? 10 : 0);
  let xpEarned = xpAmount;
  let streak = 0;
  try {
    const award = await xpService.awardXP(userId, xpAmount, { reason: 'quiz_attempt' });
    xpEarned = award && award.xpEarned != null ? award.xpEarned : xpAmount;
    if (typeof xpService.updateStreak === 'function') {
      try {
        const updated = await xpService.updateStreak(award && award.user);
        streak = (updated && updated.streak) || 0;
      } catch {
        streak = 0;
      }
    }
  } catch {
    xpEarned = 0;
  }

  return success(res, {
    score,
    totalQuestions,
    accuracy,
    feedback: graded.map(({ questionIndex, isCorrect, correctAnswer, explanation }) => ({
      questionIndex,
      isCorrect,
      correctAnswer,
      explanation,
    })),
    xpEarned,
    streak,
  });
});

module.exports = {
  generate,
  list,
  listAttempts,
  getById,
  submitAttempt,
};
