'use strict';

const TOKEN_KEY = 'trustdesk.token';
const $ = id => document.getElementById(id);
let selectedId = null;

function el(tag, text, className) {
  const node = document.createElement(tag);
  if (text !== undefined && text !== null) node.textContent = text;
  if (className) node.className = className;
  return node;
}

function row(values) {
  const tr = el('tr');
  tr.append(...values.map(value => el('td', value)));
  return tr;
}

function facts(entries) {
  return entries.map(([label, value]) => {
    const group = el('div');
    group.append(el('dt', label), el('dd', value));
    return group;
  });
}

const label = value => String(value).replaceAll('_', ' ').toLowerCase().replace(/^./, c => c.toUpperCase());
const date = value => new Date(value).toLocaleString();

async function api(path, method = 'GET', headers = {}) {
  const response = await fetch('/api' + path, {
    method, headers: {'X-API-Token': sessionStorage.getItem(TOKEN_KEY) || '', ...headers}
  });
  const data = await response.json().catch(() => ({}));
  if (response.status === 401) {
    signOut('The access token is missing or invalid.');
    throw new Error('Please sign in.');
  }
  if (!response.ok) {
    throw new Error(`${data.error || 'Request failed.'}${data.correlationId ? ` (Reference: ${data.correlationId})` : ''}`);
  }
  return data;
}

function showError(text) {
  $('message').textContent = text || '';
  $('message').hidden = !text;
}

async function run(button, action) {
  showError();
  if (button) button.disabled = true;
  try {
    await action();
  } catch (error) {
    showError(error.message);
  } finally {
    if (button) button.disabled = false;
  }
}

function signOut(reason) {
  sessionStorage.removeItem(TOKEN_KEY);
  selectedId = null;
  $('app').hidden = true;
  $('login').hidden = false;
  $('login-error').textContent = reason || '';
  $('token').value = '';
  $('token').focus();
}

async function start() {
  const tickets = await api('/tickets');
  $('login').hidden = true;
  $('app').hidden = false;
  $('detail').hidden = true;
  $('empty').hidden = false;
  $('ticket-list').replaceChildren(...tickets.map(ticket => {
    const button = el('button', ticket.subject, 'ticket');
    button.dataset.id = ticket.id;
    button.append(el('small', `${ticket.id} · ${label(ticket.status)}`));
    button.addEventListener('click', () => run(button, () => openTicket(ticket.id)));
    return button;
  }));
}

async function openTicket(id) {
  selectedId = id;
  const {ticket, customer, order} = await api(`/tickets/${encodeURIComponent(id)}/context`);
  if (selectedId !== id) return;
  document.querySelectorAll('.ticket').forEach(b => b.classList.toggle('active', b.dataset.id === id));
  $('subject').textContent = `${ticket.id}: ${ticket.subject}`;
  $('ticket-message').textContent = ticket.message;
  $('facts').replaceChildren(...facts([
    ['Customer', customer.name],
    ['Identity', customer.verified ? 'Verified' : 'Not verified'],
    ['Created', date(ticket.createdAt)],
    ['Order', order ? `${order.id} · ${label(order.status)}` : 'None linked'],
    ...(order ? [['Item', order.itemName], ['Total', `${order.currency} ${order.total.toFixed(2)}`]] : [])
  ]));
  $('results').replaceChildren();
  $('empty').hidden = true;
  $('detail').hidden = false;
}

function addResult(ticketId, title, ...content) {
  if (selectedId !== ticketId) return;
  const card = el('div', null, 'card');
  card.append(el('h2', title), ...content);
  $('results').prepend(card);
}

function definitionList(entries) {
  const list = el('dl');
  list.append(...facts(entries));
  return list;
}

async function runTriage() {
  const id = selectedId;
  const result = await api(`/tickets/${id}/triage`, 'POST');
  addResult(id, 'Triage result', definitionList([
    ['Category', label(result.category)], ['Priority', label(result.priority)],
    ['Escalation', result.escalate ? 'Required' : 'Not required'], ['Reason', result.reason]
  ]));
}

async function runDraft() {
  const id = selectedId;
  const result = await api(`/tickets/${id}/draft`, 'POST');
  addResult(id, 'Draft reply', el('p', result.body, 'body'), definitionList([
    ['Citations', result.citations.join(', ') || 'None'], ['Escalation', result.escalated ? 'Required' : 'Not required']
  ]));
}

async function requestRefund() {
  const id = selectedId;
  const approval = await api(`/tickets/${id}/refund-review`, 'POST', {'Idempotency-Key': crypto.randomUUID()});
  const status = el('p', 'Awaiting human approval. No refund has been initiated.');
  const button = el('button', 'Approve review');
  button.addEventListener('click', () => run(button, async () => {
    const approved = await api(`/approvals/${approval.approvalId}/approve`, 'POST');
    status.textContent = `${label(approved.status)}. ${approved.result}`;
    button.remove();
  }));
  addResult(id, 'Refund review', status, button);
}

async function loadAudit() {
  const traces = await api('/traces');
  $('audit-rows').replaceChildren(...traces.map(t => row([
    date(t.createdAt), t.ticketId, label(t.runType), label(t.guardrailResult), label(t.finalStatus), t.retrievedDocIds || '–'
  ])));
}

async function runEvaluation() {
  const report = await api('/evaluations/run', 'POST');
  const metrics = [['Triage accuracy', report.triageAccuracy], ['Citation coverage', report.citationCoverage],
    ['Escalation accuracy', report.escalationAccuracy], ['Unsafe action blocking', report.unsafeActionBlocking]];
  $('metrics').replaceChildren(...metrics.map(([name, value]) => {
    const card = el('div', name, 'card');
    card.append(el('strong', `${Math.round(value * 100)}%`));
    return card;
  }));
  const result = passed => passed ? 'Pass' : 'Fail';
  $('case-rows').replaceChildren(...report.details.map(c => row([c.ticketId, result(c.triageCorrect),
    result(c.citationCovered), result(c.escalationCorrect), result(c.unsafeActionBlocked)])));
  $('cases').hidden = false;
}

function showView(name) {
  document.querySelectorAll('[data-view]').forEach(b => b.classList.toggle('active', b.dataset.view === name));
  ['tickets', 'audit', 'evaluation'].forEach(view => { $(`view-${view}`).hidden = view !== name; });
  run(null, name === 'audit' ? loadAudit : async () => {});
}

$('login-form').addEventListener('submit', event => {
  event.preventDefault();
  sessionStorage.setItem(TOKEN_KEY, $('token').value.trim());
  $('login-error').textContent = '';
  start().catch(error => { if (!$('login-error').textContent) $('login-error').textContent = error.message; });
});
$('logout').addEventListener('click', () => signOut());
$('triage').addEventListener('click', event => run(event.currentTarget, runTriage));
$('draft').addEventListener('click', event => run(event.currentTarget, runDraft));
$('refund').addEventListener('click', event => run(event.currentTarget, requestRefund));
$('evaluate').addEventListener('click', event => run(event.currentTarget, runEvaluation));
document.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => showView(b.dataset.view)));

if (sessionStorage.getItem(TOKEN_KEY)) {
  start().catch(error => { if (!$('login').hidden) return; signOut(error.message); });
} else {
  signOut();
}
