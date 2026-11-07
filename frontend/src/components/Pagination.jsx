// Prev / Next controls for server-paginated lists ({ page, size, totalElements, totalPages }).
export default function Pagination({ data, onPage }) {
  if (!data || data.totalElements === 0) return null
  const from = data.page * data.size + 1
  const to = Math.min((data.page + 1) * data.size, data.totalElements)
  return (
    <nav className="pager" aria-label="Pagination">
      <span className="muted small">{from}–{to} of {data.totalElements}</span>
      <div>
        <button className="btn btn-outline btn-sm" disabled={data.page <= 0} onClick={() => onPage(data.page - 1)}>← Previous</button>
        <span className="pager-n">Page {data.page + 1} / {Math.max(1, data.totalPages)}</span>
        <button className="btn btn-outline btn-sm" disabled={data.page + 1 >= data.totalPages} onClick={() => onPage(data.page + 1)}>Next →</button>
      </div>
    </nav>
  )
}
