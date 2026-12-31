const showPreferences = (() => {
	const readers = new Map();
	for (const page of document.querySelectorAll('.preferences[data-endpoint]')) {
		const toggles = [...page.querySelectorAll('[role=switch]')];
		const bulk = [...page.querySelectorAll('[data-all]')];
		const feedback = document.createElement('div');
		feedback.className = 'preference-feedback';
		feedback.setAttribute('role', 'status');
		const retry = document.createElement('button');
		retry.type = 'button';
		retry.textContent = '다시 확인';
		retry.hidden = true;
		page.querySelector('.preference-note').before(feedback, retry);

		let busy = false;
		async function sync(enabled, topic) {
			if (busy) return;
			busy = true;
			const saving = enabled !== undefined;
			for (const button of [...toggles, ...bulk]) button.disabled = true;
			retry.hidden = true;
			feedback.textContent = '';
			try {
				const body = new URLSearchParams();
				if (saving) body.set('enabled', enabled);
				if (topic) body.set('topic', topic.toUpperCase());
				const response = await govizFetch(page.dataset.endpoint, saving ? {
					method: 'POST', body,
					headers: { 'X-CSRF-TOKEN': document.querySelector('meta[name=csrf]').content }
				} : { cache: 'no-store' });
				if (response.status === 401) {
					location.assign('login');
					return;
				}
				if (!response.ok) throw Error();
				const state = response.data;
				const values = toggles.map(toggle => state[toggle.dataset.topic || 'enabled']);
				if (values.some(value => typeof value !== 'boolean')) throw Error();
				toggles.forEach((toggle, i) => {
					toggle.setAttribute('aria-checked', String(values[i]));
					toggle.querySelector('span').textContent = values[i] ? '켜짐' : '꺼짐';
					toggle.disabled = false;
				});
				for (const button of bulk) {
					button.disabled = values.every(value => String(value) === button.dataset.all);
				}
				feedback.textContent = saving && page.id === 'settings' ? '변경 사항을 저장했습니다.' : '';
			} catch {
				for (const toggle of toggles) toggle.querySelector('span').textContent = '확인 필요';
				feedback.textContent = '설정 상태를 확인하지 못했습니다.';
				retry.hidden = false;
			} finally {
				busy = false;
			}
		}
		for (const toggle of toggles) {
			toggle.onclick = () => sync(toggle.getAttribute('aria-checked') !== 'true', toggle.dataset.topic);
		}
		for (const button of bulk) button.onclick = () => sync(button.dataset.all === 'true', 'ALL');
		retry.onclick = () => sync();
		readers.set(page, sync);
	}

	return path => {
		let shown = false;
		for (const [page, read] of readers) {
			page.hidden = path !== '#' + page.id;
			if (!page.hidden) {
				read();
				shown = true;
			}
		}
		return shown;
	};
})();
