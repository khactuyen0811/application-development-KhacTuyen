const mongoose = require('mongoose');
const User = require('../models/User');
const Question = require('../models/Question');
const QuizAttempt = require('../models/QuizAttempt');
const geminiService = require('../services/gemini.service');
const ApiError = require('../utils/ApiError');
const asyncHandler = require('../utils/asyncHandler');
const { success } = require('../utils/response');

const TIME_PER_ATTEMPT_MINUTES = 5;
const WEAK_SUBJECT_LIMIT = 3;
const RECENT_ATTEMPT_LIMIT = 10;
const RECENT_MISTAKE_LIMIT = 20;

function toObjectId(value) {
  return mongoose.isValidObjectId(value) ? new mongoose.Types.ObjectId(value) : value;
}

function roundAccuracy(value) {
  return Math.round((Number(value) || 0) * 10) / 10;
}

/** Builds the aggregated dashboard payload for a user. */
async function buildDashboard(userId) {
  const objectId = toObjectId(userId);

  const [user, totalQuestions, breakdownRows, quizRows] = await Promise.all([
    User.findById(userId).lean(),
    Question.countDocuments({ userId: objectId }),
    Question.aggregate([
      { $match: { userId: objectId } },
      { $group: { _id: '$subject', count: { $sum: 1 } } },
      { $sort: { count: -1 } },
    ]),
    QuizAttempt.aggregate([
      { $match: { userId: objectId } },
      {
        $group: {
          _id: null,
          totalQuizzes: { $sum: 1 },
          avgAccuracy: {
            $avg: {
              $cond: [
                { $gt: ['$totalQuestions', 0] },
                { $multiply: [{ $divide: ['$score', '$totalQuestions'] }, 100] },
                0,
              ],
            },
          },
        },
      },
    ]),
  ]);

  const subjectBreakdown = {};
  breakdownRows.forEach((row) => {
    if (row && row._id) subjectBreakdown[row._id] = row.count;
  });

  const quizStats = quizRows[0] || { totalQuizzes: 0, avgAccuracy: 0 };
  const totalQuizzes = quizStats.totalQuizzes || 0;

  const sortedSubjects = Object.entries(subjectBreakdown).sort(
    (left, right) => right[1] - left[1]
  );
  const weakSubjects = sortedSubjects
    .slice(0, WEAK_SUBJECT_LIMIT)
    .map(([subject]) => subject);

  return {
    totalQuestions,
    subjectBreakdown,
    quizAccuracy: roundAccuracy(quizStats.avgAccuracy),
    totalQuizzes,
    timeSpentMinutes: totalQuizzes * TIME_PER_ATTEMPT_MINUTES,
    streak: (user && user.streak) || 0,
    xp: (user && user.xp) || 0,
    level: (user && user.level) || 1,
    weakSubjects,
  };
}

/** Returns aggregated learning statistics for the dashboard. */
const getDashboard = asyncHandler(async (req, res) => {
  const data = await buildDashboard(req.user.id);
  return success(res, data);
});

/** Returns AI-generated learning insights based on progress and mistakes. */
const getInsights = asyncHandler(async (req, res) => {
  const userId = req.user.id;
  const dashboard = await buildDashboard(userId);

  const mistakeRows = await QuizAttempt.aggregate([
    { $match: { userId: toObjectId(userId) } },
    { $sort: { completedAt: -1 } },
    { $limit: RECENT_ATTEMPT_LIMIT },
    { $unwind: '$answers' },
    { $match: { 'answers.isCorrect': false } },
    {
      $lookup: {
        from: 'quizzes',
        localField: 'quizId',
        foreignField: '_id',
        as: 'quiz',
      },
    },
    { $unwind: { path: '$quiz', preserveNullAndEmptyArrays: true } },
    {
      $project: {
        _id: 0,
        subject: '$quiz.subject',
        questionIndex: '$answers.questionIndex',
        userAnswer: '$answers.userAnswer',
      },
    },
    { $limit: RECENT_MISTAKE_LIMIT },
  ]);

  const recentMistakes = mistakeRows.map((row) => ({
    subject: row.subject || 'unknown',
    questionIndex: row.questionIndex,
    userAnswer: row.userAnswer,
  }));

  let insights;
  try {
    insights = await geminiService.generateInsights({
      subjectBreakdown: dashboard.subjectBreakdown,
      weakSubjects: dashboard.weakSubjects,
      recentMistakes,
    });
  } catch (error) {
    if (error && (error.status === 503 || error.code === 'AI_NOT_CONFIGURED')) {
      throw new ApiError(503, 'AI_NOT_CONFIGURED', 'AI insights are not configured');
    }
    throw error;
  }

  return success(res, { insights: Array.isArray(insights) ? insights : [] });
});

module.exports = { getDashboard, getInsights };
