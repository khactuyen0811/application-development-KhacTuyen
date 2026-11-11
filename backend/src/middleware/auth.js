const jwt = require('jsonwebtoken');
const { env } = require('../config/env');
const ApiError = require('../utils/ApiError');

/**
 * Verifies `Authorization: Bearer <token>` and attaches
 * `req.user = { id, email, educationLevel, twoFactorVerified }`.
 */
function auth(req, res, next) {
  const header = req.headers.authorization || '';
  const [scheme, token] = header.split(' ');

  if (scheme !== 'Bearer' || !token) {
    return next(ApiError.unauthorized('Missing or malformed Authorization header'));
  }

  try {
    const payload = jwt.verify(token, env.JWT_SECRET);
    req.user = {
      id: payload.sub || payload.id,
      email: payload.email,
      educationLevel: payload.educationLevel,
      twoFactorVerified: Boolean(payload.twoFactorVerified),
    };
    if (!req.user.id) {
      return next(ApiError.unauthorized('Token is missing the subject claim'));
    }
    return next();
  } catch (error) {
    const message =
      error.name === 'TokenExpiredError' ? 'Token has expired' : 'Invalid token';
    return next(ApiError.unauthorized(message));
  }
}

module.exports = auth;
