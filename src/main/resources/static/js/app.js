(function () {
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    window.VF = {
        csrfToken, csrfHeader,
        headers() {
            const h = { 'X-Requested-With': 'XMLHttpRequest' };
            if (csrfToken && csrfHeader) h[csrfHeader] = csrfToken;
            return h;
        },
        async fetchJson(url, options = {}) {
            const headers = Object.assign(
                { 'Content-Type': 'application/json' },
                this.headers(),
                options.headers || {}
            );
            const res = await fetch(url, { ...options, headers });
            const text = await res.text();
            const data = text ? JSON.parse(text) : null;
            if (!res.ok) {
                const msg = (data && (data.error || data.message)) || ('HTTP ' + res.status);
                throw new Error(msg);
            }
            return data;
        }
    };
})();
