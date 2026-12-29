import { useEffect, useState } from "react";
import Login from "./Login";
import Chat from "./Chat";
import Admin from "./Admin";
import { getSession, clearSession } from "./api";

function tabFromHash() {
  return window.location.hash === "#admin" ? "admin" : "chat";
}

export default function App() {
  const [session, setSession] = useState(getSession());
  const [tab, setTab] = useState(tabFromHash());

  // Keep the tab in sync when the user presses the browser's back/forward buttons
  useEffect(() => {
    const onHashChange = () => setTab(tabFromHash());
    window.addEventListener("hashchange", onHashChange);
    return () => window.removeEventListener("hashchange", onHashChange);
  }, []);

  function changeTab(next) {
    setTab(next);
    window.location.hash = next; // "#chat" or "#admin"
  }

  function handleLogout() {
    clearSession();
    setSession(null);
    setTab("chat");
    // Remove the hash so the next person to sign in starts on Chat
    window.history.replaceState(null, "", window.location.pathname);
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
            onClick={() => changeTab("chat")}
          >
            Chat
          </button>
          <button
            className={tab === "admin" ? "tab active" : "tab"}
            onClick={() => changeTab("admin")}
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