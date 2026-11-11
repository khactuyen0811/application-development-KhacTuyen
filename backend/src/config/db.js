const fs = require('fs');
const path = require('path');
const mongoose = require('mongoose');
const { env, backendRoot } = require('./env');

mongoose.set('strictQuery', true);

let memoryServer = null;

/**
 * Starts an embedded MongoDB (mongodb-memory-server) so the demo runs with no
 * external database installed. Data is persisted under backend/.data/db and the
 * mongod binary is cached under backend/.cache/mongodb-binaries.
 */
async function startLocalMongo() {
  if (memoryServer) return memoryServer;

  let MongoMemoryServer;
  try {
    ({ MongoMemoryServer } = require('mongodb-memory-server'));
  } catch (error) {
    throw new Error(
      'LOCAL_DB=true but mongodb-memory-server is missing. Run `npm install` in backend/.'
    );
  }

  const dbPath = path.join(backendRoot, '.data', 'db');
  fs.mkdirSync(dbPath, { recursive: true });
  fs.mkdirSync(path.join(backendRoot, '.cache', 'mongodb-binaries'), { recursive: true });

  memoryServer = await MongoMemoryServer.create({
    binary: {
      version: process.env.MONGOMS_VERSION || '7.0.14',
      downloadDir: path.join(backendRoot, '.cache', 'mongodb-binaries'),
    },
    instance: {
      dbName: 'ai_study_mentor',
      dbPath,
      storageEngine: 'wiredTiger',
    },
  });

  return memoryServer;
}

async function connectDB(uri) {
  const target = env.LOCAL_DB
    ? (await startLocalMongo()).getUri('ai_study_mentor')
    : uri || env.MONGO_URI;

  await mongoose.connect(target, {
    serverSelectionTimeoutMS: 20000,
    autoIndex: env.NODE_ENV !== 'production',
  });

  return mongoose.connection;
}

async function disconnectDB() {
  await mongoose.connection.close();
  if (memoryServer) {
    await memoryServer.stop();
    memoryServer = null;
  }
}

module.exports = { connectDB, disconnectDB, mongoose, isLocalDb: () => Boolean(memoryServer) };
