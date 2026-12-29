import { useEffect, useState } from "react";
import { listDocuments, uploadDocument, deleteDocument } from "./api";

const DOMAINS = ["GENERAL","HR", "FINANCE", "TECHNICAL"];

export default function Admin({ session, onSessionExpired }) {
  const [documents, setDocuments] = useState([]);
  const [domain, setDomain] = useState("HR");
  const [file, setFile] = useState(null);
  const [fileInputKey, setFileInputKey] = useState(0);
  const [uploading, setUploading] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
  const [message, setMessage] = useState(null); // { type: "ok" | "error", text }

  async function refresh() {
    try {
      setDocuments(await listDocuments(session.token));
    } catch (err) {
      if (err.code === 401) {
        onSessionExpired();
        return;
      }
      setMessage({ type: "error", text: err.message });
    }
  }

  useEffect(() => {
    refresh();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function handleUpload(e) {
    e.preventDefault();
    if (!file || uploading) return;

    setMessage(null);
    setUploading(true);
    try {
      const saved = await uploadDocument(session.token, file, domain);
      setMessage({
        type: "ok",
        text: `Uploaded "${saved.fileName}" to ${saved.domain} (${saved.chunkCount} chunks).`,
      });
      setFile(null);
      setFileInputKey((k) => k + 1);
      await refresh();
    } catch (err) {
      if (err.code === 401) {
        onSessionExpired();
        return;
      }
      setMessage({ type: "error", text: err.message });
    } finally {
      setUploading(false);
    }
  }

  async function handleDelete(doc) {
    const ok = window.confirm(
      `Delete "${doc.fileName}"? The assistant will no longer answer from it.`
    );
    if (!ok) return;

    setMessage(null);
    setDeletingId(doc.id);
    try {
      await deleteDocument(session.token, doc.id);
      setMessage({ type: "ok", text: `Deleted "${doc.fileName}".` });
      await refresh();
    } catch (err) {
      if (err.code === 401) {
        onSessionExpired();
        return;
      }
      setMessage({ type: "error", text: err.message });
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <div className="panel">
      <h2>Upload a document</h2>
      <p className="muted-small">
        Supported formats: PDF, DOCX, TXT. The document is split into chunks and
        indexed for the chosen domain.
      </p>

      <form className="upload-form" onSubmit={handleUpload}>
        <div className="field">
          <label htmlFor="upload-domain">Domain</label>
          <select
            id="upload-domain"
            value={domain}
            onChange={(e) => setDomain(e.target.value)}
            disabled={uploading}
          >
            {DOMAINS.map((d) => (
              <option key={d} value={d}>
                {d}
              </option>
            ))}
          </select>
        </div>

        <div className="field">
          <label htmlFor="upload-file">File</label>
          <input
            key={fileInputKey}
            id="upload-file"
            type="file"
            accept=".pdf,.docx,.txt"
            onChange={(e) => setFile(e.target.files[0] || null)}
            disabled={uploading}
          />
        </div>

        <button type="submit" disabled={!file || uploading}>
          {uploading ? "Processing..." : "Upload"}
        </button>
      </form>

      {uploading && (
        <p className="muted-small">
          Reading, splitting and embedding the document. Large files can take a
          little while.
        </p>
      )}

      {message && (
        <div className={message.type === "ok" ? "success" : "error"}>
          {message.text}
        </div>
      )}

      <h2 style={{ marginTop: 28 }}>Uploaded documents</h2>
      {documents.length === 0 ? (
        <p className="muted-small">No documents uploaded yet.</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>File</th>
                <th>Domain</th>
                <th>Chunks</th>
                <th>Uploaded by</th>
                <th>Uploaded at</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {documents.map((d) => (
                <tr key={d.id}>
                  <td>{d.fileName}</td>
                  <td>
                    <span className="tag">{d.domain}</span>
                  </td>
                  <td>{d.chunkCount}</td>
                  <td>{d.uploadedBy}</td>
                  <td>{new Date(d.uploadedAt).toLocaleString()}</td>
                  <td>
                    <button
                      className="danger"
                      onClick={() => handleDelete(d)}
                      disabled={deletingId === d.id}
                    >
                      {deletingId === d.id ? "Deleting..." : "Delete"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}