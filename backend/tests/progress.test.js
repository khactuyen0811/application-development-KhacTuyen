const request = require('supertest');

jest.mock('../src/middleware/auth', () => (req, res, next) => {
  req.user = {
    id: '507f1f77bcf86cd799439011',
    email: 'student@example.com',
    educationLevel: 'high_school',
    twoFactorVerified: true,
  };
  next();
});

jest.mock('../src/models/User', () => ({
  findById: jest.fn(),
}));

jest.mock('../src/models/Question', () => ({
  countDocuments: jest.fn(),
  aggregate: jest.fn(),
}));

jest.mock('../src/models/QuizAttempt', () => ({
  aggregate: jest.fn(),
}));

jest.mock('../src/services/gemini.service', () => ({
  answerQuestion: jest.fn(),
  generateQuiz: jest.fn(),
  generateInsights: jest.fn(),
}));

const app = require('../src/app');
const User = require('../src/models/User');
const Question = require('../src/models/Question');
const QuizAttempt = require('../src/models/QuizAttempt');
const gemini = require('../src/services/gemini.service');

function mockUser(overrides = {}) {
  User.findById.mockReturnValue({
    lean: jest.fn().mockResolvedValue({
      xp: 310,
      level: 3,
      streak: 5,
      badges: [],
      ...overrides,
    }),
  });
}

beforeEach(() => {
  jest.clearAllMocks();
  mockUser();
  Question.countDocuments.mockResolvedValue(42);
  Question.aggregate.mockResolvedValue([
    { _id: 'math', count: 20 },
    { _id: 'physics', count: 10 },
    { _id: 'history', count: 12 },
  ]);
  QuizAttempt.aggregate.mockResolvedValue([
    { _id: null, totalQuizzes: 4, avgAccuracy: 75.5 },
  ]);
  gemini.generateInsights.mockResolvedValue(['Review your math mistakes']);
});

describe('GET /api/progress/dashboard', () => {
  it('aggregates question, quiz and user statistics', async () => {
    const res = await request(app).get('/api/progress/dashboard');

    expect(res.status).toBe(200);
    expect(res.body.success).toBe(true);
    expect(res.body.data).toEqual(
      expect.objectContaining({
        totalQuestions: 42,
        subjectBreakdown: { math: 20, history: 12, physics: 10 },
        quizAccuracy: 75.5,
        totalQuizzes: 4,
        timeSpentMinutes: 20,
        streak: 5,
        xp: 310,
        level: 3,
        weakSubjects: ['math', 'history', 'physics'],
      })
    );
    expect(Question.countDocuments).toHaveBeenCalled();
    expect(QuizAttempt.aggregate).toHaveBeenCalledTimes(1);
  });
});

describe('GET /api/progress/insights', () => {
  it('passes recent mistakes and weak subjects to Gemini', async () => {
    QuizAttempt.aggregate
      .mockResolvedValueOnce([{ _id: null, totalQuizzes: 4, avgAccuracy: 75.5 }])
      .mockResolvedValueOnce([
        { subject: 'math', questionIndex: 1, userAnswer: 'x = 3' },
      ]);
    gemini.generateInsights.mockResolvedValue(['Focus on algebra', 'Keep going']);

    const res = await request(app).get('/api/progress/insights');

    expect(res.status).toBe(200);
    expect(res.body.data.insights).toEqual(['Focus on algebra', 'Keep going']);
    expect(gemini.generateInsights).toHaveBeenCalledWith(
      expect.objectContaining({
        subjectBreakdown: { math: 20, history: 12, physics: 10 },
        weakSubjects: ['math', 'history', 'physics'],
        recentMistakes: [
          { subject: 'math', questionIndex: 1, userAnswer: 'x = 3' },
        ],
      })
    );
  });

  it('returns 503 AI_NOT_CONFIGURED when Gemini is unavailable', async () => {
    QuizAttempt.aggregate
      .mockResolvedValueOnce([{ _id: null, totalQuizzes: 0, avgAccuracy: 0 }])
      .mockResolvedValueOnce([]);
    gemini.generateInsights.mockRejectedValue(
      Object.assign(new Error('Gemini API key is not configured'), {
        status: 503,
        code: 'AI_NOT_CONFIGURED',
      })
    );

    const res = await request(app).get('/api/progress/insights');

    expect(res.status).toBe(503);
    expect(res.body.success).toBe(false);
    expect(res.body.error.code).toBe('AI_NOT_CONFIGURED');
  });
});
