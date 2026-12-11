import { apiRequest, clearSession, getStoredUser, getToken, saveSession } from "./api.js";

export function roleHomeUrl(role) {
    switch (role) {
        case "JOB_SEEKER": return "/seeker.html";
        case "EMPLOYER": return "/employer.html";
        case "ADMIN": return "/admin.html";
        default: return "/index.html";
    }
}

export function logout() {
    clearSession();
    window.location.href = "/index.html";
}

export async function requireRole(expectedRole) {
    const token = getToken();
    if (!token) {
        window.location.href = "/auth.html";
        return null;
    }
    try {
        const res = await apiRequest("/api/v1/auth/me");
        const user = res.data;
        saveSession(token, user);
        if (expectedRole && user.role !== expectedRole) {
            window.location.href = roleHomeUrl(user.role);
            return null;
        }
        return user;
    } catch {
        clearSession();
        window.location.href = "/auth.html";
        return null;
    }
}

export async function syncOptionalUser() {
    const token = getToken();
    if (!token) return null;
    try {
        const res = await apiRequest("/api/v1/auth/me");
        saveSession(token, res.data);
        return res.data;
    } catch {
        clearSession();
        return null;
    }
}

export { getStoredUser };
