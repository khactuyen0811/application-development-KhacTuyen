const User = require('../models/User');
const ApiError = require('../utils/ApiError');

/** XP awarded for each tracked study action. */
const XP_REWARDS = Object.freeze({
  QUESTION: 10,
  BOOKMARK: 5,
  QUIZ_COMPLETE: 15,
  QUIZ_HIGH_SCORE_BONUS: 10,
  DAILY_STREAK: 5,
});

/** XP required to reach each level, index 0 being level 1. */
const LEVEL_THRESHOLDS = Object.freeze([
  0, 100, 250, 500, 900, 1500, 2100, 2800, 3600, 4500,
]);

/** Metadata for every achievement shown on the Android achievements screen. */
const BADGE_CATALOG = Object.freeze([
  {
    id: 'first_question',
    name: 'First Question',
    description: 'Ask your first question',
    icon: 'help-circle',
  },
  {
    id: 'bookworm',
    name: 'Bookworm',
    description: 'Bookmark 10 answers',
    icon: 'book-open',
  },
  {
    id: 'quiz_master',
    name: 'Quiz Master',
    description: 'Score 80% or higher on 5 quizzes',
    icon: 'award',
  },
  {
    id: 'streak_7',
    name: 'On Fire',
    description: 'Study for 7 days in a row',
    icon: 'flame',
  },
  {
    id: 'level_5',
    name: 'Rising Star',
    description: 'Reach level 5',
    icon: 'star',
  },
]);

const DAY_MS = 24 * 60 * 60 * 1000;

function extendedThreshold(level) {
  return (100 * level * (level - 1)) / 2;
}

function startOfDay(value) {
  const date = new Date(value);
  date.setHours(0, 0, 0, 0);
  return date;
}

/** Returns the cumulative XP required to reach the given level. */
function xpForLevel(level) {
  const safeLevel = Math.max(1, Math.floor(Number(level) || 1));
  if (safeLevel <= LEVEL_THRESHOLDS.length) {
    return LEVEL_THRESHOLDS[safeLevel - 1];
  }
  return extendedThreshold(safeLevel);
}

/** Returns the level reached with the given cumulative XP. */
function levelForXp(xp) {
  const value = Math.max(0, Number(xp) || 0);
  let level = 1;
  while (xpForLevel(level + 1) <= value) {
    level += 1;
  }
  return level;
}

/** Returns level, XP inside the level, XP span to the next level and percent. */
function progressToNextLevel(xp) {
  const value = Math.max(0, Number(xp) || 0);
  const level = levelForXp(value);
  const currentThreshold = xpForLevel(level);
  const nextThreshold = xpForLevel(level + 1);
  const span = nextThreshold - currentThreshold;
  const xpIntoLevel = value - currentThreshold;
  const percent = span > 0 ? Math.min(100, Math.round((xpIntoLevel / span) * 100)) : 100;
  return { level, xpIntoLevel, xpForNextLevel: span, percent };
}

/** Adds XP atomically, recalculates the level, checks badges and reports changes. */
async function awardXP(userId, amount, options = {}) {
  const xpAmount = Math.max(0, Math.floor(Number(amount) || 0));
  const user = await User.findByIdAndUpdate(
    userId,
    { $inc: { xp: xpAmount } },
    { new: true }
  );
  if (!user) throw ApiError.notFound('User not found');

  const previousLevel = user.level || 1;
  const newLevel = levelForXp(user.xp);
  const leveledUp = newLevel > previousLevel;
  if (user.level !== newLevel) {
    user.level = newLevel;
    await user.save();
  }

  const newBadges = await checkBadges(user, options.context || {});
  return { user, xpEarned: xpAmount, leveledUp, newBadges };
}

/** Advances the daily study streak based on the last study date. */
async function updateStreak(user) {
  if (!user) return user;
  const today = startOfDay(new Date());
  const last = user.lastStudyDate ? startOfDay(user.lastStudyDate) : null;
  const diffDays = last ? Math.round((today - last) / DAY_MS) : null;

  if (diffDays === 0) return user;
  if (diffDays === 1) {
    user.streak = (user.streak || 0) + 1;
  } else {
    user.streak = 1;
  }

  user.lastStudyDate = new Date();
  await user.save();
  return user;
}

/** Awards any newly qualified badges idempotently and returns their ids. */
async function checkBadges(user, context = {}) {
  try {
    if (!user) return [];
    if (!Array.isArray(user.badges)) user.badges = [];

    const earned = new Set(user.badges.map((badge) => badge.id));
    const qualified = [];

    if ((context.totalQuestions || 0) >= 1) qualified.push('first_question');
    if ((context.bookmarkCount || 0) >= 10) qualified.push('bookworm');
    if ((context.highScoreQuizCount || 0) >= 5) qualified.push('quiz_master');
    if ((user.streak || 0) >= 7) qualified.push('streak_7');
    if ((user.level || levelForXp(user.xp || 0)) >= 5) qualified.push('level_5');

    const newBadges = qualified.filter((id) => !earned.has(id));
    if (newBadges.length === 0) return [];

    newBadges.forEach((id) => user.badges.push({ id, earnedAt: new Date() }));
    await user.save();
    return newBadges;
  } catch {
    return [];
  }
}

module.exports = {
  XP_REWARDS,
  LEVEL_THRESHOLDS,
  BADGE_CATALOG,
  levelForXp,
  xpForLevel,
  progressToNextLevel,
  awardXP,
  updateStreak,
  checkBadges,
};
