const BASE_URL = `http://${window.location.hostname}:8002`;

// ---------- Session ----------

export function getSession() {
  try {
    return JSON.parse(localStorage.getItem("session"));
  } catch {
    return null;
  }
}

export function saveSession(session) {
  localStorage.setItem("session", JSON.stringify(session));
}

export function clearSession() {
  localStorage.removeItem("session");
  // Also wipe any saved chat history from this tab
  Object.keys(sessionStorage)
    .filter((k) => k.startsWith("chat-history:"))
    .forEach((k) => sessionStorage.removeItem(k));
}

function sessionExpired() {
  const err = new Error("Your session expired. Please sign in again.");
  err.code = 401;
  return err;
}

// ---------- Auth ----------

export async function login(username, password) {
  const res = await fetch(`${BASE_URL}/api/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });

  if (res.status === 401) {
    throw new Error("Invalid username or password");
  }
  if (res.status === 429) {
    const data = await res.json().catch(() => ({}));
    throw new Error(data.error || "Too many attempts. Please try again later.");
  }
  if (!res.ok) {
    throw new Error("Login failed. Is the backend running?");
  }
  return res.json();
}

// ---------- Chat ----------

export async function askQuestion(token, question, domain) {
  const body = { question };
  if (domain) {
    body.domain = domain;
  }

  const res = await fetch(`${BASE_URL}/api/chat`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${token}`,
    },
    body: JSON.stringify(body),
  });

  if (res.status === 401) {
    throw sessionExpired();
  }
  if (res.status === 403) {
    throw new Error("You do not have access to that domain.");
  }
  if (!res.ok) {
    throw new Error("Something went wrong while answering. Please try again.");
  }
  return res.json();
}

export async function askQuestionStream(token, question, domain, { onToken, onSources }) {
  const body = { question };
  if (domain) {
    body.domain = domain;
  }

  const res = await fetch(`${BASE_URL}/api/chat/stream`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Accept: "text/event-stream",
      Authorization: `Bearer ${token}`,
    },
    body: JSON.stringify(body),
  });

  if (res.status === 401) {
    throw sessionExpired();
  }
  if (res.status === 403) {
    throw new Error("You do not have access to that domain.");
  }
  if (!res.ok || !res.body) {
    throw new Error("Something went wrong while answering. Please try again.");
  }

  function handleFrame(frame) {
    let event = "message";
    const dataLines = [];
    for (const line of frame.split("\n")) {
      if (line.startsWith("event:")) {
        event = line.slice(6).trim();
      } else if (line.startsWith("data:")) {
        dataLines.push(line.slice(5));
      }
    }
    if (dataLines.length === 0) return;

    let data;
    try {
      data = JSON.parse(dataLines.join("\n"));
    } catch {
      return;
    }

    if (event === "token") onToken(data.t);
    else if (event === "sources") onSources(data);
    else if (event === "error") {
      throw new Error(data.message || "Something went wrong while answering.");
    }
  }

  const reader = res.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";

  while (true) {
    const { done, value } = await reader.read();
    if (done) break;

    buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, "\n");

    let idx;
    while ((idx = buffer.indexOf("\n\n")) !== -1) {
      handleFrame(buffer.slice(0, idx));
      buffer = buffer.slice(idx + 2);
    }
  }
}

// ---------- Documents (admin) ----------

export async function listDocuments(token) {
  const res = await fetch(`${BASE_URL}/api/admin/documents`, {
    headers: { Authorization: `Bearer ${token}` },
  });

  if (res.status === 401) {
    throw sessionExpired();
  }
  if (res.status === 403) {
    throw new Error("Only admins can view documents.");
  }
  if (!res.ok) {
    throw new Error("Could not load documents.");
  }
  return res.json();
}

export async function uploadDocument(token, file, domain) {
  // FormData sets the multipart Content-Type itself, so do not add that header here
  const form = new FormData();
  form.append("file", file);
  form.append("domain", domain);

  const res = await fetch(`${BASE_URL}/api/admin/documents`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
    body: form,
  });

  if (res.status === 401) {
    throw sessionExpired();
  }
  if (res.status === 403) {
    throw new Error("Only admins can upload documents.");
  }
  if (res.status === 400) {
    const data = await res.json().catch(() => ({}));
    throw new Error(data.error || "That file could not be processed.");
  }
  if (!res.ok) {
    throw new Error("Upload failed. Please try again.");
  }
  return res.json();
}

export async function deleteDocument(token, id) {
  const res = await fetch(`${BASE_URL}/api/admin/documents/${id}`, {
    method: "DELETE",
    headers: { Authorization: `Bearer ${token}` },
  });

  if (res.status === 401) {
    throw sessionExpired();
  }
  if (res.status === 403) {
    throw new Error("Only admins can delete documents.");
  }
  if (res.status === 404) {
    throw new Error("That document no longer exists.");
  }
  if (!res.ok) {
    throw new Error("Could not delete the document. Please try again.");
  }
}

// ---------- Users (admin) ----------

async function userRequest(token, method, path, body) {
  const res = await fetch(`${BASE_URL}/api/admin/users${path}`, {
    method,
    headers: {
      Authorization: `Bearer ${token}`,
      ...(body ? { "Content-Type": "application/json" } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });

  if (res.status === 401) {
    throw sessionExpired();
  }
  if (res.status === 403) {
    throw new Error("Only admins can manage users.");
  }
  if (!res.ok) {
    const data = await res.json().catch(() => ({}));
    throw new Error(data.error || "Something went wrong. Please try again.");
  }
  return res.status === 204 ? null : res.json();
}

export const listUsers = (token) => userRequest(token, "GET", "");
export const createUser = (token, user) => userRequest(token, "POST", "", user);
export const updateUser = (token, id, changes) =>
  userRequest(token, "PUT", `/${id}`, changes);
export const deleteUser = (token, id) => userRequest(token, "DELETE", `/${id}`);

// ---------- Directory (everyone: search) ----------

async function directoryRequest(token, kind, q) {
  const res = await fetch(
    `${BASE_URL}/api/directory/${kind}?q=${encodeURIComponent(q)}`,
    { headers: { Authorization: `Bearer ${token}` } }
  );

  if (res.status === 401) {
    throw sessionExpired();
  }
  if (!res.ok) {
    throw new Error("Could not load the directory. Please try again.");
  }
  return res.json();
}

export const searchEmployees = (token, q) => directoryRequest(token, "employees", q);
export const searchProjects = (token, q) => directoryRequest(token, "projects", q);

// ---------- Directory (admin: add, edit, delete) ----------

async function directoryAdminRequest(token, method, path, body) {
  const res = await fetch(`${BASE_URL}/api/admin/directory${path}`, {
    method,
    headers: {
      Authorization: `Bearer ${token}`,
      ...(body ? { "Content-Type": "application/json" } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });

  if (res.status === 401) {
    throw sessionExpired();
  }
  if (res.status === 403) {
    throw new Error("Only admins can change the directory.");
  }
  if (!res.ok) {
    const data = await res.json().catch(() => ({}));
    throw new Error(data.error || "Something went wrong. Please try again.");
  }
  return res.status === 204 ? null : res.json();
}

export const createEmployee = (token, e) =>
  directoryAdminRequest(token, "POST", "/employees", e);
export const updateEmployee = (token, id, e) =>
  directoryAdminRequest(token, "PUT", `/employees/${id}`, e);
export const deleteEmployee = (token, id) =>
  directoryAdminRequest(token, "DELETE", `/employees/${id}`);

export const createProject = (token, p) =>
  directoryAdminRequest(token, "POST", "/projects", p);
export const updateProject = (token, id, p) =>
  directoryAdminRequest(token, "PUT", `/projects/${id}`, p);
export const deleteProject = (token, id) =>
  directoryAdminRequest(token, "DELETE", `/projects/${id}`);