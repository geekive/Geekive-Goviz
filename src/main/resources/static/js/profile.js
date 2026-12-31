(() => {
	const profile = document.getElementById('profileEditor');
	const password = document.getElementById('passwordEditor');
	const status = document.querySelector('.password-status');
	const preview = document.getElementById('photoPreview');
	const fallback = preview.src;
	const photo = document.getElementById('photoFile');
	const name = profile.elements.namedItem('name');
	const avatars = document.querySelectorAll('img.avatar');
	let remove = false;
	let objectUrl;
	function clearPreview(resetFile = true) {
		if (objectUrl) URL.revokeObjectURL(objectUrl);
		objectUrl = null;
		if (resetFile) photo.value = '';
		remove = false;
		preview.src = avatars[0].src;
	}
	document.getElementById('pickPhoto').onclick = () => photo.click();
	document.getElementById('removePhoto').onclick = () => {
		clearPreview();
		preview.src = fallback;
		remove = true;
		profile.querySelector('[role=alert]').textContent = '';
	};
	photo.onchange = () => {
		const file = photo.files[0];
		const error = profile.querySelector('[role=alert]');
		clearPreview(false);
		error.textContent = '';
		if (!file) return;
		if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) {
			photo.value = '';
			error.textContent = '5MB 이하의 JPG 또는 PNG 사진을 선택해 주세요.';
			return;
		}
		objectUrl = URL.createObjectURL(file);
		preview.src = objectUrl;
	};

	for (const form of [profile, password]) {
		const editingPhoto = form === profile;
		const trigger = document.querySelector('[aria-controls="' + form.id + '"]');
		const error = form.querySelector('[role=alert]');
		const submit = form.querySelector('.primary');
		function close() {
			form.hidden = true;
			trigger.setAttribute('aria-expanded', 'false');
			error.textContent = '';
			form.reset();
			if (editingPhoto) clearPreview();
		}
		trigger.onclick = () => {
			if (!form.hidden) return close();
			status.textContent = '';
			form.hidden = false;
			trigger.setAttribute('aria-expanded', 'true');
			if (editingPhoto) {
				clearPreview();
				name.value = document.querySelector('[data-profile-name]').textContent;
			}
			(editingPhoto ? name : form.elements.current).focus();
		};
		form.querySelector('[data-cancel]').onclick = () => { close(); trigger.focus(); };
		window.addEventListener('hashchange', () => { close(); status.textContent = ''; });
		form.onsubmit = async e => {
			e.preventDefault();
			if (submit.disabled) return;
			error.textContent = '';
			const data = new FormData(form);
			if (editingPhoto) {
				if (!photo.files.length) data.delete('photo');
				data.set('remove', remove);
			} else if (data.get('password') !== data.get('confirm')) {
				error.textContent = '새 비밀번호가 일치하지 않습니다.';
				return;
			}
			const controls = [trigger, ...form.querySelectorAll('button, input')];
			controls.forEach(el => el.disabled = true);
			try {
				const response = await govizFetch(form.action, {
					method: 'POST',
					body: editingPhoto ? data : new URLSearchParams(data),
					headers: { 'X-CSRF-TOKEN': document.querySelector('meta[name=csrf]').content }
				});
				if (!response.ok) {
					error.textContent = response.status === 413 ? '사진은 5MB까지 등록할 수 있습니다.'
						: response.status === 400 && response.data?.message || '처리하지 못했습니다. 잠시 후 다시 시도해 주세요.';
					return;
				}
				if (editingPhoto) {
					for (const node of document.querySelectorAll('[data-profile-name]')) node.textContent = response.data.name;
					const url = 'account/photo?v=' + Date.now();
					for (const avatar of avatars) avatar.src = url;
				} else status.textContent = '비밀번호를 변경했습니다.';
				close();
			} catch {
				error.textContent = '요청을 처리하지 못했습니다. 연결 상태를 확인해 주세요.';
			} finally {
				controls.forEach(el => el.disabled = false);
				if (form.hidden && location.hash === '#mypage') trigger.focus();
			}
		};
	}
})();
