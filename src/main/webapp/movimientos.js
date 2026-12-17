// Se conserva el comportamiento original si React no está disponible.
if (document.querySelector('.layout')?.dataset.react !== 'activo') {
  const producto = document.getElementById('producto');
  const tipo = document.getElementById('tipo');
  const motivo = document.getElementById('motivo');
  const campoMotivo = document.getElementById('campo-motivo');
  const ayudaEntrada = document.getElementById('ayuda-entrada');
  const stockDisponible = document.getElementById('stock-disponible');

  function mostrarExistencias() {
    const opcion = producto.options[producto.selectedIndex];
    stockDisponible.textContent = producto.value
      ? `Existencias disponibles: ${opcion.dataset.stock} unidades.`
      : 'Selecciona un producto para consultar sus existencias.';
  }

  function mostrarMotivo() {
    const esSalida = tipo.value === 'SALIDA';
    campoMotivo.hidden = !esSalida;
    motivo.required = esSalida;
    motivo.disabled = !esSalida;
    ayudaEntrada.hidden = esSalida;
    if (!esSalida) {
      motivo.value = '';
    }
  }

  // Las existencias se muestran como referencia; el servidor vuelve a validarlas al registrar.
  producto.addEventListener('change', mostrarExistencias);
  tipo.addEventListener('change', mostrarMotivo);
  mostrarExistencias();
  mostrarMotivo();
}
