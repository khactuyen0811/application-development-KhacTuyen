const router = require('express').Router();
const auth = require('../middleware/auth');
const upload = require('../middleware/upload');
const controller = require('../controllers/question.controller');

router.post(
  '/',
  auth,
  upload.single('image'),
  controller.createQuestionRules,
  controller.createQuestion
);
router.get('/', auth, controller.listQuestions);
router.get('/search', auth, controller.searchQuestionsRules, controller.searchQuestions);
router.get('/trending', auth, controller.trendingQuestions);
router.get('/:id', auth, controller.getQuestion);
router.delete('/:id', auth, controller.deleteQuestion);

/** Question history, search, trending and AI-answer routes. */
module.exports = router;
