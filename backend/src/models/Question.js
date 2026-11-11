const mongoose = require('mongoose');

const answerSchema = new mongoose.Schema(
  {
    text: { type: String, required: true },
    simplifiedExplanation: { type: String, default: '' },
    alternativeApproaches: { type: [String], default: [] },
    keyConceptsSummary: { type: String, default: '' },
    commonMistakes: { type: [String], default: [] },
    followUpQuestions: { type: [String], default: [] },
  },
  { _id: false }
);

const questionSchema = new mongoose.Schema(
  {
    userId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'User',
      required: true,
      index: true,
    },
    text: { type: String, required: true, trim: true },
    imageUrl: { type: String },
    imagePublicId: { type: String },
    subject: { type: String, trim: true },
    difficultyLevel: { type: String, enum: ['easy', 'medium', 'hard'] },
    answer: { type: answerSchema, required: true },
    isBookmarked: { type: Boolean, default: false },
  },
  { timestamps: true }
);

questionSchema.index({ text: 'text' });
questionSchema.index({ userId: 1, createdAt: -1 });

/** Mongoose model for AI-answered student questions. */
module.exports = mongoose.model('Question', questionSchema);
