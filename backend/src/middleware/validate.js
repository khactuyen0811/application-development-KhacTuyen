const { validationResult } = require('express-validator');
const ApiError = require('../utils/ApiError');

/**
 * Converts express-validator errors into the shared error envelope.
 * Use as the last middleware of a validator chain.
 */
function validate(req, res, next) {
  const result = validationResult(req);
  if (result.isEmpty()) return next();

  const details = result.array().map(({ path, msg, type, location }) => ({
    field: path,
    message: msg,
    type,
    location,
  }));

  return next(ApiError.validation('Request validation failed', details));
}

module.exports = validate;
