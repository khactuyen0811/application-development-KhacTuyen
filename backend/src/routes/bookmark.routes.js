const router = require('express').Router();
const auth = require('../middleware/auth');
const controller = require('../controllers/bookmark.controller');

router.post('/', auth, controller.createBookmarkRules, controller.createBookmark);
router.get('/', auth, controller.listBookmarks);
router.delete('/:questionId', auth, controller.deleteBookmark);
router.put('/:questionId/note', auth, controller.updateNoteRules, controller.updateNote);

/** Bookmark create, list, delete and note routes. */
module.exports = router;
