import {Sample} from './db';
import {ESTIMATE_WINDOW} from './constants';

function weightFromRssi(rssi: number) {
  const a = Math.max(1, Math.abs(rssi));
  return 1 / a;
}

export function estimateLocation(samples: Sample[]) {
  const usable = samples
    .filter(s => typeof s.lat === 'number' && typeof s.lng === 'number')
    .slice(0, ESTIMATE_WINDOW);

  if (usable.length === 0) return null;

  let wSum = 0, latSum = 0, lngSum = 0;
  for (const s of usable) {
    const w = weightFromRssi(s.rssi);
    wSum += w;
    latSum += (s.lat as number) * w;
    lngSum += (s.lng as number) * w;
  }
  return {lat: latSum / wSum, lng: lngSum / wSum, n: usable.length};
}
