import { useEffect, useState } from 'react'
import { api } from './api'

export default function Sales({ role }) {
  const [sales, setSales] = useState([])
  const [products, setProducts] = useState([])
  const [error, setError] = useState('')
  const canEdit = role !== 'STAFF'

  const load = () => api('sales').then(setSales)
  useEffect(() => {
    Promise.all([load(), api('products?size=100').then((p) => setProducts(p.items))])
      .catch((e) => setError(e.message))
  }, [])

  async function send(e, path, body) {
    e.preventDefault()
    const form = e.currentTarget
    const values = form.tagName === 'FORM' ? Object.fromEntries(new FormData(form)) : {}
    try {
      await api(path, 'POST', body?.(values))
      form.reset?.()
      setError('')
      await load()
    } catch (err) { setError(err.message) }
  }

  return (
    <section>
      {error && <p role="alert">{error}</p>}
      <h2>New sale</h2>
      <form className="row" onSubmit={(e) => send(e, 'sales', (v) => ({
        customer: v.customer, items: [{ productId: v.productId, quantity: v.quantity }] }))}>
        <label>Customer<input name="customer" required maxLength={150} /></label>
        <label>Product<select name="productId" required>
          <option value="">Choose</option>
          {products.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
        </select></label>
        <label>Quantity<input name="quantity" type="number" min="1" required /></label>
        <button>Sell</button>
      </form>
      <h2>Sales</h2>
      {sales.map((s) => (
        <div key={s.id}>
          <h3>#{s.id} {s.customer}: {s.status.replace('_', ' ').toLowerCase()}</h3>
          {canEdit && s.status === 'COMPLETED' &&
            <button onClick={(e) => send(e, `sales/${s.id}/cancel`)}>Cancel sale</button>}
          {s.items.map((i) => (
            <div key={i.id}>
              <p>{i.product} ({i.batch}): sold {i.quantity} at ₹{i.unitPrice}, returned {i.returned}</p>
              {canEdit && s.status !== 'CANCELLED' && i.returned < i.quantity && (
                <form className="row" onSubmit={(e) => send(e, `sales/${s.id}/items/${i.id}/return`,
                  (v) => v)}>
                  <label>Return quantity<input name="quantity" type="number" min="1"
                    max={i.quantity - i.returned} required /></label>
                  <button>Return</button>
                </form>
              )}
            </div>
          ))}
        </div>
      ))}
    </section>
  )
}