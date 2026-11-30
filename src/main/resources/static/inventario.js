// Inventario (Tarea 2): alta de producto, consulta por almacén y traspasos.
// La interfaz solo oculta lo que el rol no puede usar; el servidor valida cada operación y decide qué datos envía.
const estado = { perfil: null, almacenes: [], opcionesTraspaso: [] };
const $ = selector => document.querySelector(selector);

const money = value => new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' }).format(value);
const number = value => new Intl.NumberFormat('es-MX').format(value);
const escapeHtml = value => String(value ?? '').replace(/[&<>"']/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);

async function request(url, options = {}) {
  const response = await fetch(url, { credentials: 'same-origin', ...options, headers: { 'Content-Type': 'application/json', ...(options.headers || {}) } });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    const error = new Error(body.mensaje || body.message || `Error ${response.status}`);
    error.status = response.status;
    throw error;
  }
  return body;
}

// ---------------------------------------------------------------- pestañas
const tabs = ['consulta', 'alta', 'traspaso'];
function showTab(name) {
  for (const tab of tabs) {
    const selected = tab === name;
    $(`#tab-${tab}`).setAttribute('aria-selected', String(selected));
    $(`#panel-${tab}`).hidden = !selected;
  }
}
for (const tab of tabs) $(`#tab-${tab}`).addEventListener('click', () => showTab(tab));

// ---------------------------------------------------------------- consulta
async function loadConsulta() {
  const q = $('#consulta-q').value.trim();
  $('#consulta-mensaje').textContent = '';
  try {
    const consulta = await request(`/api/inventario${q ? `?q=${encodeURIComponent(q)}` : ''}`);
    renderConsulta(consulta, q);
  } catch (error) {
    $('#consulta-mensaje').textContent = error.message;
  }
}

function renderConsulta(consulta, q) {
  const table = $('#inventario-tabla');
  const almacenes = consulta.almacenes;
  // La columna de total global solo existe si el servidor la envió (Administrador Central y CDU).
  const conTotal = consulta.incluyeTotalGlobal === true && consulta.totalGlobal !== undefined;
  const columnas = 4 + almacenes.length + (conTotal ? 1 : 0);

  table.querySelector('thead').innerHTML = `<tr>
      <th>Código</th><th>Código de barras</th><th>Producto</th><th class="num">Precio</th>
      ${almacenes.map(a => `<th class="num">${escapeHtml(a.nombre)}</th>`).join('')}
      ${conTotal ? '<th class="num total">Total global</th>' : ''}
    </tr>`;

  table.querySelector('tbody').innerHTML = consulta.productos.length ? consulta.productos.map(p => {
    const porAlmacen = new Map(p.existencias.map(e => [e.almacenId, e.existencia]));
    const detalle = [p.tipo, p.color, p.talla].filter(Boolean).map(escapeHtml).join(' · ');
    return `<tr>
      <td class="code">${escapeHtml(p.codigo)}</td>
      <td class="code">${escapeHtml(p.codigoBarras)}</td>
      <td><strong>${escapeHtml(p.nombre)}</strong><br><small>${detalle}</small></td>
      <td class="num">${money(p.precioVenta)}</td>
      ${almacenes.map(a => { const n = porAlmacen.get(a.id) ?? 0; return `<td class="num${n === 0 ? ' zero' : ''}">${number(n)}</td>`; }).join('')}
      ${conTotal ? `<td class="num total">${number(p.totalGlobal ?? 0)}</td>` : ''}
    </tr>`;
  }).join('') : `<tr><td colspan="${columnas}" class="empty">${q ? 'No hay productos que coincidan con la búsqueda.' : 'No hay productos registrados en este almacén.'}</td></tr>`;

  const totales = new Map((consulta.totalesPorAlmacen || []).map(t => [t.almacenId, t.existencia]));
  table.querySelector('tfoot').innerHTML = consulta.productos.length ? `<tr>
      <td colspan="4">Total de unidades</td>
      ${almacenes.map(a => `<td class="num">${number(totales.get(a.id) ?? 0)}</td>`).join('')}
      ${conTotal ? `<td class="num total">${number(consulta.totalGlobal)}</td>` : ''}
    </tr>` : '';

  const n = consulta.productos.length;
  $('#consulta-resumen').textContent = `${n} ${n === 1 ? 'producto' : 'productos'} · ${conTotal ? 'todos los almacenes' : `almacén ${almacenes.map(a => a.nombre).join(', ')}`}`;
}

$('#consulta-form').addEventListener('submit', event => { event.preventDefault(); loadConsulta(); });
$('#consulta-limpiar').addEventListener('click', () => { $('#consulta-q').value = ''; loadConsulta(); });

// ---------------------------------------------------------------- utilidades de formularios
function marcar(field, invalid) {
  if (invalid) field.setAttribute('aria-invalid', 'true'); else field.removeAttribute('aria-invalid');
}
function limpiarMarcas(form) {
  form.querySelectorAll('[aria-invalid]').forEach(field => field.removeAttribute('aria-invalid'));
}
function fallo(field, mensaje) {
  marcar(field, true);
  field.focus();
  return mensaje;
}
const decimales = value => (String(value).split('.')[1] || '').length;

// ---------------------------------------------------------------- alta de producto
function validarAlta(form) {
  limpiarMarcas(form);
  const etiquetas = { codigo: 'código', nombre: 'nombre', tipo: 'tipo', color: 'color', talla: 'talla', proveedor: 'proveedor' };
  for (const [name, etiqueta] of Object.entries(etiquetas)) {
    if (!form.elements[name].value.trim()) return fallo(form.elements[name], `El campo ${etiqueta} es obligatorio.`);
  }
  if (!/^[A-Za-z0-9][A-Za-z0-9._/-]*$/.test(form.elements.codigo.value.trim())) {
    return fallo(form.elements.codigo, 'El código solo admite letras, números, punto, guion, guion bajo y diagonal, sin espacios.');
  }
  const costo = form.elements.costoNeto, precio = form.elements.precioVenta;
  for (const [field, etiqueta] of [[costo, 'costo neto'], [precio, 'precio de venta']]) {
    if (field.value === '' || Number.isNaN(Number(field.value))) return fallo(field, `El ${etiqueta} es obligatorio.`);
    if (Number(field.value) < 0) return fallo(field, `El ${etiqueta} no puede ser negativo.`);
    if (decimales(field.value) > 2) return fallo(field, `El ${etiqueta} admite máximo 2 decimales.`);
  }
  if (Number(precio.value) <= Number(costo.value)) return fallo(precio, 'El precio de venta debe ser mayor al costo neto del producto.');
  if (!form.elements.almacenId.value) return fallo(form.elements.almacenId, 'Selecciona el almacén donde se registra la existencia inicial.');
  const existencia = form.elements.existenciaInicial;
  if (existencia.value === '' || !Number.isInteger(Number(existencia.value)) || Number(existencia.value) < 0) {
    return fallo(existencia, 'La existencia inicial debe ser un número entero de 0 o más.');
  }
  return null;
}

$('#alta-form').addEventListener('submit', async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const mensaje = $('#alta-mensaje');
  mensaje.textContent = '';
  const invalido = validarAlta(form);
  if (invalido) { mensaje.textContent = invalido; return; }

  const f = form.elements;
  const payload = {
    codigo: f.codigo.value.trim(), nombre: f.nombre.value.trim(), tipo: f.tipo.value.trim(), color: f.color.value.trim(),
    talla: f.talla.value.trim(), costoNeto: Number(f.costoNeto.value), precioVenta: Number(f.precioVenta.value),
    proveedor: f.proveedor.value.trim(), almacenId: Number(f.almacenId.value), existenciaInicial: Number(f.existenciaInicial.value)
  };
  const boton = $('#alta-guardar');
  boton.disabled = true;
  try {
    const registrado = await request('/api/inventario/productos', { method: 'POST', body: JSON.stringify(payload) });
    mostrarRegistrado(registrado);
    const almacenElegido = f.almacenId.value;
    form.reset();
    f.almacenId.value = almacenElegido;
    await Promise.all([loadConsulta(), loadOpcionesTraspaso()]);
  } catch (error) {
    mensaje.textContent = error.message;
    $('#alta-resultado').hidden = true;
  } finally {
    boton.disabled = false;
  }
});

function mostrarRegistrado(registrado) {
  const p = registrado.producto;
  $('#alta-exito').textContent = registrado.mensaje;
  $('#alta-res-codigo').textContent = p.codigo;
  $('#alta-res-barras').textContent = p.codigoBarras;
  $('#barcode-nombre').textContent = `${p.nombre} · ${p.color} · ${p.talla} · ${money(p.precioVenta)}`;
  $('#barcode-svg').innerHTML = ean13Svg(p.codigoBarras);
  $('#alta-resultado').hidden = false;
}
$('#barcode-imprimir').addEventListener('click', () => window.print());

// EAN-13 en SVG: 95 módulos (guardas 101 / 01010 / 101), lado izquierdo con paridad L/G según el primer dígito.
const EAN_L = ['0001101', '0011001', '0010011', '0111101', '0100011', '0110001', '0101111', '0111011', '0110111', '0001011'];
const EAN_G = ['0100111', '0110011', '0011011', '0100001', '0011101', '0111001', '0000101', '0010001', '0001001', '0010111'];
const EAN_R = ['1110010', '1100110', '1101100', '1000010', '1011100', '1001110', '1010000', '1000100', '1001000', '1110100'];
const EAN_PARIDAD = ['LLLLLL', 'LLGLGG', 'LLGGLG', 'LLGGGL', 'LGLLGG', 'LGGLLG', 'LGGGLL', 'LGLGLG', 'LGLGGL', 'LGGLGL'];

function ean13Svg(code) {
  if (!/^\d{13}$/.test(code)) return '';
  const d = code.split('').map(Number);
  let bits = '101';
  for (let i = 1; i <= 6; i++) bits += (EAN_PARIDAD[d[0]][i - 1] === 'L' ? EAN_L : EAN_G)[d[i]];
  bits += '01010';
  for (let i = 7; i <= 12; i++) bits += EAN_R[d[i]];
  bits += '101';
  const quiet = 11, width = bits.length + quiet * 2, barHeight = 60, guardHeight = 66;
  const guards = new Set([0, 1, 2, 45, 46, 47, 48, 49, 92, 93, 94]);
  let rects = '';
  for (let i = 0; i < bits.length; i++) {
    if (bits[i] === '1') rects += `<rect x="${quiet + i}" y="0" width="1" height="${guards.has(i) ? guardHeight : barHeight}"/>`;
  }
  const text = (x, value) => `<text x="${x}" y="76" text-anchor="middle">${value}</text>`;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${width} 80" role="img" aria-label="Código de barras ${code}">
    <rect width="${width}" height="80" fill="#fff"/>
    <g fill="#000">${rects}</g>
    <g font-family="ui-monospace, Menlo, Consolas, monospace" font-size="10" fill="#000">
      ${text(quiet - 5, d[0])}${text(quiet + 3 + 21, code.slice(1, 7))}${text(quiet + 50 + 21, code.slice(7))}
    </g>
  </svg>`;
}

// ---------------------------------------------------------------- traspaso
async function loadOpcionesTraspaso() {
  if (!estado.perfil?.puedeTraspasar) return;
  const origenId = estado.perfil.almacenId;
  const consulta = await request('/api/inventario');
  estado.opcionesTraspaso = consulta.productos
    .map(p => ({ ...p, disponible: (p.existencias.find(e => e.almacenId === origenId) || {}).existencia || 0 }))
    .filter(p => p.disponible > 0);
  const select = $('#traspaso-producto');
  const previo = select.value;
  select.innerHTML = '<option value="">Selecciona un producto</option>' + estado.opcionesTraspaso.map(p =>
    `<option value="${p.productoId}">${escapeHtml(p.nombre)} · ${escapeHtml(p.color)} · ${escapeHtml(p.talla)} (${escapeHtml(p.codigoBarras)}) — ${number(p.disponible)} disp.</option>`).join('');
  if (estado.opcionesTraspaso.some(p => String(p.productoId) === previo)) select.value = previo;
  actualizarDisponible();
}

function productoTraspaso() {
  return estado.opcionesTraspaso.find(p => String(p.productoId) === $('#traspaso-producto').value);
}
function actualizarDisponible() {
  const p = productoTraspaso();
  $('#traspaso-disponible').textContent = p ? `Disponible en ${estado.perfil.almacenNombre}: ${number(p.disponible)}` : '';
  $('#traspaso-cantidad').max = p ? p.disponible : '';
}
$('#traspaso-producto').addEventListener('change', actualizarDisponible);

function validarTraspaso(form) {
  limpiarMarcas(form);
  const f = form.elements;
  const producto = productoTraspaso();
  if (!producto) return fallo(f.productoId, 'Selecciona el producto a traspasar.');
  if (!f.almacenDestinoId.value) return fallo(f.almacenDestinoId, 'Selecciona el almacén destino.');
  if (Number(f.almacenDestinoId.value) === estado.perfil.almacenId) return fallo(f.almacenDestinoId, 'El almacén destino debe ser distinto al de origen.');
  const cantidad = Number(f.cantidad.value);
  if (f.cantidad.value === '' || !Number.isInteger(cantidad) || cantidad <= 0) return fallo(f.cantidad, 'La cantidad a traspasar debe ser un número entero mayor que cero.');
  if (cantidad > producto.disponible) return fallo(f.cantidad, `Existencia insuficiente: hay ${number(producto.disponible)} en ${estado.perfil.almacenNombre}.`);
  return null;
}

$('#traspaso-form').addEventListener('submit', async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const mensaje = $('#traspaso-mensaje'), exito = $('#traspaso-exito');
  mensaje.textContent = '';
  exito.textContent = '';
  const invalido = validarTraspaso(form);
  if (invalido) { mensaje.textContent = invalido; return; }

  const f = form.elements;
  const payload = { productoId: Number(f.productoId.value), almacenDestinoId: Number(f.almacenDestinoId.value), cantidad: Number(f.cantidad.value) };
  const boton = $('#traspaso-confirmar');
  boton.disabled = true;
  try {
    const resultado = await request('/api/inventario/traspasos', { method: 'POST', body: JSON.stringify(payload) });
    exito.textContent = `${resultado.mensaje} Quedan ${number(resultado.existenciaOrigen)} en ${resultado.origen.nombre} y ${number(resultado.existenciaDestino)} en ${resultado.destino.nombre}.`;
    f.cantidad.value = '';
    await Promise.all([loadConsulta(), loadOpcionesTraspaso()]);
  } catch (error) {
    mensaje.textContent = error.message;
    await loadOpcionesTraspaso().catch(() => {});
  } finally {
    boton.disabled = false;
  }
});

// ---------------------------------------------------------------- arranque
function llenarAlmacenes() {
  const perfil = estado.perfil;
  const opciones = estado.almacenes.map(a => `<option value="${a.id}">${escapeHtml(a.nombre)}</option>`).join('');
  $('#alta-almacen').innerHTML = '<option value="">Selecciona un almacén</option>' + opciones;
  if (perfil.almacenId) $('#alta-almacen').value = String(perfil.almacenId);
  $('#traspaso-destino').innerHTML = '<option value="">Selecciona el destino</option>' + estado.almacenes
    .filter(a => a.id !== perfil.almacenId)
    .map(a => `<option value="${a.id}">${escapeHtml(a.nombre)}</option>`).join('');
  $('#traspaso-origen-texto').textContent = perfil.almacenNombre ? `Origen: ${perfil.almacenNombre}` : '';
}

async function iniciar() {
  try {
    estado.perfil = await request('/api/inventario/perfil');
  } catch (error) {
    $('#operator').textContent = 'Sin sesión';
    $('#session-error').textContent = error.message;
    $('#session-error').hidden = false;
    $('.tabs').hidden = true;
    $('#panel-consulta').hidden = true;
    return;
  }
  const perfil = estado.perfil;
  const partes = [perfil.nombre, perfil.rol, perfil.almacenNombre].filter((parte, i, todas) => parte && todas.indexOf(parte) === i);
  $('#operator').textContent = partes.join(' · ');
  $('#tab-alta').hidden = !perfil.puedeRegistrarProducto;
  $('#tab-traspaso').hidden = !perfil.puedeTraspasar;
  $('.tabs').hidden = !perfil.puedeRegistrarProducto && !perfil.puedeTraspasar; // solo consulta: sin pestañas
  try {
    estado.almacenes = await request('/api/inventario/almacenes');
    llenarAlmacenes();
  } catch (error) {
    $('#consulta-mensaje').textContent = error.message;
  }
  await Promise.all([loadConsulta(), loadOpcionesTraspaso().catch(error => { $('#traspaso-mensaje').textContent = error.message; })]);
}

iniciar();
