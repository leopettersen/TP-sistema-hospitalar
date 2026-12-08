const navBtn = document.getElementById('nav-btn');
const sidebar = document.getElementById('sidebar');

navBtn.addEventListener('click', () => {
    sidebar.classList.toggle('open');
});

// Destaca no menu a página em que o usuário está.
document.querySelectorAll('#sidebar a').forEach((link) => {
    if (link.pathname === window.location.pathname) {
        link.classList.add('ativo');
    }
});
