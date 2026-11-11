const { body, query } = require('express-validator');
const mongoose = require('mongoose');
const Question = require('../models/Question');
const storage = require('../services/storage.service');
const gemini = require('../services/gemini.service');
const validate = require('../middleware/validate');
const ApiError = require('../utils/ApiError');
const asyncHandler = require('../utils/asyncHandler');
const { success, paginated } = require('../utils/response');
const { env } = require('../config/env');

const QUESTION_XP = 10;
const SORTABLE_FIELDS = new Set(['createdAt', 'updatedAt', 'subject', 'difficultyLevel']);

function parsePagination(request) {
  const page = Math.max(1, Number(request.query.page) || 1);
  const limit = Math.min(100, Math.max(1, Number(request.query.limit) || 20));
  return { page, limit, skip: (page - 1) * limit };
}

function sortClause(sortBy) {
  const field = SORTABLE_FIELDS.has(sortBy) ? sortBy : 'createdAt';
  return { [field]: -1 };
}

function escapeRegex(value) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

async function awardQuestionXp(userId) {
  try {
    await require('../services/xp.service').awardXP(userId, QUESTION_XP, { reason: 'question' });
  } catch {
    return null;
  }
  return null;
}

/** Validation chain for creating a question. */
const createQuestionRules = [
  body('text')
    .trim()
    .notEmpty()
    .withMessage('Question text is required')
    .isLength({ max: 5000 })
    .withMessage('Question text must be 5000 characters or fewer'),
  validate,
];

/** Validation chain for searching questions. */
const searchQuestionsRules = [
  query('q').trim().notEmpty().withMessage('Search keyword "q" is required'),
  validate,
];

/** Creates a question, calls Gemini for the answer, saves it and awards XP. */
const createQuestion = asyncHandler(async (req, res) => {
  const userId = req.user.id;
  const oneHourAgo = new Date(Date.now() - 60 * 60 * 1000);
  const recentCount = await Question.countDocuments({
    userId,
    createdAt: { $gte: oneHourAgo },
  });

  if (recentCount > env.MAX_QUESTIONS_PER_HOUR) {
    throw ApiError.tooManyRequests(
      'Hourly question limit reached, please try again later'
    );
  }

  let imageUrl;
  let imagePublicId;
  if (req.file) {
    const uploaded = await storage.uploadBuffer(req.file.buffer, {
      folder: 'ai-study-mentor/questions',
    });
    imageUrl = uploaded.url;
    imagePublicId = uploaded.publicId;
  }

  const text = req.body.text;
  const aiAnswer = await gemini.answerQuestion({
    text,
    imageBase64: req.file ? req.file.buffer.toString('base64') : undefined,
    educationLevel: req.user.educationLevel,
    explanationStyle: req.body.explanationStyle || 'step_by_step',
  });

  const question = await Question.create({
    userId,
    text,
    imageUrl,
    imagePublicId,
    subject: aiAnswer.subject,
    difficultyLevel: aiAnswer.difficultyLevel,
    answer: aiAnswer.answer,
  });

  await awardQuestionXp(userId);

  const plain = typeof question.toObject === 'function' ? question.toObject() : question;
  return success(res, { question: plain, xpEarned: QUESTION_XP }, 'Question answered', 201);
});

/** Lists the current user's questions with pagination and optional subject filter. */
const listQuestions = asyncHandler(async (req, res) => {
  const { page, limit, skip } = parsePagination(req);
  const filter = { userId: req.user.id };
  if (req.query.subject) filter.subject = req.query.subject;

  const [items, total] = await Promise.all([
    Question.find(filter).sort(sortClause(req.query.sortBy)).skip(skip).limit(limit).lean(),
    Question.countDocuments(filter),
  ]);

  return paginated(res, items, { page, limit, total });
});

/** Searches the current user's questions by case-insensitive keyword. */
const searchQuestions = asyncHandler(async (req, res) => {
  const { page, limit, skip } = parsePagination(req);
  const filter = {
    userId: req.user.id,
    text: { $regex: escapeRegex(req.query.q), $options: 'i' },
  };
  if (req.query.subject) filter.subject = req.query.subject;

  const [items, total] = await Promise.all([
    Question.find(filter).sort({ createdAt: -1 }).skip(skip).limit(limit).lean(),
    Question.countDocuments(filter),
  ]);

  return paginated(res, items, { page, limit, total });
});

/** Returns the top five subjects asked about by the current user. */
const trendingQuestions = asyncHandler(async (req, res) => {
  const userId = mongoose.Types.ObjectId.isValid(req.user.id)
    ? new mongoose.Types.ObjectId(req.user.id)
    : req.user.id;

  const rows = await Question.aggregate([
    { $match: { userId } },
    { $group: { _id: '$subject', count: { $sum: 1 } } },
    { $sort: { count: -1 } },
    { $limit: 5 },
    { $project: { _id: 0, subject: '$_id', count: 1 } },
  ]);

  return success(res, rows);
});

/** Returns one question belonging to the current user. */
const getQuestion = asyncHandler(async (req, res) => {
  const question = await Question.findOne({
    _id: req.params.id,
    userId: req.user.id,
  }).lean();

  if (!question) throw ApiError.notFound('Question not found');
  return success(res, { question });
});

/** Deletes one question belonging to the current user. */
const deleteQuestion = asyncHandler(async (req, res) => {
  const deleted = await Question.findOneAndDelete({
    _id: req.params.id,
    userId: req.user.id,
  });

  if (!deleted) throw ApiError.notFound('Question not found');
  return success(res, { deleted: true });
});

module.exports = {
  createQuestionRules,
  searchQuestionsRules,
  createQuestion,
  listQuestions,
  searchQuestions,
  trendingQuestions,
  getQuestion,
  deleteQuestion,
};
