const User = require('../models/User');
const authService = require('../services/auth.service');
const ApiError = require('../utils/ApiError');
const { success } = require('../utils/response');

/** Registers a new account and returns a JWT. */
async function register(req, res) {
  const { email, password, name, educationLevel, subjects, explanationStyle } = req.body;
  const user = await authService.registerUser({
    email,
    password,
    name,
    educationLevel,
    subjects,
    explanationStyle,
  });
  const safe = authService.serializeUser(user);
  const token = authService.signToken(user);
  return success(
    res,
    {
      token,
      user: {
        id: safe.id,
        email: safe.email,
        name: safe.name,
        xp: safe.xp ?? 0,
        level: safe.level ?? 1,
      },
    },
    'Registration successful',
    201
  );
}

/** Authenticates a user and returns a JWT. */
async function login(req, res) {
  const { email, password } = req.body;
  const user = await authService.loginUser(email, password);
  const token = authService.signToken(user);
  return success(res, { token, user: authService.serializeUser(user) }, 'Login successful');
}

/** Stateless logout acknowledgement. */
async function logout(req, res) {
  return success(res, { loggedOut: true }, 'Logged out');
}

/** Generates a TOTP secret and QR code for the authenticated user. */
async function setupTwoFactor(req, res) {
  const user = await User.findById(req.user.id);
  if (!user) throw ApiError.notFound('User not found');
  const result = await authService.generateTwoFactorSecret(user);
  return success(res, result, 'Scan the QR code with your authenticator app');
}

/** Verifies a TOTP code and enables two-factor authentication. */
async function verifyTwoFactor(req, res) {
  const user = await User.findById(req.user.id).select('+twoFactorSecret');
  if (!user) throw ApiError.notFound('User not found');
  await authService.verifyTwoFactor(user, req.body.code);
  return success(res, { twoFactorEnabled: true }, 'Two-factor authentication enabled');
}

/** Issues a fresh JWT for a valid Bearer token. */
async function refresh(req, res) {
  const user = await User.findById(req.user.id);
  if (!user) throw ApiError.unauthorized('User no longer exists');
  return success(res, { token: authService.signToken(user) }, 'Token refreshed');
}

module.exports = {
  register,
  login,
  logout,
  setupTwoFactor,
  verifyTwoFactor,
  refresh,
};
