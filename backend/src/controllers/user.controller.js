const User = require('../models/User');
const authService = require('../services/auth.service');
const storageService = require('../services/storage.service');
const ApiError = require('../utils/ApiError');
const { success } = require('../utils/response');

const ALLOWED_PROFILE_FIELDS = ['name', 'subjects', 'explanationStyle', 'educationLevel'];

/** Returns the authenticated user's profile. */
async function getMe(req, res) {
  const user = await User.findById(req.user.id);
  if (!user) throw ApiError.notFound('User not found');
  return success(res, authService.serializeUser(user));
}

/** Updates the authenticated user's editable profile fields. */
async function updateMe(req, res) {
  const user = await User.findById(req.user.id);
  if (!user) throw ApiError.notFound('User not found');

  ALLOWED_PROFILE_FIELDS.forEach((field) => {
    if (req.body[field] !== undefined) user[field] = req.body[field];
  });

  await user.save();
  return success(res, authService.serializeUser(user), 'Profile updated');
}

/** Changes the authenticated user's password after verifying the old one. */
async function changePassword(req, res) {
  const { oldPassword, newPassword } = req.body;
  const user = await User.findById(req.user.id).select('+password');
  if (!user) throw ApiError.notFound('User not found');

  const matches = await user.comparePassword(oldPassword);
  if (!matches) throw ApiError.unauthorized('Current password is incorrect');

  user.password = newPassword;
  await user.save();
  return success(res, { updated: true }, 'Password changed');
}

/** Uploads and saves a new avatar image for the authenticated user. */
async function uploadAvatar(req, res) {
  if (!req.file) throw ApiError.badRequest('Avatar image is required');

  const user = await User.findById(req.user.id);
  if (!user) throw ApiError.notFound('User not found');

  const { url } = await storageService.uploadBuffer(req.file.buffer, {
    folder: 'ai-study-mentor/avatars',
  });

  user.avatar = url;
  await user.save();
  return success(res, { avatar: url }, 'Avatar updated');
}

module.exports = { getMe, updateMe, changePassword, uploadAvatar };
