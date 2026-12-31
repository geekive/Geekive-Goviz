const loading = (() => {
	const wheel = document.createElement('div');
	wheel.id = 'loadingWheel';
	wheel.setAttribute('role', 'status');
	wheel.setAttribute('aria-label', '처리 중');
	wheel.hidden = true;
	document.body.append(wheel);
	const pending = new Set();
	let timer;
	function hide() {
		clearTimeout(timer);
		if (wheel.hidePopover && wheel.matches(':popover-open')) wheel.hidePopover();
		wheel.hidden = true;
	}
	function begin() {
		const id = Symbol();
		pending.add(id);
		if (pending.size === 1) timer = setTimeout(() => {
			wheel.hidden = false;
			if (wheel.showPopover) {
				wheel.popover = 'manual';
				wheel.showPopover();
			}
		}, 180);
		return () => {
			pending.delete(id);
			if (!pending.size) hide();
		};
	}
	// 일반 POST는 새 문서가 열릴 때까지, 비동기 요청은 본문을 읽을 때까지 표시한다.
	document.addEventListener('submit', e => {
		if (!e.defaultPrevented && e.target.method === 'post') begin();
	});
	window.addEventListener('pageshow', e => {
		if (e.persisted) { pending.clear(); hide(); }
	});
	return begin;
})();

async function govizFetch(url, options) {
	const finish = loading();
	try {
		const response = await fetch(url, options);
		if (response.redirected) {
			location.assign('login');
			throw Error('로그인이 필요합니다.');
		}
		const json = response.headers.get('content-type')?.includes('application/json');
		const data = json ? await response.json() : null;
		return { ok: response.ok, status: response.status, data };
	} finally {
		finish();
	}
}
