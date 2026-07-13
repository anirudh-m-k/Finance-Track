/**
 * Global JavaScript - Theme toggle, sidebar toggle, user menu, auth check
 * NOTE: JWT is stored in localStorage. For production, migrate to HttpOnly cookies.
 */

// HTML escaping utility to prevent XSS (SECURITY: XSS-01 fix)
function escapeHtml(str) {
    if (str == null) return '';
    const div = document.createElement('div');
    div.textContent = String(str);
    return div.innerHTML;
}

// Theme Management
function initTheme() {
    const saved = localStorage.getItem('theme') || 'dark';
    applyTheme(saved);
}

function applyTheme(theme) {
    const html = document.documentElement;
    const lightIcon = document.getElementById('theme-icon-light');
    const darkIcon = document.getElementById('theme-icon-dark');

    if (theme === 'dark') {
        html.classList.add('dark');
        if (lightIcon) lightIcon.classList.remove('hidden');
        if (darkIcon) darkIcon.classList.add('hidden');
    } else {
        html.classList.remove('dark');
        if (lightIcon) lightIcon.classList.add('hidden');
        if (darkIcon) darkIcon.classList.remove('hidden');
    }

    localStorage.setItem('theme', theme);
}

function toggleTheme() {
    const current = localStorage.getItem('theme') || 'dark';
    applyTheme(current === 'dark' ? 'light' : 'dark');
}

// Sidebar Management
function toggleSidebar() {
    const sidebar = document.getElementById('sidebar');
    const overlay = document.getElementById('sidebar-overlay');

    if (sidebar) {
        sidebar.classList.toggle('-translate-x-full');
    }
    if (overlay) {
        overlay.classList.toggle('hidden');
    }
}

// User Menu
function toggleUserMenu() {
    const menu = document.getElementById('user-menu');
    if (menu) {
        menu.classList.toggle('hidden');
    }
}

// Close user menu when clicking outside
document.addEventListener('click', function(e) {
    const menu = document.getElementById('user-menu');
    const button = e.target.closest('[onclick="toggleUserMenu()"]');
    if (menu && !menu.contains(e.target) && !button) {
        menu.classList.add('hidden');
    }
});

// Active sidebar link
function setActiveSidebarLink() {
    const path = window.location.pathname;
    const links = document.querySelectorAll('.sidebar-link');

    links.forEach(link => {
        const href = link.getAttribute('href');
        if (path === href || (href !== '/dashboard' && path.startsWith(href))) {
            link.classList.remove('sidebar-link');
            link.classList.add('sidebar-link-active');
        } else {
            link.classList.remove('sidebar-link-active');
            link.classList.add('sidebar-link');
        }
    });
}

// Set page title
function setPageTitle(title) {
    const el = document.getElementById('page-title');
    if (el) {
        el.textContent = title;
    }
    document.title = `${title} - FinanceTrack`;
}

// User info in topbar
function initUserInfo() {
    const user = JSON.parse(localStorage.getItem('user') || '{}');
    const avatarEl = document.getElementById('user-avatar');
    const nameEl = document.getElementById('user-name');
    const emailEl = document.getElementById('user-email');

    if (user.name && avatarEl) {
        avatarEl.querySelector('span').textContent = user.name.charAt(0).toUpperCase();
    }
    if (user.name && nameEl) {
        nameEl.textContent = user.name;
    }
    if (user.email && emailEl) {
        emailEl.textContent = user.email;
    }

    // Show admin nav link for admin users
    const adminNavLink = document.getElementById('admin-nav-link');
    if (adminNavLink && user.role === 'admin') {
        adminNavLink.classList.remove('hidden');
    }
}

// Logout
async function logout() {
    try {
        await api.post('/auth/logout');
    } catch (e) {
        // Ignore logout API errors
    }
    api.removeToken();
    window.location.href = '/login';
}

// Per-card Amount Visibility (Eye Button)
// Each card has its own eye button. Clicking toggles the amount text in that card.
// State is persisted in localStorage per button data-eye-id.
// Default state: HIDDEN (amounts masked until user clicks eye)

function isEyeHidden(btn) {
    const id = btn.getAttribute('data-eye-id');
    // Default to hidden if no stored preference
    const stored = localStorage.getItem(`eye_${id}`);
    return stored === null ? true : stored === 'true';
}

function toggleCardVisibility(btn) {
    const id = btn.getAttribute('data-eye-id');
    if (!id) return;
    const hidden = isEyeHidden(btn);
    localStorage.setItem(`eye_${id}`, !hidden);
    applyCardVisibility(btn, !hidden);
}

function applyCardVisibility(btn, hidden) {
    const card = btn.closest('.card, .card-hover');
    if (!card) return;

    const eyeOpen = btn.querySelector('.eye-open');
    const eyeClosed = btn.querySelector('.eye-closed');

    // Find the amount element - look for bold text elements that look like currency
    const amountEl = card.querySelector('.font-bold.text-lg, .font-bold.text-xl, .font-bold.text-2xl, .font-bold.text-3xl');
    if (!amountEl) return;

    // Always update original value when text is real (not masked)
    const currentText = amountEl.textContent.trim();
    if (currentText !== '••••••' && currentText !== '-') {
        amountEl.dataset.original = currentText;
    }

    if (hidden) {
        amountEl.textContent = '••••••';
        if (eyeOpen) eyeOpen.classList.add('hidden');
        if (eyeClosed) eyeClosed.classList.remove('hidden');
    } else {
        amountEl.textContent = amountEl.dataset.original || '₹0.00';
        if (eyeOpen) eyeOpen.classList.remove('hidden');
        if (eyeClosed) eyeClosed.classList.add('hidden');
    }
}

function initAmountVisibility() {
    document.querySelectorAll('.eye-btn[data-eye-id]').forEach(btn => {
        applyCardVisibility(btn, isEyeHidden(btn));
    });
}

// Format currency (simple)
function formatCurrency(amount, symbol = '₹') {
    const value = parseFloat(amount);
    return `${symbol}${value.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

// Format date
function formatDate(dateStr, format = 'short') {
    const date = new Date(dateStr);
    if (format === 'short') {
        return date.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
    }
    if (format === 'long') {
        return date.toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
    }
    return date.toLocaleDateString('en-IN');
}

// Debounce function
function debounce(func, wait) {
    let timeout;
    return function executedFunction(...args) {
        clearTimeout(timeout);
        timeout = setTimeout(() => func.apply(this, args), wait);
    };
}

// Initialize on DOM ready
document.addEventListener('DOMContentLoaded', function() {
    initTheme();
    setActiveSidebarLink();
    initUserInfo();
    initAmountVisibility();
});
