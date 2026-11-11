const { env } = require('./src/config/env');
const app = require('./src/app');
const { connectDB, disconnectDB } = require('./src/config/db');

let httpServer = null;

async function bootstrap() {
  try {
    await connectDB();
    // eslint-disable-next-line no-console
    console.log(`[db] connected (${env.LOCAL_DB ? 'embedded local MongoDB' : env.MONGO_URI})`);
  } catch (error) {
    // eslint-disable-next-line no-console
    console.error('[db] connection failed:', error.message);
    process.exitCode = 1;
  }

  httpServer = app.listen(env.PORT, () => {
    // eslint-disable-next-line no-console
    console.log(`[api] listening on http://localhost:${env.PORT} (${env.NODE_ENV})`);
  });
  require('./src/services/notification.service').startNotificationScheduler();
}

async function shutdown(signal) {
  // eslint-disable-next-line no-console
  console.log(`[api] ${signal} received, shutting down...`);
  try {
    require('./src/services/notification.service').stopNotificationScheduler();
  } catch (error) {
    // scheduler was never started
  }
  if (httpServer) {
    await new Promise((resolve) => httpServer.close(resolve));
  }
  await disconnectDB();
  process.exit(0);
}

process.on('unhandledRejection', (reason) => {
  // eslint-disable-next-line no-console
  console.error('[fatal] unhandled rejection:', reason);
});

['SIGINT', 'SIGTERM'].forEach((signal) => {
  process.on(signal, () => shutdown(signal));
});

bootstrap();
