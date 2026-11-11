const router = require('express').Router();
const auth = require('../middleware/auth');
const controller = require('../controllers/progress.controller');

router.get('/dashboard', auth, controller.getDashboard);
router.get('/insights', auth, controller.getInsights);

/** Progress dashboard and AI insights routes. */
module.exports = router;
