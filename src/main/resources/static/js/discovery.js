const discoveryPage = (() => {
	const edit = $('#ruleForm');
	const options = Array.from(edit.elements.type.options);
	const types = Object.fromEntries(options.map(o => [o.value, o.text]));
	const group = type => options.find(o => o.value === type)?.parentElement.label;
	const tabs = ['', ...new Set(options.map(o => group(o.value)))];
	const scope = $('#ruleScope');
	const guides = {
		'사업 분야': '사업 분야 키워드는 자동으로 수집합니다. 수집 제외 키워드가 우선합니다.',
		'업무 유형': '업무 유형은 분류에만 사용합니다. 단독으로 수집하지 않습니다.',
		'수집 제외': '사업 분야와 함께 일치해도 일반 수집에서 제외합니다. 저장된 사업은 삭제하지 않습니다.',
		'분류 보류': '웹 키워드가 없는 기존 사업을 분류 보류로 표시합니다. 수집 여부에는 영향을 주지 않습니다.'
	};

	function guide() {
		$('#ruleGuide').textContent = guides[group(edit.elements.type.value)];
	}

	function selectTab(value) {
		tab = value;
		const items = options.filter(o => !tab || group(o.value) === tab);
		scope.replaceChildren(new Option('세부 분류 전체', ''), ...items.map(o => new Option(o.text, o.value)));
		scope.hidden = items.length < 2;
		if (edit.elements.id.value === '0') edit.elements.type.value = items[0].value;
		guide();
	}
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
		const response = await govizFetch(url, options);
		if (!response.ok) {
			const reasons = {
				409: '같은 구분에 이미 등록한 단어입니다.',
				403: '로컬 접속과 세션을 확인하고 새로고침하세요.',
				400: '입력값을 확인하세요.'
			};
			throw Error(reasons[response.status] || '요청을 처리하지 못했습니다. 새로고침 후 다시 시도하세요.');
		}
		if (!data || url.endsWith('/preview')) return response.data;
	}

	function feedback(message, error = false) {
		const node = $('#ruleFeedback');
		node.hidden = !message;
		node.className = error ? 'failure' : 'success';
		node.textContent = message;
	}

	function renderRules(page = 1) {
		const q     = $('#ruleSearch').value.trim().toLowerCase();
		const found = rules.filter(r => r.keyword.toLowerCase().includes(q) || types[r.type]?.toLowerCase().includes(q));
		$('#ruleTabs').innerHTML = tabs
			.map(
				k =>
					`<button class="${k === tab ? 'active' : ''}" data-tab="${k}">${k || '전체'} ${found.filter(r => !k || group(r.type) === k).length}</button>`
			)
			.join('');
		const list = found.filter(r => (!tab || group(r.type) === tab) && (!scope.value || r.type === scope.value));
		rulePage = Math.min(page, Math.ceil(list.length / 12) || 1);
		$('#ruleRows').innerHTML =
			list
				.slice((rulePage - 1) * 12, rulePage * 12)
				.map(
					r =>
						`<tr data-id="${r.id}"><td>${types[r.type]}</td><td>${esc(r.keyword)}${r.skipPrefix || r.skipSuffix ? '<small>예외 적용</small>' : ''}</td>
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
		selectTab(e.target.dataset.tab);
		renderRules();
	};
	selectTab('');
	edit.elements.type.onchange = guide;
	scope.onchange = () => {
		if (scope.value && edit.elements.id.value === '0') edit.elements.type.value = scope.value;
		guide();
		renderRules();
	};
	$('#ruleSearch').oninput = () => renderRules();
	edit.onreset = () => {
		$('#ruleSave').textContent = '등록';
		$('#editHeading').textContent = '키워드 등록';
		queueMicrotask(() => {
			edit.elements.id.value = '0';
			edit.elements.type.value = scope.value || options.find(o => !tab || group(o.value) === tab).value;
			$('#ruleExceptions').open = false;
			guide();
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
		if (tab && tab !== group(data.type)) selectTab(group(data.type));
		if (scope.value) scope.value = data.type;
		$('#ruleSearch').value = '';
		mutate('filters', data, data.keyword + ' 저장 완료');
	};
	$('#ruleRows').onclick = e => {
		const action = e.target.dataset.action;
		if (!action) return;
		const r = rules.find(row => row.id === e.target.closest('tr').dataset.id);
		if (action === 'edit') {
			feedback('');
			for (const k of ['id', 'type', 'keyword', 'mode', 'skipPrefix', 'skipSuffix']) edit.elements[k].value = r[k] || '';
			$('#ruleExceptions').open = Boolean(r.skipPrefix || r.skipSuffix);
			guide();
			edit.elements.enabled.value = String(Boolean(r.enabled));
			$('#ruleSave').textContent = '저장';
			$('#editHeading').textContent = '키워드 수정';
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
			const {decision, labels} = await api('filters/preview', new FormData(e.target));
			const reason = decision.keyword ? '일치 단어 ' + decision.keyword : '사업 분야 일치 없음';
			const result = [decision.save ? '수집' : '미수집', reason];
			if (decision.save || labels.workType !== '기타' || labels.category === '분류 보류') {
				result.push('사업 분야 ' + labels.category.replaceAll(',', ', ') + (Number(labels.estimated) ? ' (웹 추정)' : ''),
					'업무 유형 ' + labels.workType.replaceAll(',', ', '));
			}
			$('#decision').textContent = result.join('  /  ');
		} catch (error) {
			feedback(error.message, true);
		}
	};
	return () => {
		feedback('');
		refresh();
	};
})();
