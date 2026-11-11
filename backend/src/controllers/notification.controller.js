const Notification = require('../models/Notification');
const ApiError = require('../utils/ApiError');
const { success, paginated } = require('../utils/response');

/** Lists the current user's notifications with pagination and optional unread filter. */
async function list(req, res) {
  const page = Math.max(1, Number.parseInt(req.query.page, 10) || 1);
  const limit = Math.min(100, Math.max(1, Number.parseInt(req.query.limit, 10) || 20));
  const filter = { userId: req.user.id };

  if (req.query.unread === 'true' || req.query.unread === '1') {
    filter.isRead = false;
  }

  const [items, total] = await Promise.all([
    Notification.find(filter)
      .sort({ createdAt: -1 })
      .skip((page - 1) * limit)
      .limit(limit)
      .lean(),
    Notification.countDocuments(filter),
  ]);

  return paginated(res, items, { page, limit, total });
}

/** Marks every unread notification of the current user as read. */
async function readAll(req, res) {
  const result = await Notification.updateMany(
    { userId: req.user.id, isRead: false },
    { $set: { isRead: true } }
  );
  return success(
    res,
    { modifiedCount: (result && result.modifiedCount) || 0 },
    'All notifications marked as read'
  );
}

/** Marks a single notification as read after verifying ownership. */
async function readOne(req, res, next) {
  const notification = await Notification.findOneAndUpdate(
    { _id: req.params.id, userId: req.user.id },
    { $set: { isRead: true } },
    { new: true }
  );

  if (!notification) {
    return next(ApiError.notFound('Notification not found'));
  }

  return success(res, notification, 'Notification marked as read');
}

/** Deletes a single notification after verifying ownership. */
async function remove(req, res, next) {
  const notification = await Notification.findOneAndDelete({
    _id: req.params.id,
    userId: req.user.id,
  });

  if (!notification) {
    return next(ApiError.notFound('Notification not found'));
  }

  return success(res, { id: req.params.id }, 'Notification deleted');
}

module.exports = { list, readAll, readOne, remove };
