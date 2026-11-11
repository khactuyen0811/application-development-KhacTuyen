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
  find: jest.fn(),
  findByIdAndUpdate: jest.fn(),
}));

const app = require('../src/app');
const User = require('../src/models/User');

function makeFindChain(result) {
  const chain = {
    sort: jest.fn(() => chain),
    limit: jest.fn(() => chain),
    lean: jest.fn(() => Promise.resolve(result)),
  };
  return chain;
}

beforeEach(() => {
  jest.clearAllMocks();
});

describe('GET /api/gamification/me', () => {
  it('merges earned badges with the catalog metadata', async () => {
    const earnedAt = '2025-05-01T00:00:00.000Z';
    User.findById.mockReturnValue({
      lean: jest.fn().mockResolvedValue({
        xp: 310,
        level: 3,
        badges: [{ id: 'first_question', earnedAt }],
        theme: 'ocean',
        streak: 5,
      }),
    });

    const res = await request(app).get('/api/gamification/me');

    expect(res.status).toBe(200);
    expect(res.body.data).toEqual(
      expect.objectContaining({
        xp: 310,
        level: 3,
        nextLevelAt: 500,
        progressPercent: 24,
        theme: 'ocean',
        streak: 5,
      })
    );
    expect(res.body.data.badges).toHaveLength(5);

    const firstQuestion = res.body.data.badges.find(
      (badge) => badge.id === 'first_question'
    );
    expect(firstQuestion).toEqual(
      expect.objectContaining({
        name: 'First Question',
        earned: true,
        earnedAt,
      })
    );

    const bookworm = res.body.data.badges.find((badge) => badge.id === 'bookworm');
    expect(bookworm.earned).toBe(false);
    expect(bookworm.earnedAt).toBeNull();
  });

  it('returns 404 when the user is missing', async () => {
    User.findById.mockReturnValue({
      lean: jest.fn().mockResolvedValue(null),
    });

    const res = await request(app).get('/api/gamification/me');

    expect(res.status).toBe(404);
  });
});

describe('GET /api/gamification/leaderboard', () => {
  it('returns ranked top users', async () => {
    User.find.mockReturnValue(
      makeFindChain([
        { name: 'Nguyen Van A', xp: 500, level: 7, avatar: 'a.png' },
        { name: 'Tran Thi B', xp: 400, level: 6, avatar: null },
      ])
    );

    const res = await request(app).get('/api/gamification/leaderboard');

    expect(res.status).toBe(200);
    expect(res.body.data.leaderboard).toEqual([
      { rank: 1, name: 'Nguyen Van A', xp: 500, level: 7, avatar: 'a.png' },
      { rank: 2, name: 'Tran Thi B', xp: 400, level: 6, avatar: null },
    ]);
    const chain = User.find.mock.results[0].value;
    expect(chain.sort).toHaveBeenCalledWith({ xp: -1 });
    expect(chain.limit).toHaveBeenCalledWith(20);
  });
});

describe('POST /api/gamification/theme', () => {
  it('saves a valid theme', async () => {
    User.findByIdAndUpdate.mockResolvedValue({ theme: 'sunset' });

    const res = await request(app)
      .post('/api/gamification/theme')
      .send({ theme: 'sunset' });

    expect(res.status).toBe(200);
    expect(res.body.data.theme).toBe('sunset');
    expect(User.findByIdAndUpdate).toHaveBeenCalledWith(
      '507f1f77bcf86cd799439011',
      { $set: { theme: 'sunset' } },
      { new: true }
    );
  });

  it('rejects an unsupported theme', async () => {
    const res = await request(app)
      .post('/api/gamification/theme')
      .send({ theme: 'neon' });

    expect(res.status).toBe(422);
    expect(res.body.error.code).toBe('VALIDATION_ERROR');
    expect(User.findByIdAndUpdate).not.toHaveBeenCalled();
  });
});
