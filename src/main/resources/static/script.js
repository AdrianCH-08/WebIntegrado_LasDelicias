/* script.js completo — carga productos */
const API_PRODUCTS = '/api/products'; // <-- adapta aquí si tu endpoint es /api/productos
const MAX_CAROUSEL_ITEMS = 10;
const ITEMS_PER_SLIDE = 3;

// helpers
const $ = s => document.querySelector(s);
const $$ = s => Array.from(document.querySelectorAll(s));
const escapeHtml = s => String(s || '').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;').replaceAll("'",'&#039;');
const formatPrice = v => 'S/ ' + (Number(v) || 0).toFixed(2);
const shuffle = arr => { const a = arr.slice(); for (let i=a.length-1;i>0;i--){const j=Math.floor(Math.random()*(i+1)); [a[i],a[j]]=[a[j],a[i]];} return a; };

// normaliza producto
function mapProduct(raw) {
    return {
        id: raw.id ?? raw.productId ?? '',
        name: raw.name ?? raw.nombre ?? '',
        description: raw.description ?? raw.descripcion ?? '',
        price: raw.price ?? raw.precio ?? 0,
        imageUrl: raw.imageUrl ?? raw.imagen ?? raw.image ?? raw.imageUrl ?? '/torta_chocolate.jpg',
        stock: raw.stock ?? raw.cantidad ?? 0,
        category: raw.category ?? raw.categoria ?? ''
    };
}


window.products = [];
let filtered = [];

/* grid */
function renderProducts(list) {
    const grid = $('#productsGrid');
    const noResults = $('#noResults');
    if (!grid) { console.warn('No existe #productsGrid'); return; }
    grid.innerHTML = '';

    if (!list || list.length === 0) {
        if (noResults) noResults.style.display = 'block';
        else grid.innerHTML = '<p>No hay productos.</p>';
        return;
    }
    if (noResults) noResults.style.display = 'none';

    list.forEach(raw => {
        const p = mapProduct(raw);
        const col = document.createElement('div');
        col.className = 'col-12 col-sm-6 col-md-4 col-lg-3';
        col.innerHTML = `
      <div class="card h-100 shadow-sm border-0 rounded-lg">
        <img src="${escapeHtml(p.imageUrl || '/torta_chocolate.jpg')}" class="card-img-top" style="height:200px; object-fit:cover" alt="${escapeHtml(p.name)}">
        <div class="card-body d-flex flex-column">
          <h5 class="card-title text-truncate">${escapeHtml(p.name)}</h5>
          <p class="card-text text-muted small flex-grow-1">${escapeHtml(p.description)}</p>
          <div class="d-flex justify-content-between align-items-center mt-2">
            <div class="fw-bold">${formatPrice(p.price)}</div>
            <button class="btn btn-danger btn-sm add-to-cart" data-id="${p.id}" data-product-id="${p.id}" data-price="${p.price}">Añadir</button>

          </div>
        </div>
      </div>`;
        grid.appendChild(col);
    });

    // listeners add-to-cart
    $$('.add-to-cart').forEach(b => b.addEventListener('click', onAddToCart));
}

/* ----- filtros ----- */
function applyFilters() {
    const q = ($('#searchInput')?.value || '').trim().toLowerCase();
    const min = parseFloat($('#priceMin')?.value) || 0;
    const maxVal = $('#priceMax')?.value;
    const max = (maxVal === '' || maxVal == null) ? Infinity : parseFloat(maxVal);
    const sort = $('#sortSelect')?.value || 'default';

    filtered = window.products.map(mapProduct).filter(p => {
        const matchesQ = !q || (p.name && p.name.toLowerCase().includes(q)) || (p.description && p.description.toLowerCase().includes(q)) || (p.category && p.category.toLowerCase().includes(q));
        const price = Number(p.price) || 0;
        return matchesQ && price >= min && price <= max;
    });

    if (sort === 'price_asc') filtered.sort((a,b)=>a.price-b.price);
    if (sort === 'price_desc') filtered.sort((a,b)=>b.price-a.price);
    if (sort === 'name_asc') filtered.sort((a,b)=> (a.name||'').localeCompare(b.name||''));
    if (sort === 'name_desc') filtered.sort((a,b)=> (b.name||'').localeCompare(a.name||''));

    renderProducts(filtered);
}

/* ----- fetch productos ----- */
async function loadProducts() {
    console.log('loadProducts: fetching', API_PRODUCTS);
    try {
        const res = await fetch(API_PRODUCTS);
        if (!res.ok) throw new Error('status ' + res.status);
        const data = await res.json();
        window.products = Array.isArray(data) ? data : (Array.isArray(data.content) ? data.content : []);
        console.log('loadProducts: carga exitosa, productos=', window.products.length);
    } catch (err) {
        console.error('loadProducts error:', err);
        window.products = []; // evita null
    }

    // init view
    filtered = window.products.slice();
    applyFilters();
    recalcCartCount();
    // carga carrusel (usa window.products si ya están)
    loadCarouselProducts();
}

/* ----- carrito localStorage ----- */
function recalcCartCount() {
    const badge = $('#cartCount');
    if (!badge) return;
    const cart = JSON.parse(localStorage.getItem('cart_v1') || '[]');
    const total = cart.reduce((s,i)=> s + (i.quantity||0), 0);
    badge.textContent = total > 0 ? total : '';
    badge.classList.toggle('d-none', total === 0);
}
function onAddToCart(e) {
    const btn = e.currentTarget;
    const id = btn.dataset.id;
    const price = Number(btn.dataset.price||0);
    const cart = JSON.parse(localStorage.getItem('cart_v1') || '[]');
    const found = cart.find(it => it.productId == id);
    if (found) found.quantity++;
    else cart.push({ productId: id, quantity: 1, price, name: '' });
    localStorage.setItem('cart_v1', JSON.stringify(cart));
    recalcCartCount();
    btn.innerText = 'Agregado';
    btn.disabled = true;
    setTimeout(()=>{ btn.innerText = 'Añadir'; btn.disabled = false; }, 800);
}

/* ----- carrusel (usa mismos productos) ----- */
function buildSlidesForCarousel(items) {
    const inner = document.getElementById('carouselInner');
    if (!inner) return;
    inner.innerHTML = '';
    if (!items || items.length === 0) {
        inner.innerHTML = `<div class="carousel-item active"><div class="row gx-3"><div class="col-12 text-center py-4 text-danger">No se pudieron cargar los destacados.</div></div></div>`;
        return;
    }
    for (let i=0;i<items.length;i+=ITEMS_PER_SLIDE) {
        const chunk = items.slice(i, i+ITEMS_PER_SLIDE);
        const slide = document.createElement('div');
        slide.className = 'carousel-item' + (i===0 ? ' active' : '');
        const row = document.createElement('div'); row.className = 'row gx-3 justify-content-center';
        chunk.forEach(raw => {
            const p = mapProduct(raw);
            const col = document.createElement('div'); col.className = 'col-12 col-md-6 col-lg-4 mb-3';
            col.innerHTML = `<div class="card card-carousel h-100">
        <img src="${escapeHtml(p.imageUrl||'/torta_chocolate.jpg')}" class="card-img-top" style="height:160px;object-fit:cover" alt="${escapeHtml(p.name)}">
        <div class="card-body"><h5 class="card-title mb-0">${escapeHtml(p.name)}</h5><p class="small text-muted mb-0">${escapeHtml(p.description)}</p></div></div>`;
            row.appendChild(col);
        });
        slide.appendChild(row);
        inner.appendChild(slide);
    }
    // quitar controles prev/next para que sea solo automático
    document.querySelectorAll('#productCarousel .carousel-control-prev, #productCarousel .carousel-control-next').forEach(x=>x.remove());
    initCarousel(); // inicializa autoplay infinito
}

async function loadCarouselProducts() {
    const carouselEl = document.getElementById('productCarousel');
    if (!carouselEl) return;
    try {
        let list = (Array.isArray(window.products) && window.products.length) ? window.products.slice() : null;
        if (!list) {
            const res = await fetch(API_PRODUCTS);
            if (!res.ok) throw new Error('status ' + res.status);
            const data = await res.json();
            list = Array.isArray(data) ? data : (Array.isArray(data.content) ? data.content : []);
        }
        const shuffled = shuffle(list);
        const selection = shuffled.slice(0, Math.min(MAX_CAROUSEL_ITEMS, shuffled.length));
        buildSlidesForCarousel(selection);
    } catch (err) {
        console.error('loadCarouselProducts error', err);
        const inner = document.getElementById('carouselInner');
        if (inner) inner.innerHTML = `<div class="carousel-item active"><div class="row gx-3"><div class="col-12 text-center py-4 text-danger">No se pudieron cargar los destacados.</div></div></div>`;
    }
}

function initCarousel() {
    const el = document.getElementById('productCarousel');
    if (!el || !window.bootstrap || !window.bootstrap.Carousel) { setTimeout(initCarousel, 150); return; }
    try {
        if (el._carouselInstance && typeof el._carouselInstance.dispose === 'function') el._carouselInstance.dispose();
        el._carouselInstance = new bootstrap.Carousel(el, { interval: 2500, ride:'carousel', pause:false, wrap:true });
    } catch(e){ console.warn('initCarousel error', e); }
}

/* ----- inicialización en DOMContentLoaded ----- */
document.addEventListener('DOMContentLoaded', () => {
    // listeners filtros
    $('#searchInput')?.addEventListener('input', ()=>{ clearTimeout(window._st); window._st=setTimeout(applyFilters,230); });
    $('#priceMin')?.addEventListener('change', applyFilters);
    $('#priceMax')?.addEventListener('change', applyFilters);
    $('#sortSelect')?.addEventListener('change', applyFilters);
    $('#resetFilters')?.addEventListener('click', ()=>{ $('#searchInput').value=''; $('#priceMin').value=''; $('#priceMax').value=''; $('#sortSelect').value='default'; applyFilters(); });

    // carga principal (esto hace el render y el carrusel al final)
    loadProducts();
});
/* ==== Carrito: cargar, añadir, actualizar cantidad y eliminar ==== */
document.addEventListener('DOMContentLoaded', () => {
    const cartCountEl = document.getElementById('cartCount');

    // Delegación: click en botones "Añadir"
    document.addEventListener('click', async (ev) => {
        const btn = ev.target.closest('.add-to-cart');
        if (!btn) return;
        const productId = btn.getAttribute('data-product-id');
        if (!productId) return;

        try {
            btn.disabled = true;
            const prev = btn.innerText;
            btn.innerText = 'Añadiendo...';

            const res = await fetch('/api/cart/add', {
                method: 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({ productId: productId, quantity: 1 })
            });

            if (!res.ok) throw new Error('error add');

            const json = await res.json();
            if (cartCountEl) cartCountEl.textContent = json.totalItems || 0;

            btn.innerText = '✓ Añadido';
            setTimeout(() => btn.innerText = prev, 800);
        } catch (err) {
            console.error(err);
            btn.innerText = 'Error';
            setTimeout(() => btn.innerText = 'Añadir', 900);
        } finally {
            btn.disabled = false;
        }
    });

    // Cargar contador inicial
    (async function loadCartCount() {
        try {
            const r = await fetch('/api/cart');
            if (!r.ok) return;
            const data = await r.json();
            if (cartCountEl) cartCountEl.textContent = data.totalItems || 0;
        } catch (e) { /* ignore */ }
    })();

    // --- Renderizar tabla del carrito (si estamos en carrito.html)
    async function loadCartTable() {
        const tbody = document.querySelector('#cartTable tbody');
        if (!tbody) return; // no estamos en la página carrito

        // petición al backend
        const r = await fetch('/api/cart');
        if (!r.ok) return;
        const json = await r.json();
        const items = json.items || [];

        // limpiar y re-render
        tbody.innerHTML = '';
        if (items.length === 0) {
            tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted">Tu carrito está vacío.</td></tr>';
            updateTotals(0);
            return;
        }

        let idx = 1;
        items.forEach(it => {
            // price puede venir como número o texto (BigDecimal serializado); aseguramos número
            const priceNum = Number(it.price || 0);
            const qty = Number(it.quantity || 0);
            const subtotal = (priceNum * qty);

            // image: usa imageUrl si viene (asegúrate que en Product.imageUrl haya ruta accesible), sino fallback
            const imgSrc = it.imageUrl ? it.imageUrl : '/torta_chocolate.jpg';

            const tr = document.createElement('tr');
            tr.setAttribute('data-id', it.productId);
            tr.innerHTML = `
        <th scope="row" class="row-num">${idx++}</th>
        <td>
          <div class="d-flex align-items-center gap-3">
            <img src="${escapeHtmlAttr(imgSrc)}" alt="${escapeHtml(it.name)}" class="img-fluid" style="width:72px; height:72px; object-fit:cover; border-radius:8px;">
            <div>
              <div class="fw-semibold">${escapeHtml(it.name)}</div>
              <small class="text-muted">${escapeHtml(it.subtitle ? it.subtitle : '')}</small>
            </div>
          </div>
        </td>
        <td class="text-center">
          <input class="form-control form-control-sm qty-input mx-auto" type="number" min="1" value="${qty}" style="width:80px;" />
        </td>
        <td class="text-end price-cell">S/ ${priceNum.toFixed(2)}</td>
        <td class="text-end subtotal-cell">S/ ${subtotal.toFixed(2)}</td>
        <td class="text-center">
          <button class="btn btn-sm btn-outline-danger remove-item" type="button" aria-label="Eliminar">Eliminar</button>
        </td>
      `;
            tbody.appendChild(tr);
        });

        // actualizar totales (usa totalAmount devuelto por el backend si existe)
        const totalAmount = Number(json.totalAmount || items.reduce((s, it) => s + (Number(it.price||0)*Number(it.quantity||0)), 0));
        updateTotals(totalAmount);
    }

    // actualizar el panel de totales en la derecha
    function updateTotals(total) {
        const subtotalEl = document.getElementById('subtotalText');
        const totalEl = document.getElementById('totalText');
        if (subtotalEl) subtotalEl.innerText = `S/ ${Number(total).toFixed(2)}`;
        if (totalEl) totalEl.innerText = `S/ ${Number(total).toFixed(2)}`;
    }

    // Delegación: eliminar item
    document.addEventListener('click', async (e) => {
        if (e.target.matches('.remove-item')) {
            const tr = e.target.closest('tr');
            const productId = tr.getAttribute('data-id');
            const res = await fetch('/api/cart/remove', {
                method: 'POST',
                headers: {'Content-Type':'application/json'},
                body: JSON.stringify({ productId })
            });
            if (res.ok) {
                await loadCartTable();
                const js = await (await fetch('/api/cart')).json();
                if (cartCountEl) cartCountEl.textContent = js.totalItems || 0;
            }
        }
    });

    // Delegación: cambiar cantidad
    document.addEventListener('change', async (e) => {
        if (e.target.matches('.qty-input')) {
            const tr = e.target.closest('tr');
            const productId = tr.getAttribute('data-id');
            let qty = parseInt(e.target.value);
            if (!qty || qty <= 0) qty = 1;
            const res = await fetch('/api/cart/update', {
                method: 'POST',
                headers: {'Content-Type':'application/json'},
                body: JSON.stringify({ productId, quantity: qty })
            });
            if (res.ok) {
                await loadCartTable();
                const js = await (await fetch('/api/cart')).json();
                if (cartCountEl) cartCountEl.textContent = js.totalItems || 0;
            }
        }
    });

    // helpers
    function escapeHtml(s) {
        if (!s) return '';
        return String(s).replace(/[&<>"']/g, function(m){ return ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[m]); });
    }
    function escapeHtmlAttr(s) {
        return escapeHtml(String(s)).replace(/"/g, '&quot;');
    }

    // cargar tabla al inicio si estamos en carrito.html
    loadCartTable();

});

// === Manejo del checkout: asegura totales y redirige al checkout ===
document.addEventListener('DOMContentLoaded', async () => {
    // Aseguramos que la tabla y totales ya estén cargados
    try {
        await loadCartTable(); // tu función definida arriba
    } catch (e) {
        // si falla, seguimos igual (no bloqueamos)
        console.warn('loadCartTable fallo:', e);
    }

    const checkoutBtn = document.getElementById('checkoutBtn');

    // Si el elemento totalText está vacío o muestra 0, recarga la tabla una vez
    async function ensureTotalsLoaded() {
        const totalEl = document.getElementById('totalText');
        if (!totalEl || totalEl.textContent.trim() === '' || totalEl.textContent.includes('0.00')) {
            await loadCartTable();
        }
    }

    if (checkoutBtn) {
        checkoutBtn.addEventListener('click', async function () {
            // Asegura que los totales están actualizados
            await ensureTotalsLoaded();

            const totalText = document.getElementById('totalText')?.textContent || '';
            // Extrae número (ej: "S/ 70.00" -> "70.00")
            const numeric = totalText.replace(/[^\d.,]/g, '').replace(',', '.').trim();
            const amountPen = parseFloat(numeric || '0');

            if (!amountPen || amountPen <= 0) {
                alert('Tu carrito está vacío o el total es inválido.');
                return;
            }

            // Redirige al controlador que muestra la página de checkout (Thymeleaf)
            // Pasamos el monto en PEN para que el backend haga la conversión a USD
            window.location.href = '/checkout?amountPen=' + encodeURIComponent(amountPen.toFixed(2));
        });
    }
});


