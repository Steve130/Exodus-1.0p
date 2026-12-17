// Se conserva el comportamiento original si React no está disponible.
if (document.querySelector('.layout')?.dataset.react !== 'activo') {
  const clave = document.getElementById('clave');
  const mostrar = document.getElementById('mostrar-clave');

  if (clave && mostrar) {
    mostrar.hidden = false;
    mostrar.addEventListener('click', () => {
      const visible = clave.type === 'password';
      clave.type = visible ? 'text' : 'password';
      mostrar.textContent = visible ? 'Ocultar' : 'Mostrar';
      mostrar.setAttribute('aria-pressed', String(visible));
    });
  }
}
