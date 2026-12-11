import 'dotenv/config';
import crypto from 'node:crypto';
import path from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import express from 'express';
import session from 'express-session';
import helmet from 'helmet';
import { findClosestPlays, parseRetryAfterMs } from './lib/recently-played.js';

const root = path.dirname(fileURLToPath(import.meta.url));
const app = express();
const PORT = Number(process.env.PORT || 3000);
const REDIRECT = process.env.SPOTIFY_REDIRECT_URI || 'http://127.0.0.1:3000/callback';
const AUTHORIZE = 'https://accounts.spotify.com/authorize';
const TOKEN = 'https://accounts.spotify.com/api/token';
const RECENT = 'https://api.spotify.com/v1/me/player/recently-played?limit=50';

class AppError extends Error {
  constructor(status, code, message, extra = {}) {
    super(message);
    this.status = status;
    this.code = code;
    this.extra = extra;
  }
}

function validateConfig() {
  const missing = ['SPOTIFY_CLIENT_ID', 'SPOTIFY_CLIENT_SECRET', 'SESSION_SECRET']
    .filter(key => !process.env[key]);
  if (missing.length) throw new Error('Missing .env values: ' + missing.join(', '));
  if (process.env.SESSION_SECRET.length < 32) throw new Error('SESSION_SECRET must be at least 32 characters.');
  const url = new URL(REDIRECT);
  if (url.protocol !== 'http:' || url.hostname !== '127.0.0.1' || url.pathname !== '/callback' ||
      Number(url.port || 80) !== PORT) {
    throw new Error('Use matching loopback settings: http://127.0.0.1:3000/callback and PORT=3000.');
  }
}

app.disable('x-powered-by');
app.use(helmet({
  contentSecurityPolicy: { directives: {
    defaultSrc: ["'self'"], scriptSrc: ["'self'"], styleSrc: ["'self'"],
    imgSrc: ["'self'", 'https://i.scdn.co', 'https://developer.spotify.com', 'data:'],
    connectSrc: ["'self'"], formAction: ["'self'", 'https://accounts.spotify.com'],
    baseUri: ["'self'"], objectSrc: ["'none'"], frameAncestors: ["'none'"]
  } }
}));
app.use(express.json({ limit: '4kb' }));
app.use(session({
  name: 'wwts.sid',
  secret: process.env.SESSION_SECRET || 'development-secret-not-for-use',
  resave: false,
  saveUninitialized: false,
  cookie: { httpOnly: true, sameSite: 'lax', secure: false, maxAge: 12 * 60 * 60 * 1000 }
}));
app.use(express.static(path.join(root, 'public'), {
  etag: false,
  setHeaders(res) { res.setHeader('Cache-Control', 'no-store'); }
}));

function sameOrigin(req, res, next) {
  const origin = req.get('origin');
  if (!origin) return next();
  try {
    if (new URL(origin).host !== req.get('host')) {
      return res.status(403).json({ error: { code: 'ORIGIN_REJECTED', message: 'Request origin rejected.' } });
    }
  } catch {
    return res.status(403).json({ error: { code: 'ORIGIN_REJECTED', message: 'Invalid request origin.' } });
  }
  return next();
}

function safeEqual(a, b) {
  if (typeof a !== 'string' || typeof b !== 'string') return false;
  const left = Buffer.from(a);
  const right = Buffer.from(b);
  return left.length === right.length && crypto.timingSafeEqual(left, right);
}

function save(req) {
  return new Promise((resolve, reject) => req.session.save(err => err ? reject(err) : resolve()));
}
function destroy(req) {
  return new Promise(resolve => req.session.destroy(() => resolve()));
}
async function json(response) {
  const text = await response.text();
  if (!text) return {};
  try { return JSON.parse(text); } catch { return {}; }
}

async function tokenRequest(form) {
  const basic = Buffer.from(process.env.SPOTIFY_CLIENT_ID + ':' + process.env.SPOTIFY_CLIENT_SECRET).toString('base64');
  const response = await fetch(TOKEN, {
    method: 'POST',
    headers: { Authorization: 'Basic ' + basic, 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams(form)
  });
  const body = await json(response);
  if (!response.ok) {
    const code = body.error === 'invalid_grant' ? 'AUTH_EXPIRED' : 'TOKEN_FAILED';
    throw new AppError(502, code, body.error_description || body.error || 'Spotify token request failed.');
  }
  return body;
}

function saveTokens(req, body, oldRefresh = null) {
  if (!body.access_token) throw new AppError(502, 'TOKEN_MISSING', 'Spotify did not return an access token.');
  req.session.spotify = {
    accessToken: body.access_token,
    refreshToken: body.refresh_token || oldRefresh,
    expiresAt: Date.now() + Number(body.expires_in || 3600) * 1000
  };
}

async function accessToken(req, force = false) {
  const data = req.session.spotify;
  if (!data || !data.refreshToken) throw new AppError(401, 'REAUTH_REQUIRED', 'Log in with Spotify again.');
  if (!force && data.expiresAt > Date.now() + 60000) return data.accessToken;
  const body = await tokenRequest({ grant_type: 'refresh_token', refresh_token: data.refreshToken });
  saveTokens(req, body, data.refreshToken);
  await save(req);
  return req.session.spotify.accessToken;
}

function retryDelay(header) {
  return parseRetryAfterMs(header);
}
function quotaExceeded(body) {
  return body?.reason === 'QUOTA_EXCEEDED' ||
    body?.error?.reason === 'QUOTA_EXCEEDED' ||
    body?.error?.code === 'QUOTA_EXCEEDED';
}
const wait = ms => new Promise(resolve => setTimeout(resolve, ms));

async function recentlyPlayed(req) {
  let token = await accessToken(req);
  let didRefresh = false;
  let retries = 0;
  while (true) {
    const response = await fetch(RECENT, { headers: { Authorization: 'Bearer ' + token } });
    const body = await json(response);

    if (response.status === 401 && !didRefresh) {
      didRefresh = true;
      token = await accessToken(req, true);
      continue;
    }
    if (response.status === 401) throw new AppError(401, 'REAUTH_REQUIRED', 'Spotify session expired. Log in again.');

    if (response.status === 429) {
      if (quotaExceeded(body)) {
        throw new AppError(503, 'QUOTA_EXCEEDED', 'Spotify has temporarily made this app unavailable because its quota was exceeded. Try again later.');
      }
      const delay = retryDelay(response.headers.get('retry-after'));
      const seconds = Math.ceil(delay / 1000);
      if (retries < 2 && delay <= 60000) {
        retries += 1;
        await wait(delay);
        continue;
      }
      throw new AppError(429, 'RATE_LIMITED', 'Spotify asked the app to wait ' + seconds + ' second(s).', { retryAfterSeconds: seconds });
    }

    if (response.status === 403) {
      throw new AppError(403, 'SPOTIFY_FORBIDDEN',
        'Spotify denied access. Check the Personal-tier allowlist, app-owner requirements and user-read-recently-played permission.');
    }
    if (!response.ok) throw new AppError(502, 'SPOTIFY_API_ERROR', 'Spotify returned HTTP ' + response.status + '.');
    return Array.isArray(body.items) ? body.items : [];
  }
}

app.get('/login', (req, res, next) => {
  const state = crypto.randomBytes(24).toString('hex');
  req.session.oauthState = state;
  const url = new URL(AUTHORIZE);
  url.search = new URLSearchParams({
    response_type: 'code',
    client_id: process.env.SPOTIFY_CLIENT_ID,
    redirect_uri: REDIRECT,
    scope: 'user-read-recently-played',
    state
  }).toString();
  req.session.save(err => err ? next(err) : res.redirect(url.toString()));
});

app.get('/callback', async (req, res, next) => {
  try {
    if (!safeEqual(req.query.state, req.session.oauthState)) {
      throw new AppError(400, 'OAUTH_STATE_MISMATCH', 'Spotify sign-in could not be verified. Try again.');
    }
    delete req.session.oauthState;
    if (req.query.error) throw new AppError(400, 'LOGIN_CANCELLED', 'Spotify sign-in was not approved.');
    if (typeof req.query.code !== 'string') throw new AppError(400, 'CODE_MISSING', 'Spotify did not return an authorization code.');

    const body = await tokenRequest({
      grant_type: 'authorization_code',
      code: req.query.code,
      redirect_uri: REDIRECT
    });
    if (!body.refresh_token) throw new AppError(502, 'REFRESH_TOKEN_MISSING', 'Spotify did not return a refresh token. Sign in again.');

    await new Promise((resolve, reject) => req.session.regenerate(err => err ? reject(err) : resolve()));
    saveTokens(req, body);
    await save(req);
    return res.redirect('/');
  } catch (error) {
    return next(error);
  }
});

app.get('/api/session', (req, res) => {
  res.setHeader('Cache-Control', 'no-store');
  res.json({ authenticated: Boolean(req.session.spotify?.accessToken) });
});

app.post('/api/find', sameOrigin, async (req, res, next) => {
  res.setHeader('Cache-Control', 'no-store');
  if (!req.session.spotify?.accessToken) {
    return res.status(401).json({ error: { code: 'REAUTH_REQUIRED', message: 'Log in with Spotify to search.' } });
  }
  const target = Date.parse(req.body?.targetTime);
  if (!Number.isFinite(target)) {
    return res.status(400).json({ error: { code: 'INVALID_TIME', message: 'Choose a valid time for today.' } });
  }
  if (target > Date.now() + 60000) {
    return res.status(400).json({ error: { code: 'FUTURE_TIME', message: 'Choose a time that has already passed.' } });
  }

  try {
    const result = findClosestPlays(await recentlyPlayed(req), target);
    if (result.kind === 'empty') return res.json({ kind: 'empty' });
    if (result.kind === 'too_far_back') {
      return res.json({ kind: 'too_far_back', oldestPlayedAt: result.oldestPlayedAt });
    }
    const plays = result.plays.map(({ track, played_at }) => ({
      name: track.name,
      artists: Array.isArray(track.artists) ? track.artists.map(artist => artist.name) : [],
      playedAt: played_at,
      artworkUrl: track.album?.images?.[0]?.url || null,
      spotifyUrl: track.external_urls?.spotify || null
    })).filter(track => track.spotifyUrl?.startsWith('https://open.spotify.com/track/'));
    return res.json({ kind: 'plays', plays });
  } catch (error) {
    if (error.code === 'REAUTH_REQUIRED' || error.code === 'AUTH_EXPIRED') {
      await destroy(req);
      res.clearCookie('wwts.sid');
    }
    return next(error);
  }
});

app.post('/logout', sameOrigin, async (req, res) => {
  await destroy(req);
  res.clearCookie('wwts.sid');
  res.setHeader('Cache-Control', 'no-store');
  res.json({ ok: true });
});

app.use((error, req, res, next) => {
  if (res.headersSent) return next(error);
  const status = error instanceof AppError ? error.status : 500;
  const code = error instanceof AppError ? error.code : 'SERVER_ERROR';
  const message = error instanceof AppError ? error.message : 'Local server error. Check the terminal.';
  if (status >= 500 && code !== 'QUOTA_EXCEEDED') console.error('[' + code + '] ' + error.message);
  return res.status(status).json({ error: { code, message, ...(error.extra || {}) } });
});

export { app };

if (process.argv[1] && import.meta.url === pathToFileURL(path.resolve(process.argv[1])).href) {
  try {
    validateConfig();
    app.listen(PORT, '127.0.0.1', () => {
      console.log('What Was That Song? running at http://127.0.0.1:' + PORT);
    });
  } catch (error) {
    console.error(error.message);
    process.exitCode = 1;
  }
}
