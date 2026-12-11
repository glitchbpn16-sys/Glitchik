import test from 'node:test';
import assert from 'node:assert/strict';
import { findClosestPlays, parseRetryAfterMs } from '../lib/recently-played.js';

const play = (id, played_at) => ({
  track: { id, name: 'Track ' + id, artists: [{ name: 'Artist' }],
    album: { images: [{ url: 'https://i.scdn.co/' + id + '.jpg' }] },
    external_urls: { spotify: 'https://open.spotify.com/track/' + id } },
  played_at
});

test('returns empty when Spotify has no recent plays', () => {
  assert.deepEqual(findClosestPlays([], Date.parse('2026-12-11T12:00:00Z')), { kind: 'empty' });
});

test('reports the oldest available play when the requested time is too early', () => {
  const oldest = '2026-12-11T10:15:00.000Z';
  const result = findClosestPlays([
    play('newer', '2026-12-11T11:00:00Z'), play('oldest', oldest)
  ], Date.parse('2026-12-11T09:00:00Z'));
  assert.equal(result.kind, 'too_far_back');
  assert.equal(result.oldestPlayedAt, oldest);
});

test('selects five closest plays and displays them chronologically', () => {
  const items = [
    play('a', '2026-12-11T14:00:00Z'),
    play('b', '2026-12-11T14:27:00Z'),
    play('c', '2026-12-11T14:28:00Z'),
    play('d', '2026-12-11T14:29:00Z'),
    play('e', '2026-12-11T14:31:00Z'),
    play('f', '2026-12-11T14:32:00Z'),
    play('g', '2026-12-11T14:35:00Z')
  ];
  const result = findClosestPlays(items, Date.parse('2026-12-11T14:30:00Z'));
  assert.equal(result.kind, 'plays');
  assert.deepEqual(result.plays.map(x => x.track.id), ['b', 'c', 'd', 'e', 'f']);
});

test('ignores malformed Spotify history entries', () => {
  const result = findClosestPlays([
    { track: null, played_at: 'not-a-date' },
    play('valid', '2026-12-11T14:30:00Z')
  ], Date.parse('2026-12-11T14:31:00Z'));
  assert.deepEqual(result.plays.map(x => x.track.id), ['valid']);
});

test('parses Retry-After seconds and HTTP dates', () => {
  assert.equal(parseRetryAfterMs('7', 1000), 7000);
  assert.equal(parseRetryAfterMs('Thu, 01 Jan 1970 00:00:10 GMT', 1000), 9000);
  assert.equal(parseRetryAfterMs(null, 1000), 1000);
});
