// One place for every call to the backend.
// - adds "Authorization: Bearer <accessToken>"
// - on 401: tries /api/auth/refresh ONCE, retries the request, otherwise logs out
const Api = (() => {
  const KEYS = { access: "accessToken", refresh: "refreshToken", user: "username" };

  function saveSession(auth) {
    localStorage.setItem(KEYS.access, auth.accessToken);
    localStorage.setItem(KEYS.refresh, auth.refreshToken);
    localStorage.setItem(KEYS.user, auth.username);
  }

  function clearSession() {
    Object.values(KEYS).forEach((k) => localStorage.removeItem(k));
  }

  const isLoggedIn = () => !!localStorage.getItem(KEYS.refresh);
  const username = () => localStorage.getItem(KEYS.user);

  // Turn an error response {timestamp,status,error,message} into a JS Error.
  async function toError(res) {
    const body = await res.json().catch(() => ({}));
    return new Error(body.message || `Request failed (${res.status})`);
  }

  // Public endpoints (login/signup): no token, no refresh logic.
  async function publicPost(path, data) {
    const res = await fetch(path, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(data),
    });
    if (!res.ok) throw await toError(res);
    return res.status === 204 ? null : res.json();
  }

  // If several requests get 401 at the same time, they share ONE refresh call.
  // (The refresh token is rotated, so a second parallel refresh would fail.)
  let refreshInFlight = null;

  function refreshTokens() {
    if (!refreshInFlight) {
      refreshInFlight = publicPost("/api/auth/refresh", { refreshToken: localStorage.getItem(KEYS.refresh) })
        .then((auth) => { saveSession(auth); return true; })
        .catch(() => false)
        .finally(() => { refreshInFlight = null; });
    }
    return refreshInFlight;
  }

  async function request(path, { method = "GET", body } = {}, retry = true) {
    const headers = { Authorization: `Bearer ${localStorage.getItem(KEYS.access)}` };
    if (body !== undefined) headers["Content-Type"] = "application/json";

    const res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });

    if (res.status === 401) {
      if (retry && (await refreshTokens())) {
        return request(path, { method, body }, false); // try once more with the new token
      }
      goToLogin();
      throw new Error("Session expired, please log in again");
    }
    if (!res.ok) throw await toError(res);
    return res.status === 204 ? null : res.json();
  }

  async function logout() {
    const refreshToken = localStorage.getItem(KEYS.refresh);
    if (refreshToken) {
      await publicPost("/api/auth/logout", { refreshToken }).catch(() => {});
    }
    goToLogin();
  }

  function goToLogin() {
    clearSession();
    window.location.href = "index.html";
  }

  return {
    login: (data) => publicPost("/api/auth/login", data).then(saveSession),
    signup: (data) => publicPost("/api/auth/signup", data).then(saveSession),
    get: (path) => request(path),
    post: (path, body) => request(path, { method: "POST", body }),
    put: (path, body) => request(path, { method: "PUT", body }),
    del: (path) => request(path, { method: "DELETE" }),
    logout,
    isLoggedIn,
    username,
  };
})();
