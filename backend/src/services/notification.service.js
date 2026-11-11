const Notification = require('../models/Notification');

const SCHEDULER_INTERVAL_MS = 6 * 60 * 60 * 1000;
let schedulerTimer = null;

function startOfToday() {
  const date = new Date();
  date.setHours(0, 0, 0, 0);
  return date;
}

async function hasNotificationToday(userId, type) {
  const existing = await Notification.exists({
    userId,
    type,
    createdAt: { $gte: startOfToday() },
  });
  return Boolean(existing);
}

/** Creates a notification for a user. */
async function createNotification(userId, { type, message }) {
  return Notification.create({ userId, type, message });
}

/** Returns the number of unread notifications for a user. */
async function getUnreadCount(userId) {
  return Notification.countDocuments({ userId, isRead: false });
}

async function sweepReviewReminders() {
  try {
    const Bookmark = require('../models/Bookmark');
    const cutoff = new Date(Date.now() - 3 * 24 * 60 * 60 * 1000);
    const bookmarks = await Bookmark.find({ createdAt: { $lte: cutoff } })
      .select('userId')
      .lean();

    const userIds = [...new Set(bookmarks.map((item) => String(item.userId)).filter(Boolean))];
    let created = 0;

    for (const userId of userIds) {
      if (await hasNotificationToday(userId, 'reminder')) continue;
      await createNotification(userId, {
        type: 'reminder',
        message:
          'You have bookmarked questions older than 3 days. Review them today to keep the material fresh.',
      });
      created += 1;
    }

    return created;
  } catch {
    return 0;
  }
}

async function sweepMistakeAlerts() {
  try {
    const QuizAttempt = require('../models/QuizAttempt');
    const attempts = await QuizAttempt.find({})
      .sort({ completedAt: -1, createdAt: -1 })
      .limit(500)
      .populate('quizId', 'subject')
      .lean();

    const groups = new Map();
    for (const attempt of attempts) {
      const subject = attempt.quizId && attempt.quizId.subject;
      if (!subject || !attempt.userId) continue;
      const key = `${String(attempt.userId)}:${subject}`;
      if (!groups.has(key)) {
        groups.set(key, { userId: attempt.userId, subject, attempts: [] });
      }
      const group = groups.get(key);
      if (group.attempts.length < 3) group.attempts.push(attempt);
    }

    let created = 0;
    for (const group of groups.values()) {
      if (group.attempts.length < 3) continue;
      const allBelowSixty = group.attempts.every((attempt) => {
        if (!attempt.totalQuestions) return false;
        return attempt.score / attempt.totalQuestions < 0.6;
      });
      if (!allBelowSixty) continue;
      if (await hasNotificationToday(group.userId, 'mistake_alert')) continue;
      await createNotification(group.userId, {
        type: 'mistake_alert',
        message: `Your last 3 ${group.subject} quizzes were below 60%. Review the explanations and try again.`,
      });
      created += 1;
    }

    return created;
  } catch {
    return 0;
  }
}

async function sweepWeeklySummary() {
  if (new Date().getDay() !== 1) return 0;

  try {
    let userIds = [];
    try {
      const Bookmark = require('../models/Bookmark');
      userIds = await Bookmark.distinct('userId');
    } catch {
      userIds = [];
    }

    if (userIds.length === 0) {
      try {
        const QuizAttempt = require('../models/QuizAttempt');
        userIds = await QuizAttempt.distinct('userId');
      } catch {
        userIds = [];
      }
    }

    if (userIds.length === 0) {
      userIds = await Notification.distinct('userId', { type: 'summary' });
    }

    const uniqueUserIds = [...new Set(userIds.map((id) => String(id)).filter(Boolean))];
    let created = 0;

    for (const userId of uniqueUserIds) {
      if (await hasNotificationToday(userId, 'summary')) continue;
      await createNotification(userId, {
        type: 'summary',
        message:
          'Your weekly learning summary is ready. Check your dashboard for progress and focus areas.',
      });
      created += 1;
    }

    return created;
  } catch {
    return 0;
  }
}

/** Runs all notification sweeps and returns per-type creation counts. */
async function runNotificationSweep() {
  const reminders = await sweepReviewReminders();
  const mistakeAlerts = await sweepMistakeAlerts();
  const summaries = await sweepWeeklySummary();
  return { reminders, mistakeAlerts, summaries };
}

/** Starts the six-hour notification sweep timer once per process. */
function startNotificationScheduler() {
  if (process.env.NODE_ENV === 'test') return null;
  if (schedulerTimer) return schedulerTimer;

  runNotificationSweep().catch(() => undefined);
  schedulerTimer = setInterval(() => {
    runNotificationSweep().catch(() => undefined);
  }, SCHEDULER_INTERVAL_MS);

  if (typeof schedulerTimer.unref === 'function') schedulerTimer.unref();
  return schedulerTimer;
}

/** Stops the notification sweep timer. */
function stopNotificationScheduler() {
  if (!schedulerTimer) return;
  clearInterval(schedulerTimer);
  schedulerTimer = null;
}

module.exports = {
  createNotification,
  getUnreadCount,
  runNotificationSweep,
  startNotificationScheduler,
  stopNotificationScheduler,
};
