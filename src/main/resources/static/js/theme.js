(() => {
    const root = document.documentElement;
    const button = document.querySelector('[data-theme-toggle]');
    const icon = button?.querySelector('[data-theme-icon]');
    function applyTheme(theme) {
        root.dataset.bsTheme = theme;
        if (!button) return;
        const dark = theme === 'dark';
        button.setAttribute('aria-label', dark ? 'Uključi svijetli prikaz' : 'Uključi tamni prikaz');
        button.title = dark ? 'Svijetli prikaz' : 'Tamni prikaz';
        if (icon) icon.textContent = dark ? '☼' : '◐';
    }
    const saved = localStorage.getItem('sigurna-razmjena-theme');
    const preferred = window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
    applyTheme(saved || preferred);
    button?.addEventListener('click', () => {
        const next = root.dataset.bsTheme === 'dark' ? 'light' : 'dark';
        localStorage.setItem('sigurna-razmjena-theme', next);
        applyTheme(next);
    });
})();
