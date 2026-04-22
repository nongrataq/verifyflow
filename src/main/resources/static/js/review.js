(function () {
    const reviewCard = document.querySelector('.review-card');
    if (!reviewCard) return;
    const submissionId = reviewCard.getAttribute('data-submission-id');

    const reviewForm = document.getElementById('review-form');
    const reviewStatus = document.getElementById('review-status');

    reviewForm.addEventListener('submit', async function (e) {
        e.preventDefault();
        const score = document.getElementById('score').value;
        const status = document.getElementById('status').value;
        const params = new URLSearchParams();
        if (score !== '') params.set('score', score);
        if (status) params.set('status', status);

        try {
            const res = await fetch('/teacher/submissions/' + submissionId + '/review?' + params.toString(), {
                method: 'POST',
                headers: VF.headers()
            });
            if (!res.ok) throw new Error('HTTP ' + res.status);
            reviewStatus.textContent = '✅ Сохранено';
            reviewStatus.style.color = 'green';
        } catch (err) {
            reviewStatus.textContent = '❌ ' + err.message;
            reviewStatus.style.color = 'red';
        }
    });

    const commentForm = document.getElementById('comment-form');
    const commentContent = document.getElementById('comment-content');
    const commentsList = document.getElementById('comments-list');

    commentForm.addEventListener('submit', async function (e) {
        e.preventDefault();
        const text = commentContent.value.trim();
        if (!text) return;
        try {
            const data = await VF.fetchJson('/teacher/submissions/' + submissionId + '/comments', {
                method: 'POST',
                body: JSON.stringify({ submissionId: Number(submissionId), content: text })
            });
            const li = document.createElement('li');
            li.innerHTML =
                '<strong>' + escapeHtml(data.authorName) + '</strong> ' +
                '<small class="muted">только что</small>' +
                '<p></p>';
            li.querySelector('p').textContent = data.content;
            commentsList.appendChild(li);
            commentContent.value = '';
        } catch (err) {
            alert('Ошибка: ' + err.message);
        }
    });

    function escapeHtml(s) {
        return s.replace(/[&<>"']/g, c => ({
            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
        }[c]));
    }
})();
