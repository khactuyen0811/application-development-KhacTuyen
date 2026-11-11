const router = require('express').Router();
const auth = require('../middleware/auth');
const controller = require('../controllers/gamification.controller');

router.get('/me', auth, controller.getMe);
router.get('/leaderboard', auth, controller.getLeaderboard);
router.post('/theme', auth, controller.themeRules, controller.setTheme);

/** Gamification profile, leaderboard and theme routes. */
module.exports = router;
