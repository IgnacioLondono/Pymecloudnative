import { FormEvent, useEffect, useMemo, useState } from 'react';
import { useAuth } from 'react-oidc-context';
import {
  Activity,
  AlertCircle,
  CheckCircle2,
  ClipboardList,
  LayoutDashboard,
  LogIn,
  LogOut,
  Package,
  Plus,
  RefreshCw,
  ShoppingBag,
  Store,
  TrendingUp,
} from 'lucide-react';
import { api, Order, Product } from './api';

type Tab = 'dashboard' | 'orders' | 'catalog' | 'reports' | 'audit';

type AuditItem = {
  at?: string;
  actor?: string;
  payload?: string;
};

const TABS: { id: Tab; label: string; icon: typeof LayoutDashboard }[] = [
  { id: 'dashboard', label: 'Inicio', icon: LayoutDashboard },
  { id: 'orders', label: 'Pedidos', icon: ShoppingBag },
  { id: 'catalog', label: 'Productos', icon: Package },
  { id: 'reports', label: 'Resumen', icon: TrendingUp },
  { id: 'audit', label: 'Actividad', icon: Activity },
];

function money(n: number) {
  return new Intl.NumberFormat('es-CL', { style: 'currency', currency: 'CLP', maximumFractionDigits: 0 }).format(n);
}

function statusClass(status?: string) {
  if (status === 'ACEPTADO') return 'ok';
  if (status === 'CREADO') return 'warn';
  return '';
}

function eventLabel(eventType?: string) {
  const map: Record<string, string> = {
    OrderCreated: 'Pedido creado',
    OrderACEPTADO: 'Pedido aceptado',
    OrderCREADO: 'Pedido registrado',
  };
  return (eventType && map[eventType]) || 'Actualización de pedido';
}

function parseAudit(item: AuditItem) {
  try {
    const data = item.payload ? JSON.parse(item.payload) : {};
    return {
      title: eventLabel(data.eventType),
      detail: data.customer ? `Pedido #${data.orderId} · ${data.customer}` : `Pedido #${data.orderId || '—'}`,
    };
  } catch {
    return { title: 'Actualización de pedido', detail: 'Sistema' };
  }
}

type AuthLike = ReturnType<typeof useAuth> | null;

export default function App() {
  const cloud = Boolean(import.meta.env.VITE_COGNITO_AUTHORITY && import.meta.env.VITE_COGNITO_CLIENT_ID);
  return cloud ? <AppCloud /> : <AppShell auth={null} />;
}

function AppCloud() {
  const auth = useAuth();

  useEffect(() => {
    if (auth.isAuthenticated && auth.user?.access_token) {
      sessionStorage.setItem('p360_access_token', auth.user.access_token);
    }
  }, [auth.isAuthenticated, auth.user?.access_token]);

  if (auth.isLoading) {
    return (
      <div className="gate">
        <div className="gate-card">
          <div className="brand-mark" aria-hidden>
            <Store size={22} />
          </div>
          <p className="muted">Cargando sesión…</p>
        </div>
      </div>
    );
  }

  if (!auth.isAuthenticated) {
    return (
      <div className="gate">
        <div className="gate-card">
          <div className="brand">
            <div className="brand-mark" aria-hidden>
              <Store size={22} />
            </div>
            <div className="brand-text">
              <strong>Pedidos360</strong>
              <span>Gestión de pedidos para tu negocio</span>
            </div>
          </div>
          <h1>Bienvenido</h1>
          <p>Inicia sesión para entrar al panel de tu local.</p>
          <button className="btn primary" onClick={() => void auth.signinRedirect()}>
            <LogIn size={16} />
            Iniciar sesión
          </button>
        </div>
      </div>
    );
  }

  return <AppShell auth={auth} />;
}

function AppShell({ auth }: { auth: AuthLike }) {
  const [tab, setTab] = useState<Tab>('dashboard');
  const [orders, setOrders] = useState<Order[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [kpis, setKpis] = useState<Record<string, unknown>>({});
  const [audit, setAudit] = useState<AuditItem[]>([]);
  const [error, setError] = useState('');
  const [orderForm, setOrderForm] = useState({ customerName: '', productSku: 'PAN-001', quantity: 1, total: 1500 });
  const [productForm, setProductForm] = useState({ sku: '', name: '', price: 1000, stock: 10 });

  const load = async () => {
    try {
      setError('');
      const [o, p, k, a] = await Promise.all([
        api.get('/api/orders'),
        api.get('/api/catalog/products'),
        api.get('/api/report/kpis'),
        api.get('/api/audit/timeline'),
      ]);
      setOrders(o.data || []);
      setProducts(p.data || []);
      setKpis(k.data || {});
      setAudit(a.data || []);
    } catch {
      setError('No pudimos cargar los datos. Intenta actualizar.');
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const pending = useMemo(() => orders.filter((o) => o.status === 'CREADO').length, [orders]);
  const events = Number((kpis as { ordersEvents?: number }).ordersEvents ?? 0);

  const createOrder = async (e: FormEvent) => {
    e.preventDefault();
    await api.post('/api/orders', orderForm);
    setOrderForm({ customerName: '', productSku: orderForm.productSku, quantity: 1, total: orderForm.total });
    await load();
  };

  const createProduct = async (e: FormEvent) => {
    e.preventDefault();
    await api.post('/api/catalog/products', productForm);
    setProductForm({ sku: '', name: '', price: 1000, stock: 10 });
    await load();
  };

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand">
          <div className="brand-mark" aria-hidden>
            <Store size={22} />
          </div>
          <div className="brand-text">
            <strong>Pedidos360</strong>
            <span>Gestión de pedidos para tu negocio</span>
          </div>
        </div>
        <div className="top-actions">
          {auth?.isAuthenticated && (
            <button
              className="btn ghost"
              onClick={() => {
                sessionStorage.removeItem('p360_access_token');
                void auth.signoutRedirect();
              }}
            >
              <LogOut size={16} />
              Salir
            </button>
          )}
          <button className="btn ghost" onClick={() => void load()}>
            <RefreshCw size={16} />
            Actualizar
          </button>
        </div>
      </header>

      <nav className="nav">
        {TABS.map(({ id, label, icon: Icon }) => (
          <button key={id} className={tab === id ? 'active' : ''} onClick={() => setTab(id)}>
            <Icon size={16} />
            <span className="label">{label}</span>
          </button>
        ))}
      </nav>

      {error && (
        <p className="error">
          <AlertCircle size={16} />
          {error}
        </p>
      )}

      {tab === 'dashboard' && (
        <section className="panel">
          <div className="panel-head">
            <div>
              <h2>Hoy en el local</h2>
              <p>Resumen rápido de pedidos, stock y movimientos.</p>
            </div>
          </div>
          <div className="grid">
            <div className="stat">
              <div className="stat-icon">
                <ShoppingBag size={18} />
              </div>
              <strong>Pedidos</strong>
              <div className="value">{orders.length}</div>
            </div>
            <div className="stat">
              <div className="stat-icon">
                <ClipboardList size={18} />
              </div>
              <strong>Por aceptar</strong>
              <div className="value">{pending}</div>
            </div>
            <div className="stat">
              <div className="stat-icon">
                <Package size={18} />
              </div>
              <strong>Productos</strong>
              <div className="value">{products.length}</div>
            </div>
            <div className="stat">
              <div className="stat-icon">
                <Activity size={18} />
              </div>
              <strong>Movimientos</strong>
              <div className="value">{events}</div>
            </div>
          </div>
        </section>
      )}

      {tab === 'orders' && (
        <section className="panel">
          <div className="panel-head">
            <div>
              <h2>Pedidos</h2>
              <p>Registra y acepta pedidos del día.</p>
            </div>
          </div>
          <div className="layout-split">
            <div className="box">
              <h3>
                <Plus size={16} /> Nuevo pedido
              </h3>
              <form onSubmit={createOrder}>
                <label>
                  Cliente
                  <input
                    value={orderForm.customerName}
                    onChange={(e) => setOrderForm({ ...orderForm, customerName: e.target.value })}
                    placeholder="Nombre del cliente"
                    required
                  />
                </label>
                <label>
                  Producto (SKU)
                  <input
                    value={orderForm.productSku}
                    onChange={(e) => setOrderForm({ ...orderForm, productSku: e.target.value })}
                    required
                  />
                </label>
                <label>
                  Cantidad
                  <input
                    type="number"
                    min={1}
                    value={orderForm.quantity}
                    onChange={(e) => setOrderForm({ ...orderForm, quantity: Number(e.target.value) })}
                  />
                </label>
                <label>
                  Total
                  <input
                    type="number"
                    min={0}
                    value={orderForm.total}
                    onChange={(e) => setOrderForm({ ...orderForm, total: Number(e.target.value) })}
                  />
                </label>
                <button className="btn primary" type="submit">
                  <Plus size={16} />
                  Crear pedido
                </button>
              </form>
            </div>
            <div className="box table-wrap">
              <h3>
                <ShoppingBag size={16} /> Listado
              </h3>
              {orders.length === 0 ? (
                <p className="empty">Aún no hay pedidos.</p>
              ) : (
                <table>
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>Cliente</th>
                      <th>SKU</th>
                      <th>Total</th>
                      <th>Estado</th>
                      <th></th>
                    </tr>
                  </thead>
                  <tbody>
                    {orders.map((o) => (
                      <tr key={o.id}>
                        <td>#{o.id}</td>
                        <td>{o.customerName}</td>
                        <td>{o.productSku}</td>
                        <td>{money(o.total)}</td>
                        <td>
                          <span className={`badge ${statusClass(o.status)}`}>{o.status || '—'}</span>
                        </td>
                        <td>
                          {o.status !== 'ACEPTADO' && (
                            <button
                              className="btn small"
                              onClick={() => void api.put(`/api/orders/${o.id}/status`, { status: 'ACEPTADO' }).then(load)}
                            >
                              <CheckCircle2 size={14} />
                              Aceptar
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>
        </section>
      )}

      {tab === 'catalog' && (
        <section className="panel">
          <div className="panel-head">
            <div>
              <h2>Productos</h2>
              <p>Catálogo y stock disponible.</p>
            </div>
          </div>
          <div className="layout-split">
            <div className="box">
              <h3>
                <Plus size={16} /> Agregar producto
              </h3>
              <form onSubmit={createProduct}>
                <label>
                  SKU
                  <input value={productForm.sku} onChange={(e) => setProductForm({ ...productForm, sku: e.target.value })} required />
                </label>
                <label>
                  Nombre
                  <input value={productForm.name} onChange={(e) => setProductForm({ ...productForm, name: e.target.value })} required />
                </label>
                <label>
                  Precio
                  <input
                    type="number"
                    min={0}
                    value={productForm.price}
                    onChange={(e) => setProductForm({ ...productForm, price: Number(e.target.value) })}
                  />
                </label>
                <label>
                  Stock
                  <input
                    type="number"
                    min={0}
                    value={productForm.stock}
                    onChange={(e) => setProductForm({ ...productForm, stock: Number(e.target.value) })}
                  />
                </label>
                <button className="btn primary" type="submit">
                  <Plus size={16} />
                  Guardar
                </button>
              </form>
            </div>
            <div className="box table-wrap">
              <h3>
                <Package size={16} /> Inventario
              </h3>
              <table>
                <thead>
                  <tr>
                    <th>SKU</th>
                    <th>Nombre</th>
                    <th>Precio</th>
                    <th>Stock</th>
                  </tr>
                </thead>
                <tbody>
                  {products.map((p) => (
                    <tr key={p.id}>
                      <td>{p.sku}</td>
                      <td>{p.name}</td>
                      <td>{money(p.price)}</td>
                      <td>{p.stock}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </section>
      )}

      {tab === 'reports' && (
        <section className="panel">
          <div className="panel-head">
            <div>
              <h2>Resumen</h2>
              <p>Indicadores del día para tu local.</p>
            </div>
          </div>
          <div className="grid">
            <div className="stat">
              <div className="stat-icon">
                <TrendingUp size={18} />
              </div>
              <strong>Movimientos</strong>
              <div className="value">{events}</div>
            </div>
            <div className="stat">
              <div className="stat-icon">
                <ShoppingBag size={18} />
              </div>
              <strong>Pedidos activos</strong>
              <div className="value">{orders.length}</div>
            </div>
            <div className="stat">
              <div className="stat-icon">
                <ClipboardList size={18} />
              </div>
              <strong>Pendientes</strong>
              <div className="value">{pending}</div>
            </div>
            <div className="stat">
              <div className="stat-icon">
                <Package size={18} />
              </div>
              <strong>En catálogo</strong>
              <div className="value">{products.length}</div>
            </div>
          </div>
        </section>
      )}

      {tab === 'audit' && (
        <section className="panel">
          <div className="panel-head">
            <div>
              <h2>Actividad</h2>
              <p>Historial reciente de cambios en pedidos.</p>
            </div>
          </div>
          <div className="box">
            {audit.length === 0 ? (
              <p className="empty">Todavía no hay actividad registrada.</p>
            ) : (
              <div className="list">
                {audit.map((item, idx) => {
                  const parsed = parseAudit(item);
                  return (
                    <div className="list-item" key={`${item.at}-${idx}`}>
                      <div className="ico">
                        <Activity size={16} />
                      </div>
                      <div>
                        <strong>{parsed.title}</strong>
                        <span>{parsed.detail}</span>
                      </div>
                      <time>{item.at ? new Date(item.at).toLocaleString('es-CL') : ''}</time>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </section>
      )}
    </div>
  );
}
