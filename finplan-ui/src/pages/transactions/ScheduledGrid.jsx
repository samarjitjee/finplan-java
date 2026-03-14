export default function ScheduledGrid({ data, onDelete }) {
  const thStyle = { background: '#5a7a5a', color: '#fff', padding: '4px 8px', fontSize: '0.8rem', textAlign: 'left' };
  const tdStyle = { padding: '3px 8px', borderBottom: '1px solid #ddd', fontSize: '0.8rem' };

  return (
    <div style={{ overflowX: 'auto' }}>
      <table style={{ borderCollapse: 'collapse', width: '100%' }}>
        <thead>
          <tr>
            {['Date','Category','From Account','Curr','Amount','To Account','Curr','Amount','Schedule Name',''].map((h,i) => (
              <th key={i} style={thStyle}>{h}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {data.map((row, i) => (
            <tr key={row.sdKey} style={{ background: i % 2 === 0 ? '#fff' : '#f5faf5' }}>
              <td style={tdStyle}>{row.sdDate}</td>
              <td style={tdStyle}>{row.sdCategory}</td>
              <td style={tdStyle}>{row.sdFromAccount}</td>
              <td style={tdStyle}>{row.sdFromCurrency}</td>
              <td style={tdStyle}>{row.sdFromAmount?.toFixed(2)}</td>
              <td style={tdStyle}>{row.sdToAccount}</td>
              <td style={tdStyle}>{row.sdToCurrency}</td>
              <td style={tdStyle}>{row.sdToAmount?.toFixed(2)}</td>
              <td style={tdStyle}>{row.sdName}</td>
              <td style={tdStyle}>
                <button onClick={() => onDelete(row.sdKey)}>Del</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {data.length === 0 && <div style={{ padding: '0.5rem', color: '#888' }}>No upcoming scheduled transactions.</div>}
    </div>
  );
}
