(function () {
    'use strict';

    const key = 'time-novel.reader.appearance.v1';
    const defaults = { theme: 'system', color: '#fcfaf6', size: 18, mask: 72, image: '' };
    const presets = [
        ['system', '系统', null], ['paper', '纸白', '#fcfaf6'], ['sepia', '暖沙', '#ddc7a0'],
        ['mist', '薄荷', '#dce9df'], ['navy', '深蓝', '#334955'], ['grey', '深灰', '#414441'], ['night', '墨黑', '#17181b']
    ];
    const maxImageLength = 900000;
    const safeImage = value => typeof value === 'string' && value.length <= maxImageLength &&
        /^data:image\/jpeg;base64,[a-z0-9+/]+=*$/i.test(value);
    const clamp = (value, fallback, min, max) => Number.isFinite(value) ? Math.min(max, Math.max(min, Math.round(value))) : fallback;

    function normalize(value) {
        value = value && typeof value === 'object' ? value : {};
        return {
            theme: value.theme === 'custom' || presets.some(item => item[0] === value.theme) ? value.theme : defaults.theme,
            color: typeof value.color === 'string' && /^#[0-9a-f]{6}$/i.test(value.color) ? value.color : defaults.color,
            size: clamp(value.size, defaults.size, 14, 28),
            mask: clamp(value.mask, defaults.mask, 0, 100),
            image: safeImage(value.image) ? value.image : ''
        };
    }

    function load() {
        try { return normalize(JSON.parse(localStorage.getItem(key))); }
        catch (_) { return { ...defaults }; }
    }

    const luminance = rgb => rgb.reduce((sum, value, index) => {
        const scale = value / 255;
        return sum + [0.2126, 0.7152, 0.0722][index] * (scale <= .04045 ? scale / 12.92 : ((scale + .055) / 1.055) ** 2.4);
    }, 0);

    function palette(color, requestedMask, image) {
        const rgb = color.slice(1).match(/../g).map(value => parseInt(value, 16));
        const lightText = luminance(rgb) < .179;
        const hasContrast = opacity => {
            // The worst underlying photo pixel is white for white text, black for black text.
            const composite = rgb.map(channel => channel * opacity + (lightText ? 255 : 0) * (1 - opacity));
            const light = luminance(composite);
            return (lightText ? 1.05 / (light + .05) : (light + .05) / .05) >= 4.5;
        };
        let opacity = requestedMask / 100;
        if (image && !hasContrast(opacity)) {
            let upper = 1;
            for (let i = 0; i < 15; i++) {
                const middle = (opacity + upper) / 2;
                if (hasContrast(middle)) upper = middle;
                else opacity = middle;
            }
            opacity = upper;
        }
        return { rgb, text: lightText ? '#ffffff' : '#000000', opacity };
    }

    function encodeImage(file) {
        if (!/^image\/(jpeg|png|webp|gif|avif|bmp)$/i.test(file.type) || file.size > 12 * 1024 * 1024) {
            return Promise.reject(new Error('format'));
        }
        return new Promise((resolve, reject) => {
            const url = URL.createObjectURL(file);
            const picture = new Image();
            picture.onload = () => {
                URL.revokeObjectURL(url);
                try {
                    const canvas = document.createElement('canvas');
                    const context = canvas.getContext('2d');
                    for (const edge of [1440, 1080, 720]) {
                        const scale = Math.min(1, edge / Math.max(picture.naturalWidth, picture.naturalHeight));
                        canvas.width = Math.max(1, Math.round(picture.naturalWidth * scale));
                        canvas.height = Math.max(1, Math.round(picture.naturalHeight * scale));
                        context.fillStyle = '#ffffff';
                        context.fillRect(0, 0, canvas.width, canvas.height);
                        context.drawImage(picture, 0, 0, canvas.width, canvas.height);
                        const image = canvas.toDataURL('image/jpeg', .8);
                        if (safeImage(image)) { resolve(image); return; }
                    }
                    reject(new Error('size'));
                } catch (error) { reject(error); }
            };
            picture.onerror = () => { URL.revokeObjectURL(url); reject(new Error('decode')); };
            picture.src = url;
        });
    }

    function mount() {
        const body = document.body;
        const trigger = document.querySelector('[data-reader-appearance]');
        if (!trigger) return;
        const strings = {
            title: '阅读外观', done: '完成', background: '阅读背景', color: '自定义底色', size: '字号',
            mask: '图片遮罩', image: '选择背景图', remove: '移除图片', reset: '恢复默认',
            sample: '暮色落在书页上，故事刚刚开始。',
            noStorage: '当前浏览器无法保存设置，本页仍可使用。',
            badImage: '无法读取这张图片，请选择不超过 12 MB 的 JPG、PNG、WebP、GIF、AVIF 或 BMP。'
        };

        // This dialog is shared by the WeUI and Vant readers and lives outside their template roots.
        const dialog = document.createElement('dialog');
        dialog.className = 'tn-sheet tn-appearance-sheet';
        dialog.id = 'tn-appearance';
        dialog.setAttribute('aria-labelledby', 'tn-appearance-title');
        dialog.innerHTML = `
            <header class="tn-sheet-header"><h2 id="tn-appearance-title">${strings.title}</h2>
                <button type="button" class="tn-quiet-button" data-close>${strings.done}</button></header>
            <fieldset><legend>${strings.background}</legend><div class="tn-swatches"></div></fieldset>
            <div class="tn-setting-row"><label for="tn-color">${strings.color}</label><input id="tn-color" type="color"></div>
            <div class="tn-setting-row"><label for="tn-size">${strings.size}</label><input id="tn-size" type="range" min="14" max="28"><output for="tn-size"></output></div>
            <div class="tn-setting-row" data-mask-row><label for="tn-mask">${strings.mask}</label><input id="tn-mask" type="range" min="0" max="100" ><output for="tn-mask"></output></div>
            <div class="tn-chapter-actions tn-appearance-actions">
                <button type="button" class="tn-quiet-button" data-choose>${strings.image}</button>
                <input type="file" hidden accept="image/jpeg,image/png,image/webp,image/gif,image/avif,image/bmp" tabindex="-1">
                <button type="button" class="tn-quiet-button" data-remove>${strings.remove}</button>
                <button type="button" class="tn-quiet-button" data-reset>${strings.reset}</button>
            </div>
            <p class="tn-reader-sample">${strings.sample}</p><p class="tn-sheet-status" role="status"></p>`;
        body.append(dialog);
        trigger.setAttribute('aria-controls', dialog.id);
        const get = selector => dialog.querySelector(selector);
        const color = get('#tn-color');
        const size = get('#tn-size');
        const mask = get('#tn-mask');
        const file = get('[type="file"]');
        const remove = get('[data-remove]');
        const maskRow = get('[data-mask-row]');
        const status = get('[role="status"]');
        const style = body.style;
        const system = window.matchMedia('(prefers-color-scheme: dark)');
        let state = load();
        let generation = 0;
        let delayedSave;
        const buttons = presets.map(([id, label, shade]) => {
            const button = document.createElement('button');
            const swatch = document.createElement('span');
            button.type = 'button';
            button.className = 'tn-swatch';
            button.style.setProperty('--tn-swatch', shade || 'var(--tn-paper)');
            swatch.setAttribute('aria-hidden', 'true');
            button.append(swatch, label);
            button.addEventListener('click', () => update({ theme: id }));
            get('.tn-swatches').append(button);
            return [id, button];
        });

        function render() {
            const background = state.theme === 'system' ? (system.matches ? '#202023' : defaults.color)
                : state.theme === 'custom' ? state.color : presets.find(item => item[0] === state.theme)[2];
            const colors = palette(background, state.mask, state.image);
            style.setProperty('--tn-reader-bg', background);
            style.setProperty('--tn-reader-fg', colors.text);
            style.setProperty('--tn-reader-size', state.size + 'px');
            style.setProperty('--tn-reader-photo-opacity', state.image ? 1 - colors.opacity : 0);
            style.setProperty('--tn-reader-image', state.image ? `url("${state.image}")` : 'none');
            style.setProperty('--tn-reader-mask', state.image ? `rgba(${colors.rgb.join(',')},${colors.opacity})` : 'transparent');
            color.value = state.color;
            size.value = state.size;
            const effectiveMask = Math.ceil(colors.opacity * 100);
            if (state.image) mask.min = Math.ceil(palette(background, 0, true).opacity * 100);
            mask.value = effectiveMask;
            get('output[for="tn-size"]').value = state.size;
            get('output[for="tn-mask"]').value = effectiveMask + '%';
            maskRow.hidden = remove.hidden = !state.image;
            buttons.forEach(([id, button]) => button.setAttribute('aria-pressed', id === state.theme));
        }

        function save() {
            clearTimeout(delayedSave);
            delayedSave = undefined;
            try { localStorage.setItem(key, JSON.stringify(state)); }
            catch (_) { status.textContent = strings.noStorage; }
        }

        function update(patch, debounce) {
            status.textContent = '';
            state = normalize({ ...state, ...patch });
            render();
            if (debounce) {
                clearTimeout(delayedSave);
                delayedSave = setTimeout(save, 250);
            } else save();
        }

        trigger.addEventListener('click', () => { if (!dialog.open) dialog.showModal(); });
        get('[data-close]').addEventListener('click', () => dialog.close());
        dialog.addEventListener('close', () => trigger.focus());
        dialog.addEventListener('click', event => {
            if (event.target !== dialog) return;
            const rect = dialog.getBoundingClientRect();
            if (event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom) dialog.close();
        });
        color.addEventListener('input', () => update({ theme: 'custom', color: color.value }, true));
        size.addEventListener('input', () => update({ size: Number(size.value) }, true));
        mask.addEventListener('input', () => update({ mask: Number(mask.value) }, true));
        get('[data-choose]').addEventListener('click', () => file.click());
        remove.addEventListener('click', () => { generation++; update({ image: '' }); get('[data-choose]').focus(); });
        get('[data-reset]').addEventListener('click', () => { generation++; update(defaults); });
        file.addEventListener('change', async () => {
            const selected = file.files[0];
            if (!selected) return;
            file.value = '';
            const current = ++generation;
            try {
                const image = await encodeImage(selected);
                if (current === generation) update({ image });
            } catch (_) {
                if (current === generation) status.textContent = strings.badImage;
            }
        });
        if (system.addEventListener) system.addEventListener('change', render);
        else system.addListener(render);
        window.addEventListener('pagehide', () => { if (delayedSave !== undefined) save(); });
        window.addEventListener('storage', event => {
            if ((event.key === key || event.key === null) && delayedSave === undefined) { state = load(); render(); }
        });
        render();
    }

    if (typeof module !== 'undefined' && module.exports) module.exports = { normalize, palette, luminance, safeImage };
    if (typeof document !== 'undefined') {
        if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', mount);
        else mount();
    }
})();
