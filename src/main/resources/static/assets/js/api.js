export const TOKEN_KEY = "vlas_jwt_token";
export const USER_KEY = "vlas_user";

export function getToken() {
    return localStorage.getItem(TOKEN_KEY);
}

export function getStoredUser() {
    try {
        const raw = localStorage.getItem(USER_KEY);
        return raw ? JSON.parse(raw) : null;
    } catch {
        return null;
    }
}

export function saveSession(token, user) {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
}

export function clearSession() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
}

export async function apiRequest(url, options = {}) {
    const headers = new Headers(options.headers || {});
    const token = getToken();
    if (token && !headers.has("Authorization")) {
        headers.set("Authorization", "Bearer " + token);
    }

    const isFormData = options.body instanceof FormData;
    if (!isFormData && options.body && !headers.has("Content-Type")) {
        headers.set("Content-Type", "application/json");
    }

    const resp = await fetch(url, {
        ...options,
        headers,
        body: isFormData
            ? options.body
            : (options.body && typeof options.body !== "string" ? JSON.stringify(options.body) : options.body)
    });

    const contentType = resp.headers.get("Content-Type") || "";
    const payload = contentType.includes("application/json") ? await resp.json() : null;

    if (!resp.ok) {
        let msg = payload?.message || `Yêu cầu thất bại (HTTP ${resp.status})`;
        if (payload?.errors) {
            const firstErr = Object.values(payload.errors)[0];
            if (firstErr) msg = `${msg} (${firstErr})`;
        }
        const err = new Error(msg);
        err.status = resp.status;
        err.payload = payload;
        throw err;
    }
    return payload;
}

export async function downloadProtectedFile(url, fallbackFilename) {
    const headers = {};
    const token = getToken();
    if (token) headers["Authorization"] = "Bearer " + token;

    const resp = await fetch(url, { headers });
    if (!resp.ok) {
        let msg = `Không thể tải tệp (HTTP ${resp.status})`;
        try {
            const j = await resp.json();
            if (j?.message) msg = j.message;
        } catch {}
        throw new Error(msg);
    }

    const blob = await resp.blob();
    const disposition = resp.headers.get("Content-Disposition") || "";
    const match = disposition.match(/filename="?([^"]+)"?/i);
    const filename = match ? match[1] : fallbackFilename;

    const blobUrl = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = blobUrl;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(blobUrl), 5000);
}
