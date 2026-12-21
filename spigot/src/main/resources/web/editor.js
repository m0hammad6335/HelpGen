'use strict';
const fields = document.querySelector('#fields');
if (fields) {
  const form = fields.closest('form');
  const save = form.querySelector('[value=fields]');
  const cards = [...fields.querySelectorAll('.field')];
  const values = card => [...card.querySelectorAll('[data-field]')].map(control => control.value);
  const original = new Map(cards.map(card => [card, JSON.stringify(values(card))]));
  const dirty = new Set();

  function changed(card) {
    if (JSON.stringify(values(card)) === original.get(card)) dirty.delete(card);
    else dirty.add(card);
    card.classList.toggle('dirty', dirty.has(card));
    document.querySelector('#count').textContent = dirty.size + (dirty.size === 1 ? ' change' : ' changes');
    save.disabled = !dirty.size;
  }

  fields.addEventListener('input', event => changed(event.target.closest('.field')));
  fields.addEventListener('click', event => {
    const button = event.target.closest('button');
    if (!button) return;
    const card = button.closest('.field');
    const row = button.closest('.row');
    if (button.hasAttribute('data-add')) {
      const rows = card.querySelector('.rows');
      rows.append(card.querySelector('template').content.cloneNode(true));
      rows.lastElementChild.querySelector('[data-field]').focus();
    } else if (button.hasAttribute('data-remove')) row.remove();
    else if (button.hasAttribute('data-up') && row.previousElementSibling) row.previousElementSibling.before(row);
    else if (button.hasAttribute('data-down') && row.nextElementSibling) row.nextElementSibling.after(row);
    changed(card);
  });
  document.querySelector('#filter').oninput = event => {
    const query = event.target.value.trim().toLowerCase();
    for (const card of cards) card.hidden = ![card.dataset.path, ...values(card)].join(' ').toLowerCase().includes(query);
  };
  form.addEventListener('formdata', event => {
    let n = 0;
    for (const card of dirty) {
      event.formData.append('path' + n, card.dataset.path);
      values(card).forEach((value,i) => event.formData.append('value' + n + '_' + i, value));
      n++;
    }
  });
  for (const other of document.forms) {
    if (other !== form) other.addEventListener('submit', event => {
      if (dirty.size && !confirm('Leave this section and discard unsaved field changes?')) event.preventDefault();
    });
  }
}
