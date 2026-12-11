const orders = [];
const products = [
  { id: 1, sku: 'PAN-001', name: 'Marraqueta', price: 1200, stock: 80 },
  { id: 2, sku: 'CAF-010', name: 'Café latte', price: 2500, stock: 40 },
];
const audit = [];
let orderSeq = 1;
let kpi = { ordersEvents: 0, byType: {} };

const cors = {
  'Content-Type': 'application/json',
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization,content-type',
  'Access-Control-Allow-Methods': 'GET,POST,PUT,OPTIONS',
};

function json(statusCode, body) {
  return { statusCode, headers: cors, body: JSON.stringify(body) };
}

function publish(order, eventType) {
  const body = JSON.stringify({
    orderId: order.id,
    status: order.status,
    eventType,
    customer: order.customerName,
    at: new Date().toISOString(),
  });
  kpi.ordersEvents += 1;
  kpi.byType[eventType] = (kpi.byType[eventType] || 0) + 1;
  audit.unshift({ at: new Date().toISOString(), actor: 'system', payload: body });
  if (audit.length > 100) audit.pop();
}

export const handler = async (event) => {
  const method = event.requestContext?.http?.method || event.httpMethod || 'GET';
  const path = event.rawPath || event.path || '/';
  if (method === 'OPTIONS') return { statusCode: 204, headers: cors, body: '' };

  let body = {};
  try {
    body = event.body ? JSON.parse(event.body) : {};
  } catch {
    body = {};
  }

  if (method === 'GET' && path.endsWith('/api/health')) {
    return json(200, { ok: true, service: 'pedidos360-bff', rabbit: 'ecs', kafka: 'ecs' });
  }
  if (method === 'GET' && path.endsWith('/api/orders')) {
    const status = event.queryStringParameters?.status;
    return json(200, status ? orders.filter((o) => o.status === status) : orders);
  }
  if (method === 'POST' && path.endsWith('/api/orders')) {
    const order = {
      id: orderSeq++,
      customerName: body.customerName,
      productSku: body.productSku,
      quantity: Number(body.quantity || 1),
      total: Number(body.total || 0),
      status: 'CREADO',
      createdAt: new Date().toISOString(),
    };
    orders.unshift(order);
    publish(order, 'OrderCreated');
    return json(201, order);
  }
  const statusMatch = path.match(/\/api\/orders\/([^/]+)\/status$/);
  if (method === 'PUT' && statusMatch) {
    const order = orders.find((o) => String(o.id) === statusMatch[1]);
    if (!order) return json(404, { error: 'no encontrado' });
    order.status = body.status || 'ACEPTADO';
    publish(order, `Order${order.status}`);
    return json(200, order);
  }
  if (method === 'GET' && path.endsWith('/api/catalog/products')) return json(200, products);
  if (method === 'POST' && path.endsWith('/api/catalog/products')) {
    const p = { id: products.length + 1, ...body };
    products.push(p);
    return json(201, p);
  }
  if (method === 'GET' && path.endsWith('/api/report/kpis')) return json(200, { ...kpi, range: 'last24h' });
  if (method === 'GET' && path.endsWith('/api/report/top-products')) {
    return json(200, [
      { sku: 'PAN-001', name: 'Marraqueta', qty: 42 },
      { sku: 'CAF-010', name: 'Café latte', qty: 31 },
    ]);
  }
  if (method === 'GET' && path.endsWith('/api/audit/timeline')) return json(200, audit);

  return json(404, { error: 'ruta no encontrada', path, method });
};
