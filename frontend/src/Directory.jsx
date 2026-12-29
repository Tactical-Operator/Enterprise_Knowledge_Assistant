import { useEffect, useState } from "react";
import {
  searchEmployees,
  searchProjects,
  createEmployee,
  updateEmployee,
  deleteEmployee,
  createProject,
  updateProject,
  deleteProject,
} from "./api";

const DOMAINS = ["GENERAL", "HR", "FINANCE", "TECHNICAL"];
const STATUSES = ["Planning", "In progress", "On hold", "Live", "Completed"];

const EMPTY_PERSON = {
  fullName: "",
  email: "",
  jobTitle: "",
  department: "",
  location: "",
  phone: "",
};
const EMPTY_PROJECT = {
  code: "",
  name: "",
  description: "",
  status: "Planning",
  ownerName: "",
  domain: "GENERAL",
};

// Defined outside the page component so typing does not lose focus on every key press
function TextField({ id, label, value, onChange, required, type = "text", maxLength, disabled }) {
  return (
    <div className="field">
      <label htmlFor={id}>
        {label}
        {required ? " *" : ""}
      </label>
      <input
        id={id}
        type={type}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        required={required}
        maxLength={maxLength}
        disabled={disabled}
      />
    </div>
  );
}

export default function Directory({ session, onSessionExpired }) {
  const isAdmin = session.role === "ADMIN";
  const canSeePhone = session.domains.includes("HR");

  const [kind, setKind] = useState("people"); // "people" | "projects"
  const [q, setQ] = useState("");
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);

  const [form, setForm] = useState(null); // null = closed
  const [editingId, setEditingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState(null); // { type: "ok" | "error", text }

  useEffect(() => {
    let cancelled = false;
    setLoading(true);

    // Wait a moment after the user stops typing before searching
    const timer = setTimeout(async () => {
      try {
        const term = q.trim();
        const data =
          kind === "people"
            ? await searchEmployees(session.token, term)
            : await searchProjects(session.token, term);
        if (!cancelled) {
          setRows(data);
          setError("");
        }
      } catch (err) {
        if (cancelled) return;
        if (err.code === 401) {
          onSessionExpired();
          return;
        }
        setError(err.message);
      } finally {
        if (!cancelled) setLoading(false);
      }
    }, 300);

    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [kind, q, session.token, reloadKey]);

  function handleError(err) {
    if (err.code === 401) {
      onSessionExpired();
      return;
    }
    setMessage({ type: "error", text: err.message });
  }

  function closeForm() {
    setForm(null);
    setEditingId(null);
  }

  function switchKind(next) {
    if (next === kind) return;
    setRows([]); // the two tables have different columns
    closeForm();
    setMessage(null);
    setKind(next);
  }

  function openAdd() {
    setMessage(null);
    setEditingId(null);
    setForm(kind === "people" ? { ...EMPTY_PERSON } : { ...EMPTY_PROJECT });
  }

  function openEdit(row) {
    setMessage(null);
    setEditingId(row.id);
    setForm(
      kind === "people"
        ? {
            fullName: row.fullName || "",
            email: row.email || "",
            jobTitle: row.jobTitle || "",
            department: row.department || "",
            location: row.location || "",
            phone: row.phone || "",
          }
        : {
            code: row.code || "",
            name: row.name || "",
            description: row.description || "",
            status: row.status || "",
            ownerName: row.ownerName || "",
            domain: row.domain || "GENERAL",
          }
    );
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  function setField(name, value) {
    setForm((f) => ({ ...f, [name]: value }));
  }

  function cleaned(values) {
    const out = {};
    for (const [k, v] of Object.entries(values)) {
      out[k] = typeof v === "string" ? v.trim() : v;
    }
    return out;
  }

  async function handleSave(e) {
    e.preventDefault();
    if (busy || !form) return;

    setMessage(null);
    setBusy(true);
    const data = cleaned(form);
    try {
      if (kind === "people") {
        if (editingId) await updateEmployee(session.token, editingId, data);
        else await createEmployee(session.token, data);
      } else {
        if (editingId) await updateProject(session.token, editingId, data);
        else await createProject(session.token, data);
      }
      const label = kind === "people" ? data.fullName : data.code;
      setMessage({ type: "ok", text: `${editingId ? "Updated" : "Added"} ${label}.` });
      closeForm();
      setReloadKey((k) => k + 1);
    } catch (err) {
      handleError(err);
    } finally {
      setBusy(false);
    }
  }

  async function handleDelete(row) {
    const label = kind === "people" ? row.fullName : `${row.code} (${row.name})`;
    if (!window.confirm(`Delete ${label} from the directory?`)) return;

    setMessage(null);
    try {
      if (kind === "people") await deleteEmployee(session.token, row.id);
      else await deleteProject(session.token, row.id);
      setMessage({ type: "ok", text: `Deleted ${label}.` });
      if (editingId === row.id) closeForm();
      setReloadKey((k) => k + 1);
    } catch (err) {
      handleError(err);
    }
  }

  return (
    <div className="panel">
      <h2>Company directory</h2>
      <p className="muted-small">
        Look up colleagues and projects. Results are exact records, not AI guesses.
      </p>

      <div className="search-row">
        <button
          type="button"
          className={kind === "people" ? "tab active" : "tab"}
          onClick={() => switchKind("people")}
        >
          People
        </button>
        <button
          type="button"
          className={kind === "projects" ? "tab active" : "tab"}
          onClick={() => switchKind("projects")}
        >
          Projects
        </button>
        <input
          value={q}
          onChange={(e) => setQ(e.target.value)}
          placeholder={
            kind === "people"
              ? "Search by name, email, title or department..."
              : "Search by code, name, owner or status..."
          }
        />
        {isAdmin && !form && (
          <button type="button" className="small push-right" onClick={openAdd}>
            {kind === "people" ? "Add person" : "Add project"}
          </button>
        )}
      </div>

      {message && (
        <div className={message.type === "ok" ? "success" : "error"}>{message.text}</div>
      )}

      {isAdmin && form && (
        <form className="subpanel" onSubmit={handleSave}>
          <h3>
            {editingId ? "Edit" : "Add"} {kind === "people" ? "person" : "project"}
          </h3>
          <p className="muted-small">Fields marked * are required.</p>

          <div className="upload-form">
            {kind === "people" ? (
              <>
                <TextField id="f-name" label="Full name" required maxLength={120}
                  value={form.fullName} onChange={(v) => setField("fullName", v)} disabled={busy} />
                <TextField id="f-email" label="Work email" required type="email" maxLength={160}
                  value={form.email} onChange={(v) => setField("email", v)} disabled={busy} />
                <TextField id="f-title" label="Job title" maxLength={120}
                  value={form.jobTitle} onChange={(v) => setField("jobTitle", v)} disabled={busy} />
                <TextField id="f-dept" label="Department" maxLength={80}
                  value={form.department} onChange={(v) => setField("department", v)} disabled={busy} />
                <TextField id="f-loc" label="Location" maxLength={80}
                  value={form.location} onChange={(v) => setField("location", v)} disabled={busy} />
                <TextField id="f-phone" label="Phone (visible to HR only)" maxLength={40}
                  value={form.phone} onChange={(v) => setField("phone", v)} disabled={busy} />
              </>
            ) : (
              <>
                <TextField id="f-code" label="Project code" required maxLength={40}
                  value={form.code} onChange={(v) => setField("code", v)} disabled={busy} />
                <TextField id="f-pname" label="Project name" required maxLength={150}
                  value={form.name} onChange={(v) => setField("name", v)} disabled={busy} />
                <div className="field">
                  <label htmlFor="f-status">Status</label>
                  <input
                    id="f-status"
                    list="status-options"
                    value={form.status}
                    onChange={(e) => setField("status", e.target.value)}
                    maxLength={40}
                    disabled={busy}
                  />
                  <datalist id="status-options">
                    {STATUSES.map((s) => (
                      <option key={s} value={s} />
                    ))}
                  </datalist>
                </div>
                <TextField id="f-owner" label="Owner" maxLength={120}
                  value={form.ownerName} onChange={(v) => setField("ownerName", v)} disabled={busy} />
                <div className="field">
                  <label htmlFor="f-domain">Visible to *</label>
                  <select
                    id="f-domain"
                    value={form.domain}
                    onChange={(e) => setField("domain", e.target.value)}
                    disabled={busy}
                  >
                    {DOMAINS.map((d) => (
                      <option key={d} value={d}>
                        {d}
                      </option>
                    ))}
                  </select>
                  <span className="muted-small">GENERAL = everyone</span>
                </div>
                <div className="field wide">
                  <label htmlFor="f-desc">Description</label>
                  <textarea
                    id="f-desc"
                    rows={3}
                    maxLength={1000}
                    value={form.description}
                    onChange={(e) => setField("description", e.target.value)}
                    disabled={busy}
                  />
                </div>
              </>
            )}
          </div>

          <div className="form-actions" style={{ marginTop: 14 }}>
            <button type="submit" disabled={busy}>
              {busy ? "Saving..." : editingId ? "Save changes" : "Add to directory"}
            </button>
            <button type="button" className="secondary" onClick={closeForm} disabled={busy}>
              Cancel
            </button>
          </div>
        </form>
      )}

      {error && <div className="error">{error}</div>}

      {!error && !loading && rows.length === 0 && (
        <p className="muted-small">
          {q.trim()
            ? "No matches found."
            : isAdmin
            ? "The directory is empty. Use the Add button to create the first record."
            : "No records to show."}
        </p>
      )}

      {rows.length > 0 && kind === "people" && (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Title</th>
                <th>Department</th>
                <th>Location</th>
                <th>Email</th>
                {canSeePhone && <th>Phone</th>}
                {isAdmin && <th></th>}
              </tr>
            </thead>
            <tbody>
              {rows.map((p) => (
                <tr key={p.id}>
                  <td>{p.fullName}</td>
                  <td>{p.jobTitle}</td>
                  <td>{p.department}</td>
                  <td>{p.location}</td>
                  <td>
                    <a href={`mailto:${p.email}`}>{p.email}</a>
                  </td>
                  {canSeePhone && <td>{p.phone || "-"}</td>}
                  {isAdmin && (
                    <td>
                      <div className="row-actions">
                        <button type="button" className="secondary small" onClick={() => openEdit(p)}>
                          Edit
                        </button>
                        <button type="button" className="danger" onClick={() => handleDelete(p)}>
                          Delete
                        </button>
                      </div>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {rows.length > 0 && kind === "projects" && (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Code</th>
                <th>Name</th>
                <th>Status</th>
                <th>Owner</th>
                <th>Visible to</th>
                <th>Description</th>
                {isAdmin && <th></th>}
              </tr>
            </thead>
            <tbody>
              {rows.map((p) => (
                <tr key={p.id}>
                  <td>
                    <b>{p.code}</b>
                  </td>
                  <td>{p.name}</td>
                  <td>{p.status}</td>
                  <td>{p.ownerName}</td>
                  <td>
                    <span className="tag">{p.domain}</span>
                  </td>
                  <td>{p.description}</td>
                  {isAdmin && (
                    <td>
                      <div className="row-actions">
                        <button type="button" className="secondary small" onClick={() => openEdit(p)}>
                          Edit
                        </button>
                        <button type="button" className="danger" onClick={() => handleDelete(p)}>
                          Delete
                        </button>
                      </div>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}