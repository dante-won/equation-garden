// 스토어에 올릴 그림을 만든다. 원본 캡처(store/raw/<lang>/NN-*.png)에 문구(store/listing/<locale>/captions.txt)를 얹는다.
//   node tools/store/compose.cjs            전부
//   node tools/store/compose.cjs en 01      한 언어, 한 장
//   node tools/store/compose.cjs ko video   홍보 영상의 틀(tools/store/promo.sh 가 부른다)
//   node tools/store/compose.cjs ko ads     Google Ads 용 이미지(store/ads/<locale>/)
// 나오는 것: store/listing/<locale>/phone/NN.png (1080x1920), feature.png (1024x500), store/icon-512.png
// 먼저 tools/store/fonts.sh 로 글꼴을 받는다. Playwright(Chromium)가 있어야 한다.
const { chromium } = require('playwright');
const fs = require('node:fs');
const path = require('node:path');
const { pathToFileURL } = require('node:url');

const here = __dirname;
const root = path.resolve(here, '../..');
const LANGS = {
  ko: { locale: 'ko-KR', font: 'NotoSansKR' },
  en: { locale: 'en-US', font: 'NotoSans' },
  ja: { locale: 'ja-JP', font: 'NotoSansJP' },
  zh: { locale: 'zh-CN', font: 'NotoSansSC' },
  es: { locale: 'es-ES', font: 'NotoSans' },
};
// 장면마다 쓸 원본과 폰을 놓는 법. top 은 크게 놓아 화면 윗부분만, fit 은 작게 놓아 화면 전체가 보인다.
const SHOTS = {
  '01': { raw: '01-', anchor: 'fit' }, '02': { raw: '02-', anchor: 'fit' }, '03': { raw: '03b-', anchor: 'top' },
  '04': { raw: '04-', anchor: 'top' }, '05': { raw: '05-', anchor: 'top' }, '06': { raw: '06-', anchor: 'top' },
};
const url = (p) => pathToFileURL(p).href;
const fontCss = (f) => [500, 800].map((w) =>
  `@font-face{font-family:G;font-weight:${w};src:url('${url(path.join(here, '.fonts', `${f}-${w}.ttf`))}')}`).join('');
const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;');
// 앱 아이콘의 앞 그림(ic_launcher_foreground.xml 과 같은 도형). viewBox 는 108 기준.
const mark = `<g transform="translate(0 1.5) translate(54 54) scale(.8) translate(-54 -54)">
  <g transform="translate(40 60) rotate(-125) scale(.72)"><path fill="#6EE7B7" d="M0,0C10,-14 30,-16 38,-4C28,8 10,10 0,0Z"/></g>
  <g transform="translate(68 60) rotate(-55) scale(.72 -.72)"><path fill="#6EE7B7" d="M0,0C10,-14 30,-16 38,-4C28,8 10,10 0,0Z"/></g>
  <path fill="#FFD25A" d="M46.25,46H61.75A3.25,3.25 0,0 1,61.75 52.5H46.25A3.25,3.25 0,0 1,46.25 46ZM46.25,57H61.75A3.25,3.25 0,0 1,61.75 63.5H46.25A3.25,3.25 0,0 1,46.25 57Z"/></g>`;
// 밤하늘의 별. 자리는 고정이라 다시 만들어도 같은 그림이 나온다.
function stars(w, h, n, seed) {
  let s = seed, out = '';
  const r = () => (s = (s * 1103515245 + 12345) % 2147483648) / 2147483648;
  for (let i = 0; i < n; i++) {
    const big = r() < 0.18;
    out += `<circle cx="${(r() * w).toFixed(0)}" cy="${(r() * h).toFixed(0)}" r="${big ? 3.2 : 1.8}" fill="${big ? '#FFD25A' : '#fff'}" opacity="${(0.25 + r() * 0.45).toFixed(2)}"/>`;
  }
  return `<svg class="stars" width="${w}" height="${h}">${out}</svg>`;
}
const base = (f) => `<meta charset="utf-8"><style>${fontCss(f)}
*{margin:0;box-sizing:border-box}body{font-family:G,sans-serif;color:#fff;overflow:hidden;position:relative;
background:radial-gradient(120% 75% at 50% 30%,#3A3FA0 0%,#262B74 45%,#1B1F52 100%)}
.stars{position:absolute;left:0;top:0}</style>`;

function shotHtml(lang, n, caption, img) {
  const { font } = LANGS[lang];
  const fit = SHOTS[n].anchor === 'fit';
  const W = fit ? 716 : 872, P = fit ? 13 : 16;
  const cjk = lang !== 'en' && lang !== 'es';
  return `${base(font)}<style>
body{width:1080px;height:1920px}
.cap{position:absolute;left:60px;right:60px;top:0;height:${fit ? 300 : 440}px;display:flex;flex-direction:column;justify-content:center;text-align:center;padding-top:${fit ? 10 : 30}px}
.cap i{display:block;width:76px;height:34px;margin:0 auto ${fit ? 24 : 36}px;border-top:11px solid #FFD25A;border-bottom:11px solid #FFD25A;border-radius:6px}
.cap h1{font-weight:800;font-size:${fit ? (cjk ? 70 : 62) : (cjk ? 82 : 76)}px;line-height:1.2;letter-spacing:${cjk ? '-.01em' : '-.015em'};text-wrap:balance;word-break:${lang === 'ja' || lang === 'zh' ? 'normal' : 'keep-all'}}
.phone{position:absolute;left:50%;width:${W}px;margin-left:-${W / 2}px;top:${fit ? 300 : 440}px;
border-radius:${fit ? 62 : 76}px;padding:${P}px;background:#0E1030;box-shadow:0 0 0 2px #4A50B8,0 40px 90px rgba(5,6,30,.65)}
.phone img{display:block;width:${W - 2 * P}px;border-radius:${fit ? 49 : 60}px}
.glow{position:absolute;left:50%;top:1100px;width:1300px;height:1300px;margin:-650px 0 0 -650px;border-radius:50%;
background:radial-gradient(closest-side,rgba(110,231,183,.20),rgba(110,231,183,0))}
</style><body>${stars(1080, 1920, 46, 7 + Number(n))}<div class="glow"></div>
<div class="phone"><img src="${url(img)}"></div>
<div class="cap"><i></i><h1>${esc(caption).replace(/Lean 4/g, 'Lean&nbsp;4')}</h1></div></body>`;
}

function featureHtml(lang, title, tagline) {
  const { font } = LANGS[lang];
  const name = title.split(/[:：]/)[0].trim();
  return `${base(font)}<style>
body{width:1024px;height:500px;background:radial-gradient(90% 130% at 26% 46%,#3F45AE 0%,#262B74 50%,#1B1F52 100%)}
.mark{position:absolute;left:28px;top:34px;width:440px;height:440px}
.t{position:absolute;left:446px;right:56px;top:50%;transform:translateY(-52%)}
h1{font-weight:800;font-size:${name.length > 16 ? 62 : 78}px;line-height:1.12;letter-spacing:-.015em;word-break:keep-all;text-wrap:balance}
p{margin-top:22px;font-weight:500;font-size:30px;line-height:1.35;color:#C9F7E4;word-break:keep-all;text-wrap:balance}
</style><body>${stars(1024, 500, 26, 3)}
<svg class="mark" viewBox="20 22 68 68">${mark}</svg>
<div class="t"><h1>${esc(name)}</h1><p>${esc(tagline)}</p></div></body>`;
}

// 홍보 영상의 장면 틀(1920x1080). 폰 화면 자리는 뚫려 있고, promo.sh 가 그 아래에 녹화를 깐다.
const HOLE = { x: 330, y: 40, w: 450, h: 1000, r: 34 };
function videoFrameHtml(lang, caption) {
  const { font } = LANGS[lang];
  const { x, y, w, h, r } = HOLE;
  const rr = (X, Y, W, H, R) => `M${X + R},${Y}h${W - 2 * R}a${R},${R} 0 0 1 ${R},${R}v${H - 2 * R}a${R},${R} 0 0 1 -${R},${R}h-${W - 2 * R}a${R},${R} 0 0 1 -${R},-${R}v-${H - 2 * R}a${R},${R} 0 0 1 ${R},-${R}z`;
  return `<meta charset="utf-8"><style>${fontCss(font)}*{margin:0}body{width:1920px;height:1080px;overflow:hidden;font-family:G;color:#fff;position:relative;background:transparent}
svg,.stars{position:absolute;left:0;top:0}
.t{position:absolute;left:930px;right:110px;top:50%;transform:translateY(-50%)}
.t i{display:block;width:84px;height:38px;margin-bottom:44px;border-top:12px solid #FFD25A;border-bottom:12px solid #FFD25A;border-radius:6px}
h1{font-weight:800;font-size:88px;line-height:1.2;letter-spacing:-.015em;text-wrap:balance;word-break:keep-all}</style><body>
<svg width="1920" height="1080"><defs><radialGradient id="g" gradientUnits="userSpaceOnUse" cx="560" cy="480" r="1500">
<stop offset="0" stop-color="#3F45AE"/><stop offset=".5" stop-color="#262B74"/><stop offset="1" stop-color="#1B1F52"/></radialGradient></defs>
<path fill-rule="evenodd" fill="url(#g)" d="M0,0h1920v1080h-1920z ${rr(x, y, w, h, r)}"/>
<path fill-rule="evenodd" fill="#0E1030" d="${rr(x - 10, y - 10, w + 20, h + 20, r + 10)} ${rr(x, y, w, h, r)}"/>
<path fill="none" stroke="#4A50B8" stroke-width="2" d="${rr(x - 11, y - 11, w + 22, h + 22, r + 11)}"/></svg>
${stars(1920, 1080, 40, 11)}
<div class="t"><i></i><h1>${esc(caption).replace(/Lean 4/g, 'Lean&nbsp;4')}</h1></div></body>`;
}
function videoTitleHtml(lang, title, tagline) {
  const { font } = LANGS[lang];
  const name = title.split(/[:：]/)[0].trim();
  return `${base(font)}<style>body{width:1920px;height:1080px;background:radial-gradient(70% 90% at 50% 42%,#3F45AE 0%,#262B74 50%,#1B1F52 100%);text-align:center}
.mark{position:absolute;left:760px;top:130px;width:400px;height:400px}
h1{position:absolute;left:0;right:0;top:540px;font-weight:800;font-size:124px;letter-spacing:-.015em}
p{position:absolute;left:0;right:0;top:740px;font-weight:500;font-size:48px;color:#C9F7E4}</style><body>${stars(1920, 1080, 50, 5)}
<svg class="mark" viewBox="20 22 68 68">${mark}</svg><h1>${esc(name)}</h1><p>${esc(tagline)}</p></body>`;
}

// Google Ads 앱 캠페인에 올릴 이미지. 가로(1200x628), 정사각(1200x1200), 세로(960x1200).
const AD_SHAPES = { landscape: [1200, 628], square: [1200, 1200], portrait: [960, 1200] };
function adHtml(lang, shape, caption, title, img) {
  const { font } = LANGS[lang];
  const [w, h] = AD_SHAPES[shape];
  const name = title.split(/[:：]/)[0].trim();
  const cjk = lang !== 'en' && lang !== 'es';
  const wide = shape === 'landscape';
  const W = wide ? 400 : shape === 'square' ? 700 : 620, P = Math.round(W * 0.018);
  const capH = shape === 'square' ? 360 : 330;
  const fs = wide ? (cjk ? 62 : 54) : shape === 'square' ? (cjk ? 88 : 78) : (cjk ? 74 : 64);
  const text = wide
    ? `.cap{position:absolute;left:72px;width:590px;top:50%;transform:translateY(-50%)}.cap i{margin-bottom:30px}`
    : `.cap{position:absolute;left:50px;right:50px;top:0;height:${capH}px;display:flex;flex-direction:column;justify-content:center;text-align:center}.cap i{margin:0 auto 26px}`;
  const phone = wide ? `left:${w - W - 84}px;top:56px` : `left:50%;margin-left:-${W / 2}px;top:${capH}px`;
  return `${base(font)}<style>
body{width:${w}px;height:${h}px;${wide ? 'background:radial-gradient(90% 130% at 26% 46%,#3F45AE 0%,#262B74 50%,#1B1F52 100%)' : ''}}
${text}
.cap i{display:block;width:70px;height:32px;border-top:10px solid #FFD25A;border-bottom:10px solid #FFD25A;border-radius:6px}
.cap h1{font-weight:800;font-size:${fs}px;line-height:1.2;letter-spacing:-.015em;text-wrap:balance;word-break:${lang === 'ja' || lang === 'zh' ? 'normal' : 'keep-all'}}
.cap p{margin-top:${wide ? 26 : 18}px;font-weight:500;font-size:${wide ? 30 : 36}px;color:#C9F7E4}
.phone{position:absolute;${phone};width:${W}px;border-radius:${Math.round(W * 0.087)}px;padding:${P}px;background:#0E1030;box-shadow:0 0 0 2px #4A50B8,0 30px 70px rgba(5,6,30,.65)}
.phone img{display:block;width:${W - 2 * P}px;border-radius:${Math.round(W * 0.069)}px}
</style><body>${stars(w, h, wide ? 26 : 36, 5)}
<div class="phone"><img src="${url(img)}"></div>
<div class="cap"><i></i><h1>${esc(caption).replace(/Lean 4/g, 'Lean&nbsp;4')}</h1><p>${esc(name)}</p></div></body>`;
}

const iconHtml = `<style>*{margin:0}body{width:512px;height:512px;overflow:hidden}</style><body>
<svg width="512" height="512" viewBox="14 14 80 80"><defs><radialGradient id="g" gradientUnits="userSpaceOnUse" cx="54" cy="49" r="62">
<stop offset="0" stop-color="#3A3FA0"/><stop offset="1" stop-color="#1B1F52"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#g)"/>${mark}</svg></body>`;

(async () => {
const [onlyLang, onlyShot] = process.argv.slice(2);
const browser = await chromium.launch();
async function render(html, w, h, out, clear) {
  const page = await browser.newPage({ viewport: { width: w, height: h }, deviceScaleFactor: 1 });
  const tmp = path.join(here, '.fonts', `_page_${process.pid}.html`);
  fs.writeFileSync(tmp, html);                     // file:// 글꼴과 그림을 읽으려면 파일로 열어야 한다
  await page.goto(url(tmp));
  await page.evaluate(() => document.fonts.ready);
  await page.waitForLoadState('networkidle');
  fs.mkdirSync(path.dirname(out), { recursive: true });
  await page.screenshot({ path: out, type: 'png', omitBackground: !!clear });
  await page.close(); fs.unlinkSync(tmp);
  console.log(path.relative(root, out));
}
for (const lang of Object.keys(LANGS)) {
  if (onlyLang && onlyLang !== lang && onlyLang !== 'all') continue;
  const dir = path.join(root, 'store/listing', LANGS[lang].locale);
  const read = (f) => fs.readFileSync(path.join(dir, f), 'utf8').trim();
  const caps = read('captions.txt').split('\n');
  const raw = path.join(root, 'store/raw', lang);
  if (onlyShot === 'ads') {                        // 광고 이미지: 문구 1, 2 를 장면 01, 02 에
    for (const [k, i, pre] of [[1, 0, '01-'], [2, 1, '02-']]) {
      const f = fs.readdirSync(raw).find((x) => x.startsWith(pre) && x.endsWith('.png'));
      for (const shape of Object.keys(AD_SHAPES)) await render(adHtml(lang, shape, caps[i], read('title.txt'), path.join(raw, f)), ...AD_SHAPES[shape], path.join(root, 'store/ads', LANGS[lang].locale, `${shape}-${k}.png`));
    }
    continue;
  }
  for (const n of Object.keys(SHOTS)) {
    if (onlyShot && onlyShot !== n) continue;
    const f = fs.existsSync(raw) && fs.readdirSync(raw).find((x) => x.startsWith(SHOTS[n].raw) && x.endsWith('.png'));
    if (!f) { console.log(`없음: store/raw/${lang}/${SHOTS[n].raw}*.png`); continue; }
    await render(shotHtml(lang, n, caps[Number(n) - 1], path.join(raw, f)), 1080, 1920, path.join(dir, 'phone', `${n}.png`));
  }
  if (onlyShot === 'video') {                      // 홍보 영상 틀: 장면 a, b, d, c 에 문구 5, 2, 3, 4
    const out = path.join(root, 'store/build/video', lang);
    for (const [seg, i] of [['a', 4], ['b', 1], ['d', 2], ['c', 3]]) await render(videoFrameHtml(lang, caps[i]), 1920, 1080, path.join(out, `frame-${seg}.png`), true);
    await render(videoTitleHtml(lang, read('title.txt'), caps[0]), 1920, 1080, path.join(out, 'title.png'));
    continue;
  }
  if (!onlyShot) await render(featureHtml(lang, read('title.txt'), caps[0]), 1024, 500, path.join(dir, 'feature.png'));
}
if (!onlyShot) await render(iconHtml, 512, 512, path.join(root, 'store/icon-512.png'));
await browser.close();
})();
