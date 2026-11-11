const jwt = require('jsonwebtoken');
const speakeasy = require('speakeasy');
const qrcode = require('qrcode');
const User = require('../models/User');
const ApiError = require('../utils/ApiError');
const { env } = require('../config/env');

/** Signs a short-lived JWT for the given user document. */
function signToken(user) {
  return jwt.sign(
    {
      email: user.email,
      educationLevel: user.educationLevel,
      twoFactorVerified: Boolean(user.twoFactorEnabled),
    },
    env.JWT_SECRET,
    { subject: String(user._id), expiresIn: env.JWT_EXPIRES_IN }
  );
}

/** Returns a safe user object without password or 2FA secrets. */
function serializeUser(user) {
  const raw = typeof user.toJSON === 'function' ? user.toJSON() : { ...user };
  const safe = { ...raw };
  delete safe.password;
  delete safe.twoFactorSecret;
  delete safe.__v;
  if (!safe.id && safe._id) safe.id = String(safe._id);
  delete safe._id;
  return safe;
}

/** Creates a new user after checking the email is unique. */
async function registerUser({ email, password, name, educationLevel, subjects, explanationStyle }) {
  const normalizedEmail = String(email).trim().toLowerCase();
  const existing = await User.findOne({ email: normalizedEmail });
  if (existing) {
    throw ApiError.conflict('An account with this email already exists');
  }

  const user = await User.create({
    email: normalizedEmail,
    password,
    name,
    educationLevel,
    subjects,
    explanationStyle,
  });

  return user;
}

/** Verifies credentials and updates lastLoginAt. */
async function loginUser(email, password) {
  const normalizedEmail = String(email).trim().toLowerCase();
  const user = await User.findOne({ email: normalizedEmail }).select('+password');
  if (!user) {
    throw ApiError.unauthorized('Invalid email or password');
  }

  const matches = await user.comparePassword(password);
  if (!matches) {
    throw ApiError.unauthorized('Invalid email or password');
  }

  user.lastLoginAt = new Date();
  await user.save();
  return user;
}

/** Generates and stores a TOTP secret; 2FA stays disabled until verified. */
async function generateTwoFactorSecret(user) {
  const secret = speakeasy.generateSecret({ name: `AI Study Mentor (${user.email})` });
  const qrCodeDataUrl = await qrcode.toDataURL(secret.otpauth_url);

  user.twoFactorSecret = secret.base32;
  user.twoFactorEnabled = false;
  await user.save();

  return { otpAuthUrl: secret.otpauth_url, qrCodeDataUrl, secret: secret.base32 };
}

/** Verifies a TOTP code and enables 2FA when valid. */
async function verifyTwoFactor(user, code) {
  if (!user.twoFactorSecret) {
    throw ApiError.badRequest('Two-factor authentication is not set up');
  }

  const valid = speakeasy.totp.verify({
    secret: user.twoFactorSecret,
    encoding: 'base32',
    token: String(code),
    window: 1,
  });

  if (!valid) {
    throw ApiError.unauthorized('Invalid two-factor code');
  }

  user.twoFactorEnabled = true;
  await user.save();
  return user;
}

module.exports = {
  signToken,
  serializeUser,
  registerUser,
  loginUser,
  generateTwoFactorSecret,
  verifyTwoFactor,
};
