const ApiError = require('../utils/ApiError');
const { getModel, isConfigured } = require('../config/gemini');

const DIFFICULTY_LEVELS = ['easy', 'medium', 'hard'];

const STYLE_RULES = {
  short: 'Keep every explanation very short, at most three sentences per field.',
  detailed: 'Be thorough and detailed, explaining the reasoning from start to finish.',
  step_by_step: 'Explain the solution as a numbered list of steps (1., 2., 3., ...).',
};

function ensureConfigured() {
  if (!isConfigured()) {
    throw new ApiError(503, 'AI_NOT_CONFIGURED', 'Gemini API key is not configured');
  }
}

function asStringArray(value) {
  return Array.isArray(value) ? value.map((item) => String(item)) : [];
}

function stripDataUrl(imageBase64) {
  const marker = 'base64,';
  const index = imageBase64.indexOf(marker);
  return index === -1 ? imageBase64 : imageBase64.slice(index + marker.length);
}

function buildParts(prompt, imageBase64) {
  const parts = [{ text: prompt }];
  if (imageBase64) {
    parts.push({
      inlineData: { mimeType: 'image/jpeg', data: stripDataUrl(imageBase64) },
    });
  }
  return parts;
}

async function generateJson(parts, validate) {
  ensureConfigured();
  const model = getModel(true);

  for (let attempt = 0; attempt < 2; attempt += 1) {
    try {
      const result = await model.generateContent(parts);
      const parsed = JSON.parse(result.response.text());
      if (validate(parsed)) return parsed;
    } catch {
      if (attempt === 1) break;
    }
  }

  throw new ApiError(
    502,
    'AI_RESPONSE_INVALID',
    'Gemini returned an invalid or unparseable response'
  );
}

function isValidAnswer(value) {
  return (
    value &&
    typeof value.subject === 'string' &&
    DIFFICULTY_LEVELS.includes(value.difficultyLevel) &&
    value.answer &&
    typeof value.answer === 'object' &&
    typeof value.answer.text === 'string'
  );
}

function normalizeAnswer(value) {
  return {
    subject: value.subject.trim(),
    difficultyLevel: value.difficultyLevel,
    answer: {
      text: value.answer.text,
      simplifiedExplanation: String(value.answer.simplifiedExplanation || ''),
      alternativeApproaches: asStringArray(value.answer.alternativeApproaches),
      keyConceptsSummary: String(value.answer.keyConceptsSummary || ''),
      commonMistakes: asStringArray(value.answer.commonMistakes),
      followUpQuestions: asStringArray(value.answer.followUpQuestions),
    },
  };
}

function isValidQuizList(value) {
  if (!Array.isArray(value) || value.length === 0) return false;
  return value.every(
    (item) =>
      item &&
      typeof item.questionText === 'string' &&
      typeof item.correctAnswer === 'string'
  );
}

function extractQuizList(value) {
  if (Array.isArray(value)) return value;
  if (value && Array.isArray(value.questions)) return value.questions;
  return [];
}

function normalizeQuizItem(item) {
  const types = ['multiple_choice', 'short_answer', 'fill_in_blank'];
  return {
    questionText: String(item.questionText),
    type: types.includes(item.type) ? item.type : 'multiple_choice',
    options: asStringArray(item.options),
    correctAnswer: String(item.correctAnswer),
    explanation: String(item.explanation || ''),
  };
}

function extractInsights(value) {
  if (Array.isArray(value)) return value;
  if (value && Array.isArray(value.insights)) return value.insights;
  return [];
}

/** Answers a question and returns a structured, education-level aware explanation. */
async function answerQuestion({ text, imageBase64, educationLevel, explanationStyle }) {
  const style = STYLE_RULES[explanationStyle] ? explanationStyle : 'step_by_step';
  const prompt = [
    `You are an expert tutor for a ${educationLevel || 'high_school'} student.`,
    STYLE_RULES[style],
    'Return ONLY a JSON object with this exact shape:',
    '{"subject":"string","difficultyLevel":"easy|medium|hard","answer":{',
    '"text":"final answer","simplifiedExplanation":"string",',
    '"alternativeApproaches":["string"],"keyConceptsSummary":"string",',
    '"commonMistakes":["string"],"followUpQuestions":["string"]}}',
    'Detect the academic subject and difficulty yourself.',
    `Student question: ${text || '(see attached image)'}`,
  ].join('\n');

  const parts = buildParts(prompt, imageBase64);
  const data = await generateJson(parts, isValidAnswer);
  return normalizeAnswer(data);
}

/** Generates practice quiz questions for a subject. */
async function generateQuiz({ subject, recentQuestions, count, types }) {
  const prompt = [
    'You are an expert tutor creating practice quiz questions.',
    `Subject: ${subject || 'general'}.`,
    `Generate exactly ${Number(count) || 5} questions.`,
    `Allowed types: ${(types && types.length ? types : ['multiple_choice']).join(', ')}.`,
    recentQuestions && recentQuestions.length
      ? `Base the questions on this recent history: ${JSON.stringify(recentQuestions)}`
      : 'Base the questions on the given subject.',
    'Return ONLY a JSON array where every item has this exact shape:',
    '{"questionText":"string","type":"multiple_choice|short_answer|fill_in_blank",',
    '"options":["string"],"correctAnswer":"string","explanation":"string"}',
  ].join('\n');

  const data = await generateJson(buildParts(prompt), (value) =>
    isValidQuizList(extractQuizList(value))
  );
  return extractQuizList(data).map(normalizeQuizItem);
}

/** Produces short personalised learning insights as plain strings. */
async function generateInsights({ subjectBreakdown, weakSubjects, recentMistakes }) {
  const prompt = [
    'You are a study coach analysing a student learning profile.',
    `Subject breakdown: ${JSON.stringify(subjectBreakdown || {})}.`,
    `Weak subjects: ${JSON.stringify(weakSubjects || [])}.`,
    `Recent mistakes: ${JSON.stringify(recentMistakes || [])}.`,
    'Return ONLY a JSON object with this exact shape:',
    '{"insights":["string"]}',
    'Provide three to five concise, actionable insights.',
  ].join('\n');

  const data = await generateJson(buildParts(prompt), (value) => {
    const insights = extractInsights(value);
    return insights.length > 0 && insights.every((item) => typeof item === 'string');
  });
  return extractInsights(data).map((item) => String(item));
}

module.exports = { answerQuestion, generateQuiz, generateInsights };
