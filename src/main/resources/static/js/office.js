window.showOffice = (() => {
	const page = $('#officePage');
	const list = $('#officeList');
	const rows = $('#officeRows');
	const add = $('#officeAdd');
	const retry = $('#officeRetry');
	const filter = $('#memberFilter');
	const message = page.querySelector('.office-message');
	const forms = Object.fromEntries([...page.querySelectorAll('form')].map(f => [f.dataset.office, f]));
	const labels = { credentials: '자격 및 인증', performance: '사업 실적', members: '회원' };
	const states = { PENDING: '승인 대기', ACTIVE: '사용 중', REJECTED: '승인 거절', SUSPENDED: '이용 정지' };
	const roles = { SUPER_ADMIN: '최고관리자', ADMIN: '관리자', USER: '일반 사용자' };
	let section, records, editing, request;
	const text = v => esc(v || '—');
	const action = (key, label, style = '') => `<button type="button" data-action="${key}" class="${style}">${label}</button>`;

	function memberActions(row) {
		if (row.memberRole === 'SUPER_ADMIN') return '';
		switch (row.memberStatus) {
			case 'PENDING': return action('approve', '승인', 'approve') + action('reject', '거절', 'danger');
			case 'REJECTED': return action('reconsider', '다시 검토');
			case 'SUSPENDED': return action('restore', '정지 해제');
			case 'ACTIVE': return action('role', row.memberRole === 'ADMIN' ? '일반 사용자로 변경' : '관리자로 지정')
				+ action('suspend', '이용 정지', 'danger');
			default: return '';
		}
	}

	function cells(row) {
		if (section === 'members') return `<div><strong>${text(row.name)}</strong><small>${text(row.email)}</small></div>
			<div><b>${roles[row.memberRole]}</b><small>신청일 ${text(row.joined)}</small></div>
			<span class="${row.memberStatus === 'PENDING' ? 'pending' : ''}">${states[row.memberStatus]}</span>`;
		if (section === 'credentials') return `<div><small>${text(row.kind)} · ${text(row.code)}</small><strong>${text(row.title)}</strong></div>
			<div>${text(row.issuer)}<small>등록번호 ${text(row.certNo)}</small></div>
			<div><span class="${row.validity === '만료' ? 'expired' : 'pending'}">${esc(row.validity || '만료일 미등록')}</span>
			<small>${text(row.issued)} ~ ${text(row.expires)}</small></div>`;
		return `<div><small>${text(row.workType)}</small><strong>${text(row.title)}</strong></div>
			<div>${text(row.client)}<small>${text(row.started)} ~ ${text(row.completed)}</small></div>
			<b>${number(row.amount)}원</b>`;
	}

	function render() {
		list.hidden = false;
		const members = section === 'members';
		add.hidden = members;
		add.textContent = labels[section] + ' 등록';
		if (filter) filter.hidden = !members;
		const visible = records.filter(r => !members || !filter.value || filter.value === r.memberStatus);
		const waiting = members && records.filter(r => r.memberStatus === 'PENDING').length;
		$('#officeCount').textContent = labels[section] + ' ' + visible.length + (members ? '명' : '건')
			+ (waiting ? ' · 승인 대기 ' + waiting + '명' : '');
		rows.innerHTML = visible.map(row => `<article class="office-row" data-id="${esc(row.id)}">${cells(row)}
			<div class="office-tools">${members ? memberActions(row) : action('edit','수정') + action('delete','삭제','danger')}</div></article>`).join('')
			|| `<p class="office-empty">${members ? '해당 상태의 회원이 없습니다.' : '등록된 ' + labels[section] + ' 내역이 없습니다.'}</p>`;
	}

	function editor(row = {}) {
		editing = row;
		const form = forms[section];
		form.reset();
		for (const input of form.querySelectorAll('[name]')) {
			if (row[input.name] != null) input.value = row[input.name];
		}
		if (section !== 'company') {
			form.querySelector('h2').textContent = labels[section] + (row.id ? ' 수정' : ' 등록');
			list.hidden = true;
			form.hidden = false;
			form.querySelector('[name]').focus();
		} else form.hidden = false;
	}

	function notify(value, error = false) {
		message.textContent = value;
		message.classList.toggle('error', error);
	}

	async function sync(payload, suffix = '') {
		if (request) return;
		const controller = new AbortController();
		request = controller;
		const url = 'office/' + section;
		const controls = [...page.querySelectorAll('input,select,button')];
		controls.forEach(el => el.disabled = true);
		notify('');
		retry.hidden = true;
		let refresh = !payload;
		try {
			if (payload) {
				const result = await govizFetch(url + suffix, {
					method: 'POST', body: JSON.stringify(payload),
					headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': $('meta[name=csrf]').content }
				});
				if (controller.signal.aborted) return;
				if (result.status === 409) {
					retry.hidden = false;
					throw Error('다른 변경 사항이 있습니다. 최신 정보를 다시 불러와 주세요.');
				}
				if (!result.ok) throw Error(result.status === 400 && result.data?.message || '권한 또는 입력값을 확인해 주세요.');
				refresh = true;
			}
			const result = await govizFetch(url, { cache: 'no-store', signal: controller.signal });
			if (controller.signal.aborted) return;
			if (!result.ok || !result.data) throw Error('목록을 불러오지 못했습니다. 접근 권한을 확인해 주세요.');
			records = result.data;
			if (section === 'company') editor(records);
			else {
				if (forms[section]) forms[section].hidden = true;
				render();
			}
			if (payload) notify('변경 내용을 반영했습니다.');
		} catch (error) {
			if (controller.signal.aborted) return;
			if (refresh) {
				list.hidden = true;
				if (forms[section]) forms[section].hidden = true;
				retry.hidden = false;
			}
			notify(refresh && payload ? '저장 후 조회하지 못했습니다. 다시 불러와 주세요.'
				: error instanceof TypeError ? '연결 상태를 확인해 주세요.' : error.message, true);
		} finally {
			if (controller === request) {
				request = null;
				controls.forEach(el => el.disabled = false);
				if (payload) page.scrollIntoView({ block: 'nearest' });
				if (message.textContent) message.scrollIntoView({ block: 'nearest' });
			}
		}
	}

	for (const form of Object.values(forms)) {
		form.onsubmit = event => {
			event.preventDefault();
			const payload = { revision: editing.revision || 0, id: editing.id };
			for (const input of form.querySelectorAll('[name]')) {
				payload[input.name] = input.value.trim() === '' ? null : input.type === 'number' ? input.valueAsNumber : input.value.trim();
			}
			sync(payload);
		};
		form.querySelector('[data-cancel]').onclick = () => {
			notify('');
			if (section === 'company') editor(records);
			else { form.hidden = true; list.hidden = false; add.focus(); }
		};
	}
	add.onclick = () => { notify(''); editor(); };
	retry.onclick = () => sync();
	if (filter) filter.onchange = render;
	rows.onclick = event => {
		const button = event.target.closest('button[data-action]');
		if (!button) return;
		const row = records.find(r => r.id === button.closest('article').dataset.id);
		const { id, revision } = row;
		const command = button.dataset.action;
		if (command === 'edit') { notify(''); editor(row); return; }
		if (command === 'delete') {
			if (confirm('‘' + row.title + '’ 항목을 삭제할까요?')) sync({ id, revision }, '/remove');
			return;
		}
		const hint = command === 'suspend' ? '정지하면 관리자 권한이 해제됩니다.'
			: command === 'restore' || command === 'approve' ? '일반 사용자로 이용할 수 있습니다.'
			: command === 'role' ? '변경 후 다시 로그인해야 합니다.' : '';
		if (confirm(row.name + ' (' + row.email + ')\n' + button.textContent + ' 처리를 진행할까요?\n' + hint))
			sync({ id, revision, action: command, role: row.memberRole === 'ADMIN' ? 'USER' : 'ADMIN' });
	};

	return path => {
		request?.abort();
		request = null;
		section = path.slice(1);
		page.hidden = !Object.hasOwn(forms, section) && !(filter && section === 'members');
		page.querySelectorAll('input,select,button').forEach(el => el.disabled = false);
		for (const form of Object.values(forms)) form.hidden = true;
		list.hidden = retry.hidden = true;
		if (filter) filter.value = '';
		if (!page.hidden) sync();
		return !page.hidden;
	};
})();
