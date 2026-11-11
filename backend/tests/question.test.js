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

jest.mock('../src/models/Question', () => ({
  create: jest.fn(),
  countDocuments: jest.fn(),
  find: jest.fn(),
  findOne: jest.fn(),
  findOneAndDelete: jest.fn(),
  updateOne: jest.fn(),
  aggregate: jest.fn(),
}));

jest.mock('../src/services/gemini.service', () => ({
  answerQuestion: jest.fn(),
  generateQuiz: jest.fn(),
  generateInsights: jest.fn(),
}));

jest.mock('../src/services/storage.service', () => ({
  uploadBuffer: jest.fn(),
  deleteAsset: jest.fn(),
  isConfigured: jest.fn(() => true),
}));

jest.mock('../src/services/xp.service', () => ({ awardXP: jest.fn() }), { virtual: true });

const app = require('../src/app');
const Question = require('../src/models/Question');
const gemini = require('../src/services/gemini.service');
const storage = require('../src/services/storage.service');
const xp = require('../src/services/xp.service');

const USER_ID = '507f1f77bcf86cd799439011';
const QUESTION_ID = '507f1f77bcf86cd799439012';

function makeQuery(result) {
  const chain = {
    sort: jest.fn(() => chain),
    skip: jest.fn(() => chain),
    limit: jest.fn(() => chain),
    populate: jest.fn(() => chain),
    lean: jest.fn(() => Promise.resolve(result)),
  };
  return chain;
}

const sampleAnswer = {
  subject: 'math',
  difficultyLevel: 'medium',
  answer: {
    text: 'x = -2 or x = -3',
    simplifiedExplanation: 'Factor the quadratic.',
    alternativeApproaches: ['Use the quadratic formula'],
    keyConceptsSummary: 'Quadratic equations',
    commonMistakes: ['Forgetting the negative sign'],
    followUpQuestions: ['What about cubics?'],
  },
};

beforeEach(() => {
  jest.clearAllMocks();
  Question.countDocuments.mockResolvedValue(0);
  Question.create.mockImplementation((data) => ({
    _id: QUESTION_ID,
    ...data,
    toObject() {
      return { _id: QUESTION_ID, ...data };
    },
  }));
  gemini.answerQuestion.mockResolvedValue(sampleAnswer);
  storage.uploadBuffer.mockResolvedValue({ url: 'https://img.test/a.jpg', publicId: 'pub-1' });
  xp.awardXP.mockResolvedValue({ xp: 10 });
});

describe('questions API', () => {
  it('rejects a question without text with 422', async () => {
    const res = await request(app).post('/api/questions').send({});

    expect(res.status).toBe(422);
    expect(res.body.success).toBe(false);
    expect(gemini.answerQuestion).not.toHaveBeenCalled();
  });

  it('creates a question with a mocked AI answer and awards XP', async () => {
    const res = await request(app)
      .post('/api/questions')
      .send({ text: 'Solve x^2 + 5x + 6 = 0', explanationStyle: 'step_by_step' });

    expect(res.status).toBe(201);
    expect(res.body.success).toBe(true);
    expect(res.body.data.xpEarned).toBe(10);
    expect(res.body.data.question.subject).toBe('math');
    expect(gemini.answerQuestion).toHaveBeenCalledWith(
      expect.objectContaining({
        text: 'Solve x^2 + 5x + 6 = 0',
        educationLevel: 'high_school',
        explanationStyle: 'step_by_step',
      })
    );
    expect(Question.create).toHaveBeenCalledWith(
      expect.objectContaining({ userId: USER_ID, subject: 'math' })
    );
    expect(xp.awardXP).toHaveBeenCalledWith(USER_ID, 10, { reason: 'question' });
    expect(storage.uploadBuffer).not.toHaveBeenCalled();
  });

  it('blocks the user with 429 when the hourly limit is exceeded', async () => {
    Question.countDocuments.mockResolvedValue(999999);

    const res = await request(app).post('/api/questions').send({ text: 'One more question' });

    expect(res.status).toBe(429);
    expect(res.body.success).toBe(false);
    expect(gemini.answerQuestion).not.toHaveBeenCalled();
  });

  it('searches questions before the /:id route', async () => {
    Question.find.mockReturnValue(makeQuery([{ _id: QUESTION_ID, text: 'gravity' }]));
    Question.countDocuments.mockResolvedValue(1);

    const res = await request(app).get('/api/questions/search?q=gravity');

    expect(res.status).toBe(200);
    expect(res.body.data.items).toHaveLength(1);
    expect(res.body.data.pagination.total).toBe(1);
    expect(Question.find).toHaveBeenCalledWith(
      expect.objectContaining({
        userId: USER_ID,
        text: { $regex: 'gravity', $options: 'i' },
      })
    );
    expect(Question.findOne).not.toHaveBeenCalled();
  });

  it('returns 404 when the question is not owned by the user', async () => {
    Question.findOne.mockReturnValue(makeQuery(null));

    const res = await request(app).get(`/api/questions/${QUESTION_ID}`);

    expect(res.status).toBe(404);
    expect(res.body.success).toBe(false);
  });
});
