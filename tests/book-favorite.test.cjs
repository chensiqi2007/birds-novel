const { test } = require('node:test');
const assert = require('node:assert/strict');
const { changeFavorite } = require('../templates/shared/static/reader/favorite.js');

const book = { novelId: 'novel-1', chapterId: 'chapter-2' };
const response = (status, payload) => ({ status, ok: status < 300, json: async () => payload });

test('posts the novel and chapter to the correct favorite endpoint', async () => {
    for (const [saved, url, expected] of [[false, '/api/user/bookStar', 'saved'], [true, '/api/user/unBookStar', 'removed']]) {
        const request = async (target, options) => {
            assert.equal(target, url);
            assert.equal(options.method, 'POST');
            assert.equal(options.headers['Content-Type'], 'application/json');
            assert.deepEqual(JSON.parse(options.body), book);
            return response(200, { success: true });
        };
        assert.equal(await changeFavorite(request, { ...book, url, saved }), expected);
    }
});

test('distinguishes login-required responses from failures', async () => {
    const options = { ...book, url: '/api/user/bookStar', saved: false };
    assert.equal(await changeFavorite(async () => response(401), options), 'login');
    assert.equal(await changeFavorite(async () => response(200, { success: false, errorCode: 10001 }), options), 'login');
    await assert.rejects(changeFavorite(async () => response(500), options), /favorite request/);
    await assert.rejects(changeFavorite(async () => response(200, { success: false }), options), /favorite response/);
    await assert.rejects(changeFavorite(async () => { throw new TypeError('network'); }, options), TypeError);
});
