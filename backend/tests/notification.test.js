jest.mock('../src/models/Notification', () => ({
  find: jest.fn(),
  countDocuments: jest.fn(),
  findOneAndUpdate: jest.fn(),
  findOneAndDelete: jest.fn(),
  updateMany: jest.fn(),
  exists: jest.fn(),
  create: jest.fn(),
  distinct: jest.fn(),
}));

jest.mock('../src/middleware/auth', () => (req, res, next) => {
  req.user = { id: 'user-1', email: 'student@example.com' };
  next();
});

const request = require('supertest');
const Notification = require('../src/models/Notification');
const app = require('../src/app');

function createQuery(items) {
  return {
    sort: jest.fn().mockReturnThis(),
    skip: jest.fn().mockReturnThis(),
    limit: jest.fn().mockReturnThis(),
    lean: jest.fn().mockResolvedValue(items),
  };
}

describe('Notifications API', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('lists notifications with pagination', async () => {
    Notification.countDocuments.mockResolvedValue(2);
    Notification.find.mockReturnValue(createQuery([{ _id: 'n1' }, { _id: 'n2' }]));

    const res = await request(app).get('/api/notifications?page=1&limit=10');

    expect(res.status).toBe(200);
    expect(res.body.success).toBe(true);
    expect(res.body.data.items).toHaveLength(2);
    expect(res.body.data.pagination).toMatchObject({
      page: 1,
      limit: 10,
      total: 2,
      totalPages: 1,
    });
    expect(Notification.find).toHaveBeenCalledWith({ userId: 'user-1' });
  });

  it('filters notifications by unread=true', async () => {
    Notification.countDocuments.mockResolvedValue(1);
    Notification.find.mockReturnValue(
      createQuery([{ _id: 'n3', isRead: false }])
    );

    const res = await request(app).get('/api/notifications?unread=true');

    expect(res.status).toBe(200);
    expect(res.body.data.items).toHaveLength(1);
    expect(Notification.find).toHaveBeenCalledWith({
      userId: 'user-1',
      isRead: false,
    });
  });

  it('marks all notifications as read', async () => {
    Notification.updateMany.mockResolvedValue({ modifiedCount: 3 });

    const res = await request(app).put('/api/notifications/read-all');

    expect(res.status).toBe(200);
    expect(res.body.success).toBe(true);
    expect(res.body.data.modifiedCount).toBe(3);
    expect(Notification.updateMany).toHaveBeenCalledWith(
      { userId: 'user-1', isRead: false },
      { $set: { isRead: true } }
    );
  });

  it('marks a single notification as read', async () => {
    Notification.findOneAndUpdate.mockResolvedValue({ _id: 'n1', isRead: true });

    const res = await request(app).put('/api/notifications/n1/read');

    expect(res.status).toBe(200);
    expect(res.body.success).toBe(true);
    expect(Notification.findOneAndUpdate).toHaveBeenCalledWith(
      { _id: 'n1', userId: 'user-1' },
      { $set: { isRead: true } },
      { new: true }
    );
  });

  it('deletes a notification', async () => {
    Notification.findOneAndDelete.mockResolvedValue({ _id: 'n1' });

    const res = await request(app).delete('/api/notifications/n1');

    expect(res.status).toBe(200);
    expect(res.body.success).toBe(true);
    expect(Notification.findOneAndDelete).toHaveBeenCalledWith({
      _id: 'n1',
      userId: 'user-1',
    });
  });

  it('returns 404 when marking a notification not owned by the user', async () => {
    Notification.findOneAndUpdate.mockResolvedValue(null);

    const res = await request(app).put('/api/notifications/other/read');

    expect(res.status).toBe(404);
    expect(res.body.success).toBe(false);
    expect(res.body.error.code).toBe('NOT_FOUND');
  });

  it('returns 404 when deleting a notification not owned by the user', async () => {
    Notification.findOneAndDelete.mockResolvedValue(null);

    const res = await request(app).delete('/api/notifications/other');

    expect(res.status).toBe(404);
    expect(res.body.success).toBe(false);
    expect(res.body.error.code).toBe('NOT_FOUND');
  });
});
