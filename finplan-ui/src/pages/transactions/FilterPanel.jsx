import { useState, useEffect } from 'react';
import { getAccounts, getCategories, getCurrencies, getModes } from '../../api/reference';
import dayjs from 'dayjs';

const overlayStyle = {
  position: 'fixed', inset: 0, background: 'rgba(0,0,0,0.4)',
  display: 'flex', alignItems: 'flex-start', justifyContent: 'center',
  paddingTop: '2rem', zIndex: 1000,
};
const panelStyle = {
  background: '#fff', borderRadius: 8, padding: '1.5rem',
  width: 700, maxHeight: '85vh', overflowY: 'auto', boxShadow: '0 4px 24px rgba(0,0,0,0.2)',
};
const rowStyle   = { display: 'flex', gap: '1rem', marginBottom: '0.75rem', alignItems: 'flex-start' };
const labelStyle = { fontWeight: 'bold', fontSize: '0.82rem', minWidth: 120 };
const inputStyle = { fontSize: '0.82rem', padding: '2px 4px', width: 130 };

function CheckList({ items, selected, onChange }) {
  const toggle = (item) => {
    onChange(selected.includes(item) ? selected.filter(x => x !== item) : [...selected, item]);
  };
  return (
    <div style={{ border: '1px solid #ccc', borderRadius: 4, padding: '4px', maxHeight: 120, overflowY: 'auto', fontSize: '0.8rem' }}>
      {items.map(item => (
        <label key={item} style={{ display: 'block' }}>
          <input type="checkbox" checked={selected.includes(item)} onChange={() => toggle(item)} /> {item}
        </label>
      ))}
    </div>
  );
}

export default function FilterPanel({ initialFilter, secureLevel, onApply, onClose }) {
  const [filter, setFilter] = useState({ ...initialFilter });
  const [allAccounts,   setAllAccounts]   = useState([]);
  const [allCategories, setAllCategories] = useState([]);
  const [allCurrencies, setAllCurrencies] = useState([]);
  const [allModes,      setAllModes]      = useState([]);

  useEffect(() => {
    getAccounts(secureLevel).then(r => setAllAccounts(r.data.map(a => a.am_name)));
    getCategories(secureLevel).then(r => setAllCategories(r.data.map(c => c.cm_name)));
    getCurrencies().then(r => setAllCurrencies(r.data));
    getModes().then(r => setAllModes(r.data));
  }, [secureLevel]);

  const set = (key, val) => setFilter(f => ({ ...f, [key]: val }));

  return (
    <div style={overlayStyle} onClick={onClose}>
      <div style={panelStyle} onClick={e => e.stopPropagation()}>
        <h4 style={{ margin: '0 0 1rem' }}>Transaction Filter</h4>

        <div style={rowStyle}>
          <label style={labelStyle}>Date range</label>
          <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center' }}>
            <input type="date" style={inputStyle} value={filter.fromDate} onChange={e => set('fromDate', e.target.value)} />
            <span>to</span>
            <input type="date" style={inputStyle} value={filter.toDate} onChange={e => set('toDate', e.target.value)} />
          </div>
        </div>

        <div style={rowStyle}>
          <label style={labelStyle}>Accounts</label>
          <div style={{ flex: 1 }}>
            <div style={{ display: 'flex', gap: '0.25rem', marginBottom: '0.25rem' }}>
              <button onClick={() => set('accounts', allAccounts)}>All</button>
              <button onClick={() => set('accounts', [])}>None</button>
            </div>
            <CheckList items={allAccounts} selected={filter.accounts || []} onChange={v => set('accounts', v)} />
          </div>
        </div>

        <div style={rowStyle}>
          <label style={labelStyle}>Categories</label>
          <div style={{ flex: 1 }}>
            <div style={{ display: 'flex', gap: '0.25rem', marginBottom: '0.25rem' }}>
              <button onClick={() => set('categories', allCategories)}>All</button>
              <button onClick={() => set('categories', [])}>None</button>
            </div>
            <CheckList items={allCategories} selected={filter.categories || []} onChange={v => set('categories', v)} />
          </div>
        </div>

        <div style={rowStyle}>
          <label style={labelStyle}>Currencies</label>
          <div style={{ flex: 1 }}>
            <div style={{ display: 'flex', gap: '0.25rem', marginBottom: '0.25rem' }}>
              <button onClick={() => set('currencies', allCurrencies)}>All</button>
              <button onClick={() => set('currencies', [])}>None</button>
            </div>
            <CheckList items={allCurrencies} selected={filter.currencies || []} onChange={v => set('currencies', v)} />
          </div>
        </div>

        <div style={rowStyle}>
          <label style={labelStyle}>Modes</label>
          <div style={{ flex: 1 }}>
            <div style={{ display: 'flex', gap: '0.25rem', marginBottom: '0.25rem' }}>
              <button onClick={() => set('modes', allModes)}>All</button>
              <button onClick={() => set('modes', [])}>None</button>
            </div>
            <CheckList items={allModes} selected={filter.modes || []} onChange={v => set('modes', v)} />
          </div>
        </div>

        <div style={rowStyle}>
          <label style={labelStyle}>Amount range</label>
          <input type="number" style={inputStyle} value={filter.amountLow}  onChange={e => set('amountLow',  parseFloat(e.target.value))} />
          <span>to</span>
          <input type="number" style={inputStyle} value={filter.amountHigh} onChange={e => set('amountHigh', parseFloat(e.target.value))} />
        </div>

        <div style={rowStyle}>
          <label style={labelStyle}>Check # range</label>
          <input type="number" style={inputStyle} value={filter.checkLow}  onChange={e => set('checkLow',  parseInt(e.target.value))} />
          <span>to</span>
          <input type="number" style={inputStyle} value={filter.checkHigh} onChange={e => set('checkHigh', parseInt(e.target.value))} />
          <label style={{ fontSize: '0.8rem' }}>
            <input type="checkbox" checked={filter.checksNa} onChange={e => set('checksNa', e.target.checked)} /> incl. N/A
          </label>
        </div>

        <div style={rowStyle}>
          <label style={labelStyle}>Group</label>
          <input style={{ ...inputStyle, width: 200 }} value={filter.group} onChange={e => set('group', e.target.value)} />
        </div>

        <div style={rowStyle}>
          <label style={labelStyle}>Description</label>
          <input style={{ ...inputStyle, width: 200 }} value={filter.description} onChange={e => set('description', e.target.value)} />
        </div>

        <div style={rowStyle}>
          <label style={labelStyle}>Attachments only</label>
          <input type="checkbox" checked={filter.attachmentOnly} onChange={e => set('attachmentOnly', e.target.checked)} />
        </div>

        <div style={{ display: 'flex', gap: '0.5rem', marginTop: '1rem' }}>
          <button onClick={() => onApply(filter)} style={{ background: '#3a5f8a', color: '#fff', padding: '4px 20px' }}>
            Apply
          </button>
          <button onClick={onClose}>Cancel</button>
        </div>
      </div>
    </div>
  );
}
