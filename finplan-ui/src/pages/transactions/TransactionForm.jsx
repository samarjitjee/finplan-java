import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { getCategories, getAccounts, getAccountCurrencyInfo, getOpenChecks, getModes } from '../../api/reference';
import { createTransaction, updateTransaction } from '../../api/transactions';
import dayjs from 'dayjs';

const labelStyle  = { display: 'inline-block', width: 110, fontWeight: 'bold', fontSize: '0.82rem' };
const inputStyle  = { width: 150, fontSize: '0.82rem', padding: '2px 4px' };
const selectStyle = { width: 158, fontSize: '0.82rem', padding: '2px 4px' };
const rowStyle    = { display: 'flex', alignItems: 'center', gap: '0.5rem', marginBottom: '0.3rem' };

export default function TransactionForm({ secureLevel, editRow, onSaved, onCancel }) {
  const { register, handleSubmit, watch, setValue, reset, formState: { errors } } = useForm({
    defaultValues: {
      trDate:         dayjs().format('YYYY-MM-DD'),
      trCategory:     '',
      trMode:         '',
      trFromAccount:  '',
      trFromAmount:   '',
      trFromUnit:     '',
      trFromCheck:    '',
      trToAccount:    '',
      trToAmount:     '',
      trToUnit:       '',
      trDescription:  '',
      trGroup:        '',
      splitEnabled:   false,
      splitMonths:    2,
    },
  });

  const [categories,   setCategories]   = useState([]);
  const [modes,        setModes]        = useState([]);
  const [fromAccounts, setFromAccounts] = useState([]);
  const [toAccounts,   setToAccounts]   = useState([]);
  const [fromCurrency, setFromCurrency] = useState('');
  const [toCurrency,   setToCurrency]   = useState('');
  const [openChecks,   setOpenChecks]   = useState([]);
  const [submitting,   setSubmitting]   = useState(false);
  const [errorMsg,     setErrorMsg]     = useState('');

  const watchMode        = watch('trMode');
  const watchFromAccount = watch('trFromAccount');
  const watchToAccount   = watch('trToAccount');
  const watchSplit       = watch('splitEnabled');

  // Load categories once
  useEffect(() => {
    getCategories(secureLevel).then(r => setCategories(r.data));
  }, [secureLevel]);

  // When mode changes, reload from/to accounts
  useEffect(() => {
    if (!watchMode) { setFromAccounts([]); setToAccounts([]); return; }
    getAccounts(secureLevel, watchMode, 'Out').then(r => setFromAccounts(r.data));
    getAccounts(secureLevel, watchMode, 'In').then(r => setToAccounts(r.data));
  }, [watchMode, secureLevel]);

  // When from-account changes, get currency + open checks
  useEffect(() => {
    if (!watchFromAccount) { setFromCurrency(''); setOpenChecks([]); return; }
    getAccountCurrencyInfo(watchFromAccount).then(r => setFromCurrency(r.data.am_currency || ''));
    if (watchMode === 'Check') {
      getOpenChecks(watchFromAccount).then(r => setOpenChecks(r.data));
    }
  }, [watchFromAccount, watchMode]);

  // When to-account changes, get currency
  useEffect(() => {
    if (!watchToAccount) { setToCurrency(''); return; }
    getAccountCurrencyInfo(watchToAccount).then(r => setToCurrency(r.data.am_currency || ''));
  }, [watchToAccount]);

  // Pre-fill form when editing a row
  useEffect(() => {
    if (!editRow) { reset({ trDate: dayjs().format('YYYY-MM-DD'), splitEnabled: false, splitMonths: 2 }); return; }
    reset({
      trDate:        editRow.trDate,
      trCategory:    editRow.trCategory,
      trMode:        editRow.trMode,
      trFromAccount: editRow.trFromAccount,
      trFromAmount:  editRow.trFromAmount,
      trFromUnit:    editRow.trFromUnit || '',
      trFromCheck:   editRow.trFromCheck || '',
      trToAccount:   editRow.trToAccount,
      trToAmount:    editRow.trToAmount,
      trToUnit:      editRow.trToUnit || '',
      trDescription: editRow.trDescription || '',
      trGroup:       editRow.trGroup || '',
      splitEnabled:  false,
      splitMonths:   2,
    });
  }, [editRow, reset]);

  const onSubmit = async (data) => {
    setSubmitting(true);
    setErrorMsg('');
    try {
      const payload = {
        ...data,
        trFromAmount:  parseFloat(data.trFromAmount)  || 0,
        trToAmount:    parseFloat(data.trToAmount)    || 0,
        trFromUnit:    parseFloat(data.trFromUnit)    || 0,
        trToUnit:      parseFloat(data.trToUnit)      || 0,
        trFromCheck:   data.trFromCheck ? parseInt(data.trFromCheck) : null,
        splitMonths:   data.splitEnabled ? parseInt(data.splitMonths) : null,
      };
      if (editRow) {
        await updateTransaction(editRow.trKey, payload);
      } else {
        await createTransaction(payload);
      }
      onSaved();
    } catch (e) {
      setErrorMsg('Error saving: ' + (e.response?.data?.message || e.message));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit(onSubmit)} style={{ background: '#f0f4f8', padding: '0.75rem', borderRadius: 6 }}>
      <h4 style={{ margin: '0 0 0.5rem' }}>{editRow ? '✏️ Edit Transaction' : '➕ Add Transaction'}</h4>

      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0 2rem' }}>
        {/* Column 1 */}
        <div>
          <div style={rowStyle}>
            <label style={labelStyle}>Date</label>
            <input type="date" style={inputStyle} {...register('trDate', { required: true })} />
          </div>
          <div style={rowStyle}>
            <label style={labelStyle}>Category</label>
            <select style={selectStyle} {...register('trCategory', { required: true })}>
              <option value="">-- select --</option>
              {categories.map(c => <option key={c.cm_name} value={c.cm_name}>{c.cm_name}</option>)}
            </select>
          </div>
          <div style={rowStyle}>
            <label style={labelStyle}>Mode</label>
            <select style={selectStyle} {...register('trMode', { required: true })}>
              <option value="">-- select --</option>
              {modes.map(m => <option key={m} value={m}>{m}</option>)}
            </select>
          </div>
          <div style={rowStyle}>
            <label style={labelStyle}>Description</label>
            <input style={{ ...inputStyle, width: 250 }} {...register('trDescription')} />
          </div>
          <div style={rowStyle}>
            <label style={labelStyle}>Group</label>
            <input style={inputStyle} {...register('trGroup')} />
          </div>
        </div>

        {/* Column 2 — From */}
        <div>
          <div style={rowStyle}>
            <label style={labelStyle}>From Account</label>
            <select style={selectStyle} {...register('trFromAccount')}>
              <option value="">-- none --</option>
              {fromAccounts.map(a => <option key={a.am_name} value={a.am_name}>{a.am_name}</option>)}
            </select>
            <span style={{ fontSize: '0.8rem', color: '#555', minWidth: 40 }}>{fromCurrency}</span>
          </div>
          <div style={rowStyle}>
            <label style={labelStyle}>From Amount</label>
            <input style={inputStyle} {...register('trFromAmount')} />
          </div>
          <div style={rowStyle}>
            <label style={labelStyle}>From Units</label>
            <input style={inputStyle} {...register('trFromUnit')} />
          </div>
          {watchMode === 'Check' && (
            <div style={rowStyle}>
              <label style={labelStyle}>Check #</label>
              <select style={selectStyle} {...register('trFromCheck')}>
                <option value="">-- select --</option>
                {openChecks.map(c => <option key={c} value={c}>{c}</option>)}
              </select>
            </div>
          )}
        </div>

        {/* Column 3 — To */}
        <div>
          <div style={rowStyle}>
            <label style={labelStyle}>To Account</label>
            <select style={selectStyle} {...register('trToAccount')}>
              <option value="">-- none --</option>
              {toAccounts.map(a => <option key={a.am_name} value={a.am_name}>{a.am_name}</option>)}
            </select>
            <span style={{ fontSize: '0.8rem', color: '#555', minWidth: 40 }}>{toCurrency}</span>
          </div>
          <div style={rowStyle}>
            <label style={labelStyle}>To Amount</label>
            <input style={inputStyle} {...register('trToAmount')} />
          </div>
          <div style={rowStyle}>
            <label style={labelStyle}>To Units</label>
            <input style={inputStyle} {...register('trToUnit')} />
          </div>
        </div>

        {/* Column 4 — Split */}
        <div>
          <div style={rowStyle}>
            <label style={labelStyle}>Split months</label>
            <input type="checkbox" {...register('splitEnabled')} />
          </div>
          {watchSplit && (
            <div style={rowStyle}>
              <label style={labelStyle}>No. of months</label>
              <input type="number" min={2} max={9} style={{ ...inputStyle, width: 60 }} {...register('splitMonths')} />
            </div>
          )}
        </div>
      </div>

      {errorMsg && <div style={{ color: 'red', marginTop: '0.3rem' }}>{errorMsg}</div>}

      <div style={{ marginTop: '0.5rem', display: 'flex', gap: '0.5rem' }}>
        <button type="submit" disabled={submitting} style={{ background: '#3a5f8a', color: '#fff', padding: '4px 16px' }}>
          {submitting ? 'Saving…' : editRow ? 'Update' : 'Add'}
        </button>
        {editRow && <button type="button" onClick={onCancel}>Cancel</button>}
      </div>
    </form>
  );
}
