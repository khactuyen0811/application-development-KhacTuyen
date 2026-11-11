const express = require('express');
const { body } = require('express-validator');
const auth = require('../middleware/auth');
const validate = require('../middleware/validate');
const asyncHandler = require('../utils/asyncHandler');
const controller = require('../controllers/auth.controller');

const EDUCATION_LEVELS = ['middle_school', 'high_school', 'university'];
const EXPLANATION_STYLES = ['short', 'detailed', 'step_by_step'];

const router = express.Router();

const registerValidators = [
  body('email').trim().isEmail().withMessage('A valid email is required'),
  body('password')
    .isString()
    .withMessage('Password is required')
    .isLength({ min: 8 })
    .withMessage('Password must be at least 8 characters')
    .matches(/[a-z]/)
    .withMessage('Password must contain a lowercase letter')
    .matches(/[A-Z]/)
    .withMessage('Password must contain an uppercase letter')
    .matches(/\d/)
    .withMessage('Password must contain a number'),
  body('name').trim().notEmpty().withMessage('Name is required').isLength({ max: 120 }),
  body('educationLevel').optional().isIn(EDUCATION_LEVELS),
  body('subjects').optional().isArray().withMessage('Subjects must be an array'),
  body('subjects.*').optional().isString().trim().notEmpty(),
  body('explanationStyle').optional().isIn(EXPLANATION_STYLES),
  validate,
];

const loginValidators = [
  body('email').trim().isEmail().withMessage('A valid email is required'),
  body('password').isString().notEmpty().withMessage('Password is required'),
  validate,
];

const verifyTwoFactorValidators = [
  body('code').custom((value) => /^\d{6}$/.test(String(value))).withMessage('Code must be 6 digits'),
  validate,
];

router.post('/register', registerValidators, asyncHandler(controller.register));
router.post('/login', loginValidators, asyncHandler(controller.login));
router.post('/logout', auth, asyncHandler(controller.logout));
router.post('/2fa/setup', auth, asyncHandler(controller.setupTwoFactor));
router.post('/2fa/verify', auth, verifyTwoFactorValidators, asyncHandler(controller.verifyTwoFactor));
router.post('/refresh', auth, asyncHandler(controller.refresh));

module.exports = router;
