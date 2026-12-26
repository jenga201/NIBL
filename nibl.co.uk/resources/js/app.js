const toggleMobileMenu = (button) => {
    const menu = document.getElementById('mobile-menu');

    if (!menu) {
        return;
    }

    const open = menu.classList.toggle('hidden') === false;

    button.setAttribute('aria-expanded', String(open));
    document.getElementById('menu-open')?.classList.toggle('hidden', open);
    document.getElementById('menu-close')?.classList.toggle('hidden', !open);
};

const toggleDarkMode = () => {
    const dark = document.documentElement.classList.toggle('dark');

    try {
        localStorage.setItem('darkMode', dark ? 'enabled' : 'disabled');
    } catch {
        // The browser blocks storage: the choice lasts until the next page.
    }
};

document.addEventListener('click', (event) => {
    const button = event.target.closest('.mobile-menu-toggle, .toggle-dark-mode');

    if (button?.matches('.mobile-menu-toggle')) {
        toggleMobileMenu(button);
    } else if (button) {
        toggleDarkMode();
    }
});
