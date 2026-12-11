const MAX_RESULTS = 5;

export function findClosestPlays(items, targetMs) {
  if (!Number.isFinite(targetMs)) throw new TypeError('targetMs must be a finite timestamp');

  const valid = (Array.isArray(items) ? items : [])
    .map(item => ({ item, time: Date.parse(item?.played_at ?? '') }))
    .filter(({ item, time }) => item?.track && Number.isFinite(time))
    .sort((a, b) => a.time - b.time);

  if (!valid.length) return { kind: 'empty' };

  if (targetMs < valid[0].time) {
    return { kind: 'too_far_back', oldestPlayedAt: new Date(valid[0].time).toISOString() };
  }

  const plays = [...valid]
    .sort((a, b) => Math.abs(a.time - targetMs) - Math.abs(b.time - targetMs) || a.time - b.time)
    .slice(0, MAX_RESULTS)
    .sort((a, b) => a.time - b.time)
    .map(({ item }) => item);

  return { kind: 'plays', plays };
}

export function parseRetryAfterMs(header, nowMs = Date.now()) {
  if (typeof header !== 'string' || !header.trim()) return 1000;
  const seconds = Number(header);
  if (Number.isFinite(seconds)) return Math.max(0, seconds * 1000);
  const dateMs = Date.parse(header);
  return Number.isFinite(dateMs) ? Math.max(0, dateMs - nowMs) : 1000;
}
