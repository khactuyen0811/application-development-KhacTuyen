const mongoose = require('mongoose');

const quizQuestionSchema = new mongoose.Schema(
  {
    questionText: { type: String, required: true },
    type: {
      type: String,
      enum: ['multiple_choice', 'short_answer', 'fill_in_blank'],
      required: true,
    },
    options: { type: [String], default: [] },
    correctAnswer: { type: String, required: true },
    explanation: { type: String, default: '' },
  },
  { _id: false }
);

const quizSchema = new mongoose.Schema(
  {
    userId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'User',
      required: true,
      index: true,
    },
    basedOnQuestions: [{ type: mongoose.Schema.Types.ObjectId, ref: 'Question' }],
    subject: { type: String, default: '' },
    questions: { type: [quizQuestionSchema], default: [] },
    generatedAt: { type: Date, default: Date.now },
  },
  { timestamps: true }
);

/** Quiz Mongoose model. */
module.exports = mongoose.model('Quiz', quizSchema);
