(function () {
    'use strict';

    async function changeFavorite(request, { url, novelId, chapterId, saved }) {
        const response = await request(url, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ novelId, chapterId })
        });
        if (response.status === 401) return 'login';
        if (!response.ok) throw new Error('favorite request');
        const result = await response.json();
        if (result?.success === true) return saved ? 'removed' : 'saved';
        if (Number(result?.errorCode) === 10001) return 'login';
        throw new Error('favorite response');
    }

    function mount(button) {
        const label = button.querySelector('[data-favorite-label]');
        const icon = button.querySelector('.icon');
        const status = button.closest('.tn-book-card').querySelector('[role="status"]');
        let pending = false;
        button.addEventListener('click', async () => {
            if (pending) return;
            pending = true;
            button.setAttribute('aria-busy', 'true');
            button.setAttribute('aria-disabled', 'true');
            const saved = button.getAttribute('aria-pressed') === 'true';
            const { saveUrl, removeUrl, novelId, chapterId } = button.dataset;
            status.textContent = saved ? '正在取消收藏…' : '正在收藏…';
            try {
                const outcome = await changeFavorite(window.fetch.bind(window), {
                    url: saved ? removeUrl : saveUrl, novelId, chapterId: chapterId || '', saved
                });
                if (outcome === 'login') {
                    status.textContent = '请登录后收藏。';
                    window.login();
                    return;
                }
                const next = outcome === 'saved';
                button.setAttribute('aria-pressed', String(next));
                icon.classList.toggle('icon-48', next);
                icon.classList.toggle('icon-49', !next);
                label.textContent = next ? '已收藏' : '收藏';
                status.textContent = next ? '已收藏到书架。' : '已取消收藏。';
            } catch (_) {
                status.textContent = saved ? '取消收藏失败，请重试。' : '收藏失败，请重试。';
            } finally {
                pending = false;
                button.removeAttribute('aria-busy');
                button.removeAttribute('aria-disabled');
            }
        });
    }

    if (typeof module !== 'undefined' && module.exports) module.exports = { changeFavorite };
    if (typeof document !== 'undefined') {
        document.querySelectorAll('[data-book-favorite]').forEach(mount);
        // History navigation can restore server-rendered favorites from before a change.
        window.addEventListener('pageshow', event => {
            const navigation = window.performance.getEntriesByType('navigation')[0];
            if (event.persisted || navigation?.type === 'back_forward') window.location.reload();
        });
    }
})();
