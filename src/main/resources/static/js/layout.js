(() => {
	const mobile = matchMedia('(max-width: 1000px)');
	const sidebar = document.getElementById('sidebar');
	const toggle = document.getElementById('closeMenu');
	const open = document.getElementById('menu');
	const shade = document.getElementById('shade');
	const workspace = document.querySelector('.workspace');
	let compact = false;
	try { compact = localStorage.getItem('goviz.compact') === 'true'; } catch {}

	function display(drawer = false) {
		const narrow = mobile.matches;
		const rail = !narrow && compact;
		document.body.classList.toggle('compact', rail);
		document.body.classList.toggle('drawer', narrow && drawer);
		shade.hidden = !narrow || !drawer;
		sidebar.inert = narrow && !drawer;
		workspace.inert = open.parentElement.inert = narrow && drawer;
		open.setAttribute('aria-expanded', String(narrow && drawer));
		toggle.setAttribute('aria-expanded', String(!rail));
		toggle.title = rail ? '메뉴 펼치기' : '메뉴 접기';
		toggle.setAttribute('aria-label', toggle.title);
	}
	function dismiss() {
		if (shade.hidden) return;
		display();
		open.focus({ preventScroll: true });
	}
	function setCompact(value) {
		compact = value;
		try { localStorage.setItem('goviz.compact', String(value)); } catch {}
		display();
	}

	// 부모가 뒤에 정렬되어 있어도 같은 계층에 연결한다.
	const branches = [...sidebar.querySelectorAll('.branch')];
	const groups = new Map(branches.map(node => [node.dataset.uid, node.querySelector('.sub-menu')]));
	for (const node of branches) {
		const link = node.firstElementChild;
		link.title = link.querySelector('span').textContent;
		link.setAttribute('aria-label', link.title);
		if (!node.dataset.parent) continue;
		const parent = groups.get(node.dataset.parent);
		if (parent && !node.contains(parent)) parent.append(node);
		else node.remove();
	}
	for (const button of sidebar.querySelectorAll('.menu-group')) {
		button.onclick = () => {
			const group = button.nextElementSibling;
			const expand = group.hidden || document.body.classList.contains('compact');
			if (!mobile.matches && compact) setCompact(false);
			group.hidden = !expand;
			button.setAttribute('aria-expanded', String(expand));
		};
	}

	open.onclick = () => { display(true); toggle.focus(); };
	toggle.onclick = () => mobile.matches ? dismiss() : setCompact(!compact);
	shade.onclick = dismiss;
	sidebar.addEventListener('click', e => { if (e.target.closest('a')) { sidebar.querySelector('.account').open = false; dismiss(); } });
	document.addEventListener('keydown', e => { if (e.key === 'Escape') dismiss(); });
	window.addEventListener('hashchange', dismiss);
	const history = document.getElementById('loginHistory');
	const rows = document.getElementById('historyRows');
	let historyRequest;

	const historyTrigger = document.getElementById('profileHistory');
	historyTrigger.onclick = async () => {
		const controller = new AbortController();
		historyRequest = controller;
		rows.textContent = '불러오는 중…';
		history.showModal();
		try {
			const response = await govizFetch('account/logins', { cache: 'no-store', signal: controller.signal });
			if (!response.ok) throw Error();
			const items = response.data;
			if (controller.signal.aborted) return;
			const labels = { SUCCESS: '로그인', FAILURE: '로그인 실패', LOGOUT: '로그아웃' };
			rows.replaceChildren();
			for (const item of items) {
				const li = document.createElement('li');
				li.innerHTML = '<b></b><div><strong></strong><small></small></div><time></time>';
				li.dataset.event = item.event;
				li.querySelector('b').textContent = labels[item.event];
				li.querySelector('strong').textContent = item.client;
				li.querySelector('small').textContent = item.ip;
				li.querySelector('time').textContent = item.time;
				rows.append(li);
			}
			if (!items.length) rows.textContent = '아직 로그인 이력이 없습니다.';
		} catch {
			if (!controller.signal.aborted) rows.textContent = '로그인 이력을 불러오지 못했습니다.';
		}
	};
	history.onclose = () => {
		historyRequest?.abort();
		rows.replaceChildren();
		historyTrigger.focus();
	};
	history.onclick = e => { if (e.target === history) history.close(); };

	mobile.onchange = () => display();
	display();
})();

// 두 목록에서 동일한 범위 표시와 페이지 이동을 사용한다.
function paginate(target, page, total, size, change) {
	target.replaceChildren();
	const last = Math.ceil(total / size);
	if (last <= 1) return;

	const range = document.createElement('span');
	range.textContent = ((page - 1) * size + 1) + '–' + Math.min(total, page * size) + ' / ' + total.toLocaleString('ko-KR') + '건';
	target.append(range);
	function arrow(label, to, path) {
		const button = document.createElement('button');
		button.title = label;
		button.setAttribute('aria-label', label);
		button.disabled = to === page || to < 1 || to > last;
		button.innerHTML = '<svg viewBox="0 0 24 24"><path d="' + path + '"/></svg>';
		button.onclick = () => change(to);
		target.append(button);
	}
	arrow('처음', 1, 'M6 5v14m12-14-7 7 7 7');
	arrow('이전', page - 1, 'm15 5-7 7 7 7');
	const jump = document.createElement('select');
	jump.setAttribute('aria-label', '페이지 이동');
	for (let i = 1; i <= last; i++) jump.add(new Option(i + ' / ' + last, String(i)));
	jump.value = String(page);
	jump.onchange = () => change(Number(jump.value));
	target.append(jump);
	arrow('다음', page + 1, 'm9 5 7 7-7 7');
	arrow('마지막', last, 'M18 5v14M6 5l7 7-7 7');
}
