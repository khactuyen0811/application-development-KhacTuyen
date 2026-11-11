const router = require('express').Router();

/**
 * Each module owns one router file. Mounting is defensive so a partially
 * implemented backend can still boot while other modules are in progress.
 */
const mounts = [
  ['/auth', './auth.routes'],
  ['/user', './user.routes'],
  ['/questions', './question.routes'],
  ['/bookmarks', './bookmark.routes'],
  ['/quiz', './quiz.routes'],
  ['/progress', './progress.routes'],
  ['/gamification', './gamification.routes'],
  ['/notifications', './notification.routes'],
];

mounts.forEach(([basePath, modulePath]) => {
  try {
    router.use(basePath, require(modulePath));
  } catch (error) {
    // eslint-disable-next-line no-console
    console.warn(`[routes] skipped ${basePath}: ${error.message}`);
  }
});

module.exports = router;
