window.upTheme = {
    get: function () {
        const saved = localStorage.getItem('up-theme');
        if (saved === 'light' || saved === 'dark') {
            return saved;
        }

        return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
    },
    set: function (theme) {
        const normalized = theme === 'dark' ? 'dark' : 'light';
        document.documentElement.dataset.theme = normalized;
        localStorage.setItem('up-theme', normalized);
    }
};

document.documentElement.dataset.theme = window.upTheme.get();