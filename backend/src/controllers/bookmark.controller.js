const { body } = require('express-validator');
const Bookmark = require('../models/Bookmark');
const Question = require('../models/Question');
const validate = require('../middleware/validate');
const ApiError = require('../utils/ApiError');
const asyncHandler = require('../utils/asyncHandler');
const { success, paginated } = require('../utils/response');

const BOOKMARK_XP = 5;

function parsePagination(request) {
  const page = Math.max(1, Number(request.query.page) || 1);
  const limit = Math.min(100, Math.max(1, Number(request.query.limit) || 20));
  return { page, limit, skip: (page - 1) * limit };
}

async function awardBookmarkXp(userId) {
  try {
    await require('../services/xp.service').awardXP(userId, BOOKMARK_XP, {
      reason: 'bookmark',
    });
  } catch {
    return null;
  }
  return null;
}

/** Validation chain for bookmarking a question. */
const createBookmarkRules = [
  body('questionId').notEmpty().withMessage('questionId is required').isMongoId(),
  body('note').optional().isString().withMessage('note must be a string'),
  validate,
];

/** Validation chain for updating a bookmark note. */
const updateNoteRules = [
  body('note').exists().withMessage('note is required').isString().withMessage('note must be a string'),
  validate,
];

/** Creates or updates a bookmark for the current user. */
const createBookmark = asyncHandler(async (req, res) => {
  const userId = req.user.id;
  const { questionId, note } = req.body;

  const bookmark = await Bookmark.findOneAndUpdate(
    { userId, questionId },
    { $set: { note: note || '' } },
    { new: true, upsert: true, setDefaultsOnInsert: true }
  );

  await Question.updateOne({ _id: questionId, userId }, { $set: { isBookmarked: true } });
  await awardBookmarkXp(userId);

  return success(res, { bookmark }, 'Bookmark saved', 201);
});

/** Lists the current user's bookmarks with populated question details. */
const listBookmarks = asyncHandler(async (req, res) => {
  const { page, limit, skip } = parsePagination(req);
  const filter = { userId: req.user.id };

  const [items, total] = await Promise.all([
    Bookmark.find(filter)
      .sort({ createdAt: -1 })
      .skip(skip)
      .limit(limit)
      .populate('questionId', 'text subject difficultyLevel createdAt')
      .lean(),
    Bookmark.countDocuments(filter),
  ]);

  return paginated(res, items, { page, limit, total });
});

/** Removes a bookmark and clears the question's bookmarked flag. */
const deleteBookmark = asyncHandler(async (req, res) => {
  const userId = req.user.id;
  const { questionId } = req.params;

  const bookmark = await Bookmark.findOneAndDelete({ userId, questionId });
  if (!bookmark) throw ApiError.notFound('Bookmark not found');

  await Question.updateOne({ _id: questionId, userId }, { $set: { isBookmarked: false } });

  return success(res, { removed: true });
});

/** Updates the personal note attached to a bookmark. */
const updateNote = asyncHandler(async (req, res) => {
  const userId = req.user.id;
  const { questionId } = req.params;

  const bookmark = await Bookmark.findOneAndUpdate(
    { userId, questionId },
    { $set: { note: req.body.note } },
    { new: true }
  );

  if (!bookmark) throw ApiError.notFound('Bookmark not found');
  return success(res, { bookmark });
});

module.exports = {
  createBookmarkRules,
  updateNoteRules,
  createBookmark,
  listBookmarks,
  deleteBookmark,
  updateNote,
};
