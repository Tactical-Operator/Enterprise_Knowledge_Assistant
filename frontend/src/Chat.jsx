import { useEffect, useRef, useState } from "react";
import { askQuestion } from "./api";

export default function Chat({ session, onSessionExpired }) {
  const [question, setQuestion] = useState("");
  const [domain, setDomain] = useState("");
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const bottomRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, loading]);

  async function handleSend(e) {
    e.preventDefault();
    const text = question.trim();
    if (!text || loading) return;

    setQuestion("");
    setMessages((prev) => [...prev, { role: "user", text }]);
    setLoading(true);

    try {
      const result = await askQuestion(session.token, text, domain || null);
      setMessages((prev) => [
        ...prev,
        { role: "assistant", text: result.answer, sources: result.sources },
      ]);
    } catch (err) {
      if (err.code === 401) {
        onSessionExpired();
        return;
      }
      setMessages((prev) => [
        ...prev,
        { role: "assistant", text: err.message, isError: true },
      ]);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="chat">
      <div className="chat-toolbar">
        <label htmlFor="domain">Search in:</label>
        <select
          id="domain"
          value={domain}
          onChange={(e) => setDomain(e.target.value)}
        >
          <option value="">All my domains</option>
          {session.domains.map((d) => (
            <option key={d} value={d}>
              {d}
            </option>
          ))}
        </select>
      </div>

      <div className="chat-messages">
        {messages.length === 0 && (
          <p className="muted">
            Ask a question about your company documents, for example:
            "How many days of annual leave do I get?"
          </p>
        )}

        {messages.map((m, i) => (
          <div key={i} className={`bubble ${m.role}${m.isError ? " error-bubble" : ""}`}>
            <div className="bubble-text">{m.text}</div>

            {m.role === "assistant" && m.sources && m.sources.length > 0 && (
              <div className="sources">
                <span className="sources-title">Sources</span>
                {m.sources.map((s, j) => (
                  <div key={j} className="source">
                    <b>{s.documentName}</b>
                    <span className="tag">{s.domain}</span>
                    <span className="muted-small">
                      {s.page != null ? `Page ${s.page}` : `Section ${s.chunk}`}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        ))}

        {loading && <div className="bubble assistant thinking">Thinking...</div>}
        <div ref={bottomRef} />
      </div>

      <form className="chat-input" onSubmit={handleSend}>
        <input
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder="Ask a question..."
          disabled={loading}
        />
        <button type="submit" disabled={loading || !question.trim()}>
          Send
        </button>
      </form>
    </div>
  );
}