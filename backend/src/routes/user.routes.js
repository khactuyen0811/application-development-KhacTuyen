const express = require('express');
const { body } = require('express-validator');
const auth = require('../middleware/auth');
const validate = require('../middleware/validate');
const upload = require('../middleware/upload');
const asyncHandler = require('../utils/asyncHandler');
const controller = require('../controllers/user.controller');

const EDUCATION_LEVELS = ['middle_school', 'high_school', 'university'];
const EXPLANATION_STYLES = ['short', 'detailed', 'step_by_step'];

const router = express.Router();

const updateValidators = [
  body('name').optional().trim().notEmpty().withMessage('Name cannot be empty').isLength({ max: 120 }),
  body('subjects').optional().isArray().withMessage('Subjects must be an array'),
  body('subjects.*').optional().isString().trim().notEmpty(),
  body('explanationStyle').optional().isIn(EXPLANATION_STYLES),
  body('educationLevel').optional().isIn(EDUCATION_LEVELS),
  validate,
];

const passwordValidators = [
  body('oldPassword').isString().notEmpty().withMessage('Current password is required'),
  body('newPassword')
    .isString()
    .isLength({ min: 8 })
    .withMessage('New password must be at least 8 characters')
    .matches(/[a-z]/)
    .withMessage('New password must contain a lowercase letter')
    .matches(/[A-Z]/)
    .withMessage('New password must contain an uppercase letter')
    .matches(/\d/)
    .withMessage('New password must contain a number'),
  validate,
];

router.use(auth);
router.get('/me', asyncHandler(controller.getMe));
router.put('/me', updateValidators, asyncHandler(controller.updateMe));
router.put('/me/password', passwordValidators, asyncHandler(controller.changePassword));
router.put('/me/avatar', upload.single('avatar'), asyncHandler(controller.uploadAvatar));

module.exports = router;
