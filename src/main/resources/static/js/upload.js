(function () {
    const form = document.getElementById('upload-form');
    if (!form) return;
    const result = document.getElementById('upload-result');
    const progressBar = form.querySelector('.progress-bar');
    const progressFill = form.querySelector('.progress-fill');

    form.addEventListener('submit', function (e) {
        e.preventDefault();
        result.style.display = 'none';
        result.className = 'alert';

        const files = form.querySelector('input[name="files"]').files;
        if (!files.length) {
            showResult('alert-error', 'Выберите хотя бы один файл');
            return;
        }

        const fd = new FormData(form);
        const xhr = new XMLHttpRequest();
        xhr.open('POST', '/student/submissions', true);

        if (VF.csrfToken && VF.csrfHeader) {
            xhr.setRequestHeader(VF.csrfHeader, VF.csrfToken);
        }
        xhr.setRequestHeader('X-Requested-With', 'XMLHttpRequest');

        xhr.upload.onprogress = function (evt) {
            if (!evt.lengthComputable) return;
            progressBar.style.display = 'block';
            const pct = (evt.loaded / evt.total) * 100;
            progressFill.style.width = pct + '%';
        };

        xhr.onload = function () {
            progressBar.style.display = 'none';
            progressFill.style.width = '0';
            try {
                const data = JSON.parse(xhr.responseText);
                if (xhr.status >= 200 && xhr.status < 300) {
                    let msg = '✅ Работа загружена (ID ' + data.id + ')';
                    if (data.totalErrors != null) {
                        msg += '. Обнаружено ошибок: ' + data.totalErrors +
                               ' (орфография: ' + data.spellingErrors + ')';
                    }
                    showResult('alert-success', msg);
                    form.reset();
                } else {
                    showResult('alert-error', data.error || data.message || 'Ошибка загрузки');
                }
            } catch (e) {
                showResult('alert-error', 'Ошибка сервера: HTTP ' + xhr.status);
            }
        };

        xhr.onerror = function () {
            progressBar.style.display = 'none';
            showResult('alert-error', 'Сетевая ошибка');
        };

        xhr.send(fd);
    });

    function showResult(cls, text) {
        result.className = 'alert ' + cls;
        result.textContent = text;
        result.style.display = 'block';
    }
})();
