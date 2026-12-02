// Injeta o selo QB (mesmo desenho de frontend/src/Logo.tsx) em todo <span class="logo">.
document.querySelectorAll('.logo').forEach(function (el, i) {
  el.outerHTML =
    '<svg viewBox="0 0 48 48" xmlns="http://www.w3.org/2000/svg">' +
    '<defs><linearGradient id="s' + i + '" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2a4067"/><stop offset="1" stop-color="#16243c"/></linearGradient>' +
    '<linearGradient id="f' + i + '" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#b98a3f"/><stop offset="1" stop-color="#d9bd88"/></linearGradient></defs>' +
    '<rect width="48" height="48" rx="13" fill="url(#s' + i + ')"/>' +
    '<rect x="4.5" y="4.5" width="39" height="39" rx="10" fill="none" stroke="#fafaf9" stroke-opacity="0.18"/>' +
    '<text x="24" y="30.5" text-anchor="middle" font-family="Inter, Segoe UI, sans-serif" font-size="16" font-weight="800" letter-spacing="-0.7" fill="#fafaf9">QB</text>' +
    '<rect x="15" y="34" width="18" height="2.4" rx="1.2" fill="url(#f' + i + ')"/></svg>';
});
document.querySelectorAll('.arrow').forEach(function (el) {
  el.outerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14M13 6l6 6-6 6"/></svg>';
});
