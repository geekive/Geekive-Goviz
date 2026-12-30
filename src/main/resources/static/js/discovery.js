const discoveryPage = (() => {
	const edit = $('#ruleForm');
	const types = { WEB: '웹 포함', IT: 'IT 포함', EXCLUDE: '제외' };
	let rules = [],
		tab = '',
		rulePage = 1;

	async function api(url, data) {
		const options = data
			? {
					method: 'POST',
					body: new URLSearchParams(data),
					headers: { 'X-CSRF-TOKEN': $('meta[name=csrf]').content }
				}
			: { cache: 'no-store' };
		const response = await fetch(url, options);
		if (!response.ok || response.redirected) {
			const reasons = {
				409: '같은 구분에 이미 등록한 단어입니다.',
				403: '로컬 접속과 세션을 확인하고 새로고침하세요.',
				400: '입력값을 확인하세요.'
			};
			throw Error(reasons[response.status] || '요청을 처리하지 못했습니다. 새로고침 후 다시 시도하세요.');
		}
		if (!data || url.endsWith('/preview')) return response.json();
	}

	function feedback(message, error = false) {
		const node = $('#ruleFeedback');
		node.hidden = !message;
		node.className = error ? 'failure' : 'success';
		node.textContent = message;
	}

	function renderRules(page = 1) {
		const q     = $('#ruleSearch').value.trim().toLowerCase();
		const found = rules.filter(r => r.keyword.toLowerCase().includes(q));
		$('#ruleTabs').innerHTML = Object.entries({ '': '전체', ...types })
			.map(
				([k, label]) =>
					`<button class="${k === tab ? 'active' : ''}" data-tab="${k}">${label} ${found.filter(r => !k || r.type === k).length}</button>`
			)
			.join('');
		const list = found.filter(r => !tab || r.type === tab);
		rulePage = Math.min(page, Math.ceil(list.length / 12) || 1);
		$('#ruleRows').innerHTML =
			list
				.slice((rulePage - 1) * 12, rulePage * 12)
				.map(
					r =>
						`<tr data-id="${r.id}"><td>${types[r.type]}</td><td>${esc(r.keyword)}</td>
            <td>${r.mode === 'WORD' ? '독립 단어' : '부분 일치'}</td>
            <td><button aria-pressed="${Boolean(r.enabled)}" data-action="toggle" title="사용 여부 변경">${r.enabled ? '사용 중' : '중지됨'}</button></td>
            <td><button data-action="edit">수정</button>
            <button data-action="delete">삭제</button></td></tr>`
				)
				.join('') || '<tr><td colspan="5">등록된 단어가 없습니다.</td></tr>';
		paginate($('#rulePages'), rulePage, list.length, 12, renderRules);
	}

	async function refresh(page = 1) {
		try {
			rules = await api('filters');
			renderRules(page);
		} catch (e) {
			feedback(e.message, true);
		}
	}
	$('#ruleTabs').onclick = e => {
		if (e.target.dataset.tab === undefined) return;
		tab = e.target.dataset.tab;
		if (tab && edit.elements.id.value === '0') edit.elements.type.value = tab;
		renderRules();
	};
	$('#ruleSearch').oninput = () => renderRules();
	edit.onreset = () => {
		$('#ruleSave').textContent = '등록';
		$('#editHeading').textContent = '수집 단어 등록';
		queueMicrotask(() => {
			edit.elements.id.value = '0';
			edit.elements.type.value = tab || 'WEB';
		});
	};

	async function mutate(url, data, message) {
		try {
			await api(url, data);
			$('#decision').textContent = '';
			edit.reset();
			feedback(message);
			await refresh(rulePage);
		} catch (e) {
			feedback(e.message, true);
		}
	}
	edit.onsubmit = e => {
		e.preventDefault();
		const data = Object.fromEntries(new FormData(edit));
		if (!data.keyword.trim()) return feedback('단어를 입력하세요.', true);
		if (tab) tab = data.type;
		$('#ruleSearch').value = '';
		mutate('filters', data, data.keyword + ' 저장 완료');
	};
	$('#ruleRows').onclick = e => {
		const action = e.target.dataset.action;
		if (!action) return;
		const r = rules.find(row => row.id === e.target.closest('tr').dataset.id);
		if (action === 'edit') {
			feedback('');
			for (const k of ['id', 'type', 'keyword', 'mode']) edit.elements[k].value = r[k];
			edit.elements.enabled.value = String(Boolean(r.enabled));
			$('#ruleSave').textContent = '저장';
			$('#editHeading').textContent = '수집 단어 수정';
			edit.elements.keyword.focus();
		} else if (action === 'toggle') {
			mutate('filters', { ...r, enabled: !r.enabled }, r.keyword + ' 사용 여부 변경 완료');
		} else if (confirm('‘' + r.keyword + '’ 필터를 삭제할까요?')) {
			mutate('filters/delete', { id: r.id }, r.keyword + ' 삭제 완료');
		}
	};
	$('#tryRule').onsubmit = async e => {
		e.preventDefault();
		try {
			const d = await api('filters/preview', new FormData(e.target));
			$('#decision').textContent =
				(d.save ? '저장' : '미저장') +
				' · ' +
				(types[d.type] || (d.type === 'INFO' ? '정보화사업' : '일치 없음')) +
				' ' +
				d.keyword;
		} catch (error) {
			feedback(error.message, true);
		}
	};
	return () => {
		feedback('');
		refresh();
	};
})();
