const request = require('supertest');
const jwt = require('jsonwebtoken');

jest.mock('../src/models/User', () => {
  const User = jest.fn();
  User.findOne = jest.fn();
  User.findById = jest.fn();
  User.create = jest.fn();
  return User;
});

const User = require('../src/models/User');
const app = require('../src/app');
const { env } = require('../src/config/env');

const USER_ID = '507f1f77bcf86cd799439011';

function makeToken(overrides = {}) {
  return jwt.sign(
    {
      email: 'student@example.com',
      educationLevel: 'university',
      twoFactorVerified: true,
      ...overrides,
    },
    env.JWT_SECRET,
    { subject: USER_ID, expiresIn: '1h' }
  );
}

const validRegistration = {
  email: 'student@example.com',
  password: 'StrongPass123',
  name: 'Nguyen Van A',
  educationLevel: 'university',
  subjects: ['math', 'physics'],
  explanationStyle: 'step_by_step',
};

describe('POST /api/auth/register', () => {
  beforeEach(() => jest.clearAllMocks());

  it('creates a user and returns 201 with a token and safe user', async () => {
    User.findOne.mockResolvedValue(null);
    User.create.mockImplementation(async (data) => ({
      _id: USER_ID,
      xp: 0,
      level: 1,
      ...data,
    }));

    const res = await request(app).post('/api/auth/register').send(validRegistration);

    expect(res.status).toBe(201);
    expect(res.body.success).toBe(true);
    expect(typeof res.body.data.token).toBe('string');
    expect(res.body.data.user).toMatchObject({
      id: USER_ID,
      email: 'student@example.com',
      name: 'Nguyen Van A',
      xp: 0,
      level: 1,
    });
    expect(res.body.data.user.password).toBeUndefined();
  });

  it('returns 409 for a duplicate email', async () => {
    User.findOne.mockResolvedValue({ _id: 'existing-id' });

    const res = await request(app).post('/api/auth/register').send(validRegistration);

    expect(res.status).toBe(409);
    expect(res.body.success).toBe(false);
    expect(User.create).not.toHaveBeenCalled();
  });

  it('returns 422 for invalid input', async () => {
    const res = await request(app)
      .post('/api/auth/register')
      .send({ email: 'not-an-email', password: 'weak', name: '' });

    expect(res.status).toBe(422);
    expect(res.body.error.code).toBe('VALIDATION_ERROR');
    expect(User.findOne).not.toHaveBeenCalled();
  });
});

describe('POST /api/auth/login', () => {
  beforeEach(() => jest.clearAllMocks());

  it('returns 200 with a token for valid credentials', async () => {
    const user = {
      _id: USER_ID,
      email: 'student@example.com',
      educationLevel: 'university',
      name: 'Nguyen Van A',
      xp: 0,
      level: 1,
      comparePassword: jest.fn().mockResolvedValue(true),
      save: jest.fn().mockResolvedValue(undefined),
    };
    User.findOne.mockReturnValue({ select: jest.fn().mockResolvedValue(user) });

    const res = await request(app)
      .post('/api/auth/login')
      .send({ email: 'student@example.com', password: 'StrongPass123' });

    expect(res.status).toBe(200);
    expect(typeof res.body.data.token).toBe('string');
    expect(res.body.data.user.password).toBeUndefined();
    expect(user.save).toHaveBeenCalled();
  });

  it('returns 401 for a wrong password', async () => {
    const user = {
      _id: USER_ID,
      email: 'student@example.com',
      comparePassword: jest.fn().mockResolvedValue(false),
      save: jest.fn(),
    };
    User.findOne.mockReturnValue({ select: jest.fn().mockResolvedValue(user) });

    const res = await request(app)
      .post('/api/auth/login')
      .send({ email: 'student@example.com', password: 'WrongPass123' });

    expect(res.status).toBe(401);
    expect(res.body.error.message).toBe('Invalid email or password');
  });
});

describe('protected routes', () => {
  beforeEach(() => jest.clearAllMocks());

  it('returns 401 when the Authorization header is missing', async () => {
    const res = await request(app).get('/api/user/me');

    expect(res.status).toBe(401);
    expect(res.body.success).toBe(false);
  });
});

describe('POST /api/auth/2fa/setup', () => {
  beforeEach(() => jest.clearAllMocks());

  it('returns an otpauth URL, QR data URL and secret', async () => {
    const user = {
      _id: USER_ID,
      email: 'student@example.com',
      save: jest.fn().mockResolvedValue(undefined),
    };
    User.findById.mockResolvedValue(user);

    const res = await request(app)
      .post('/api/auth/2fa/setup')
      .set('Authorization', `Bearer ${makeToken()}`)
      .send({});

    expect(res.status).toBe(200);
    expect(res.body.data.qrCodeDataUrl).toMatch(/^data:image\/png;base64,/);
    expect(res.body.data.otpAuthUrl).toContain('otpauth://totp/');
    expect(res.body.data.secret).toBeTruthy();
    expect(user.save).toHaveBeenCalled();
  });
});
