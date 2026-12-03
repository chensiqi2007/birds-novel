(function () {
    'use strict';

    async function post(url, body, signal) {
        const response = await fetch(url, {
            method: 'POST', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body), signal
        });
        if (response.redirected || response.status === 401 || response.status === 403) {
            throw new Error('请重新登录后台');
        }
        if (!response.ok || !(response.headers.get('Content-Type') || '').includes('application/json')) {
            throw new Error('请求失败，请重试');
        }
        const result = await response.json();
        if (!result.success) throw new Error(result.msg || '操作失败，请重试');
        return result;
    }

    function status(node, message, error = false) {
        node.classList.toggle('is-error', error);
        node.textContent = message;
    }

    function setupAnnouncement(form) {
        const submit = form.querySelector('[type="submit"]');
        const feedback = form.querySelector('[role="status"]');
        form.addEventListener('submit', async event => {
            event.preventDefault();
            if (submit.disabled) return;
            const title = form.elements.title.value.trim();
            const content = form.elements.content.value.trim();
            const published = form.elements.published.checked;
            if (!title || !content) {
                status(feedback, '请填写公告标题和正文', true);
                (title ? form.elements.content : form.elements.title).focus();
                return;
            }
            submit.disabled = true;
            status(feedback, '正在保存…');
            try {
                const result = await post(form.action, { title, content, published });
                document.getElementById('announcement-state').textContent = published ? '已发布' : '未发布';
                status(feedback, result.msg);
            } catch (error) {
                status(feedback, error.message || '保存失败，请重试', true);
            } finally {
                submit.disabled = false;
            }
        });
    }

    function makeButton(text, className, action, icon) {
        const node = document.createElement('button');
        node.type = 'button';
        node.className = className;
        if (icon) {
            const symbol = document.createElement('i');
            symbol.className = `layui-icon ${icon}`;
            symbol.setAttribute('aria-hidden', 'true');
            node.append(symbol, ' ');
        }
        node.append(text);
        node.addEventListener('click', () => action(node));
        return node;
    }

    function makeBook(item, action) {
        const row = document.createElement('li');
        const meta = document.createElement('div');
        const title = document.createElement('strong');
        const author = document.createElement('span');
        meta.className = 'site-admin-book';
        title.textContent = item.name || '未命名';
        author.textContent = [item.author, item.novelType].filter(Boolean).join(' · ') || '作者未知';
        meta.append(title, author);
        row.append(meta, action);
        return row;
    }

    function pager(node, page, total, size, load) {
        const pages = Math.max(1, Math.ceil(total / size));
        node.hidden = pages < 2;
        const previous = makeButton('上一页', 'pear-btn pear-btn-sm', () => load(page - 1));
        const next = makeButton('下一页', 'pear-btn pear-btn-sm', () => load(page + 1));
        previous.disabled = page === 1;
        next.disabled = page >= pages;
        node.replaceChildren(previous, `第 ${page} / ${pages} 页`, next);
    }

    function setupRecommendations(panel) {
        const size = 10;
        const type = panel.querySelector('#recommend-type');
        const form = panel.querySelector('#recommend-search');
        const searchList = panel.querySelector('#search-results');
        const searchPager = panel.querySelector('#search-pager');
        const searchStatus = panel.querySelector('#recommend-search-status');
        const list = panel.querySelector('#recommend-results');
        const listPager = panel.querySelector('#recommend-pager');
        const listStatus = panel.querySelector('#recommend-list-status');
        const dialog = panel.querySelector('#recommend-confirm');
        let query = '';
        let searchRequest;
        let listRequest;
        let page = 1;
        let writing = false;
        let removal;

        async function loadList(nextPage = 1) {
            const requestType = type.value;
            if (listRequest) listRequest.abort();
            const request = listRequest = new AbortController();
            list.replaceChildren();
            listPager.hidden = true;
            status(listStatus, '正在加载…');
            try {
                const { data } = await post(panel.dataset.list, { setType: requestType, pageNo: nextPage, pageSize: size }, request.signal);
                if (request !== listRequest) return;
                const lastPage = Math.max(1, Math.ceil(data.total / size));
                if (nextPage > lastPage) return loadList(lastPage);
                page = nextPage;
                list.replaceChildren(...data.data.map(item => makeBook(item,
                    makeButton('移除', 'pear-btn pear-btn-sm', () => confirmRemoval(item, requestType), 'layui-icon-delete'))));
                pager(listPager, page, data.total, size, loadList);
                status(listStatus, data.total ? `共 ${data.total} 本` : '暂无推荐书籍');
            } catch (error) {
                if (request === listRequest && error.name !== 'AbortError') status(listStatus, error.message, true);
            }
        }

        async function search(pageNo = 1) {
            const keyword = query;
            if (searchRequest) searchRequest.abort();
            const request = searchRequest = new AbortController();
            searchList.replaceChildren();
            searchPager.hidden = true;
            status(searchStatus, '正在搜索…');
            try {
                const { data } = await post(form.action, { novelName: keyword, pageNo, pageSize: size }, request.signal);
                if (request !== searchRequest) return;
                searchList.replaceChildren(...data.data.map(item => makeBook(item,
                    makeButton('添加', 'pear-btn pear-btn-primary pear-btn-sm', button => add(item, button), 'layui-icon-add-1'))));
                pager(searchPager, pageNo, data.total, size, search);
                status(searchStatus, data.total ? `找到 ${data.total} 本` : '没有找到匹配的书籍');
            } catch (error) {
                if (request === searchRequest && error.name !== 'AbortError') status(searchStatus, error.message, true);
            }
        }

        async function add(item, button) {
            if (writing) return;
            const setType = type.value;
            writing = button.disabled = true;
            status(searchStatus, '正在添加…');
            try {
                const result = await post(panel.dataset.add, { novelId: item.novelId, setType });
                status(searchStatus, `${result.msg}：${item.name || '未命名'}`);
                if (type.value === setType) await loadList(1);
            } catch (error) {
                status(searchStatus, error.message, true);
            } finally {
                writing = button.disabled = false;
            }
        }

        function confirmRemoval(item, setType) {
            if (writing) return;
            removal = { novelId: item.novelId, setType };
            dialog.querySelector('#recommend-confirm-book').textContent = `从「${setType}」移除《${item.name || '未命名'}》？`;
            dialog.returnValue = '';
            dialog.showModal();
        }

        dialog.addEventListener('close', async () => {
            if (dialog.returnValue !== 'remove' || writing) return;
            const item = removal;
            writing = true;
            status(listStatus, '正在移除…');
            try {
                await post(panel.dataset.remove, item);
                if (type.value === item.setType) await loadList(page);
            } catch (error) {
                status(listStatus, error.message, true);
            } finally {
                writing = false;
            }
        });

        type.addEventListener('change', () => loadList(1));
        form.addEventListener('submit', event => {
            event.preventDefault();
            query = form.elements.novelName.value.trim();
            if (!query) {
                if (searchRequest) searchRequest.abort();
                searchList.replaceChildren();
                searchPager.hidden = true;
                status(searchStatus, '请输入书名', true);
                return;
            }
            search();
        });
        loadList();
    }

    const announcement = document.getElementById('announcement-form');
    const recommendations = document.getElementById('recommend-panel');
    if (announcement) setupAnnouncement(announcement);
    if (recommendations) setupRecommendations(recommendations);
})();
