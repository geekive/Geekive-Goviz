const $      = selector => document.querySelector(selector);
const modal  = $('#noticeModal');
const form   = $('#noticeForm');
const number = value => value == null ? '미제공' : Number(value).toLocaleString('ko-KR');
const esc = value =>
	String(value ?? '미제공').replace(
		/[&<>"']/g,
		c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c])
	);
const left = r => r.state !== '진행' ? '' : r.remaining ? 'D-' + r.remaining : 'D-Day';
let activeRequest,
	page = 1,
	home,
	filters = {};

async function request(path, params, signal) {
	const response = await govizFetch('notices' + path + '?' + new URLSearchParams(params), {
		signal,
		cache: 'no-store'
	});
	if (!response.ok) throw Error('조회 실패');
	return response.data;
}

// 색상과 도형은 지표 구분용이다. 추이는 아래 일자별 데이터로만 그린다.
function ribbon(index) {
	const lines = Array.from({ length: 19 }, (_, i) => {
		const y = i * 2;
		const wave = [10, -6, 20, 2][index];
		return `<path d="M0 ${72-y/3} C46 ${70-y},59 ${wave+y*2},98 ${31+y} S150 ${35-y},185 ${-12+y}"/>`;
	});
	return `<svg class="ribbon" viewBox="0 0 180 80" aria-hidden="true">${lines.join('')}</svg>`;
}

function dashboard({ metrics: m, days, soon }) {
	$('.title time').textContent = m.fetched ? '최종 수집  ' + m.fetched : '수집 내역 없음';
	$('#webLink').textContent = '진행 중 웹 공고 ' + number(m.web || 0) + '건';
	$('#metrics').innerHTML = [
		['all', '전체 공고', m.total, 'M5 3h10l4 4v14H5zM14 3v5h5M9 12h6m-6 4h4'],
		['active', '진행 중', m.active, 'M2 12h5l3-9 4 18 3-9h5'],
		['web', '진행 중 웹 공고', m.web, 'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0M3 12h18M12 3q-7 9 0 18 7-9 0-18'],
		['soon', '3일 내 마감', m.soon, 'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0M12 7v5l3 2']
	].map(([key, label, count, path], i) =>
		`<a href="#bids/${key}">
			<span><svg viewBox="0 0 24 24"><path d="${path}"/></svg>${label}</span>
			<strong>${number(count || 0)}<small>건</small></strong>${ribbon(i)}
		</a>`
	).join('');
	$('#deadlines').innerHTML = soon.map(r =>
		`<button data-no="${esc(r.no)}" title="${esc(r.title)}"><b>${left(r)}</b><span>${esc(r.title)}</span><time>${esc(r.deadline.slice(5))}</time></button>`
	).join('') || '<p>마감 임박 공고가 없습니다.</p>';
	drawChart(days);
}

function drawChart(days) {
	const peak = Math.max(...days.map(d => d.total), 1);
	const unit = 10 ** Math.max(0, Math.floor(Math.log10(peak / 4)));
	const step = Math.ceil(peak / 4 / unit) * unit;
	const today = new Date(new Date().toLocaleDateString('sv-SE', { timeZone: 'Asia/Seoul' }) + 'T00:00:00Z');
	const grid = Array.from({length: 5}, (_, i) => `<div class="gridline">${(4-i)*step}</div>`);
	const columns = Array.from({length: 7}, (_, i) => {
		const day = days.find(d => d.age === 6 - i);
		const date = new Date(today.getTime() - (6-i)*86400000).toISOString().slice(5,10).replace('-', '.');
		const bars = day ? [day.total, day.web].map(n =>
			`<i style="height:${n / (4*step) * 100}%"><span>${n || ''}</span></i>`
		).join('') : '–';
		const info = day ? '전체 ' + day.total + '건, 웹 ' + day.web + '건' : '저장 공고 없음';
		return `<div class="column" role="img" aria-label="${date} ${info}" title="${info}"><div>${bars}</div><time>${date}</time></div>`;
	});
	$('#chart').innerHTML = '<div class="grid">' + grid.join('') + '</div>' + columns.join('');
}

let visibleRows = [];
let detailRequest;

function specLinks(r) {
	return JSON.parse(r.specFiles || '[]');
}

function postedDate(r) {
	if (!r.posted) return '';
	const label = { plan: '발주계획', spec: '사전규격', bid: '입찰공고' }[r.postedStage];
	if (!label) return `<small>${esc(r.posted)}</small>`;
	return `<small class="posted-date ${esc(r.postedStage)}">${label} <time datetime="${esc(r.posted)}">${esc(r.posted)}</time></small>`;
}

function identifier(no) {
	if (!no) return '';
	return `<small class="stage-number"><button type="button" class="copy-number" title="번호 복사"
		aria-label="${esc(no)} 복사" data-copy="${esc(no)}">${esc(no)}</button></small>`;
}

let copyTimer;
document.addEventListener('click', async event => {
	const button = event.target.closest('.copy-number');
	if (!button) return;

	const no = button.dataset.copy;
	let feedback = document.getElementById('copyFeedback');
	if (!feedback) {
		feedback = document.createElement('div');
		feedback.id = 'copyFeedback';
		feedback.setAttribute('role', 'status');
		document.body.append(feedback);
	}
	try {
		await navigator.clipboard.writeText(no);
		feedback.textContent = no + ' 복사 완료';
	} catch {
		window.prompt('번호를 직접 복사해 주세요.', no);
		return;
	}
	clearTimeout(copyTimer);
	feedback.hidden = false;
	copyTimer = setTimeout(() => { feedback.hidden = true; }, 1800);
});

const starIcon = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="m12 2.6 2.94 5.95 6.57.96-4.75 4.63 1.12 6.54L12 17.6l-5.88 3.08 1.12-6.54-4.75-4.63 6.57-.96Z"/></svg>';
let favoritesPage = false;
let savedTotal = 0;
const pendingStars = new Set();
const favoriteLink = $('#favoriteLink');
const grid = $('#favoriteGrid');
const more = $('#favoriteMore');
favoriteLink.insertAdjacentHTML('afterbegin', starIcon);

function starAction(saved) {
	return saved ? '관심사업 해제' : '관심사업 등록';
}

function starButton(r) {
	const saved = Number(r.favorite) === 1;
	const action = starAction(saved);
	return `<button type="button" class="star" data-row="${esc(r.rowUid)}" aria-pressed="${saved}"
		aria-label="${esc(r.title)} ${action}" title="${action}">${starIcon}</button>`;
}

function setStar(button, row, saved) {
	row.favorite = Number(saved);
	button.setAttribute('aria-pressed', String(saved));
	button.title = starAction(saved);
	button.setAttribute('aria-label', row.title + ' ' + button.title);
}

let toastTimer;
function feedbackFavorite(message) {
	const toast = $('#favoriteToast');
	clearTimeout(toastTimer);
	toast.textContent = message;
	toast.hidden = false;
	toastTimer = setTimeout(() => { toast.hidden = true; }, 3200);
}

async function changeFavorite(button) {
	if (favoritesPage && more.disabled) return;
	const row = visibleRows.find(item => item.rowUid === button.dataset.row);
	if (!row || button.hasAttribute('aria-busy')) return;
	const save = !Number(row.favorite);
	const related = Array.from(document.querySelectorAll('.star')).filter(el => {
		const item = visibleRows.find(r => r.rowUid === el.dataset.row);
		return item && (row === item || (row.businessUid && row.businessUid === item.businessUid));
	});
	function paint(saved) {
		for (const el of related) {
			const item = visibleRows.find(r => r.rowUid === el.dataset.row);
			if (el.isConnected && item) setStar(el, item, saved);
		}
	}

	// 먼저 별만 전환한다. 저장 실패 시 원래 상태로 돌린다.
	related.forEach(el => el.setAttribute('aria-busy', 'true'));
	paint(save);
	try {
		const response = await govizFetch('notices/favorite', {
			method: 'POST',
			body: new URLSearchParams({ row: row.rowUid, save }),
			headers: { 'X-CSRF-TOKEN': $('meta[name=csrf]').content }
		});
		if (response.status !== 204) throw Error();
		if (favoritesPage && !save && grid.contains(button)) {
			const focused = button === document.activeElement;
			const index = [...grid.querySelectorAll('.star')].indexOf(button);
			for (const el of related) {
				const card = el.closest('article');
				if (!card) continue;
				card.remove();
				savedTotal--;
			}
			updateSavedCount();
			const stars = grid.querySelectorAll('.star');
			if (focused) (stars[index] || stars[stars.length - 1] || grid.querySelector('a, button') || more).focus({ preventScroll: true });
		}
		feedbackFavorite(save ? '관심사업에 등록했습니다. 마이페이지에서 선택한 알림만 발송됩니다.' : '관심사업과 메일 알림을 해제했습니다.');
	} catch {
		paint(!save);
		feedbackFavorite('저장하지 못했습니다. 잠시 후 다시 시도해 주세요.');
	} finally {
		related.forEach(el => el.removeAttribute('aria-busy'));
	}
}

function classification(r, work = false) {
	const labels = (work ? r.workType : r.category) || (work ? '기타' : '기타 IT');
	const tags = labels.split(',').map(label => {
		if (work) return '<span class="work-label">' + esc(label) + '</span>';

		return '<span class="tag" data-kind="' + esc(label) + '">' + esc(label) + '</span>';
	});
	return '<span class="classification">' + tags.join('') + '</span>';
}

function favoriteCard(r, index) {
	const primary = r.no ? 'bid' : r.specTitle ? 'spec' : 'plan';
	const stage = (type, label, available) => available
		? `<button class="step step-${type}" data-step="${type}" data-index="${index}" data-state="${esc(type === 'bid' ? r.state : label)}">${label}</button>`
		: `<span>${label}</span>`;
	const date = r.no ? r.deadline : r.opinionEnd;
	const warning = r.linkStatus === 'CONFLICT' ? '연결 불일치'
		: ['CANDIDATE', 'MODEL'].includes(r.matchType) ? '연결 추정' : '';
	return `<article class="saved-card">
		<div class="saved-top">
			${classification(r)}${classification(r, true)}
			<small>${esc(warning)}</small>${starButton(r)}
		</div>
		<button class="saved-name" data-step="${primary}" data-index="${index}">${esc(r.title)}</button>
		<p>${esc(r.agency)}</p>
		<strong>${r.amount == null ? '금액 미제공' : number(r.amount) + '원'}</strong>
		<div class="saved-steps">
			${stage('plan', '발주계획', r.planTitle)}
			${stage('spec', '사전규격', r.specTitle && r.registered)}
			${stage('bid', '입찰공고', r.no)}
		</div>
		<div class="saved-meta">${date ? esc((r.no ? '입찰 마감 ' : '의견 마감 ') + date) : esc(r.planned ? '발주 예정 ' + r.planned : '마감일 미정')}
			<b>${r.no ? esc(left(r) || r.state) : ''}</b>
		</div>
	</article>`;
}

function updateSavedCount() {
	const count = grid.querySelectorAll('article').length;
	$('#listTitle').textContent = '관심사업 ' + number(savedTotal) + '건';
	more.hidden = count >= savedTotal;
	more.textContent = count ? '더 보기 (' + count + ' / ' + savedTotal + ')' : '다음 관심사업 보기';
	if (!savedTotal) {
		const filtered = Object.entries(filters).some(([key, value]) => key !== 'stage' && value);
		grid.innerHTML = `<div class="saved-empty">${starIcon}
			<h2>${filtered ? '조건에 맞는 관심사업이 없습니다' : '아직 등록한 관심사업이 없습니다'}</h2>
			${filtered ? '<button type="button">검색 조건 초기화</button>' : '<a href="#discovery">사업발굴에서 별표로 추가하기 →</a>'}
		</div>`;
		if (filtered) grid.querySelector('button').onclick = () => form.querySelector('[type=reset]').click();
	}
}

more.onclick = () => load(1, true);

function discoveryRow(r, index) {
	const open = (step, label) =>
		`<button type="button" class="step step-${step}" data-state="${esc(step === 'bid' ? r.state : label)}" data-step="${step}" data-index="${index}">${esc(label)}</button>`;
	const note = text => text ? `<small>${esc(text)}</small>` : '';
	const missing = '<span class="text-secondary" aria-label="연결 미확인">—</span>';
	const inferred = r.matchType === 'MODEL' ? 'AI 추정' : r.matchType === 'CANDIDATE' ? '연결 추정' : '';
	const files = specLinks(r).length;
	const primary = r.no ? 'bid' : r.specNo ? 'spec' : 'plan';

	const plan = r.planTitle
		? open('plan', r.planned || '발주계획') + identifier(r.planNo) + note(inferred || (r.planSource === 2 ? '통합공개 요약' : ''))
		: r.planNo ? note('상세 미확인') + identifier(r.planNo) : missing;
	const spec = r.specTitle && r.registered
		? open('spec', files ? '첨부 ' + files + '개' : '첨부 없음') + identifier(r.specNo)
		: r.specNo ? note('상세 미확인') + identifier(r.specNo) : missing;
	const bid = r.no ? open('bid', left(r) || r.state) + identifier(r.no) + note(r.linkStatus === 'CONFLICT' ? '연결 정보 불일치' : '') : missing;
	const deadline = r.no ? r.deadline : r.opinionEnd;
	const caption = r.no ? '입찰 마감' : '의견 마감';

	return `<tr>
		<td>${classification(r)}</td><td>${classification(r, true)}</td>
		<td><div class="star-title">${starButton(r)}<div><button class="business-name" data-step="${primary}" data-index="${index}">${esc(r.title)}</button>
			${postedDate(r)}</div></div></td>
		<td>${esc(r.agency)}</td>
		<td class="${r.amount == null ? 'unknown' : ''}">${number(r.amount)}</td>
		<td><div class="stage-cell">${plan}</div></td>
		<td><div class="stage-cell">${spec}</div></td>
		<td><div class="stage-cell">${bid}</div></td>
		<td>${deadline ? `<time class="deadline ${r.no ? 'bid' : 'opinion'}" datetime="${esc(deadline.replace(' ', 'T'))}">
			${esc(deadline.slice(0, 10))}${note(caption + ' ' + deadline.slice(11))}
		</time>` : missing}</td>
	</tr>`;
}

function showStage(r, step) {
	if (step === 'bid') return detail(r.no);

	detailRequest?.abort();
	const plan = step === 'plan';
	const fields = plan ? [
		['발주계획번호', r.planNo],
		['발주기관', r.planAgency],
		['발주 예정 월', r.planned],
		['발주금액', r.planAmount == null ? null : number(r.planAmount) + '원'],
		['계약방법', r.method],
		['게시일', r.planPosted]
	] : [
		['사전규격번호', r.specNo],
		['수요기관', r.specAgency],
		['배정예산', r.specAmount == null ? null : number(r.specAmount) + '원'],
		['공개일시', r.registered],
		['의견등록 마감', r.opinionEnd]
	];

	const state = {
		WAIT_SPEC: '1차 · 사전규격 대기',
		WAIT_FILE: '1차 · 첨부 대기',
		PENDING: '1차 · 사전규격 첨부 분석 대기'
	};
	fields.push(['사업 분야', r.category.split(',').join(', ') + (Number(r.webEstimated) ? ' (웹 추정)' : '')],
		['업무 유형', r.workType.split(',').join(', ')]);
	if (state[r.specState]) fields.push(['분류 단계', state[r.specState]]);

	const files = specLinks(r).map((url, i) => '<li>' + link(url, '규격서 첨부 ' + (i + 1)) + '</li>').join('');
	const title = plan ? r.planTitle : r.specTitle;

	$('#detailHeading').textContent = plan ? '발주계획 상세' : '사전규격 상세';
	$('#detail').innerHTML = `
		<h2>${esc(title || r.title)}</h2>
		${plan && r.planSource === 2 ? '<p>계약과정통합공개서비스의 요약 정보입니다. 발주금액과 게시일은 제공되지 않았습니다.</p>' : ''}
		${r.matchType === 'MODEL' ? '<p>AI 추정 · 같은 기관의 사업명 유사도와 예산을 비교한 결과입니다. 공식 연결은 아직 확인되지 않았습니다.</p>' : ''}
		${r.matchType === 'CANDIDATE' ? '<p>발주계획과 사전규격의 연결은 사업명·기관·금액을 기준으로 추정했습니다.</p>' : ''}
		<dl>${fields.map(([k,v]) => '<dt>' + k + '</dt><dd>' + esc(v) + '</dd>').join('')}</dl>
		${plan ? '' : '<h3>규격서 첨부</h3><ul>' + (files || '<li>확인된 첨부 링크 없음</li>') +
			`</ul><p>제안요청서 포함 여부는 원문을 확인하세요.</p>`}`;
	modal.showModal();
	modal.scrollTop = 0;
}

function render({ items, total }) {
	$('#listTitle').textContent = home ? '진행 중인 IT 사업' : '검색 결과 ' + number(total) + '건';
	visibleRows = items;
	if (!home) {
		$('tbody').innerHTML = items.map(discoveryRow).join('') ||
			'<tr><td colspan="9">조건에 맞는 사업이 없습니다.</td></tr>';
	} else {
		$('tbody').innerHTML = items
			.map(
				r =>
					`<tr><td>${classification(r)}</td><td>${classification(r, true)}</td>
        <td><button data-no="${esc(r.no)}">${esc(r.title)}</button></td>
        <td>${esc(r.agency)}</td><td class="${r.amount == null ? 'unknown' : ''}">${number(r.amount)}</td><td><span class="state">${esc(r.state)}</span></td>
        <td><span class="close-date">${esc(r.deadline)}</span> <b class="${r.remaining <= 3 ? 'urgent' : ''}">${left(r)}</b></td></tr>`
			)
			.join('') || '<tr><td colspan="7">해당 공고가 없습니다.</td></tr>';
	}
	if (!home) paginate($('#pages'), page, total, 10, next => {
		load(next);
		window.scrollTo(0, 0);
	});
}

let renderedView;
async function load(p = 1, append = false) {
	activeRequest?.abort();
	const controller = new AbortController();
	activeRequest = controller;
	page = p;
	$('#error').hidden = true;
	const view = favoritesPage ? 'favorites' : home ? 'home' : 'discovery';
	const results = $('#listTitle').closest('section');
	results.setAttribute('aria-busy', 'true');
	more.disabled = true;
	if (!append && renderedView !== view) {
		renderedView = null;
		$('#pages').replaceChildren();
		more.hidden = true;
		visibleRows = [];
		grid.replaceChildren();
		$('tbody').innerHTML = favoritesPage ? '' : `<tr><td colspan="${home ? 7 : 9}">목록을 불러오는 중입니다.</td></tr>`;
		$('#listTitle').textContent = home ? '진행 중인 IT 사업' : favoritesPage ? '관심사업' : '검색 결과';
	}
	try {
		// 별을 누른 직후 다른 화면으로 이동해도 저장이 끝난 상태를 읽는다.
		await Promise.allSettled(pendingStars);
		if (controller.signal.aborted) return;
		const params = { ...filters, page, sort: $('#sort').value };
		if (favoritesPage) {
			params.favorite = true;
			params.savedOffset = append ? grid.querySelectorAll('article').length : 0;
		}
		const data = await request(home ? '/dashboard' : '', home ? {} : params, controller.signal);
		if (controller.signal.aborted) return;
		renderedView = view;
		if (favoritesPage) {
			if (!append) {
				visibleRows = [];
				grid.replaceChildren();
			}
			const start = visibleRows.length;
			visibleRows.push(...data.items);
			grid.insertAdjacentHTML('beforeend', data.items.map((r, i) => favoriteCard(r, start + i)).join(''));
			savedTotal = data.items.length ? Number(data.total) : params.savedOffset;
			updateSavedCount();
			return;
		}
		if (home) dashboard(data);
		render(data);
	} catch (e) {
		if (controller.signal.aborted) return;
		if (!append) {
			renderedView = null;
			$('tbody').replaceChildren();
			$('#pages').replaceChildren();
			grid.replaceChildren();
			more.hidden = true;
			$('#listTitle').textContent = home ? '진행 중인 IT 사업' : favoritesPage ? '관심사업' : '검색 결과';
		}
		$('#error').hidden = false;
		$('#error').textContent = '목록을 불러오지 못했습니다. 잠시 후 다시 시도하세요.';
	} finally {
		if (!controller.signal.aborted) {
			results.removeAttribute('aria-busy');
			more.disabled = false;
		}
	}
}

function updateFilterLabel() {
	const count = Array.from(form.querySelectorAll('select, input[type=month]')).filter(el => el.value).length;
	$('#filterToggle').textContent = (form.classList.contains('expanded') ? '필터 접기' : '상세 필터') + (count ? ' · ' + count : '');
}

$('#filterToggle').onclick = () => {
	const expanded = form.classList.toggle('expanded');
	$('#filterToggle').setAttribute('aria-expanded', String(expanded));
	updateFilterLabel();
};

function search(stage = 'all') {
	updateFilterLabel();
	filters = { ...Object.fromEntries(new FormData(form)), stage };
	load();
}

function route() {
	const [path, key] = location.hash.split('/');
	favoritesPage = path === '#favorites';
	const discovery = ['#discovery', '#bids', '#plans'].includes(path);
	const unified = favoritesPage || discovery;
	const recommendation = $('#recommendationLink');
	const editing = !!recommendation && path === recommendation.hash;
	if (recommendation) {
		recommendation.hidden = !discovery;
		$('#returnDiscovery').hidden = !editing;
	}
	grid.hidden = !favoritesPage;
	$('#resultTable').closest('.table-responsive').hidden = favoritesPage;
	if (favoritesPage) favoriteLink.setAttribute('aria-current', 'page');
	else favoriteLink.removeAttribute('aria-current');
	home = !unified;
	favoriteLink.hidden = !unified && path !== '' && path !== '#home';
	const menu = Array.from(document.querySelectorAll('#navigation a, .account-actions a'));
	const current = favoritesPage ? null : menu.find(a => a.hash === (unified || editing ? '#discovery' : path || '#home'));
	const title = editing ? 'AI 사업 추천 설정' : favoritesPage ? '내 관심사업' : current?.textContent.trim() || '대시보드';
	document.title = 'goviz | ' + title;
	$('h1').textContent = title;
	menu.forEach(a => {
		a.classList.toggle('active', a === current);
		if (a === current) a.setAttribute('aria-current', 'page');
		else a.removeAttribute('aria-current');
	});
	for (let group = current?.closest('.sub-menu'); group; group = group.parentElement.closest('.sub-menu')) {
		group.hidden = false;
		group.previousElementSibling.setAttribute('aria-expanded', 'true');
	}
	const preferences = showPreferences(path);
	const filtersOpen = path === '#filters' && !!current;
	const promptOpen = window.showRecommendation?.(editing ? path : '');
	const officeOpen = window.showOffice?.(current ? path : '') || promptOpen || false;
	$('#refresh').hidden = filtersOpen || preferences || officeOpen;
	activeRequest?.abort();
	modal.close();
	$('#error').hidden = true;
	detailRequest?.abort();
	if ($('#filtersPage')) $('#filtersPage').hidden = !filtersOpen;
	$('#noticePage').hidden = filtersOpen || preferences || officeOpen;
	if ($('#noticePage').hidden) {
		$('.title time').hidden = true;
		window.scrollTo(0, 0);
		if (filtersOpen) discoveryPage(path);
		return;
	}
	$('#dashboard').hidden = $('#more').hidden = !home;
	$('#search').hidden = $('#listTools').hidden = home;
	$('.title time').hidden = !home;
	$('#search details').open = false;
	form.reset();
	$('#sort').value = favoritesPage || (path === '#bids' && key) ? 'due' : 'new';
	$('#resultTable').classList.toggle('unified', unified);
	const headings = home
		? ['사업 분야', '업무 유형', '공고명', '공고기관', '배정예산 (원)', '상태', '입찰마감']
		: ['사업 분야', '업무 유형', '사업명 / 게시일', '기관', '금액 (원)', '발주계획', '사전규격', '입찰공고', '마감일'];
	$('#resultTable thead tr').innerHTML = headings.map(text => '<th>' + text + '</th>').join('');
	if (key === 'web') form.elements.category.value = '웹·홈페이지';
	if (['fit', 'web', 'active', 'soon'].includes(key)) form.elements.status.value = '진행';
	if (key === 'soon') form.elements.due.value = '3';
	search(path === '#bids' && key ? 'bid' : 'all');
	window.scrollTo(0, 0);
}

function link(value, label) {
	try {
		const u = new URL(value);
		if (u.protocol === 'https:' && (u.hostname === 'g2b.go.kr' || u.hostname.endsWith('.g2b.go.kr')))
			return `<a target="_blank" rel="noopener noreferrer" href="${esc(u.href)}">${esc(label)}</a>`;
	} catch {}
	return esc(label);
}

async function detail(no) {
	detailRequest?.abort();
	const controller = new AbortController();
	detailRequest = controller;
	$('#detailHeading').textContent = '입찰공고 상세';
	const el = $('#detail');
	el.textContent = '공고를 불러오는 중입니다.';
	modal.showModal();
	modal.scrollTop = 0;
	try {
		const history = await request('/detail', { no }, controller.signal);
		if (controller.signal.aborted) return;
		const r       = history[0];
		const fields = [
			['공고번호', r.no + '-' + r.ord + ' · ' + r.kind],
			['공고기관', r.agency],
			['수요기관', r.client],
			['배정예산', r.amount == null ? null : number(r.amount) + '원'],
			['추정가격', r.estimate == null ? null : number(r.estimate) + '원'],
			['공고일시', r.posted],
			['입찰개시', r.startAt],
			['입찰마감', r.deadline],
			['개찰일시', r.openAt],
			['계약방법', r.contractMethod],
			['낙찰방법', r.awardMethod],
		];
		const files = JSON.parse(r.files || '[]');
		el.innerHTML = `<h2>${esc(r.title)}</h2><dl>${fields.map(([k, v]) => '<dt>' + k + '</dt><dd>' + esc(v) + '</dd>').join('')}</dl>
        <p>참가 지역·업종·실적 요건은 원문에서 확인하세요. ${link(r.url, '나라장터 공고 원문')}</p>
        <h3>첨부파일</h3><ul>${files.map(f => '<li>' + link(f.url, f.name || '첨부파일') + '</li>').join('') || '<li>제공된 파일 없음</li>'}</ul>
        <h3>수집한 차수 이력</h3><ul>${history.map(v => '<li>' + link(v.url, v.ord + '차 · ' + v.kind + ' · ' + v.posted) + '</li>').join('')}</ul>`;
	} catch {
		if (controller.signal.aborted) return;
		el.textContent = '공고 상세정보를 불러오지 못했습니다.';
	}
}
form.onchange = e => {
	if (e.target.name === 'month') return search();
	if (e.target.tagName !== 'SELECT') return;
	if (e.target.name === 'due' && e.target.value) form.elements.status.value = '진행';
	if (e.target.name === 'status' && e.target.value !== '진행') form.elements.due.value = '';
	search();
};
form.onsubmit = e => {
	e.preventDefault();
	search();
};
$('#noticeForm button[type=reset]').onclick = e => {
	e.preventDefault();
	form.reset();
	$('#sort').value = 'new';
	search();
};
$('#sort').onchange = () => load();
document.addEventListener('click', e => {
	const b = e.target.closest('button');
	if (b?.dataset.row) {
		const task = changeFavorite(b);
		pendingStars.add(task);
		task.finally(() => pendingStars.delete(task));
		return;
	}
	if (b?.dataset.step) showStage(visibleRows[b.dataset.index], b.dataset.step);
	if (b?.dataset.no) detail(b.dataset.no);
});
$('#refresh').onclick = () => load(page);
$('#closeDetail').onclick = () => modal.close();
modal.onclose = () => { if (!modal.open) detailRequest?.abort(); };
modal.onclick = event => {
	if (event.target === modal) modal.close();
};
window.addEventListener('hashchange', route);
window.addEventListener('DOMContentLoaded', route);
