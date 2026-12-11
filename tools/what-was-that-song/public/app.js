const loginView = document.querySelector('#loginView');
const finderView = document.querySelector('#finderView');
const logoutButton = document.querySelector('#logoutButton');
const searchForm = document.querySelector('#searchForm');
const timePicker = document.querySelector('#timePicker');
const findButton = document.querySelector('#findButton');
const statusMessage = document.querySelector('#statusMessage');
const results = document.querySelector('#results');
const globalError = document.querySelector('#globalError');

function localTime(date) {
  const pad = n => String(n).padStart(2, '0');
  return pad(date.getHours()) + ':' + pad(date.getMinutes());
}
function setTimeDefaults() {
  const now = new Date();
  const ago = new Date(now.getTime() - 3600000);
  if (ago.toDateString() !== now.toDateString()) ago.setHours(0, 0, 0, 0);
  timePicker.min = '00:00';
  timePicker.max = localTime(now);
  timePicker.value = localTime(ago);
}
function localTimeToIso(value) {
  const parts = value.split(':').map(Number);
  const now = new Date();
  return new Date(now.getFullYear(), now.getMonth(), now.getDate(), parts[0], parts[1]).toISOString();
}
function displayTime(value) {
  return new Intl.DateTimeFormat(undefined, { hour: 'numeric', minute: '2-digit' }).format(new Date(value));
}
function message(text, isError = false) {
  statusMessage.textContent = text;
  statusMessage.className = 'status-message' + (isError ? ' error' : '');
}
function clearResults() { results.replaceChildren(); }

function addTrack(item) {
  const row = document.createElement('article');
  row.className = 'track-row';
  if (item.artworkUrl) {
    const img = document.createElement('img');
    img.className = 'track-artwork';
    img.src = item.artworkUrl;
    img.alt = '';
    img.width = 64;
    img.height = 64;
    img.loading = 'lazy';
    img.referrerPolicy = 'no-referrer';
    row.append(img);
  } else {
    const placeholder = document.createElement('div');
    placeholder.className = 'track-artwork';
    placeholder.setAttribute('aria-hidden', 'true');
    row.append(placeholder);
  }

  const meta = document.createElement('div');
  meta.className = 'track-meta';
  const title = document.createElement('p');
  title.className = 'track-name';
  title.textContent = item.name;
  const artists = document.createElement('p');
  artists.className = 'track-artists';
  artists.textContent = item.artists.join(', ');
  meta.append(title, artists);

  const side = document.createElement('div');
  side.className = 'track-side';
  const time = document.createElement('time');
  time.className = 'track-time';
  time.dateTime = item.playedAt;
  time.textContent = displayTime(item.playedAt);
  const link = document.createElement('a');
  link.className = 'track-link';
  link.href = item.spotifyUrl;
  link.target = '_blank';
  link.rel = 'noopener noreferrer';
  link.textContent = 'Open in Spotify';
  side.append(time, link);
  row.append(meta, side);
  results.append(row);
}

function readableError(error) {
  if (error.code === 'REAUTH_REQUIRED' || error.code === 'AUTH_EXPIRED') return 'Your Spotify sign-in expired. Log in again.';
  if (error.code === 'QUOTA_EXCEEDED') return 'Spotify has temporarily made this app unavailable because its quota was exceeded. Try again later.';
  if (error.code === 'RATE_LIMITED') return 'Spotify is rate-limiting requests. Wait ' + (error.retryAfterSeconds || 1) + ' second(s), then try again.';
  if (error.code === 'SPOTIFY_FORBIDDEN') return 'Spotify denied access. Check the app’s Personal-tier user allowlist, owner requirements and requested scope.';
  return error.message || 'The search failed. Try again.';
}

async function api(url, options = {}) {
  const response = await fetch(url, {
    credentials: 'same-origin',
    cache: 'no-store',
    ...options,
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) }
  });
  let body = {};
  try { body = await response.json(); } catch {}
  if (!response.ok) {
    const error = body.error || {};
    const failure = new Error(readableError(error));
    failure.code = error.code;
    failure.retryAfterSeconds = error.retryAfterSeconds;
    throw failure;
  }
  return body;
}

async function initialize() {
  try {
    const state = await api('/api/session');
    const loggedIn = state.authenticated === true;
    loginView.hidden = loggedIn;
    finderView.hidden = !loggedIn;
    logoutButton.classList.toggle('hidden', !loggedIn);
    if (loggedIn) setTimeDefaults();
  } catch {
    loginView.hidden = false;
    globalError.hidden = false;
    globalError.textContent = 'The local server is not running. Start it with npm start, then reload this page.';
  }
}

searchForm.addEventListener('submit', async event => {
  event.preventDefault();
  if (!timePicker.value) return message('Choose a time first.', true);
  const target = new Date(localTimeToIso(timePicker.value));
  if (target.getTime() > Date.now()) return message('Choose a time that has already passed.', true);

  clearResults();
  message('Checking your latest Spotify plays…');
  findButton.disabled = true;
  findButton.textContent = 'Searching…';
  try {
    const body = await api('/api/find', {
      method: 'POST',
      body: JSON.stringify({ targetTime: target.toISOString() })
    });
    if (body.kind === 'empty') {
      message('Spotify did not return any recent plays for this account.');
    } else if (body.kind === 'too_far_back') {
      message('That’s further back than Spotify shares. Your recent plays go back to ' + displayTime(body.oldestPlayedAt) + '.');
    } else if (body.kind === 'plays' && body.plays.length) {
      message('Closest plays to ' + displayTime(target.toISOString()) + ', shown in the order they were played.');
      body.plays.forEach(addTrack);
    } else {
      message('No matching track details were returned. Try another time.');
    }
  } catch (error) {
    message(error.message, true);
    if (error.code === 'REAUTH_REQUIRED' || error.code === 'AUTH_EXPIRED') {
      loginView.hidden = false;
      finderView.hidden = true;
      logoutButton.classList.add('hidden');
    }
  } finally {
    findButton.disabled = false;
    findButton.textContent = 'Find it';
  }
});

logoutButton.addEventListener('click', async () => {
  logoutButton.disabled = true;
  try {
    await api('/logout', { method: 'POST', body: '{}' });
    clearResults();
    finderView.hidden = true;
    loginView.hidden = false;
    logoutButton.classList.add('hidden');
    message('');
  } catch (error) {
    message(error.message, true);
  } finally {
    logoutButton.disabled = false;
  }
});

initialize();
