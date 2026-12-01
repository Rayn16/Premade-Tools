// The iPhone app's key (pc/ui/m/m.js): connecting with the code the PC shows, and the old Home Screen icon opened
// afterwards. node relay/connect.test.mjs
import fs from 'node:fs';
import assert from 'node:assert';
const src = fs.readFileSync(new URL('../pc/ui/m/m.js', import.meta.url), 'utf8');
const kept = new Map(); // the icon's own storage, which outlives each open
const localStorage = { getItem: (k) => kept.get(k) ?? null, setItem: (k, v) => kept.set(k, String(v)), removeItem: (k) => kept.delete(k) };
// Opens the app at an address, as the icon does. fetch stands in for the relay and the PC behind it.
function open(search, fetch) {
  const location = { search, hash: '', hostname: 'x.workers.dev', origin: 'https://x.workers.dev', replace(u) { this.went = u; } };
  const el = { addEventListener() {}, querySelectorAll: () => [] };
  const app = new Function('location', 'localStorage', 'history', 'document', 'navigator', 'window', 'addEventListener', 'setInterval', 'fetch',
    'var TAPROWS, MARK = "";' + src + '\nreturn { TOKEN, PCS, connect, refresh };')(location, localStorage, { state: null, replaceState() {} },
    { getElementById: () => el, addEventListener() {} }, { standalone: true }, {}, () => {}, () => 0, fetch);
  return { ...app, location };
}
const OLD = '?t=OLD&link=' + encodeURIComponent('https://x.workers.dev/pc/old'), NEW = 'https://x.workers.dev/pc/new';

let a = open(OLD);
assert.equal(a.TOKEN, 'OLD', 'the icon opens with the key in its address');

const calls = [];
a = open(OLD, async (url, opt) => {
  calls.push([url, opt?.body]);
  return Response.json(url.startsWith('/find/') ? { link: NEW } : { token: 'NEW', remote: '', link: NEW });
});
await a.connect(' abcd-EFGH ');
assert.match(calls[0][0], /^\/find\/[0-9a-f]{64}$/, 'the relay is asked which PC shows that code, by its hash');
assert.equal(calls[1][0], NEW + '/api/phone/pair', 'then that PC, over its link');
assert.equal(JSON.parse(calls[1][1]).code, 'abcdefgh', 'the code as typed, without the dash and capitals');
assert.equal(a.location.went, '/m/', 'a Home Screen app keeps its own address');

a = open(OLD);
assert.equal(a.TOKEN, 'NEW', 'the icon opened again: the new key wins over the one in its address');
assert.deepEqual(a.PCS, [NEW], 'and so does the new PC address');

a = open('?t=NEWER');
assert.equal(a.TOKEN, 'NEWER', 'an icon added later, with a newer key, wins again');

await assert.rejects(open('', async () => new Response('not found', { status: 404 })).connect('abcdefgh'), /isn't right/, 'a wrong code says so');
await assert.rejects(open('').connect('abc'), /8 letters/, 'a short code never leaves the phone');

// Forgotten on the PC: the saved copy of its vault goes (it would show as if still connected), the look stays.
kept.set('vaultCache', JSON.stringify([{ me: 'p1', phones: [{ ID: 'p1' }], version: '1', config: { theme: 'league' } }, [{ id: 'f1' }]]));
a = open('?t=DEAD&link=' + encodeURIComponent(NEW), async () => new Response('not paired', { status: 401 }));
await a.refresh().catch(() => {}); // the drawing that follows needs the page, which isn't here
assert.deepEqual(JSON.parse(kept.get('vaultCache')), [{ me: '', phones: [], version: '', config: { theme: 'league' } }, []], "a phone the PC doesn't know forgets the vault it showed");
console.log('connect ok');
