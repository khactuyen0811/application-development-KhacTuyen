const fs = require('fs');
const path = require('path');
const dotenv = require('dotenv');

const backendRoot = path.resolve(__dirname, '..', '..');

dotenv.config({ path: path.join(backendRoot, '.env') });

const integrationDir = path.join(backendRoot, 'env');
if (fs.existsSync(integrationDir)) {
  fs.readdirSync(integrationDir)
    .filter((file) => file.endsWith('.env'))
    .sort()
    .forEach((file) => {
      dotenv.config({ path: path.join(integrationDir, file), override: false });
    });
}

const env = {
  NODE_ENV: process.env.NODE_ENV || 'development',
  PORT: Number(process.env.PORT || 3000),
  LOCAL_DB: String(process.env.LOCAL_DB || 'false').toLowerCase() === 'true',
  MONGO_URI: process.env.MONGO_URI || 'mongodb://127.0.0.1:27017/ai_study_mentor',
  JWT_SECRET: process.env.JWT_SECRET || 'dev_only_secret_change_me',
  JWT_EXPIRES_IN: process.env.JWT_EXPIRES_IN || '7d',
  BCRYPT_SALT_ROUNDS: Number(process.env.BCRYPT_SALT_ROUNDS || 12),
  CORS_ORIGIN: process.env.CORS_ORIGIN || '',
  RATE_LIMIT_MAX: Number(process.env.RATE_LIMIT_MAX || 100),
  MAX_QUESTIONS_PER_HOUR: Number(process.env.MAX_QUESTIONS_PER_HOUR || 50),
  PUBLIC_BASE_URL: process.env.PUBLIC_BASE_URL || 'http://10.0.2.2:3000',
  GEMINI_API_KEY: process.env.GEMINI_API_KEY || '',
  CLOUDINARY_CLOUD_NAME: process.env.CLOUDINARY_CLOUD_NAME || '',
  CLOUDINARY_API_KEY: process.env.CLOUDINARY_API_KEY || '',
  CLOUDINARY_API_SECRET: process.env.CLOUDINARY_API_SECRET || '',
};

/**
 * Throws when one of the given environment variables is missing. Used lazily
 * by integrations (Gemini, Cloudinary) so the API can still boot without keys.
 */
function requireEnv(...names) {
  const missing = names.filter((name) => !process.env[name]);
  if (missing.length > 0) {
    throw new Error(`Missing required environment variables: ${missing.join(', ')}`);
  }
}

module.exports = { env, requireEnv, backendRoot };
