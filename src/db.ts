import SQLite from 'react-native-sqlite-storage';
import {DB_NAME} from './constants';

SQLite.enablePromise(false);

export const db = SQLite.openDatabase(
  {name: DB_NAME, location: 'default'},
  () => {},
  e => console.error('DB open error', e),
);

export function initDb() {
  db.transaction(tx => {
    tx.executeSql(`
      CREATE TABLE IF NOT EXISTS samples (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        beaconId TEXT NOT NULL,
        address TEXT NOT NULL,
        rssi INTEGER NOT NULL,
        lat REAL,
        lng REAL,
        ts INTEGER NOT NULL
      );
    `);
    tx.executeSql(`CREATE INDEX IF NOT EXISTS idx_samples_beacon_ts ON samples(beaconId, ts);`);
  });
}

export function clearDb(): Promise<void> {
  return new Promise((resolve, reject) => {
    db.transaction(
      tx => tx.executeSql(`DELETE FROM samples;`),
      err => reject(err),
      () => resolve(),
    );
  });
}

export function insertSample(row: {
  beaconId: string;
  address: string;
  rssi: number;
  lat: number | null;
  lng: number | null;
  ts: number;
}): Promise<void> {
  return new Promise((resolve, reject) => {
    db.transaction(
      tx =>
        tx.executeSql(
          `INSERT INTO samples (beaconId,address,rssi,lat,lng,ts) VALUES (?,?,?,?,?,?);`,
          [row.beaconId, row.address, row.rssi, row.lat, row.lng, row.ts],
        ),
      err => reject(err),
      () => resolve(),
    );
  });
}

export type Sample = {
  id: number;
  beaconId: string;
  address: string;
  rssi: number;
  lat: number | null;
  lng: number | null;
  ts: number;
};

export function getRecentSamples(beaconId: string, limit = 60): Promise<Sample[]> {
  return new Promise((resolve, reject) => {
    db.readTransaction(tx => {
      tx.executeSql(
        `SELECT * FROM samples WHERE beaconId=? ORDER BY ts DESC LIMIT ?;`,
        [beaconId, limit],
        (_, rs) => {
          const out: Sample[] = [];
          for (let i = 0; i < rs.rows.length; i++) out.push(rs.rows.item(i));
          resolve(out);
        },
        (_, err) => {
          reject(err);
          return true;
        },
      );
    });
  });
}
