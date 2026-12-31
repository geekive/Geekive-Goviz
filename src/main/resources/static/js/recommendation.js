window.showRecommendation = (() => {
	const page = $('#recommendationPage');
	const input = $('#recText');
	const template = $('#recTemplate');
	const save = $('#recSave');
	const retry = $('#recRetry');
	const status = $('#recStatus');
	const container = $('#recGroups');
	const manage = $('#recManage');
	const hint = $('#recHint');
	let original, snapshot, busy = false, groups = [];

	function setManaging(active) {
		container.classList.toggle('managing',active);
		manage.setAttribute('aria-pressed',String(active));
		manage.textContent = active ? '관리 완료' : '항목 관리';
		hint.hidden = !active;
	}

	function tell(message, error = false) {
		status.textContent = message;
		status.classList.toggle('error', error);
	}

	function settings() {
		const options = {};
		for (const [index, field] of [...container.querySelectorAll('fieldset')].entries()) {
			const selected = [], custom = [], present = new Set();
			for (const box of field.querySelectorAll('input[type=checkbox]')) {
				if (box.closest('.rec-item').classList.contains('pending-delete')) continue;
				present.add(box.value);
				if (box.checked) selected.push(box.value);
				if (box.dataset.custom) custom.push(box.value);
			}
			const removed = groups[index].items.filter(value => !present.has(value));
			if (selected.length || custom.length || removed.length) options[field.dataset.key] = {selected, custom, removed};
		}
		return {content: input.value.trim(), options};
	}

	function update() {
		const locked = busy || !retry.hidden || !original;
		$('#recCount').textContent = input.value.length.toLocaleString('ko-KR') + ' / 10,000자';
		const deleted = container.querySelectorAll('.pending-delete').length;
		const count = container.querySelectorAll('.rec-item:not(.pending-delete) :checked').length;
		$('#recTotal').textContent = count + '개 선택' + (deleted ? ' · ' + deleted + '개 삭제 예정' : '');
		for (const field of container.querySelectorAll('fieldset')) field.disabled = locked;
		input.disabled = template.disabled = manage.disabled = locked;
		save.disabled = locked || JSON.stringify(settings()) === snapshot;
	}
	function changed() { tell(''); update(); }

	function button(label, style) {
		const el = document.createElement('button');
		el.type = 'button';
		el.className = style;
		el.textContent = label;
		return el;
	}

	function render(group) {
		const field = document.createElement('fieldset');
		field.dataset.key = group.key;
		const title = document.createElement('legend');
		title.textContent = group.label;
		const choices = document.createElement('div');
		choices.className = 'rec-choices';
		const add = button('','rec-add');
		add.title = group.label + ' 추가';
		add.innerHTML = '<svg viewBox="0 0 20 20" aria-hidden="true"><path d="M10 4v12M4 10h12"/></svg>';
		add.setAttribute('aria-label',group.label + ' 직접 추가');
		add.setAttribute('aria-expanded','false');
		const editor = document.createElement('form');
		editor.hidden = true;
		editor.id = 'rec-add-' + group.key;
		add.setAttribute('aria-controls',editor.id);
		const name = document.createElement('input');
		name.type = 'text';
		name.placeholder = '새 항목 이름';
		name.setAttribute('aria-label', group.label + ' 새 항목 이름');
		name.maxLength = 60;
		name.required = true;
		const submit = button('추가','rec-confirm');
		submit.type = 'submit';
		const cancel = button('닫기','rec-dismiss');
		editor.append(name,submit,cancel);
		choices.append(add, editor);
		field.append(title, choices);
		container.append(field);

		function option(value, custom, checked) {
			const item = document.createElement('span');
			item.className = 'rec-item';
			const label = document.createElement('label');
			const box = document.createElement('input');
			box.type = 'checkbox';
			box.value = value;
			box.checked = checked;
			box.onchange = changed;
			label.append(box, document.createTextNode(value));
			item.append(label);
			if (custom) box.dataset.custom = 'true';
			const remove = button(value,'rec-remove');
			remove.setAttribute('aria-label',value + ' 삭제 예정');
			remove.setAttribute('aria-pressed','false');
			remove.title = '삭제할 항목으로 선택';
			remove.onclick = () => {
				const pending = item.classList.toggle('pending-delete');
				remove.setAttribute('aria-pressed',String(pending));
				remove.title = pending ? '삭제 취소' : '삭제할 항목으로 선택';
				changed();
			};
			item.append(remove);
			choices.insertBefore(item, add);
		}

		const saved = original.options[group.key] || {custom:[], selected:[]};
		for (const value of group.items) {
			if (!saved.removed?.includes(value)) option(value,false,saved.selected.includes(value));
		}
		for (const value of saved.custom) option(value,true,saved.selected.includes(value));

		function toggle(open) {
			if (open) {
				const other = container.querySelector('form:not([hidden])');
				if (other) {
					const pending = other.querySelector('input');
					if (pending.value.trim()) {
						pending.setCustomValidity('먼저 항목을 추가하거나 닫아 주세요.');
						pending.reportValidity();
						pending.setCustomValidity('');
						return;
					}
					other.querySelector('.rec-dismiss').click();
				}
			}
			editor.hidden = !open;
			add.setAttribute('aria-expanded',String(open));
			add.hidden = open;
			name.value = '';
			name.setCustomValidity('');
			(open ? name : add).focus({preventScroll:true});
		}
		add.onclick = () => toggle(editor.hidden);
		cancel.onclick = () => toggle(false);
		editor.onkeydown = e => {
			if (e.key === 'Escape' && !e.isComposing) { e.preventDefault(); toggle(false); }
		};
		name.oninput = () => name.setCustomValidity('');
		const key = s => s.normalize('NFKC').trim().replace(/\s+/g,' ').toLowerCase();
		editor.onsubmit = event => {
			event.preventDefault();
			const value = name.value.trim();
			const boxes = [...choices.querySelectorAll('.rec-item:not(.pending-delete) input')];
			const preset = group.items.find(v => key(v) === key(value));
			const undo = [...choices.querySelectorAll('.pending-delete input')].find(b => key(b.value) === key(value));
			let error = '';
			if (!value) error = '항목 이름을 입력해 주세요.';
			else if (boxes.some(b => key(b.value) === key(value))) error = '이미 등록된 항목입니다.';
			else if (!preset && boxes.filter(box => box.dataset.custom).length >= 50) error = '분류별로 50개까지 추가할 수 있습니다.';
			if (error) {
				name.setCustomValidity(error);
				name.reportValidity();
				return;
			}
			if (undo) {
				undo.closest('.rec-item').querySelector('button').click();
				undo.checked = true;
			} else option(preset || value,!preset,true);
			toggle(false);
			changed();
		};
	}

	async function sync(saving) {
		if (busy) return;
		if (saving) {
			for (const name of container.querySelectorAll('form:not([hidden]) input')) {
				if (name.value.trim()) {
					name.setCustomValidity('추가 버튼으로 항목을 등록하거나 닫아 주세요.');
					name.reportValidity();
					name.setCustomValidity('');
					return;
				}
			}
		}
		busy = true;
		retry.hidden = true;
		tell('');
		update();
		try {
			const result = await govizFetch('office/prompt', saving ? {
				method: 'POST',
				headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': $('meta[name=csrf]').content },
				body: JSON.stringify({original, settings:settings()})
			} : { cache: 'no-store' });
			if (result.status === 409) {
				retry.hidden = false;
				tell('다른 관리자가 먼저 수정했습니다. 최신 설정을 확인해 주세요.',true);
				return;
			}
			if (!result.ok || !result.data?.settings || !Array.isArray(result.data.groups)) throw Error();
			original = result.data.settings;
			container.replaceChildren();
			groups = result.data.groups;
			setManaging(false);
			groups.forEach(render);
			input.value = original.content;
			snapshot = JSON.stringify(settings());
			if (saving) tell('저장했습니다.');
		} catch {
			retry.hidden = saving;
			tell(saving ? '저장하지 못했습니다. 입력값과 연결 상태를 확인해 주세요.' : '설정을 불러오지 못했습니다.',true);
		} finally {
			busy = false;
			update();
		}
	}

	manage.onclick = () => {
		for (const editor of container.querySelectorAll('form:not([hidden])')) {
			const name = editor.querySelector('input');
			if (name.value.trim()) {
				name.setCustomValidity('항목을 먼저 추가하거나 닫아 주세요.');
				name.reportValidity();
				name.setCustomValidity('');
				return;
			}
			editor.querySelector('.rec-dismiss').click();
		}
		setManaging(!container.classList.contains('managing'));
		manage.focus();
	};
	input.oninput = changed;
	template.onclick = () => {
		if (input.value.trim() && !confirm('추가 문구를 기본 템플릿으로 바꿀까요? 선택한 항목은 유지됩니다.')) return;
		input.value = $('#recDefault').content.textContent.trim();
		changed();
		input.focus();
	};
	save.onclick = () => sync(true);
	retry.onclick = () => {
		if (original && !confirm('편집 중인 내용을 지우고 최신 설정을 불러올까요?')) return;
		sync(false);
	};
	return path => {
		const open = path === '#recommendation';
		if (open && page.hidden && !busy) {
			input.value = '';
			original = null;
			container.replaceChildren();
			sync(false);
		}
		page.hidden = !open;
		return open;
	};
})();
