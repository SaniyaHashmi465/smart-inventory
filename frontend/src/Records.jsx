import { useEffect, useState } from 'react'
import { api } from './api'

export default function Records({ path, fields, role }) {
  const [items, setItems] = useState([])
  const [editing, setEditing] = useState(null)
  const [error, setError] = useState('')
  const canEdit = role !== 'STAFF'

  const load = () => api(path).then(setItems, (e) => setError(e.message))
  useEffect(() => { load() }, [])

  async function save(e) {
    e.preventDefault()
    const form = e.target
    const body = Object.fromEntries([...new FormData(form)].map(([k, v]) => [k, v || null]))
    try {
      await api(editing ? `${path}/${editing.id}` : path, editing ? 'PUT' : 'POST', body)
      form.reset()
      setEditing(null)
      setError('')
      load()
    } catch (err) { setError(err.message) }
  }

  async function remove(item) {
    if (!window.confirm(`Delete ${item.name}?`)) return
    try {
      await api(`${path}/${item.id}`, 'DELETE')
      setEditing(null)
      setError('')
      load()
    } catch (err) { setError(err.message) }
  }

  return (
    <section>
      {canEdit && (
        <form className="row" onSubmit={save} key={editing?.id ?? 'new'}>
          {fields.map((f) => (
            <label key={f.name}>{f.label}
              <input name={f.name} type={f.type || 'text'} required={f.required}
                maxLength={f.max} defaultValue={editing?.[f.name] ?? ''} />
            </label>
          ))}
          <button>{editing ? 'Save changes' : 'Add'}</button>
          {editing && <button type="button" onClick={() => setEditing(null)}>Cancel</button>}
        </form>
      )}
      {error && <p role="alert">{error}</p>}
      <div className="scroll">
        <table>
          <thead><tr>{fields.map((f) => <th key={f.name}>{f.label}</th>)}<th /></tr></thead>
          <tbody>
            {items.map((item) => (
              <tr key={item.id}>
                {fields.map((f) => <td key={f.name}>{item[f.name]}</td>)}
                <td>
                  {canEdit && <button onClick={() => setEditing(item)}>Edit</button>}
                  {role === 'ADMIN' && <button onClick={() => remove(item)}>Delete</button>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {items.length === 0 && <p>Nothing added yet.</p>}
    </section>
  )
}