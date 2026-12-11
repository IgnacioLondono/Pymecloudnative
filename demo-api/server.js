import express from 'express';
import cors from 'cors';
import amqp from 'amqplib';
import { Kafka } from 'kafkajs';

const app = express();
app.use(cors());
app.use(express.json());

const orders = [];
const products = [
  { id: 1, sku: 'PAN-001', name: 'Marraqueta', price: 1200, stock: 80 },
  { id: 2, sku: 'CAF-010', name: 'Café latte', price: 2500, stock: 40 },
];
const audit = [];
let orderSeq = 1;
let kpi = { ordersEvents: 0, byType: {} };

const RABBIT_URL = process.env.RABBIT_URL || 'amqp://pedidos:pedidos@localhost:5672';
const KAFKA_BROKERS = (process.env.KAFKA_BROKERS || 'localhost:29092,localhost:29093,localhost:29094').split(',');

let channel;
let kafkaProducer;

async function setupMessaging() {
  try {
    const conn = await amqp.connect(RABBIT_URL);
    channel = await conn.createChannel();
    await channel.assertExchange('cmd.direct', 'direct', { durable: true });
    await channel.assertExchange('cmd.topic', 'topic', { durable: true });
    for (const q of ['q.order.notify', 'q.order.ticket', 'q.order.document']) {
      const dlq = `${q}.dlq`;
      await channel.assertQueue(dlq, { durable: true });
      await channel.assertQueue(q, {
        durable: true,
        arguments: { 'x-dead-letter-exchange': '', 'x-dead-letter-routing-key': dlq },
      });
    }
    await channel.bindQueue('q.order.notify', 'cmd.direct', 'order.notify');
    await channel.bindQueue('q.order.ticket', 'cmd.direct', 'order.ticket');
    await channel.bindQueue('q.order.document', 'cmd.topic', 'order.#');
    console.log('RabbitMQ OK');
  } catch (e) {
    console.warn('Rabbit no disponible aún:', e.message);
  }

  try {
    const kafka = new Kafka({ clientId: 'pedidos360-demo', brokers: KAFKA_BROKERS });
    kafkaProducer = kafka.producer();
    await kafkaProducer.connect();
    const admin = kafka.admin();
    await admin.connect();
    await admin.createTopics({
      topics: [
        { topic: 'orders.events', numPartitions: 3, replicationFactor: 3 },
        { topic: 'audit.timeline', numPartitions: 3, replicationFactor: 3 },
      ],
      waitForLeaders: false,
    });
    await admin.disconnect();
    console.log('Kafka OK');
  } catch (e) {
    console.warn('Kafka no disponible aún:', e.message);
  }
}

async function publish(order, eventType) {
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

  if (channel) {
    channel.publish('cmd.direct', 'order.notify', Buffer.from(body), { persistent: true });
    channel.publish('cmd.direct', 'order.ticket', Buffer.from(body), { persistent: true });
    channel.publish('cmd.topic', 'order.document', Buffer.from(body), { persistent: true });
  }
  if (kafkaProducer) {
    await kafkaProducer.send({ topic: 'orders.events', messages: [{ key: String(order.id), value: body }] });
    await kafkaProducer.send({ topic: 'audit.timeline', messages: [{ key: String(order.id), value: body }] });
  }
}

app.get('/api/orders', (req, res) => {
  const { status } = req.query;
  res.json(status ? orders.filter((o) => o.status === status) : orders);
});
app.post('/api/orders', async (req, res) => {
  const order = {
    id: orderSeq++,
    customerName: req.body.customerName,
    productSku: req.body.productSku,
    quantity: Number(req.body.quantity || 1),
    total: Number(req.body.total || 0),
    status: 'CREADO',
    createdAt: new Date().toISOString(),
  };
  orders.unshift(order);
  await publish(order, 'OrderCreated');
  res.status(201).json(order);
});
app.put('/api/orders/:id/status', async (req, res) => {
  const order = orders.find((o) => String(o.id) === req.params.id);
  if (!order) return res.status(404).json({ error: 'no encontrado' });
  order.status = req.body.status || 'ACEPTADO';
  await publish(order, `Order${order.status}`);
  res.json(order);
});

app.get('/api/catalog/products', (_req, res) => res.json(products));
app.post('/api/catalog/products', (req, res) => {
  const p = { id: products.length + 1, ...req.body };
  products.push(p);
  res.status(201).json(p);
});

app.get('/api/report/kpis', (_req, res) => res.json({ ...kpi, range: 'last24h' }));
app.get('/api/report/top-products', (_req, res) =>
  res.json([
    { sku: 'PAN-001', name: 'Marraqueta', qty: 42 },
    { sku: 'CAF-010', name: 'Café latte', qty: 31 },
  ]),
);
app.get('/api/audit/timeline', (_req, res) => res.json(audit));
app.get('/api/health', (_req, res) => res.json({ ok: true, rabbit: !!channel, kafka: !!kafkaProducer }));

const port = Number(process.env.PORT || 8080);
app.listen(port, async () => {
  console.log(`Pedidos360 demo API :${port}`);
  await setupMessaging();
});
