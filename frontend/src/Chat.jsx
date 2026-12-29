import { useEffect, useRef, useState } from "react";
import ReactMarkdown from "react-markdown";
import { askQuestionStream } from "./api";

const MAX_SAVED_MESSAGES = 60;

function loadHistory(key) {
  try {
    const saved = JSON.parse(sessionStorage.getItem(key));
    if (!Array.isArray(saved)) return [];
    // A message that was mid-stream when the page closed is no longer streaming
    return saved.map((m) => ({ ...m, streaming: false }));
  } catch {
    return [];
  }
}

export default function Chat({ session, onSessionExpired }) {
  const storageKey = `chat-history:${session.username}`;

  const [question, setQuestion] = useState("");
  const [domain, setDomain] = useState("");
  const [messages, setMessages] = useState(() => loadHistory(storageKey));
  const [loading, setLoading] = useState(false);
  const bottomRef = useRef(null);

  // Save the conversation so a page refresh does not lose it
  useEffect(() => {
    try {
      sessionStorage.setItem(
        storageKey,
        JSON.stringify(messages.slice(-MAX_SAVED_MESSAGES))
      );
    } catch {
      // storage full or unavailable: the chat still works, it just will not persist
    }
  }, [messages, storageKey]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: loading ? "auto" : "smooth" });
  }, [messages, loading]);

  function handleNewChat() {
    if (loading) return;
    setMessages([]);
    setQuestion("");
    sessionStorage.removeItem(storageKey);
  }

  // Change the last message (the assistant reply being streamed)
  function updateLast(change) {
    setMessages((prev) => {
      if (prev.length === 0) return prev;
      const copy = [...prev];
      copy[copy.length - 1] = change(copy[copy.length - 1]);
      return copy;
    });
  }

  async function handleSend(e) {
    e.preventDefault();
    const text = question.trim();
    if (!text || loading) return;

    setQuestion("");
    setMessages((prev) => [
      ...prev,
      { role: "user", text },
      { role: "assistant", text: "", sources: [], streaming: true },
    ]);
    setLoading(true);

    try {
      await askQuestionStream(session.token, text, domain || null, {
        onToken: (t) => updateLast((m) => ({ ...m, text: m.text + t })),
        onSources: (s) => updateLast((m) => ({ ...m, sources: s })),
      });
      updateLast((m) => ({
        ...m,
        streaming: false,
        text: m.text || "No answer was generated. Please try again.",
      }));
    } catch (err) {
      if (err.code === 401) {
        onSessionExpired();
        return;
      }
      updateLast((m) =>
        m.text
          ? { ...m, streaming: false, text: `${m.text}\n\n(${err.message})` }
          : { ...m, streaming: false, isError: true, text: err.message }
      );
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

        <button
          type="button"
          className="secondary small push-right"
          onClick={handleNewChat}
          disabled={loading || messages.length === 0}
        >
          New chat
        </button>
      </div>

      <div className="chat-messages">
        {messages.length === 0 && (
          <p className="muted">
            Ask a question about your company documents, for example:
            "How many days of annual leave do I get?"
          </p>
        )}

        {messages.map((m, i) => {
          const waiting = m.role === "assistant" && m.streaming && !m.text;
          return (
            <div
              key={i}
              className={`bubble ${m.role}${m.isError ? " error-bubble" : ""}${
                waiting ? " thinking" : ""
              }`}
            >
              {waiting ? (
                <div className="bubble-text">Thinking...</div>
              ) : m.role === "assistant" && !m.isError ? (
                <div className="markdown">
                  <ReactMarkdown>{m.text}</ReactMarkdown>
                </div>
              ) : (
                <div className="bubble-text">{m.text}</div>
              )}

              {m.role === "assistant" && m.sources && m.sources.length > 0 && (
                <div className="sources">
                  <span className="sources-title">Sources</span>
                  {m.sources.map((s, j) => (
                    <div key={j} className="source">
                      <b>{s.documentName}</b>
                      <span className="tag">{s.domain}</span>
                      {(s.page != null || s.chunk != null) && (
                        <span className="muted-small">
                          {s.page != null ? `Page ${s.page}` : `Section ${s.chunk}`}
                        </span>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </div>
          );
        })}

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