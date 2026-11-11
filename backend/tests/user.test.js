const request = require('supertest');
const jwt = require('jsonwebtoken');

jest.mock('../src/models/User', () => {
  const User = jest.fn();
  User.findOne = jest.fn();
  User.findById = jest.fn();
  User.create = jest.fn();
  return User;
});

jest.mock('../src/services/storage.service', () => ({
  uploadBuffer: jest.fn(),
  deleteAsset: jest.fn(),
}));

const User = require('../src/models/User');
const storageService = require('../src/services/storage.service');
const app = require('../src/app');
const { env } = require('../src/config/env');

const USER_ID = '507f1f77bcf86cd799439011';

function makeToken() {
  return jwt.sign(
    {
      email: 'student@example.com',
      educationLevel: 'university',
      twoFactorVerified: true,
    },
    env.JWT_SECRET,
    { subject: USER_ID, expiresIn: '1h' }
  );
}

function authHeader() {
  return `Bearer ${makeToken()}`;
}

function baseUser(overrides = {}) {
  return {
    _id: USER_ID,
    email: 'student@example.com',
    name: 'Nguyen Van A',
    educationLevel: 'university',
    subjects: ['math'],
    explanationStyle: 'step_by_step',
    xp: 150,
    level: 3,
    badges: [],
    theme: 'default',
    ...overrides,
  };
}

describe('GET /api/user/me', () => {
  beforeEach(() => jest.clearAllMocks());

  it('returns the current user profile without secrets', async () => {
    User.findById.mockResolvedValue(baseUser({ password: 'hashed', twoFactorSecret: 'secret' }));

    const res = await request(app).get('/api/user/me').set('Authorization', authHeader());

    expect(res.status).toBe(200);
    expect(res.body.data).toMatchObject({
      id: USER_ID,
      email: 'student@example.com',
      name: 'Nguyen Van A',
      xp: 150,
      level: 3,
    });
    expect(res.body.data.password).toBeUndefined();
    expect(res.body.data.twoFactorSecret).toBeUndefined();
  });
});

describe('PUT /api/user/me', () => {
  beforeEach(() => jest.clearAllMocks());

  it('updates the allowed profile fields', async () => {
    const user = baseUser({ save: jest.fn().mockResolvedValue(undefined) });
    User.findById.mockResolvedValue(user);

    const res = await request(app)
      .put('/api/user/me')
      .set('Authorization', authHeader())
      .send({ name: 'Tran Thi B', subjects: ['history'], explanationStyle: 'short' });

    expect(res.status).toBe(200);
    expect(res.body.data.name).toBe('Tran Thi B');
    expect(res.body.data.subjects).toEqual(['history']);
    expect(res.body.data.explanationStyle).toBe('short');
    expect(user.save).toHaveBeenCalled();
  });
});

describe('PUT /api/user/me/password', () => {
  beforeEach(() => jest.clearAllMocks());

  it('returns 401 when the old password is wrong', async () => {
    const user = {
      _id: USER_ID,
      comparePassword: jest.fn().mockResolvedValue(false),
      save: jest.fn(),
    };
    User.findById.mockReturnValue({ select: jest.fn().mockResolvedValue(user) });

    const res = await request(app)
      .put('/api/user/me/password')
      .set('Authorization', authHeader())
      .send({ oldPassword: 'WrongPass123', newPassword: 'NewStrongPass123' });

    expect(res.status).toBe(401);
    expect(res.body.success).toBe(false);
    expect(user.save).not.toHaveBeenCalled();
  });
});

describe('PUT /api/user/me/avatar', () => {
  beforeEach(() => jest.clearAllMocks());

  it('uploads the avatar and saves the returned URL', async () => {
    const user = baseUser({ save: jest.fn().mockResolvedValue(undefined) });
    User.findById.mockResolvedValue(user);
    storageService.uploadBuffer.mockResolvedValue({
      url: 'https://cdn.example.com/avatars/student.png',
      publicId: 'avatars/student',
    });

    const res = await request(app)
      .put('/api/user/me/avatar')
      .set('Authorization', authHeader())
      .attach('avatar', Buffer.from('fake-image-bytes'), {
        filename: 'avatar.png',
        contentType: 'image/png',
      });

    expect(res.status).toBe(200);
    expect(res.body.data.avatar).toBe('https://cdn.example.com/avatars/student.png');
    expect(storageService.uploadBuffer).toHaveBeenCalledWith(expect.any(Buffer), {
      folder: 'ai-study-mentor/avatars',
    });
    expect(user.save).toHaveBeenCalled();
  });
});
