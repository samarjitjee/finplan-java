import client from './client';

export function getTransactions(params) {
  return client.get('/transactions', { params });
}

export function createTransaction(data) {
  return client.post('/transactions', data);
}

export function updateTransaction(key, data) {
  return client.put(`/transactions/${key}`, data);
}

export function deleteTransaction(key) {
  return client.delete(`/transactions/${key}`);
}

export function getScheduledTransactions(secureLevel) {
  return client.get('/transactions/scheduled', { params: { secureLevel } });
}

export function deleteScheduledTransaction(key) {
  return client.delete(`/transactions/scheduled/${key}`);
}
