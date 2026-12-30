import { useEffect, useState } from 'react'
import { api } from './api'

export default function Stock({ role }) {
  const [products, setProducts] = useState([])
  const [batches, setBatches] = useState([])
  const [history, setHistory] = useState([])
  const [error, setError] = useState('')
  const canEdit = role !== 'STAFF'

  async function load() {
    const [p, b, h] = await Promise.all(
      [api('products?size=100'), api('stock/batches'), api('stock/movements')])
    setProducts(p.items); setBatches(b); setHistory(h)
  }
  useEffect(() => { load().catch((e) => setError(e.message)) }, [])

  async function send(e, path, body) {
    e.preventDefault()
    const form = e.target
    try {
      await api(path, 'POST', body(Object.fromEntries(new FormData(form))))
      form.reset()
      setError('')
      await load()
    } catch (err) { setError(err.message) }
  }

  return (
    <section>
      {error && <p role="alert">{error}</p>}
      {canEdit && <>
        <h2>Add opening stock</h2>
        <form className="row" onSubmit={(e) => send(e, 'stock/batches',
          (v) => ({ ...v, expiryDate: v.expiryDate || null }))}>
          <label>Product<select name="productId" required>
            <option value="">Choose</option>
            {products.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
          </select></label>
          <label>Batch number<input name="batchNumber" required maxLength={60} /></label>
          <label>Expiry date<input name="expiryDate" type="date" /></label>
          <label>Quantity<input name="quantity" type="number" min="1" required /></label>
          <button>Add stock</button>
        </form>
        <h2>Adjust stock</h2>
        <form className="row" onSubmit={(e) => send(e, `stock/batches/${e.target.batch.value}/adjust`,
          (v) => ({ change: v.change, reason: v.reason }))}>
          <label>Batch<select name="batch" required>
            <option value="">Choose</option>
            {batches.map((b) => <option key={b.id} value={b.id}>{b.product}, {b.batchNumber}</option>)}
          </select></label>
          <label>Change (+ or -)<input name="change" type="number" required /></label>
          <label>Reason<input name="reason" required maxLength={255} /></label>
          <button>Save adjustment</button>
        </form>
      </>}
      <h2>Current stock</h2>
      <div className="scroll"><table>
        <thead><tr><th>Product</th><th>Batch</th><th>Expiry</th><th>Quantity</th></tr></thead>
        <tbody>{batches.map((b) => (
          <tr key={b.id}><td>{b.product}</td><td>{b.batchNumber}</td><td>{b.expiryDate}</td><td>{b.quantity}</td></tr>
        ))}</tbody>
      </table></div>
      <h2>Latest movements</h2>
      <div className="scroll"><table>
        <thead><tr><th>When</th><th>Product</th><th>Batch</th><th>Change</th><th>Reason</th><th>By</th></tr></thead>
        <tbody>{history.map((m) => (
          <tr key={m.id}><td>{new Date(m.at).toLocaleString()}</td><td>{m.product}</td>
            <td>{m.batchNumber}</td><td>{m.change}</td><td>{m.reason}</td><td>{m.by}</td></tr>
        ))}</tbody>
      </table></div>
    </section>
  )
}