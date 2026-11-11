const { GoogleGenerativeAI } = require('@google/generative-ai');

const DEFAULT_MODEL = 'gemini-1.5-flash';

let client = null;

function getClient() {
  if (!client) {
    client = new GoogleGenerativeAI(process.env.GEMINI_API_KEY);
  }
  return client;
}

/** Returns a Gemini model instance, optionally configured to emit JSON. */
function getModel(jsonMode = false) {
  const model = process.env.GEMINI_MODEL || DEFAULT_MODEL;
  return getClient().getGenerativeModel({
    model,
    generationConfig: jsonMode ? { responseMimeType: 'application/json' } : {},
  });
}

/** Reports whether a Gemini API key is present in the environment. */
function isConfigured() {
  return Boolean(process.env.GEMINI_API_KEY);
}

module.exports = { getModel, isConfigured };
