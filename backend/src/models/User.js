const mongoose = require('mongoose');
const bcrypt = require('bcryptjs');
const { env } = require('../config/env');

const EDUCATION_LEVELS = ['middle_school', 'high_school', 'university'];
const EXPLANATION_STYLES = ['short', 'detailed', 'step_by_step'];
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const badgeSchema = new mongoose.Schema(
  {
    id: { type: String, required: true },
    earnedAt: { type: Date, default: Date.now },
  },
  { _id: false }
);

const userSchema = new mongoose.Schema(
  {
    email: {
      type: String,
      required: [true, 'Email is required'],
      unique: true,
      lowercase: true,
      trim: true,
      match: [EMAIL_PATTERN, 'Email is invalid'],
    },
    password: {
      type: String,
      required: [true, 'Password is required'],
      select: false,
      minlength: [8, 'Password must be at least 8 characters'],
    },
    name: { type: String, required: [true, 'Name is required'], trim: true },
    avatar: { type: String, default: null },
    educationLevel: { type: String, enum: EDUCATION_LEVELS, default: 'university' },
    subjects: { type: [String], default: [] },
    explanationStyle: { type: String, enum: EXPLANATION_STYLES, default: 'detailed' },
    twoFactorEnabled: { type: Boolean, default: false },
    twoFactorSecret: { type: String, select: false },
    xp: { type: Number, default: 0, min: 0 },
    level: { type: Number, default: 1, min: 1 },
    badges: { type: [badgeSchema], default: [] },
    theme: { type: String, default: 'default' },
    streak: { type: Number, default: 0, min: 0 },
    lastStudyDate: { type: Date },
    lastLoginAt: { type: Date },
  },
  { timestamps: true }
);

userSchema.pre('save', async function hashPassword(next) {
  if (!this.isModified('password')) return next();
  try {
    this.password = await bcrypt.hash(this.password, env.BCRYPT_SALT_ROUNDS);
    return next();
  } catch (error) {
    return next(error);
  }
});

userSchema.methods.comparePassword = function comparePassword(candidate) {
  return bcrypt.compare(candidate, this.password);
};

userSchema.set('toJSON', {
  transform(doc, ret) {
    delete ret.password;
    delete ret.twoFactorSecret;
    delete ret.__v;
    return ret;
  },
});

const User = mongoose.model('User', userSchema);

module.exports = User;
module.exports.EDUCATION_LEVELS = EDUCATION_LEVELS;
module.exports.EXPLANATION_STYLES = EXPLANATION_STYLES;
