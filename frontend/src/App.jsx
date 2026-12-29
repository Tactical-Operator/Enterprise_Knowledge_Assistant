import { useEffect, useState } from "react";
import Login from "./Login";
import Chat from "./Chat";
import Admin from "./Admin";
import Users from "./Users";
import Directory from "./Directory";
import { getSession, clearSession } from "./api";

const LABELS = {
  chat: "Chat",
  directory: "Directory",
  documents: "Documents",
  users: "Users",
};

function tabFromHash() {
  const t = window.location.hash.replace("#", "");
  return Object.keys(LABELS).includes(t) ? t : "chat";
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
    window.location.hash = next;
  }

  function handleLogout() {
    clearSession();
    setSession(null);
    setTab("chat");
    window.history.replaceState(null, "", window.location.pathname);
  }

  if (!session) {
    return <Login onLoggedIn={setSession} />;
  }

  const isAdmin = session.role === "ADMIN";
  const allowedTabs = isAdmin
    ? ["chat", "directory", "documents", "users"]
    : ["chat", "directory"];
  const current = allowedTabs.includes(tab) ? tab : "chat";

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

      <nav className="tabs">
        {allowedTabs.map((t) => (
          <button
            key={t}
            className={current === t ? "tab active" : "tab"}
            onClick={() => changeTab(t)}
          >
            {LABELS[t]}
          </button>
        ))}
      </nav>

      <main className="main">
        {current === "chat" && (
          <Chat session={session} onSessionExpired={handleLogout} />
        )}
        {current === "directory" && (
          <Directory session={session} onSessionExpired={handleLogout} />
        )}
        {current === "documents" && (
          <Admin session={session} onSessionExpired={handleLogout} />
        )}
        {current === "users" && (
          <Users session={session} onSessionExpired={handleLogout} />
        )}
      </main>
    </div>
  );
}