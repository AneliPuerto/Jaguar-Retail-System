const searchInput = document.querySelector('#product-search');
const suggestions = document.querySelector('#suggestions');
const cartLines = document.querySelector('#cart-lines');
const paymentDialog = document.querySelector('#payment-dialog');
const paymentMethod = document.querySelector('#payment-method');
const interuadyFields = document.querySelector('#interuady-fields');
let suggestionTimer;

const money = value => new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' }).format(value);
const escapeHtml = value => String(value).replace(/[&<>"']/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);

async function request(url, options = {}) {
  const response = await fetch(url, { credentials: 'same-origin', ...options, headers: { 'Content-Type': 'application/json', ...(options.headers || {}) } });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(body.mensaje || body.message || `Error ${response.status}`);
  return body;
}

function showError(error) {
  suggestions.textContent = error.message;
}

async function searchProducts(term, submitExactCode = false) {
  if (!term.trim()) { suggestions.replaceChildren(); return; }
  const found = await request(`/api/pos/productos?q=${encodeURIComponent(term.trim())}`);
  if (submitExactCode) {
    const exact = found.find(item => item.codigoBarras === term.trim());
    if (exact) {
      await addProduct(exact.id, 1);
      searchInput.value = '';
      suggestions.replaceChildren();
      searchInput.focus();
      return;
    }
    if (found.length === 0) {
      suggestions.textContent = 'No se encontró un producto con ese código o nombre.';
      return;
    }
  }
  suggestions.innerHTML = found.length ? found.map(item => `
    <div class="suggestion" role="option">
      <div><strong>${escapeHtml(item.nombre)}</strong><p>Código: ${escapeHtml(item.codigoBarras)} · Existencia: ${item.existenciaDisponible}</p></div>
      <div><strong>${money(item.precioUnitarioConIva)}</strong><button type="button" data-product-id="${item.id}" ${item.existenciaDisponible < 1 ? 'disabled' : ''}>Agregar</button></div>
    </div>`).join('') : '<p class="empty">No hay coincidencias en esta bodega.</p>';
}

async function addProduct(productId, quantity) {
  await request('/api/pos/carrito/productos', { method: 'POST', body: JSON.stringify({ productoId: Number(productId), cantidad: Number(quantity) }) });
  await refreshCart();
}

async function refreshCart() {
  const cart = await request('/api/pos/carrito');
  const totalQuantity = cart.detalles.reduce((sum, line) => sum + line.cantidad, 0);
  document.querySelector('#item-count').textContent = `${totalQuantity} ${totalQuantity === 1 ? 'artículo' : 'artículos'}`;
  document.querySelector('#subtotal').textContent = money(cart.totales.subtotal);
  document.querySelector('#iva').textContent = money(cart.totales.iva);
  document.querySelector('#total').textContent = money(cart.totales.total);
  document.querySelector('#checkout').disabled = cart.detalles.length === 0;
  cartLines.innerHTML = cart.detalles.length ? cart.detalles.map(line => `
    <tr>
      <td><strong>${escapeHtml(line.nombreProducto)}</strong><br><small>${escapeHtml(line.codigoBarras)}</small></td>
      <td>${money(line.precioUnitarioConIva)}</td>
      <td><input class="qty" type="number" min="1" value="${line.cantidad}" data-quantity-id="${line.productoId}" aria-label="Cantidad de ${escapeHtml(line.nombreProducto)}"></td>
      <td>${money(line.precioUnitarioConIva * line.cantidad)}</td>
      <td><button class="remove" type="button" data-remove-id="${line.productoId}">Quitar</button></td>
    </tr>`).join('') : '<tr><td colspan="5" class="empty">Escanea o busca un producto para empezar.</td></tr>';
}

searchInput.addEventListener('input', () => {
  clearTimeout(suggestionTimer);
  suggestionTimer = setTimeout(() => searchProducts(searchInput.value).catch(showError), 220);
});
searchInput.addEventListener('keydown', event => {
  if (event.key === 'Enter') {
    event.preventDefault();
    searchProducts(searchInput.value, true).catch(showError);
  }
});
suggestions.addEventListener('click', event => {
  const button = event.target.closest('[data-product-id]');
  if (!button) return;
  addProduct(button.dataset.productId, 1).then(() => { searchInput.value = ''; suggestions.replaceChildren(); searchInput.focus(); }).catch(showError);
});
cartLines.addEventListener('change', async event => {
  const field = event.target.closest('[data-quantity-id]');
  if (!field) return;
  try {
    await request(`/api/pos/carrito/productos/${field.dataset.quantityId}`, { method: 'PATCH', body: JSON.stringify({ cantidad: Number(field.value) }) });
    await refreshCart();
  } catch (error) { showError(error); await refreshCart(); }
});
cartLines.addEventListener('click', async event => {
  const button = event.target.closest('[data-remove-id]');
  if (!button) return;
  try {
    await request(`/api/pos/carrito/productos/${button.dataset.removeId}`, { method: 'DELETE' });
    await refreshCart();
    searchInput.focus();
  } catch (error) { showError(error); }
});

const interuadyInputs = interuadyFields.querySelectorAll('input');

/** Con Interuady los 3 campos son obligatorios; con otro método se ocultan, se vacían y dejan de exigirse. */
function syncInteruady() {
  const esInteruady = paymentMethod.value === 'INTERUADY';
  interuadyFields.hidden = !esInteruady;
  interuadyInputs.forEach(input => {
    input.required = esInteruady;
    if (!esInteruady) input.value = '';
  });
}
paymentMethod.addEventListener('change', syncInteruady);
document.querySelector('#checkout').addEventListener('click', () => {
  document.querySelector('#payment-error').textContent = '';
  syncInteruady();
  paymentDialog.showModal();
});
document.querySelector('#cancel-payment').addEventListener('click', () => paymentDialog.close());
document.querySelector('#payment-form').addEventListener('submit', async event => {
  event.preventDefault();
  const error = document.querySelector('#payment-error');
  error.textContent = '';
  const payload = { metodoPago: paymentMethod.value };
  if (paymentMethod.value === 'INTERUADY') {
    payload.dependencia = document.querySelector('#dependencia').value;
    payload.cpResponsable = document.querySelector('#cp-responsable').value;
    payload.solicitanteAutoriza = document.querySelector('#solicitante').value;
  }
  try {
    const sale = await request('/api/pos/cobrar', { method: 'POST', body: JSON.stringify(payload) });
    paymentDialog.close();
    // El ticket se arma en el servidor con los datos guardados de la venta.
    window.location.href = `/ticket/${encodeURIComponent(sale.id)}`;
  } catch (err) { error.textContent = err.message; }
});

refreshCart().catch(showError);
searchInput.focus();
