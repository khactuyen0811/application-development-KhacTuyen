const express = require('express');
const { body } = require('express-validator');
const auth = require('../middleware/auth');
const validate = require('../middleware/validate');
const quizController = require('../controllers/quiz.controller');

const router = express.Router();

const QUIZ_TYPES = ['multiple_choice', 'short_answer', 'fill_in_blank'];

const generateValidators = [
  body('basedOnSubject').optional().isString().trim(),
  body('questionCount').optional().isInt({ min: 1, max: 20 }).toInt(),
  body('types').optional().isArray({ min: 1 }),
  body('types.*').optional().isIn(QUIZ_TYPES),
  validate,
];

const attemptValidators = [
  body('answers').isArray({ min: 1 }).withMessage('answers must be a non-empty array'),
  body('answers.*.questionIndex').isInt({ min: 0 }).toInt(),
  body('answers.*.userAnswer').isString(),
  validate,
];

router.use(auth);

router.post('/generate', generateValidators, quizController.generate);
router.get('/attempts', quizController.listAttempts);
router.get('/', quizController.list);
router.get('/:id', quizController.getById);
router.post('/:id/attempt', attemptValidators, quizController.submitAttempt);

/** Quiz routes mounted at /api/quiz. */
module.exports = router;
