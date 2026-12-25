import { useEffect, useState } from 'react'
import { api } from './api'

export default function Products({ role }) {
  const [data, setData] = useState({ items: [], totalPages: 0 })
  const [categories, setCategories] = useState([])
  const [suppliers, setSuppliers] = useState([])
  const [q, setQ] = useState('')
  const [page, setPage] = useState(0)
  const [version, setVersion] = useState(0)
  const [editing, setEditing] = useState(null)
  const [error, setError] = useState('')
  const canEdit = role !== 'STAFF'

  useEffect(() => {
    Promise.all([api('categories'), api('suppliers')]).then(
      ([c, s]) => { setCategories(c); setSuppliers(s) },
      (e) => setError(e.message))
  }, [])

  useEffect(() => {
    let stale = false
    api(`products?q=${encodeURIComponent(q)}&page=${page}`).then(
      (d) => {
        if (stale) return
        if (!d.items.length && page > 0) setPage(page - 1)
        else setData(d)
      },
      (e) => setError(e.message))
    return () => { stale = true }
  }, [q, page, version])

  async function save(e) {
    e.preventDefault()
    const form = e.target
    const v = Object.fromEntries(new FormData(form))
    const body = { ...v, supplierId: v.supplierId || null }
    try {
      await api(editing ? `products/${editing.id}` : 'products', editing ? 'PUT' : 'POST', body)
      form.reset()
      setEditing(null)
      setError('')
      setVersion((n) => n + 1)
    } catch (err) { setError(err.message) }
  }

  async function remove(p) {
    if (!window.confirm(`Delete ${p.name}?`)) return
    try {
      await api(`products/${p.id}`, 'DELETE')
      setEditing(null)
      setError('')
      setVersion((n) => n + 1)
    } catch (err) { setError(err.message) }
  }

  const options = (list) => list.map((x) => <option key={x.id} value={x.id}>{x.name}</option>)

  return (
    <section>
      {canEdit && (
        <form className="row" onSubmit={save} key={editing?.id ?? 'new'}>
          <label>SKU<input name="sku" required maxLength={50} defaultValue={editing?.sku} /></label>
          <label>Name<input name="name" required maxLength={150} defaultValue={editing?.name} /></label>
          <label>Category
            <select name="categoryId" required defaultValue={editing?.categoryId ?? ''}>
              <option value="">Choose</option>{options(categories)}
            </select>
          </label>
          <label>Supplier
            <select name="supplierId" defaultValue={editing?.supplierId ?? ''}>
              <option value="">None</option>{options(suppliers)}
            </select>
          </label>
          <label>Price<input name="price" type="number" min="0" step="0.01" required
            defaultValue={editing?.price} /></label>
          <label>Reorder level<input name="reorderLevel" type="number" min="0" required
            defaultValue={editing?.reorderLevel ?? 0} /></label>
          <button>{editing ? 'Save changes' : 'Add product'}</button>
          {editing && <button type="button" onClick={() => setEditing(null)}>Cancel</button>}
        </form>
      )}
      {error && <p role="alert">{error}</p>}
      <input type="search" placeholder="Search name or SKU" aria-label="Search products"
        value={q} onChange={(e) => { setQ(e.target.value); setPage(0) }} />
      <div className="scroll">
        <table>
          <thead><tr><th>SKU</th><th>Name</th><th>Category</th><th>Price</th><th>Reorder at</th><th /></tr></thead>
          <tbody>
            {data.items.map((p) => (
              <tr key={p.id}>
                <td>{p.sku}</td><td>{p.name}</td><td>{p.category}</td>
                <td>₹{p.price}</td><td>{p.reorderLevel}</td>
                <td>
                  {canEdit && <button onClick={() => setEditing(p)}>Edit</button>}
                  {role === 'ADMIN' && <button onClick={() => remove(p)}>Delete</button>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {data.items.length === 0 && <p>No products found.</p>}
      <p>
        <button disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
        <button disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Next</button>
      </p>
    </section>
  )
}