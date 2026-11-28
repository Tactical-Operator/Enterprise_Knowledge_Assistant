import { useState } from "react";
import Login from "./Login";
import Chat from "./Chat";
import Admin from "./Admin";
import { getSession, clearSession } from "./api";

export default function App() {
  const [session, setSession] = useState(getSession());
  const [tab, setTab] = useState("chat");

  function handleLogout() {
    clearSession();
    setSession(null);
    setTab("chat");
  }

  if (!session) {
    return <Login onLoggedIn={setSession} />;
  }

  const isAdmin = session.role === "ADMIN";

  return (
    <div className="page">
      <header className="topbar">
        <strong>Enterprise Knowledge Assistant</strong>
        <div>
          <span className="muted">
            {session.username} ({session.role})
          </span>
          <button className="secondary" onClick={handleLogout}>
            Log out
          </button>
        </div>
      </header>

      {isAdmin && (
        <nav className="tabs">
          <button
            className={tab === "chat" ? "tab active" : "tab"}
            onClick={() => setTab("chat")}
          >
            Chat
          </button>
          <button
            className={tab === "admin" ? "tab active" : "tab"}
            onClick={() => setTab("admin")}
          >
            Admin
          </button>
        </nav>
      )}

      <main className="main">
        {tab === "admin" && isAdmin ? (
          <Admin session={session} onSessionExpired={handleLogout} />
        ) : (
          <Chat session={session} onSessionExpired={handleLogout} />
        )}
      </main>
    </div>
  );
}