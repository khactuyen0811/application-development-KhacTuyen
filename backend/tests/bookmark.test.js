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

jest.mock('../src/models/Bookmark', () => ({
  find: jest.fn(),
  findOne: jest.fn(),
  findOneAndUpdate: jest.fn(),
  findOneAndDelete: jest.fn(),
  countDocuments: jest.fn(),
}));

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
const Bookmark = require('../src/models/Bookmark');
const Question = require('../src/models/Question');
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

beforeEach(() => {
  jest.clearAllMocks();
  Bookmark.findOneAndUpdate.mockImplementation((filter, update, options) => {
    if (options && options.upsert) {
      return Promise.resolve({ _id: 'bookmark-1', ...filter, note: update.$set.note });
    }
    return Promise.resolve({
      _id: 'bookmark-1',
      userId: USER_ID,
      questionId: QUESTION_ID,
      note: update.$set.note,
    });
  });
  Bookmark.findOneAndDelete.mockResolvedValue({ _id: 'bookmark-1', questionId: QUESTION_ID });
  Bookmark.countDocuments.mockResolvedValue(0);
  Bookmark.find.mockReturnValue(makeQuery([]));
  Question.updateOne.mockResolvedValue({ modifiedCount: 1 });
  xp.awardXP.mockResolvedValue({ xp: 5 });
});

describe('bookmarks API', () => {
  it('creates a bookmark and awards XP', async () => {
    const res = await request(app)
      .post('/api/bookmarks')
      .send({ questionId: QUESTION_ID, note: 'Review before exam' });

    expect(res.status).toBe(201);
    expect(res.body.data.bookmark.note).toBe('Review before exam');
    expect(Bookmark.findOneAndUpdate).toHaveBeenCalledWith(
      { userId: USER_ID, questionId: QUESTION_ID },
      { $set: { note: 'Review before exam' } },
      expect.objectContaining({ new: true, upsert: true })
    );
    expect(Question.updateOne).toHaveBeenCalledWith(
      { _id: QUESTION_ID, userId: USER_ID },
      { $set: { isBookmarked: true } }
    );
    expect(xp.awardXP).toHaveBeenCalledWith(USER_ID, 5, { reason: 'bookmark' });
  });

  it('lists bookmarks with pagination and populated questions', async () => {
    Bookmark.find.mockReturnValue(
      makeQuery([
        {
          _id: 'bookmark-1',
          note: 'Important',
          questionId: { text: 'Solve x', subject: 'math', difficultyLevel: 'easy' },
        },
      ])
    );
    Bookmark.countDocuments.mockResolvedValue(3);

    const res = await request(app).get('/api/bookmarks?page=1&limit=2');

    expect(res.status).toBe(200);
    expect(res.body.data.items).toHaveLength(1);
    expect(res.body.data.pagination).toEqual(
      expect.objectContaining({ page: 1, limit: 2, total: 3 })
    );
    const chain = Bookmark.find.mock.results[0].value;
    expect(chain.populate).toHaveBeenCalledWith(
      'questionId',
      'text subject difficultyLevel createdAt'
    );
  });

  it('updates a bookmark note', async () => {
    const res = await request(app)
      .put(`/api/bookmarks/${QUESTION_ID}/note`)
      .send({ note: 'Updated note' });

    expect(res.status).toBe(200);
    expect(res.body.data.bookmark.note).toBe('Updated note');
    expect(Bookmark.findOneAndUpdate).toHaveBeenCalledWith(
      { userId: USER_ID, questionId: QUESTION_ID },
      { $set: { note: 'Updated note' } },
      { new: true }
    );
  });

  it('deletes a bookmark and clears the question flag', async () => {
    const res = await request(app).delete(`/api/bookmarks/${QUESTION_ID}`);

    expect(res.status).toBe(200);
    expect(res.body.data.removed).toBe(true);
    expect(Bookmark.findOneAndDelete).toHaveBeenCalledWith({
      userId: USER_ID,
      questionId: QUESTION_ID,
    });
    expect(Question.updateOne).toHaveBeenCalledWith(
      { _id: QUESTION_ID, userId: USER_ID },
      { $set: { isBookmarked: false } }
    );
  });
});
