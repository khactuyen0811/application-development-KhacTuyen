/**
 * Wraps an async Express handler so rejected promises reach the error
 * middleware instead of crashing the process.
 */
function asyncHandler(handler) {
  return function wrapped(req, res, next) {
    Promise.resolve(handler(req, res, next)).catch(next);
  };
}

module.exports = asyncHandler;
