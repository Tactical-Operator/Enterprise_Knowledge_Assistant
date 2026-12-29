const BASE_URL = `http://${window.location.hostname}:8002`;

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
}

export async function login(username, password) {
  const res = await fetch(`${BASE_URL}/api/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });

  if (res.status === 401) {
    throw new Error("Invalid username or password");
  }
  if (!res.ok) {
    throw new Error("Login failed. Is the backend running?");
  }
  return res.json();
}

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
    const err = new Error("Your session expired. Please sign in again.");
    err.code = 401;
    throw err;
  }
  if (res.status === 403) {
    throw new Error("You do not have access to that domain.");
  }
  if (!res.ok) {
    throw new Error("Something went wrong while answering. Please try again.");
  }
  return res.json();
}

export async function listDocuments(token) {
  const res = await fetch(`${BASE_URL}/api/admin/documents`, {
    headers: { Authorization: `Bearer ${token}` },
  });

  if (res.status === 401) {
    const err = new Error("Your session expired. Please sign in again.");
    err.code = 401;
    throw err;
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
    const err = new Error("Your session expired. Please sign in again.");
    err.code = 401;
    throw err;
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
    const err = new Error("Your session expired. Please sign in again.");
    err.code = 401;
    throw err;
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