const { test } = require('node:test');
const assert = require('node:assert/strict');
const { normalize, palette, luminance, safeImage } = require('../templates/shared/static/reader/appearance.js');

test('normalizes persisted preferences and replaces unsupported values', () => {
    assert.deepEqual(normalize(null), { theme: 'system', color: '#fcfaf6', size: 18, mask: 72, image: '' });
    assert.deepEqual(normalize({ theme: 'unknown', color: ['#aabbcc'], size: 50, mask: -20, image: 'https://example.com/image' }),
        { theme: 'system', color: '#fcfaf6', size: 28, mask: 0, image: '' });
    const preferences = { theme: 'custom', color: '#aabbcc', size: 21, mask: 83, image: 'data:image/jpeg;base64,YQ==' };
    assert.deepEqual(normalize(JSON.parse(JSON.stringify(preferences))), preferences);
});

test('accepts only bounded JPEG data URLs for stored images', () => {
    assert.equal(safeImage('data:image/jpeg;base64,YQ=='), true);
    for (const value of ['data:image/svg+xml;base64,YQ==', 'data:image/jpeg;base64,YQ=="', 'data:image/jpeg;base64,' + 'a'.repeat(900000)]) {
        assert.equal(safeImage(value), false);
    }
});

test('raises image masking only as needed to keep worst-case text contrast at least 4.5:1', () => {
    for (const color of ['#fcfaf6', '#ddc7a0', '#dce9df', '#334955', '#414441', '#17181b', '#202023', '#757575', '#767676']) {
        for (const requested of [0, 24, 72, 100]) {
            const { rgb, text, opacity } = palette(color, requested, true);
            const whiteText = text === '#ffffff';
            const worstPixel = whiteText ? 255 : 0;
            const bg = luminance(rgb.map(channel => channel * opacity + worstPixel * (1 - opacity)));
            assert.ok((whiteText ? 1.05 / (bg + .05) : (bg + .05) / .05) >= 4.5, color);
            assert.ok(opacity >= requested / 100 && opacity <= 1);
        }
    }
    assert.equal(palette('#ffffff', 80, true).opacity, .8);
    assert.equal(palette('#ffffff', 0, false).opacity, 0);
});
