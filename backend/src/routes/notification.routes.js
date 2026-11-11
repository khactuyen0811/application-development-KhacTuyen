const express = require('express');
const auth = require('../middleware/auth');
const asyncHandler = require('../utils/asyncHandler');
const controller = require('../controllers/notification.controller');

const router = express.Router();

router.get('/', auth, asyncHandler(controller.list));
router.put('/read-all', auth, asyncHandler(controller.readAll));
router.put('/:id/read', auth, asyncHandler(controller.readOne));
router.delete('/:id', auth, asyncHandler(controller.remove));

/** Notification routes mounted at /api/notifications. */
module.exports = router;
