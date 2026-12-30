import { useEffect, useState } from 'react'
import { api } from './api'

export default function Purchases({ role }) {
  const [orders, setOrders] = useState([])
  const [suppliers, setSuppliers] = useState([])
  const [products, setProducts] = useState([])
  const [lines, setLines] = useState([])
  const [error, setError] = useState('')
  const canEdit = role !== 'STAFF'

  const load = () => api('purchases').then(setOrders)
  useEffect(() => {
    Promise.all([load(), api('suppliers').then(setSuppliers),
      api('products?size=100').then((p) => setProducts(p.items))])
      .catch((e) => setError(e.message))
  }, [])

  async function run(action) {
    try {
      await action()
      setError('')
      await load()
    } catch (err) { setError(err.message) }
  }

  function addLine(e) {
    e.preventDefault()
    const form = e.target
    setLines([...lines, Object.fromEntries(new FormData(form))])
    form.reset()
  }

  function create(e) {
    e.preventDefault()
    const supplierId = e.target.supplierId.value
    run(async () => {
      await api('purchases', 'POST', { supplierId, items: lines })
      setLines([])
    })
  }

  function receive(e, order, item) {
    e.preventDefault()
    const form = e.target
    const v = Object.fromEntries(new FormData(form))
    run(async () => {
      await api(`purchases/${order.id}/items/${item.id}/receive`, 'POST',
        { ...v, expiryDate: v.expiryDate || null })
      form.reset()
    })
  }

  const name = (id) => products.find((p) => String(p.id) === id)?.name

  return (
    <section>
      {error && <p role="alert">{error}</p>}
      {canEdit && <>
        <h2>New purchase order</h2>
        <form className="row" onSubmit={addLine}>
          <label>Product<select name="productId" required>
            <option value="">Choose</option>
            {products.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
          </select></label>
          <label>Quantity<input name="quantity" type="number" min="1" required /></label>
          <label>Unit cost<input name="unitCost" type="number" min="0" step="0.01" required /></label>
          <button>Add line</button>
        </form>
        <ul>{lines.map((l, i) => (
          <li key={i}>{name(l.productId)}: {l.quantity} at ₹{l.unitCost}{' '}
            <button onClick={() => setLines(lines.filter((_, n) => n !== i))}>Remove</button></li>
        ))}</ul>
        <form className="row" onSubmit={create}>
          <label>Supplier<select name="supplierId" required>
            <option value="">Choose</option>
            {suppliers.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
          </select></label>
          <button disabled={!lines.length}>Create draft</button>
        </form>
      </>}
      <h2>Orders</h2>
      {orders.map((o) => (
        <div key={o.id}>
          <h3>#{o.id} {o.supplier}: {o.status.replace('_', ' ').toLowerCase()}</h3>
          {canEdit && o.status === 'DRAFT' &&
            <button onClick={() => run(() => api(`purchases/${o.id}/order`, 'POST'))}>Place order</button>}
          {canEdit && ['DRAFT', 'ORDERED'].includes(o.status) &&
            <button onClick={() => run(() => api(`purchases/${o.id}/cancel`, 'POST'))}>Cancel order</button>}
          {o.items.map((i) => (
            <div key={i.id}>
              <p>{i.product}: received {i.received} of {i.quantity}</p>
              {['ORDERED', 'PARTIALLY_RECEIVED'].includes(o.status) && i.received < i.quantity && (
                <form className="row" onSubmit={(e) => receive(e, o, i)}>
                  <label>Quantity<input name="quantity" type="number" min="1"
                    max={i.quantity - i.received} required /></label>
                  <label>Batch number<input name="batchNumber" required maxLength={60} /></label>
                  <label>Expiry date<input name="expiryDate" type="date" /></label>
                  <button>Receive</button>
                </form>
              )}
            </div>
          ))}
        </div>
      ))}
    </section>
  )
}