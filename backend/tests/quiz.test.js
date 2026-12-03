const request = require('supertest');

jest.mock('../src/models/Quiz', () => ({
  find: jest.fn(),
  findOne: jest.fn(),
  countDocuments: jest.fn(),
  create: jest.fn(),
}));

jest.mock('../src/models/QuizAttempt', () => ({
  find: jest.fn(),
  countDocuments: jest.fn(),
  create: jest.fn(),
}));

jest.mock('../src/models/Question', () => ({
  find: jest.fn(),
}), { virtual: true });

jest.mock('../src/services/gemini.service', () => ({
  generateQuiz: jest.fn(),
}), { virtual: true });

jest.mock('../src/services/xp.service', () => ({
  awardXP: jest.fn(),
  XP_REWARDS: {},
}), { virtual: true });

jest.mock('../src/middleware/auth', () => (req, _res, next) => {
  req.user = {
    id: 'user1',
    email: 'student@example.com',
    educationLevel: 'university',
    twoFactorVerified: true,
  };
  next();
});

const app = require('../src/app');
const Quiz = require('../src/models/Quiz');
const QuizAttempt = require('../src/models/QuizAttempt');
const Question = require('../src/models/Question');
const geminiService = require('../src/services/gemini.service');
const xpService = require('../src/services/xp.service');

function makeQuery(result) {
  const query = {
    sort: jest.fn(() => query),
    limit: jest.fn(() => query),
    skip: jest.fn(() => query),
    populate: jest.fn(() => query),
    lean: jest.fn(() => Promise.resolve(result)),
    then: (onFulfilled, onRejected) => Promise.resolve(result).then(onFulfilled, onRejected),
    catch: (onRejected) => Promise.resolve(result).catch(onRejected),
  };
  return query;
}

beforeEach(() => {
  jest.clearAllMocks();
});

describe('POST /api/quiz/generate', () => {
  it('generates a quiz and returns 201 without leaking answers', async () => {
    Question.find.mockReturnValue(
      makeQuery([
        { _id: 'q1', subject: 'math' },
        { _id: 'q2', subject: 'math' },
      ])
    );
    geminiService.generateQuiz.mockResolvedValue([
      {
        questionText: 'What is 2 + 2?',
        type: 'multiple_choice',
        options: ['3', '4'],
        correctAnswer: 'B',
        explanation: 'Two plus two is four.',
      },
    ]);
    Quiz.create.mockImplementation(async (doc) => ({ _id: 'quiz1', ...doc }));

    const res = await request(app)
      .post('/api/quiz/generate')
      .send({ basedOnSubject: 'math', questionCount: 1, types: ['multiple_choice'] });

    expect(res.status).toBe(201);
    expect(res.body.success).toBe(true);
    expect(res.body.data._id).toBe('quiz1');
    expect(res.body.data.questionCount).toBe(1);
    expect(res.body.data.questions).toHaveLength(1);
    expect(res.body.data.questions[0].correctAnswer).toBeUndefined();
    expect(res.body.data.questions[0].explanation).toBeUndefined();
    expect(geminiService.generateQuiz).toHaveBeenCalledWith(
      expect.objectContaining({ subject: 'math', count: 1, types: ['multiple_choice'] })
    );
    expect(Quiz.create).toHaveBeenCalledWith(
      expect.objectContaining({
        userId: 'user1',
        basedOnQuestions: ['q1', 'q2'],
        subject: 'math',
      })
    );
  });

  it('returns 503 when the AI service is not configured', async () => {
    Question.find.mockReturnValue(makeQuery([]));
    const error = Object.assign(new Error('AI not configured'), {
      code: 'AI_NOT_CONFIGURED',
    });
    geminiService.generateQuiz.mockRejectedValue(error);

    const res = await request(app).post('/api/quiz/generate').send({});

    expect(res.status).toBe(503);
    expect(res.body.error.code).toBe('AI_NOT_CONFIGURED');
  });
});

describe('GET /api/quiz/:id', () => {
  it('hides correctAnswer and explanation in quiz detail', async () => {
    Quiz.findOne.mockResolvedValue({
      _id: 'quiz1',
      userId: 'user1',
      subject: 'math',
      questions: [
        {
          questionText: 'What is 2 + 2?',
          type: 'multiple_choice',
          options: ['3', '4'],
          correctAnswer: 'B',
          explanation: 'Two plus two is four.',
        },
      ],
    });

    const res = await request(app).get('/api/quiz/quiz1');

    expect(res.status).toBe(200);
    expect(res.body.data.questions[0].correctAnswer).toBeUndefined();
    expect(res.body.data.questions[0].explanation).toBeUndefined();
    expect(res.body.data.questionCount).toBe(1);
    expect(Quiz.findOne).toHaveBeenCalledWith({ _id: 'quiz1', userId: 'user1' });
  });

  it('returns 404 for quizzes not owned by the user', async () => {
    Quiz.findOne.mockResolvedValue(null);

    const res = await request(app).get('/api/quiz/someone-elses-quiz');

    expect(res.status).toBe(404);
    expect(res.body.error.code).toBe('NOT_FOUND');
  });
});

describe('POST /api/quiz/:id/attempt', () => {
  const quiz = {
    _id: 'quiz1',
    userId: 'user1',
    subject: 'math',
    questions: [
      {
        questionText: 'Capital of France?',
        type: 'multiple_choice',
        options: ['Hanoi', 'Paris', 'London', 'Rome'],
        correctAnswer: 'B',
        explanation: 'Paris is the capital of France.',
      },
      {
        questionText: 'Solve x - 3 = 0',
        type: 'fill_in_blank',
        options: [],
        correctAnswer: 'x = 3',
        explanation: 'Add 3 to both sides.',
      },
      {
        questionText: 'Why do objects fall?',
        type: 'short_answer',
        options: [],
        correctAnswer: 'because gravity',
        explanation: 'Gravity pulls objects down.',
      },
      {
        questionText: 'Is the sky blue?',
        type: 'short_answer',
        options: [],
        correctAnswer: 'yes',
        explanation: 'Rayleigh scattering.',
      },
    ],
  };

  it('grades correct and incorrect answers with accuracy and XP', async () => {
    Quiz.findOne.mockResolvedValue(quiz);
    QuizAttempt.create.mockResolvedValue({ _id: 'attempt1' });
    xpService.awardXP.mockResolvedValue({ xp: 115, level: 2 });

    const res = await request(app)
      .post('/api/quiz/quiz1/attempt')
      .send({
        answers: [
          { questionIndex: 0, userAnswer: 'Paris' },
          { questionIndex: 1, userAnswer: ' X   =  3 ' },
          { questionIndex: 2, userAnswer: 'wrong' },
          { questionIndex: 3, userAnswer: 'YES' },
        ],
      });

    expect(res.status).toBe(200);
    expect(res.body.data.score).toBe(3);
    expect(res.body.data.totalQuestions).toBe(4);
    expect(res.body.data.accuracy).toBe(75);
    expect(res.body.data.xpEarned).toBe(15);
    expect(res.body.data.feedback).toHaveLength(4);
    expect(res.body.data.feedback[0].isCorrect).toBe(true);
    expect(res.body.data.feedback[1].isCorrect).toBe(true);
    expect(res.body.data.feedback[2].isCorrect).toBe(false);
    expect(res.body.data.feedback[2].correctAnswer).toBe('because gravity');
    expect(xpService.awardXP).toHaveBeenCalledWith('user1', 15, { reason: 'quiz_attempt' });
    expect(QuizAttempt.create).toHaveBeenCalledWith(
      expect.objectContaining({ score: 3, totalQuestions: 4 })
    );
  });

  it('awards bonus XP when accuracy is at least 80 percent', async () => {
    Quiz.findOne.mockResolvedValue({
      _id: 'quiz2',
      userId: 'user1',
      subject: 'math',
      questions: [
        {
          questionText: 'Is the sky blue?',
          type: 'short_answer',
          options: [],
          correctAnswer: 'yes',
          explanation: '',
        },
      ],
    });
    QuizAttempt.create.mockResolvedValue({ _id: 'attempt2' });
    xpService.awardXP.mockResolvedValue({});

    const res = await request(app)
      .post('/api/quiz/quiz2/attempt')
      .send({ answers: [{ questionIndex: 0, userAnswer: 'yes' }] });

    expect(res.status).toBe(200);
    expect(res.body.data.accuracy).toBe(100);
    expect(res.body.data.xpEarned).toBe(25);
    expect(xpService.awardXP).toHaveBeenCalledWith('user1', 25, {
      reason: 'quiz_attempt',
    });
  });

  it('does not fail the request when awarding XP fails', async () => {
    Quiz.findOne.mockResolvedValue(quiz);
    QuizAttempt.create.mockResolvedValue({ _id: 'attempt3' });
    xpService.awardXP.mockRejectedValue(new Error('XP service down'));

    const res = await request(app)
      .post('/api/quiz/quiz1/attempt')
      .send({ answers: [{ questionIndex: 3, userAnswer: 'yes' }] });

    expect(res.status).toBe(200);
    expect(res.body.data.xpEarned).toBe(0);
  });
});

describe('GET /api/quiz/attempts', () => {
  it('is served before /quiz/:id and includes the quiz subject', async () => {
    QuizAttempt.find.mockReturnValue(
      makeQuery([
        {
          _id: 'attempt1',
          userId: 'user1',
          quizId: { _id: 'quiz1', subject: 'math' },
          score: 3,
          totalQuestions: 4,
        },
      ])
    );
    QuizAttempt.countDocuments.mockResolvedValue(1);

    const res = await request(app).get('/api/quiz/attempts');

    expect(res.status).toBe(200);
    expect(res.body.data.items).toHaveLength(1);
    expect(res.body.data.items[0].subject).toBe('math');
    expect(res.body.data.items[0].quizId).toBe('quiz1');
    expect(Quiz.findOne).not.toHaveBeenCalled();
  });
});
