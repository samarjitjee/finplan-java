import {
  useReactTable,
  getCoreRowModel,
  flexRender,
  createColumnHelper,
} from '@tanstack/react-table';

const col = createColumnHelper();

const columns = [
  col.accessor('trDate',         { header: 'Date' }),
  col.accessor('trCategory',     { header: 'Category' }),
  col.accessor('trMode',         { header: 'Mode' }),
  col.accessor('trFromAccount',  { header: 'From Account' }),
  col.accessor('trFromCurrency', { header: 'Curr', size: 50 }),
  col.accessor('trFromAmount',   { header: 'Amount', cell: i => i.getValue()?.toFixed(2) }),
  col.accessor('trFromUnit',     { header: 'Units',  cell: i => i.getValue() || '' }),
  col.accessor('trFromCheck',    { header: 'Check#', cell: i => i.getValue() || '' }),
  col.accessor('trToAccount',    { header: 'To Account' }),
  col.accessor('trToCurrency',   { header: 'Curr', size: 50 }),
  col.accessor('trToAmount',     { header: 'Amount', cell: i => i.getValue()?.toFixed(2) }),
  col.accessor('trToUnit',       { header: 'Units',  cell: i => i.getValue() || '' }),
  col.accessor('trGroup',        { header: 'Group' }),
  col.accessor('trDescription',  { header: 'Description' }),
  col.accessor('attachExist',    { header: '📎', cell: i => i.getValue() ? '📎' : '' }),
  col.display({
    id: 'actions',
    header: '',
    cell: ({ row }) => (
      <span style={{ display: 'flex', gap: '0.25rem' }}>
        <button onClick={() => row.original._onEdit(row.original)}>Edit</button>
        <button onClick={() => row.original._onDelete(row.original.trKey)}>Del</button>
      </span>
    ),
  }),
];

export default function TransactionGrid({ data, onEdit, onDelete }) {
  // Inject callbacks via row data so column defs stay static
  const tableData = data.map(r => ({ ...r, _onEdit: onEdit, _onDelete: onDelete }));

  const table = useReactTable({
    data: tableData,
    columns,
    getCoreRowModel: getCoreRowModel(),
  });

  const thStyle = {
    background: '#3a5f8a',
    color: '#fff',
    padding: '4px 8px',
    textAlign: 'left',
    whiteSpace: 'nowrap',
    fontSize: '0.8rem',
  };
  const tdStyle = {
    padding: '3px 8px',
    borderBottom: '1px solid #ddd',
    fontSize: '0.8rem',
    whiteSpace: 'nowrap',
  };

  return (
    <div style={{ overflowX: 'auto' }}>
      <table style={{ borderCollapse: 'collapse', width: '100%' }}>
        <thead>
          {table.getHeaderGroups().map(hg => (
            <tr key={hg.id}>
              {hg.headers.map(h => (
                <th key={h.id} style={thStyle}>
                  {flexRender(h.column.columnDef.header, h.getContext())}
                </th>
              ))}
            </tr>
          ))}
        </thead>
        <tbody>
          {table.getRowModel().rows.map((row, i) => (
            <tr key={row.id} style={{ background: i % 2 === 0 ? '#fff' : '#f5f8fc' }}>
              {row.getVisibleCells().map(cell => (
                <td key={cell.id} style={tdStyle}>
                  {flexRender(cell.column.columnDef.cell, cell.getContext())}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
      {data.length === 0 && <div style={{ padding: '1rem', color: '#888' }}>No transactions found.</div>}
    </div>
  );
}
