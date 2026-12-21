'use strict';

// Only paths in the handbook manifest can be fetched or rendered.
const $ = selector => document.querySelector(selector);
const article = $('article');
const chapters = $('#chapters');
const sections = $('#sections');
const dialog = $('dialog');
const input = $('input');
const results = $('#results');
const catalog = new Map(pages.map(page => [page.file, page]));
const md = window.markdownit({ html: false });
const cache = new Map();
const source = 'https://github.com/m0hammad6335/HelpGen/blob/1.0.0/docs/';
let active;
let revision = 0;

function element(tag, label, parent) {
  const node = document.createElement(tag);
  node.textContent = label;
  if (parent) parent.append(node);
  return node;
}

function read(page) {
  if (!cache.has(page.file)) {
    cache.set(page.file, fetch(page.file).then(response => {
      if (!response.ok) throw Error(response.status);
      return response.text();
    }).catch(error => {
      cache.delete(page.file);
      throw error;
    }));
  }
  return cache.get(page.file);
}

// Navigation and preferences stay local to this browser.
function theme(value) {
  document.documentElement.dataset.tone = value;
  $('#theme').setAttribute('aria-pressed', value === 'dark');
}
theme(localStorage.getItem('helpgen-tone') || (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'));
$('#theme').onclick = () => {
  const next = document.documentElement.dataset.tone === 'dark' ? 'light' : 'dark';
  theme(next);
  localStorage.setItem('helpgen-tone', next);
};

function toggleMenu(open) {
  chapters.classList.toggle('open', open);
  $('#menu').setAttribute('aria-expanded', open);
}
$('#menu').onclick = () => toggleMenu(!chapters.classList.contains('open'));
$('main').onclick = () => toggleMenu(false);
$('.skip').onclick = event => {
  event.preventDefault();
  $('main').focus();
};

for (const group of new Set(pages.map(page => page.group))) {
  const entries = pages.filter(page => page.group === group);
  const target = entries.length === 1 ? chapters : element('details', '', chapters);
  if (target !== chapters) {
    element('summary', group, target);
    target.open = group === 'Course';
  }
  entries.forEach((page, i) => {
    const link = element('a', page.file === 'index.md' ? 'Overview' : page.title, target);
    if (/^\w+\/\d/.test(page.file)) link.prepend(element('small', String(i + 1).padStart(2, '0')));
    link.href = '#/' + page.file;
    link.onclick = () => toggleMenu(false);
    page.link = link;
  });
}

// Keep ordinary relative links in Markdown usable on GitHub and in this reader.
function decorate(page) {
  for (const link of article.querySelectorAll('a[href]')) {
    const raw = link.getAttribute('href');
    if (/^(https?:|mailto:)/.test(raw)) continue;
    const url = new URL(raw, 'https://docs.invalid/' + page.file);
    const path = url.pathname.slice(1);
    if (catalog.has(path)) link.href = '#/' + path + url.hash;
  }
  const slugs = new Set();
  sections.replaceChildren();
  for (const heading of article.querySelectorAll('h2,h3')) {
    const base = heading.textContent.toLowerCase().trim().replace(/[^\p{L}\p{N}\s_-]/gu, '').replace(/\s/g, '-');
    let id = base;
    let suffix = 0;
    while (slugs.has(id)) id = base + '-' + ++suffix;
    slugs.add(id);
    heading.id = 'section-' + id;
    if (heading.tagName === 'H2') element('a', heading.textContent, sections).href = '#/' + page.file + '#' + id;
  }
  for (const table of article.querySelectorAll('table')) {
    const wrap = element('div', '');
    wrap.className = 'grid';
    table.replaceWith(wrap);
    wrap.append(table);
  }
  for (const pre of article.querySelectorAll('pre')) {
    const code = pre.querySelector('code');
    const bar = element('div', code.className.replace('language-', '').toUpperCase() || 'EXAMPLE');
    const copy = element('button', 'Copy', bar);
    copy.onclick = async () => {
      try {
        await navigator.clipboard.writeText(code.textContent.trimEnd());
        copy.textContent = 'Copied';
      } catch {
        const range = document.createRange();
        range.selectNodeContents(code);
        getSelection().removeAllRanges();
        getSelection().addRange(range);
        copy.textContent = 'Selected';
      }
      setTimeout(() => { copy.textContent = 'Copy'; }, 1800);
    };
    pre.prepend(bar);
  }
  if (page.file === 'index.md') {
    const start = article.querySelector('h1 + p + p + p');
    start.replaceChildren(...start.querySelectorAll('a'));
  }
  const footer = article.lastElementChild;
  const links = footer.querySelectorAll('a');
  if (links.length === 3 && links[0].textContent.includes('Previous')) {
    footer.className = 'pager';
    footer.replaceChildren(links[0], links[2]);
    for (const link of footer.children) {
      const [label, title] = link.textContent.split(' · ');
      link.replaceChildren(element('small', label), title);
    }
  }
}

async function navigate() {
  const ticket = ++revision;
  const [file, section] = location.hash.slice(2).split('#');
  const page = catalog.get(file || 'index.md');
  if (!page) {
    location.replace('#/index.md');
    return;
  }
  if (active !== page) {
    try {
      const body = await read(page);
      if (ticket !== revision) return;
      active?.link.removeAttribute('aria-current');
      active = page;
      page.link.setAttribute('aria-current', 'page');
      if (page.link.closest('details')) page.link.closest('details').open = true;
      if (page.link.offsetTop > chapters.scrollTop + chapters.clientHeight - 80 || page.link.offsetTop < chapters.scrollTop)
        chapters.scrollTop = page.link.offsetTop - 90;
      document.title = page.title + ' · HelpGen';
      article.lang = page.group === 'فارسی' ? 'fa' : 'en';
      article.dir = article.lang === 'fa' ? 'rtl' : 'ltr';
      article.classList.toggle('home', page.file === 'index.md');
      article.innerHTML = md.render(body);
      $('#source').href = source + page.file;
      decorate(page);
    } catch (error) {
      active = undefined;
      article.replaceChildren();
      element('a', 'Open this chapter on GitHub', article).href = source + page.file;
      console.error(error);
      return;
    }
  }
  if (section) {
    const anchor = document.getElementById('section-' + decodeURIComponent(section));
    if (anchor) return anchor.scrollIntoView();
  }
  window.scrollTo(0, 0);
}
window.addEventListener('hashchange', navigate);
navigate();

// Search indexes small Markdown files on demand. No search terms leave the browser.
function search() {
  const query = input.value.toLowerCase().trim();
  const matches = [];
  for (const page of pages) {
    const content = page.text || '';
    const at = content.toLowerCase().indexOf(query);
    const title = page.title.toLowerCase().includes(query);
    if (title || at >= 0) matches.push({ page, title, at, content });
  }
  results.replaceChildren();
  for (const { page, at, content } of matches.sort((a,b) => Number(b.title) - Number(a.title))) {
    const link = element('a', page.title, results);
    link.href = '#/' + page.file;
    link.onclick = () => { dialog.close(); toggleMenu(false); };
    element('small', query && at >= 0 ? content.slice(Math.max(0, at - 42), at + query.length + 76) : page.group, link);
  }
  if (!matches.length) element('p', 'No matches. Try a key such as npc.spawn.', results);
}
async function openSearch() {
  dialog.showModal();
  input.select();
  search();
  await Promise.allSettled(pages.map(async page => {
    if (!page.text) page.text = (await read(page)).replace(/\[([^\]]+)\]\([^)]+\)/g, '$1').replace(/[`|]/g, '').replace(/\s+/g, ' ');
  }));
  search();
}
$('#find').onclick = openSearch;
input.oninput = search;
input.onkeydown = event => {
  if (event.key === 'Enter') {
    event.preventDefault();
    results.querySelector('a')?.click();
  }
};
document.addEventListener('keydown', event => {
  if (event.key === 'Escape') toggleMenu(false);
  if (event.key === '/' && !dialog.open && !event.ctrlKey && !event.metaKey) {
    event.preventDefault();
    openSearch();
  }
});
