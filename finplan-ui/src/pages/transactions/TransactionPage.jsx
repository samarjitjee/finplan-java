import { useState, useEffect, useCallback } from 'react';
import TransactionGrid from './TransactionGrid';
import TransactionForm from './TransactionForm';
import ScheduledGrid from './ScheduledGrid';
import FilterPanel from './FilterPanel';
import { getTransactions, deleteTransaction, getScheduledTransactions, deleteScheduledTransaction } from '../../api/transactions';
import dayjs from 'dayjs';

const SECURE_LEVEL = 1; // hardcoded until auth is wired up
const PAGE_SIZE = 50;

const defaultFilter = {
  fromDate: dayjs().subtract(6, 'month').format('YYYY-MM-DD'),
  toDate:   dayjs().add(1, 'year').format('YYYY-MM-DD'),
  accounts:     [],
  categories:   [],
  currencies:   [],
  modes:        [],
  amountLow:    -9999999.99,
  amountHigh:    99999999.99,
  checkLow:      0,
  checkHigh:     9999999,
  checksNa:      true,
  group:        '%',
  description:  '%',
  attachmentOnly: false,
};

export default function TransactionPage() {
  const [transactions, setTransactions]   = useState([]);
  const [totalCount,   setTotalCount]     = useState(0);
  const [page,         setPage]           = useState(0);
  const [filter,       setFilter]         = useState(defaultFilter);
  const [filterOpen,   setFilterOpen]     = useState(false);
  const [editRow,      setEditRow]        = useState(null);   // row being edited
  const [scheduled,    setScheduled]      = useState([]);
  const [loading,      setLoading]        = useState(false);
  const [error,        setError]          = useState(null);

  const loadTransactions = useCallback(async (pg, flt) => {
    setLoading(true);
    setError(null);
    try {
      const params = {
        page: pg,
        size: PAGE_SIZE,
        secureLevel: SECURE_LEVEL,
        ...flt,
        // lists need to be repeated params — axios serialises arrays correctly
      };
      const res = await getTransactions(params);
      setTransactions(res.data.data);
      setTotalCount(res.data.totalCount);
    } catch (e) {
      setError('Failed to load transactions: ' + e.message);
    } finally {
      setLoading(false);
    }
  }, []);

  const loadScheduled = useCallback(async () => {
    try {
      const res = await getScheduledTransactions(SECURE_LEVEL);
      setScheduled(res.data);
    } catch {
      // non-critical — swallow
    }
  }, []);

  useEffect(() => {
    loadTransactions(page, filter);
    loadScheduled();
  }, [page, filter, loadTransactions, loadScheduled]);

  const handleSaved = () => {
    setEditRow(null);
    loadTransactions(page, filter);
    loadScheduled();
  };

  const handleDelete = async (key) => {
    if (!window.confirm('Delete this transaction?')) return;
    await deleteTransaction(key);
    loadTransactions(page, filter);
  };

  const handleDeleteScheduled = async (key) => {
    if (!window.confirm('Delete this scheduled transaction?')) return;
    await deleteScheduledTransaction(key);
    loadScheduled();
  };

  const handleApplyFilter = (newFilter) => {
    setFilter(newFilter);
    setPage(0);
    setFilterOpen(false);
  };

  return (
    <div style={{ padding: '1rem', fontFamily: 'sans-serif' }}>
      <h2 style={{ marginBottom: '0.5rem' }}>Transactions</h2>

      {error && <div style={{ color: 'red', marginBottom: '0.5rem' }}>{error}</div>}

      {/* Entry / edit form */}
      <TransactionForm
        secureLevel={SECURE_LEVEL}
        editRow={editRow}
        onSaved={handleSaved}
        onCancel={() => setEditRow(null)}
      />

      <hr style={{ margin: '1rem 0' }} />

      {/* Filter bar */}
      <div style={{ display: 'flex', gap: '0.5rem', marginBottom: '0.5rem', alignItems: 'center' }}>
        <button onClick={() => setFilterOpen(true)}>Set Filter</button>
        <button onClick={() => { setFilter(defaultFilter); setPage(0); }}>Clear Filter</button>
        <span style={{ color: '#666', fontSize: '0.85rem' }}>
          {totalCount} records &nbsp;|&nbsp; Page {page + 1} of {Math.ceil(totalCount / PAGE_SIZE) || 1}
        </span>
      </div>

      {filterOpen && (
        <FilterPanel
          initialFilter={filter}
          secureLevel={SECURE_LEVEL}
          onApply={handleApplyFilter}
          onClose={() => setFilterOpen(false)}
        />
      )}

      {/* Transaction grid */}
      {loading ? (
        <div>Loading…</div>
      ) : (
        <TransactionGrid
          data={transactions}
          onEdit={(row) => setEditRow(row)}
          onDelete={(key) => handleDelete(key)}
        />
      )}

      {/* Pagination */}
      <div style={{ display: 'flex', gap: '0.5rem', marginTop: '0.5rem' }}>
        <button disabled={page === 0} onClick={() => setPage(p => p - 1)}>← Prev</button>
        <button disabled={(page + 1) * PAGE_SIZE >= totalCount} onClick={() => setPage(p => p + 1)}>Next →</button>
      </div>

      <hr style={{ margin: '1.5rem 0' }} />

      {/* Scheduled transactions */}
      <h3>Upcoming Scheduled Transactions</h3>
      <ScheduledGrid data={scheduled} onDelete={handleDeleteScheduled} />
    </div>
  );
}
