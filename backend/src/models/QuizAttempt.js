const mongoose = require('mongoose');

const attemptAnswerSchema = new mongoose.Schema(
  {
    questionIndex: { type: Number, required: true },
    userAnswer: { type: String, default: '' },
    isCorrect: { type: Boolean, required: true },
  },
  { _id: false }
);

const quizAttemptSchema = new mongoose.Schema(
  {
    userId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'User',
      required: true,
      index: true,
    },
    quizId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'Quiz',
      required: true,
    },
    answers: { type: [attemptAnswerSchema], default: [] },
    score: { type: Number, default: 0 },
    totalQuestions: { type: Number, default: 0 },
    completedAt: { type: Date, default: Date.now },
  },
  { timestamps: true }
);

quizAttemptSchema.index({ userId: 1, completedAt: -1 });

/** QuizAttempt Mongoose model. */
module.exports = mongoose.model('QuizAttempt', quizAttemptSchema);
