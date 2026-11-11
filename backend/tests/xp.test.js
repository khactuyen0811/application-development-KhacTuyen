jest.mock('../src/models/User', () => ({
  findByIdAndUpdate: jest.fn(),
}));

const User = require('../src/models/User');
const {
  XP_REWARDS,
  BADGE_CATALOG,
  levelForXp,
  xpForLevel,
  progressToNextLevel,
  awardXP,
  updateStreak,
  checkBadges,
} = require('../src/services/xp.service');

const DAY_MS = 24 * 60 * 60 * 1000;

beforeEach(() => {
  jest.clearAllMocks();
});

describe('XP rewards', () => {
  it('exposes the documented reward amounts', () => {
    expect(XP_REWARDS.QUESTION).toBe(10);
    expect(XP_REWARDS.BOOKMARK).toBe(5);
    expect(XP_REWARDS.QUIZ_COMPLETE).toBe(15);
    expect(XP_REWARDS.QUIZ_HIGH_SCORE_BONUS).toBe(10);
    expect(XP_REWARDS.DAILY_STREAK).toBe(5);
  });
});

describe('levelForXp', () => {
  it('maps XP to the documented level thresholds', () => {
    expect(levelForXp(0)).toBe(1);
    expect(levelForXp(99)).toBe(1);
    expect(levelForXp(100)).toBe(2);
    expect(levelForXp(250)).toBe(3);
    expect(levelForXp(500)).toBe(4);
    expect(levelForXp(900)).toBe(5);
    expect(levelForXp(1500)).toBe(6);
    expect(levelForXp(4500)).toBe(10);
  });

  it('extends beyond the table with the quadratic formula', () => {
    expect(xpForLevel(11)).toBe(5500);
    expect(levelForXp(5500)).toBe(11);
    expect(levelForXp(5499)).toBe(10);
  });
});

describe('xpForLevel', () => {
  it('returns cumulative thresholds for each level', () => {
    expect(xpForLevel(1)).toBe(0);
    expect(xpForLevel(2)).toBe(100);
    expect(xpForLevel(3)).toBe(250);
    expect(xpForLevel(4)).toBe(500);
    expect(xpForLevel(5)).toBe(900);
    expect(xpForLevel(10)).toBe(4500);
  });
});

describe('progressToNextLevel', () => {
  it('reports the position inside the current level', () => {
    const progress = progressToNextLevel(150);
    expect(progress.level).toBe(2);
    expect(progress.xpIntoLevel).toBe(50);
    expect(progress.xpForNextLevel).toBe(150);
    expect(progress.percent).toBe(33);
  });

  it('starts a fresh level at zero percent', () => {
    expect(progressToNextLevel(0)).toEqual({
      level: 1,
      xpIntoLevel: 0,
      xpForNextLevel: 100,
      percent: 0,
    });
    expect(progressToNextLevel(100)).toEqual({
      level: 2,
      xpIntoLevel: 0,
      xpForNextLevel: 150,
      percent: 0,
    });
  });
});

describe('awardXP', () => {
  it('increments XP, levels up and persists the new level', async () => {
    const user = {
      xp: 110,
      level: 1,
      badges: [],
      save: jest.fn().mockResolvedValue(undefined),
    };
    User.findByIdAndUpdate.mockResolvedValue(user);

    const result = await awardXP('user-1', 10, { reason: 'question' });

    expect(User.findByIdAndUpdate).toHaveBeenCalledWith(
      'user-1',
      { $inc: { xp: 10 } },
      { new: true }
    );
    expect(result.xpEarned).toBe(10);
    expect(result.leveledUp).toBe(true);
    expect(user.level).toBe(2);
    expect(user.save).toHaveBeenCalledTimes(1);
    expect(result.newBadges).toEqual([]);
  });

  it('does not save when the level is unchanged', async () => {
    const user = {
      xp: 30,
      level: 1,
      badges: [],
      save: jest.fn(),
    };
    User.findByIdAndUpdate.mockResolvedValue(user);

    const result = await awardXP('user-1', 10);

    expect(result.leveledUp).toBe(false);
    expect(user.save).not.toHaveBeenCalled();
    expect(result.newBadges).toEqual([]);
  });

  it('throws when the user does not exist', async () => {
    User.findByIdAndUpdate.mockResolvedValue(null);
    await expect(awardXP('missing', 10)).rejects.toMatchObject({ status: 404 });
  });
});

describe('updateStreak', () => {
  it('increments the streak when the last study date was yesterday', async () => {
    const user = {
      streak: 3,
      lastStudyDate: new Date(Date.now() - DAY_MS),
      save: jest.fn().mockResolvedValue(undefined),
    };

    const result = await updateStreak(user);

    expect(result.streak).toBe(4);
    expect(user.save).toHaveBeenCalled();
  });

  it('leaves the streak unchanged when already studied today', async () => {
    const user = {
      streak: 3,
      lastStudyDate: new Date(),
      save: jest.fn(),
    };

    const result = await updateStreak(user);

    expect(result.streak).toBe(3);
    expect(user.save).not.toHaveBeenCalled();
  });

  it('resets the streak after a gap', async () => {
    const user = {
      streak: 9,
      lastStudyDate: new Date(Date.now() - 5 * DAY_MS),
      save: jest.fn().mockResolvedValue(undefined),
    };

    const result = await updateStreak(user);

    expect(result.streak).toBe(1);
    expect(user.save).toHaveBeenCalled();
  });

  it('starts the streak at one when there is no previous date', async () => {
    const user = { streak: 0, save: jest.fn().mockResolvedValue(undefined) };

    const result = await updateStreak(user);

    expect(result.streak).toBe(1);
    expect(user.save).toHaveBeenCalled();
  });
});

describe('checkBadges', () => {
  it('awards each newly qualified badge once', async () => {
    const user = {
      xp: 900,
      level: 5,
      streak: 7,
      badges: [{ id: 'first_question', earnedAt: new Date() }],
      save: jest.fn().mockResolvedValue(undefined),
    };
    const context = { totalQuestions: 2, bookmarkCount: 10, highScoreQuizCount: 5 };

    const first = await checkBadges(user, context);

    expect(first.sort()).toEqual(
      ['bookworm', 'quiz_master', 'streak_7', 'level_5'].sort()
    );
    expect(user.badges).toHaveLength(5);
    expect(user.save).toHaveBeenCalledTimes(1);

    const second = await checkBadges(user, context);
    expect(second).toEqual([]);
    expect(user.badges).toHaveLength(5);
    expect(user.save).toHaveBeenCalledTimes(1);
  });

  it('never throws when badge persistence fails', async () => {
    const user = {
      level: 5,
      streak: 0,
      badges: [],
      save: jest.fn().mockRejectedValue(new Error('write failed')),
    };

    await expect(checkBadges(user, {})).resolves.toEqual([]);
  });

  it('provides catalog metadata for the achievements screen', () => {
    expect(BADGE_CATALOG).toHaveLength(5);
    BADGE_CATALOG.forEach((badge) => {
      expect(badge).toEqual(
        expect.objectContaining({
          id: expect.any(String),
          name: expect.any(String),
          description: expect.any(String),
          icon: expect.any(String),
        })
      );
    });
  });
});
