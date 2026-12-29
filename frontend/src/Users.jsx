import { useEffect, useState } from "react";
import { listUsers, createUser, updateUser, deleteUser } from "./api";

const DEPARTMENTS = ["HR", "FINANCE", "TECHNICAL"];
const EMPTY_FORM = { username: "", password: "", role: "EMPLOYEE", domains: [] };

export default function Users({ session, onSessionExpired }) {
  const [users, setUsers] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState(null); // { type: "ok" | "error", text }

  function handleError(err) {
    if (err.code === 401) {
      onSessionExpired();
      return;
    }
    setMessage({ type: "error", text: err.message });
  }

  async function refresh() {
    try {
      setUsers(await listUsers(session.token));
    } catch (err) {
      handleError(err);
    }
  }

  useEffect(() => {
    refresh();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  function resetForm() {
    setForm(EMPTY_FORM);
    setEditingId(null);
  }

  function toggleDomain(d) {
    setForm((f) => ({
      ...f,
      domains: f.domains.includes(d)
        ? f.domains.filter((x) => x !== d)
        : [...f.domains, d],
    }));
  }

  function startEdit(u) {
    setMessage(null);
    setEditingId(u.id);
    setForm({
      username: u.username,
      password: "",
      role: u.role,
      domains: u.domains.filter((d) => d !== "GENERAL"),
    });
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  async function handleSubmit(e) {
    e.preventDefault();
    if (busy) return;

    setMessage(null);
    setBusy(true);
    try {
      if (editingId) {
        await updateUser(session.token, editingId, {
          role: form.role,
          domains: form.domains,
          password: form.password || null,
        });
        setMessage({ type: "ok", text: `Updated "${form.username}".` });
      } else {
        await createUser(session.token, {
          username: form.username.trim(),
          password: form.password,
          role: form.role,
          domains: form.domains,
        });
        setMessage({ type: "ok", text: `Created "${form.username.trim()}".` });
      }
      resetForm();
      await refresh();
    } catch (err) {
      handleError(err);
    } finally {
      setBusy(false);
    }
  }

  async function handleDelete(u) {
    if (!window.confirm(`Delete user "${u.username}"? They will no longer be able to sign in.`)) {
      return;
    }
    setMessage(null);
    try {
      await deleteUser(session.token, u.id);
      setMessage({ type: "ok", text: `Deleted "${u.username}".` });
      if (editingId === u.id) resetForm();
      await refresh();
    } catch (err) {
      handleError(err);
    }
  }

  const editingSelf =
    editingId && users.find((u) => u.id === editingId)?.username === session.username;

  return (
    <div className="panel">
      <h2>{editingId ? `Edit user: ${form.username}` : "Create a user"}</h2>
      <p className="muted-small">
        Everyone automatically has access to GENERAL. Tick the extra departments this
        person may search. Admins can always search every department.
      </p>

      <form className="upload-form" onSubmit={handleSubmit}>
        <div className="field">
          <label htmlFor="u-name">Username</label>
          <input
            id="u-name"
            value={form.username}
            onChange={(e) => setForm({ ...form, username: e.target.value })}
            disabled={!!editingId || busy}
            required
          />
        </div>

        <div className="field">
          <label htmlFor="u-pass">
            {editingId ? "New password (leave blank to keep)" : "Password (min 8 characters)"}
          </label>
          <input
            id="u-pass"
            type="password"
            value={form.password}
            onChange={(e) => setForm({ ...form, password: e.target.value })}
            disabled={busy}
            required={!editingId}
            autoComplete="new-password"
          />
        </div>

        <div className="field">
          <label htmlFor="u-role">Role</label>
          <select
            id="u-role"
            value={form.role}
            onChange={(e) => setForm({ ...form, role: e.target.value })}
            disabled={busy || editingSelf}
          >
            <option value="EMPLOYEE">EMPLOYEE</option>
            <option value="ADMIN">ADMIN</option>
          </select>
        </div>

        <div className="field wide">
          <label>Departments</label>
          <div className="checks">
            {DEPARTMENTS.map((d) => (
              <label key={d} className="check-item">
                <input
                  type="checkbox"
                  checked={form.role === "ADMIN" || form.domains.includes(d)}
                  onChange={() => toggleDomain(d)}
                  disabled={busy || form.role === "ADMIN"}
                />
                {d}
              </label>
            ))}
          </div>
        </div>

        <div className="form-actions">
          <button type="submit" disabled={busy}>
            {busy ? "Saving..." : editingId ? "Save changes" : "Create user"}
          </button>
          {editingId && (
            <button type="button" className="secondary" onClick={resetForm} disabled={busy}>
              Cancel
            </button>
          )}
        </div>
      </form>

      {message && (
        <div className={message.type === "ok" ? "success" : "error"}>{message.text}</div>
      )}

      <h2 style={{ marginTop: 28 }}>Users</h2>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Username</th>
              <th>Role</th>
              <th>Departments</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {users.map((u) => {
              const isSelf = u.username === session.username;
              return (
                <tr key={u.id}>
                  <td>
                    {u.username} {isSelf && <span className="muted-small">(you)</span>}
                  </td>
                  <td>{u.role}</td>
                  <td>
                    {u.role === "ADMIN" ? (
                      <span className="tag">ALL</span>
                    ) : u.domains.length === 0 ? (
                      <span className="muted-small">General only</span>
                    ) : (
                      u.domains.map((d) => (
                        <span key={d} className="tag">
                          {d}
                        </span>
                      ))
                    )}
                  </td>
                  <td>
                    <div className="row-actions">
                      <button className="secondary small" onClick={() => startEdit(u)}>
                        Edit
                      </button>
                      <button
                        className="danger"
                        onClick={() => handleDelete(u)}
                        disabled={isSelf}
                        title={isSelf ? "You cannot delete your own account" : ""}
                      >
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
}