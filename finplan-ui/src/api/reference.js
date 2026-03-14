import client from './client';

export function getCategories(secureLevel) {
  return client.get('/categories', { params: { secureLevel } });
}

/** mode + direction = cascaded (entry form). No mode/direction = all active (filter). */
export function getAccounts(secureLevel, mode, direction) {
  return client.get('/accounts', { params: { secureLevel, mode, direction } });
}

export function getAccountCurrencyInfo(accountName) {
  return client.get(`/accounts/${accountName}/currency`);
}

export function getOpenChecks(accountName) {
  return client.get(`/accounts/${accountName}/checks`);
}

export function getModes() {
  return client.get('/modes');
}

export function getCurrencies() {
  return client.get('/currencies');
}
