const { env, requireEnv } = require('../config/env');
const ApiError = require('../utils/ApiError');

let client = null;

function isConfigured() {
  return Boolean(env.CLOUDINARY_CLOUD_NAME && env.CLOUDINARY_API_KEY && env.CLOUDINARY_API_SECRET);
}

function getClient() {
  if (!isConfigured()) {
    throw new ApiError(
      503,
      'STORAGE_NOT_CONFIGURED',
      'Image storage is not configured. Fill in backend/env/storage.env'
    );
  }
  if (!client) {
    requireEnv('CLOUDINARY_CLOUD_NAME', 'CLOUDINARY_API_KEY', 'CLOUDINARY_API_SECRET');
    const { v2: cloudinary } = require('cloudinary');
    cloudinary.config({
      cloud_name: env.CLOUDINARY_CLOUD_NAME,
      api_key: env.CLOUDINARY_API_KEY,
      api_secret: env.CLOUDINARY_API_SECRET,
      secure: true,
    });
    client = cloudinary;
  }
  return client;
}

/**
 * Uploads an in-memory image buffer to Cloudinary.
 * @param {Buffer} buffer image bytes (max 5 MB enforced by the upload middleware)
 * @param {{ folder?: string, publicId?: string }} [options]
 * @returns {Promise<{ url: string, publicId: string }>}
 */
async function uploadBuffer(buffer, { folder = 'ai-study-mentor', publicId } = {}) {
  if (!Buffer.isBuffer(buffer) || buffer.length === 0) {
    throw ApiError.badRequest('Empty image buffer');
  }
  const uploader = getClient().uploader;

  return new Promise((resolve, reject) => {
    const stream = uploader.upload_stream(
      { folder, public_id: publicId, resource_type: 'image', overwrite: true },
      (error, result) => {
        if (error) {
          return reject(ApiError.internal('Image upload failed'));
        }
        return resolve({ url: result.secure_url, publicId: result.public_id });
      }
    );
    stream.end(buffer);
  });
}

async function deleteAsset(publicId) {
  if (!publicId || !isConfigured()) return;
  try {
    await getClient().uploader.destroy(publicId);
  } catch (error) {
    // eslint-disable-next-line no-console
    console.warn('[storage] failed to delete asset:', publicId, error.message);
  }
}

module.exports = { uploadBuffer, deleteAsset, isConfigured };
