(function () {
    'use strict';

    const trigger = document.querySelector('[data-reader-catalog]');
    if (!trigger) return;

    const dialog = document.createElement('dialog');
    dialog.className = 'tn-sheet';
    dialog.id = 'tn-chapters';
    dialog.setAttribute('aria-labelledby', 'tn-chapters-title');
    dialog.innerHTML = `<header class="tn-sheet-header"><h2 id="tn-chapters-title">章节目录</h2>
        <button type="button" class="tn-quiet-button" data-close>关闭</button></header>
        <p class="tn-sheet-status" role="status"></p><ol class="tn-catalog"></ol>
        <button type="button" class="tn-quiet-button" data-retry hidden>重试</button>`;
    document.body.append(dialog);
    trigger.setAttribute('aria-controls', dialog.id);

    const status = dialog.querySelector('[role="status"]');
    const list = dialog.querySelector('.tn-catalog');
    const retry = dialog.querySelector('[data-retry]');
    let loading = false;
    let loaded = false;

    async function load() {
        if (loading || loaded) return;
        loading = true;
        status.textContent = '正在获取目录…';
        retry.hidden = true;
        try {
            const response = await fetch(trigger.dataset.chaptersUrl, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ novelId: trigger.dataset.novelId })
            });
            if (!response.ok) throw new Error('request');
            const result = await response.json();
            if (!result.success || !Array.isArray(result.data)) throw new Error('response');
            const fragment = document.createDocumentFragment();
            for (const chapter of result.data) {
                if (!chapter || typeof chapter.chapterUrl !== 'string' || !chapter.chapterUrl) continue;
                let url;
                try { url = new URL(chapter.chapterUrl, window.location.href); } catch (_) { continue; }
                if (!['http:', 'https:'].includes(url.protocol) || url.origin !== window.location.origin) continue;
                const row = document.createElement('li');
                const link = document.createElement('a');
                link.href = url.href;
                link.textContent = chapter.chapterName || '未命名章节';
                if (url.pathname === window.location.pathname) link.setAttribute('aria-current', 'page');
                row.append(link);
                fragment.append(row);
            }
            status.textContent = fragment.childElementCount ? '' : '暂无章节';
            list.replaceChildren(fragment);
            loaded = true;
        } catch (_) {
            status.textContent = '暂时无法获取目录。';
            retry.hidden = false;
        } finally {
            loading = false;
        }
    }

    trigger.addEventListener('click', () => {
        if (!dialog.open) dialog.showModal();
        load();
    });
    dialog.querySelector('[data-close]').addEventListener('click', () => dialog.close());
    retry.addEventListener('click', load);
    dialog.addEventListener('close', () => trigger.focus());
})();
