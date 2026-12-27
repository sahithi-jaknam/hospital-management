import EmptyState from './EmptyState.jsx'

/**
 * columns: [{ key, header, render?: (row) => node }]. Rows need an id.
 * On phones each row becomes a small card.
 */
export default function Table({ columns, rows, emptyTitle = 'Nothing here yet', emptyMessage, emptyIcon }) {
  if (rows.length === 0) {
    return <EmptyState icon={emptyIcon} title={emptyTitle} message={emptyMessage} />
  }
  return (
    <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>
            {columns.map((c) => (
              <th key={c.key} scope="col">
                {c.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              {columns.map((c) => (
                <td key={c.key} data-label={c.header}>
                  {c.render ? c.render(row) : row[c.key]}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
