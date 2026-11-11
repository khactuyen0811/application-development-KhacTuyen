const { body } = require('express-validator');
const User = require('../models/User');
const validate = require('../middleware/validate');
const ApiError = require('../utils/ApiError');
const asyncHandler = require('../utils/asyncHandler');
const { success } = require('../utils/response');
const {
  BADGE_CATALOG,
  levelForXp,
  xpForLevel,
  progressToNextLevel,
} = require('../services/xp.service');

const THEMES = ['default', 'ocean', 'forest', 'sunset'];
const LEADERBOARD_LIMIT = 20;

/** Validation chain for selecting an avatar theme. */
const themeRules = [
  body('theme')
    .isIn(THEMES)
    .withMessage(`theme must be one of: ${THEMES.join(', ')}`),
  validate,
];

/** Returns the current user's XP, level, badges, theme and streak. */
const getMe = asyncHandler(async (req, res) => {
  const user = await User.findById(req.user.id).lean();
  if (!user) throw ApiError.notFound('User not found');

  const xp = user.xp || 0;
  const progress = progressToNextLevel(xp);
  const level = progress.level;
  const earned = new Map((user.badges || []).map((badge) => [badge.id, badge.earnedAt]));

  const badges = BADGE_CATALOG.map((badge) => ({
    ...badge,
    earned: earned.has(badge.id),
    earnedAt: earned.has(badge.id) ? earned.get(badge.id) : null,
  }));

  return success(res, {
    xp,
    level,
    nextLevelAt: xpForLevel(level + 1),
    progressPercent: progress.percent,
    badges,
    theme: user.theme || 'default',
    streak: user.streak || 0,
  });
});

/** Returns the top 20 users ranked by XP. */
const getLeaderboard = asyncHandler(async (req, res) => {
  const users = await User.find({})
    .sort({ xp: -1 })
    .limit(LEADERBOARD_LIMIT)
    .lean();

  const leaderboard = users.map((user, index) => ({
    rank: index + 1,
    name: user.name,
    xp: user.xp || 0,
    level: user.level || levelForXp(user.xp || 0),
    avatar: user.avatar || null,
  }));

  return success(res, { leaderboard });
});

/** Updates the current user's avatar theme. */
const setTheme = asyncHandler(async (req, res) => {
  const user = await User.findByIdAndUpdate(
    req.user.id,
    { $set: { theme: req.body.theme } },
    { new: true }
  );
  if (!user) throw ApiError.notFound('User not found');

  return success(res, { theme: user.theme }, 'Theme updated');
});

module.exports = { themeRules, getMe, getLeaderboard, setTheme };
