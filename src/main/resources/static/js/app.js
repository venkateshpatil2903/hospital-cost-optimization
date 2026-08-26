/**
 * app.js — Hospital Optimizer client-side utilities
 * Loaded globally via layout fragment
 */

'use strict';

// ── Toast notification helper ─────────────────────────────────
const Toast = {
    _container: null,

    _getContainer() {
        if (!this._container) {
            this._container = document.createElement('div');
            this._container.className = 'toast-container position-fixed bottom-0 end-0 p-3';
            this._container.style.zIndex = '9999';
            document.body.appendChild(this._container);
        }
        return this._container;
    },

    show(message, type = 'success', duration = 3500) {
        const id   = 'toast-' + Date.now();
        const icon = type === 'success' ? 'bi-check-circle-fill'
                   : type === 'danger'  ? 'bi-exclamation-circle-fill'
                   : 'bi-info-circle-fill';
        const html = `
            <div id="${id}" class="toast align-items-center text-bg-${type} border-0 show"
                 role="alert" aria-live="assertive">
                <div class="d-flex">
                    <div class="toast-body">
                        <i class="bi ${icon} me-2"></i>${message}
                    </div>
                    <button type="button" class="btn-close btn-close-white me-2 m-auto"
                            data-bs-dismiss="toast"></button>
                </div>
            </div>`;
        const el = document.createElement('div');
        el.innerHTML = html;
        this._getContainer().appendChild(el.firstElementChild);
        setTimeout(() => document.getElementById(id)?.remove(), duration);
    },

    success: (msg) => Toast.show(msg, 'success'),
    error:   (msg) => Toast.show(msg, 'danger'),
    info:    (msg) => Toast.show(msg, 'info'),
};


// ── Confirm dialog wrapper ────────────────────────────────────
function confirmAction(message, onConfirm) {
    if (window.confirm(message)) onConfirm();
}


// ── Format currency (INR) ─────────────────────────────────────
function formatINR(amount) {
    return '₹' + Number(amount).toLocaleString('en-IN', {
        minimumFractionDigits: 0,
        maximumFractionDigits: 0,
    });
}


// ── Format score with color ───────────────────────────────────
function scoreClass(score) {
    if (score >= 80) return 'text-success';
    if (score >= 60) return 'text-warning';
    return 'text-danger';
}


// ── API helper (fetch wrapper with CSRF support) ──────────────
const API = {
    _csrfToken: null,
    _csrfHeader: null,

    init() {
        const metaCsrfToken  = document.querySelector('meta[name="_csrf"]');
        const metaCsrfHeader = document.querySelector('meta[name="_csrf_header"]');
        if (metaCsrfToken)  this._csrfToken  = metaCsrfToken.content;
        if (metaCsrfHeader) this._csrfHeader = metaCsrfHeader.content;
    },

    async get(url) {
        const resp = await fetch(url, {
            headers: { 'Accept': 'application/json' }
        });
        if (!resp.ok) throw new Error(`GET ${url} failed: ${resp.status}`);
        return resp.json();
    },

    async post(url, body) {
        const headers = {
            'Content-Type': 'application/json',
            'Accept': 'application/json',
        };
        if (this._csrfHeader && this._csrfToken) {
            headers[this._csrfHeader] = this._csrfToken;
        }
        const resp = await fetch(url, {
            method: 'POST',
            headers,
            body: JSON.stringify(body),
        });
        if (!resp.ok) throw new Error(`POST ${url} failed: ${resp.status}`);
        return resp.json();
    },
};


// ── Sortable table ────────────────────────────────────────────
function makeSortable(tableId) {
    const table = document.getElementById(tableId);
    if (!table) return;

    const headers = table.querySelectorAll('thead th[data-sort]');
    let currentCol = null;
    let ascending  = true;

    headers.forEach(th => {
        th.style.cursor = 'pointer';
        th.addEventListener('click', () => {
            const col = th.dataset.sort;
            ascending = (currentCol === col) ? !ascending : true;
            currentCol = col;

            const tbody  = table.querySelector('tbody');
            const rows   = Array.from(tbody.querySelectorAll('tr'));
            const colIdx = Array.from(th.parentElement.children).indexOf(th);

            rows.sort((a, b) => {
                const aText = a.children[colIdx]?.textContent.trim() || '';
                const bText = b.children[colIdx]?.textContent.trim() || '';
                const aNum  = parseFloat(aText.replace(/[^0-9.-]/g, ''));
                const bNum  = parseFloat(bText.replace(/[^0-9.-]/g, ''));

                if (!isNaN(aNum) && !isNaN(bNum)) {
                    return ascending ? aNum - bNum : bNum - aNum;
                }
                return ascending
                    ? aText.localeCompare(bText)
                    : bText.localeCompare(aText);
            });

            rows.forEach(row => tbody.appendChild(row));

            // Update sort icons
            headers.forEach(h => {
                h.querySelector('.sort-icon')?.remove();
            });
            const icon = document.createElement('i');
            icon.className = `bi sort-icon ms-1 ${ascending ? 'bi-sort-up' : 'bi-sort-down'}`;
            th.appendChild(icon);
        });
    });
}


// ── Animate score bars on page load ──────────────────────────
function animateProgressBars() {
    const bars = document.querySelectorAll('.progress-bar[data-width]');
    bars.forEach(bar => {
        const targetWidth = bar.dataset.width + '%';
        bar.style.width = '0%';
        setTimeout(() => {
            bar.style.transition = 'width 0.6s ease';
            bar.style.width = targetWidth;
        }, 150);
    });
}


// ── Sticky active link highlight via IntersectionObserver ─────
function highlightActiveSection() {
    const sections = document.querySelectorAll('section[id]');
    if (!sections.length) return;

    const observer = new IntersectionObserver((entries) => {
        entries.forEach(entry => {
            if (entry.isIntersecting) {
                const id = entry.target.id;
                document.querySelectorAll('.sidebar .nav-link').forEach(link => {
                    link.classList.toggle('active', link.getAttribute('href') === '#' + id);
                });
            }
        });
    }, { rootMargin: '-40% 0px -55%' });

    sections.forEach(s => observer.observe(s));
}


// ── Init on DOM ready ─────────────────────────────────────────
document.addEventListener('DOMContentLoaded', () => {
    API.init();
    animateProgressBars();
    makeSortable('historyTable');
    highlightActiveSection();

    // Auto-dismiss alerts after 5 seconds
    document.querySelectorAll('.alert-dismissible').forEach(alert => {
        setTimeout(() => {
            alert.classList.remove('show');
            setTimeout(() => alert.remove(), 300);
        }, 5000);
    });
});
