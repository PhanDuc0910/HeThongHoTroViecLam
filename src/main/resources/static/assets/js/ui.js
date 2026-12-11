import { apiRequest } from "./api.js";

export function escapeHtml(str) {
    if (str === null || str === undefined) return "";
    return String(str)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}

export function showToast(message, type = "success") {
    let stack = document.getElementById("toast-stack");
    if (!stack) {
        stack = document.createElement("div");
        stack.id = "toast-stack";
        document.body.appendChild(stack);
    }
    const bgMap = {
        success: "text-bg-success",
        danger: "text-bg-danger",
        warning: "text-bg-warning",
        info: "text-bg-primary"
    };
    const el = document.createElement("div");
    el.className = `toast align-items-center ${bgMap[type] || "text-bg-dark"} border-0 show shadow`;
    el.innerHTML = `
        <div class="d-flex">
            <div class="toast-body fw-semibold">${escapeHtml(message)}</div>
            <button type="button" class="btn-close btn-close-white me-2 m-auto" aria-label="Đóng"></button>
        </div>`;
    el.querySelector(".btn-close").onclick = () => el.remove();
    stack.appendChild(el);
    setTimeout(() => el.remove(), 4500);
}

export function formatSalary(min, max, negotiable) {
    if (negotiable || (!min && !max)) return "Thỏa thuận";
    const toTr = (v) => {
        const tr = v / 1_000_000;
        return Number.isInteger(tr) ? `${tr}` : tr.toFixed(1);
    };
    if (min && max) return `${toTr(min)} - ${toTr(max)} triệu/tháng`;
    if (min) return `Từ ${toTr(min)} triệu/tháng`;
    return `Tới ${toTr(max)} triệu/tháng`;
}

export function formatMoney(amount) {
    if (amount === null || amount === undefined || amount === 0) return "Miễn phí (0 đ)";
    return new Intl.NumberFormat("vi-VN").format(amount) + " đ";
}

export function formatDateTime(iso) {
    if (!iso) return "";
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) return iso;
    return d.toLocaleString("vi-VN", {
        hour: "2-digit", minute: "2-digit",
        day: "2-digit", month: "2-digit", year: "numeric"
    });
}

export function formatDate(iso) {
    if (!iso) return "Chưa cập nhật";
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) return iso;
    return d.toLocaleDateString("vi-VN");
}

export function statusBadgeHtml(status, label) {
    const map = {
        VERIFIED: "bg-success-subtle text-success border border-success-subtle",
        APPROVED: "bg-success-subtle text-success border border-success-subtle",
        ACCEPTED: "bg-success text-white",
        ACTIVE: "bg-success-subtle text-success border border-success-subtle",
        PENDING: "bg-warning-subtle text-warning-emphasis border border-warning-subtle",
        PENDING_APPROVAL: "bg-warning-subtle text-warning-emphasis border border-warning-subtle",
        SUBMITTED: "bg-secondary-subtle text-secondary-emphasis",
        VIEWED: "bg-info-subtle text-info-emphasis",
        INTERVIEW: "bg-primary text-white",
        REJECTED: "bg-danger-subtle text-danger border border-danger-subtle",
        LOCKED: "bg-danger text-white",
        CLOSED: "bg-dark-subtle text-dark",
        UNSUBMITTED: "bg-light text-muted border"
    };
    return `<span class="badge rounded-pill px-2 py-1 ${map[status] || "bg-secondary"}">${escapeHtml(label || status)}</span>`;
}

export function matchBadgeHtml(matching) {
    if (!matching || !matching.totalScore) return "";
    const score = matching.totalScore;
    const cls = score >= 75 ? "match-high" : (score >= 55 ? "match-mid" : "match-low");
    return `
        <div class="match-ring ${cls}" title="Kỹ năng ${matching.skillScore}% • Khoảng cách ${matching.distanceScore}% • Lương ${matching.salaryScore}%">
            <div style="font-size:1.15rem">${score}%</div>
            <div style="font-size:0.68rem;font-weight:700">PHÙ HỢP</div>
        </div>`;
}

export function renderPipelineHtml(status) {
    const steps = [
        { key: "SUBMITTED", label: "1. Đã gửi", icon: "bi-send" },
        { key: "VIEWED", label: "2. Đã xem", icon: "bi-eye" },
        { key: "INTERVIEW", label: "3. Phỏng vấn", icon: "bi-calendar-event" },
        { key: "RESULT", label: status === "REJECTED" ? "4. Từ chối" : "4. Được nhận", icon: status === "REJECTED" ? "bi-x-circle" : "bi-check-circle" }
    ];
    const order = { SUBMITTED: 0, VIEWED: 1, INTERVIEW: 2, ACCEPTED: 3, REJECTED: 3 };
    const idx = order[status] ?? 0;

    return `<div class="pipeline-steps">` + steps.map((s, i) => {
        let cls = "";
        if (status === "REJECTED" && i === 3) cls = "rejected";
        else if (status === "ACCEPTED" && i <= 3) cls = "done";
        else if (i < idx) cls = "done";
        else if (i === idx) cls = "current";
        return `<div class="pipeline-step ${cls}"><i class="bi ${s.icon} d-block mb-1"></i>${s.label}</div>`;
    }).join("") + `</div>`;
}

export async function initNotificationBell(bellBtnId, badgeId, listId, markAllBtnId) {
    const badgeEl = document.getElementById(badgeId);
    const listEl = document.getElementById(listId);
    const markAllBtn = document.getElementById(markAllBtnId);
    if (!badgeEl || !listEl) return;

    async function load() {
        try {
            const res = await apiRequest("/api/v1/notifications");
            const { items, unreadCount } = res.data;
            badgeEl.textContent = unreadCount > 99 ? "99+" : unreadCount;
            badgeEl.classList.toggle("d-none", unreadCount === 0);

            if (!items || items.length === 0) {
                listEl.innerHTML = `<div class="p-3 text-center text-muted small">Chưa có thông báo nào.</div>`;
                return;
            }
            listEl.innerHTML = items.map(n => `
                <div class="p-2 px-3 border-bottom ${n.read ? "" : "bg-primary-subtle bg-opacity-25"}" data-notif-id="${n.id}" style="cursor:pointer">
                    <div class="d-flex justify-content-between gap-2">
                        <strong class="small">${escapeHtml(n.title)}</strong>
                        ${n.read ? "" : `<span class="badge bg-primary rounded-pill" style="height:18px">Mới</span>`}
                    </div>
                    <div class="small text-muted mt-1">${escapeHtml(n.content)}</div>
                    <div class="text-muted mt-1" style="font-size:0.72rem">${formatDateTime(n.createdAt)}</div>
                </div>
            `).join("");

            listEl.querySelectorAll("[data-notif-id]").forEach(el => {
                el.addEventListener("click", async () => {
                    const id = el.dataset.notifId;
                    try {
                        await apiRequest(`/api/v1/notifications/${id}/read`, { method: "PATCH" });
                        load();
                    } catch {}
                });
            });
        } catch {}
    }

    if (markAllBtn) {
        markAllBtn.onclick = async (e) => {
            e.preventDefault();
            e.stopPropagation();
            try {
                await apiRequest("/api/v1/notifications/read-all", { method: "PATCH" });
                load();
            } catch {}
        };
    }

    await load();
    setInterval(load, 20000);
    return load;
}

export function openDocumentModal(title, url) {
    let modalEl = document.getElementById("globalDocModal");
    if (!modalEl) {
        document.body.insertAdjacentHTML("beforeend", `
            <div class="modal fade" id="globalDocModal" tabindex="-1">
                <div class="modal-dialog modal-lg modal-dialog-centered">
                    <div class="modal-content">
                        <div class="modal-header">
                            <h5 class="modal-title fw-bold" id="globalDocTitle">Xem tài liệu</h5>
                            <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                        </div>
                        <div class="modal-body text-center bg-light" id="globalDocBody"></div>
                    </div>
                </div>
            </div>`);
        modalEl = document.getElementById("globalDocModal");
    }
    document.getElementById("globalDocTitle").textContent = title;
    const body = document.getElementById("globalDocBody");
    if (!url) {
        body.innerHTML = `<p class="text-muted py-4">Chưa có tệp tài liệu nào được tải lên.</p>`;
    } else if (url.toLowerCase().endsWith(".pdf")) {
        body.innerHTML = `<iframe src="${escapeHtml(url)}" style="width:100%;height:500px;border:0"></iframe>
            <div class="mt-2"><a href="${escapeHtml(url)}" target="_blank" class="btn btn-sm btn-outline-primary">Mở trong tab mới</a></div>`;
    } else {
        body.innerHTML = `<img src="${escapeHtml(url)}" alt="Tài liệu minh chứng" class="img-fluid rounded shadow-sm" style="max-height:520px">`;
    }
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
}
