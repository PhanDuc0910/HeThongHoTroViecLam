import { apiRequest, downloadProtectedFile } from "./api.js";
import { logout, requireRole } from "./auth.js";
import {
    escapeHtml, formatDate, formatDateTime, formatMoney, formatSalary,
    initNotificationBell, openDocumentModal, showToast, statusBadgeHtml
} from "./ui.js";

let currentUser = null;
let charts = {};
let allSkills = [];
let selectedCourseSkillIds = new Set();

async function init() {
    currentUser = await requireRole("ADMIN");
    if (!currentUser) return;

    document.getElementById("headerAdminName").textContent = currentUser.fullName;
    document.getElementById("sidebarAdminName").textContent = currentUser.fullName;
    document.getElementById("btnLogout").onclick = logout;

    initNotificationBell("notifBellBtn", "notifBadge", "notifList", "notifMarkAll");
    bindTabs();
    bindEvents();

    const skillRes = await apiRequest("/api/v1/public/skills");
    allSkills = skillRes.data || [];

    await loadDashboard();

    const hashTab = window.location.hash?.replace("#", "");
    if (["dashboard", "moderation", "employers", "seekers", "users", "courses"].includes(hashTab)) {
        switchTab(hashTab);
    }
}

function bindTabs() {
    document.querySelectorAll("[data-tab]").forEach(btn => {
        btn.addEventListener("click", () => switchTab(btn.dataset.tab));
    });
}

async function switchTab(tabName) {
    document.querySelectorAll("[data-tab]").forEach(b => b.classList.toggle("active", b.dataset.tab === tabName));
    document.querySelectorAll(".tab-panel").forEach(p => p.classList.toggle("d-none", p.id !== `panel-${tabName}`));
    window.history.replaceState(null, "", `#${tabName}`);

    if (tabName === "dashboard") await loadDashboard();
    if (tabName === "moderation") await loadModerationJobs();
    if (tabName === "employers") await loadEmployers();
    if (tabName === "seekers") await loadSeekers();
    if (tabName === "users") await loadUsers();
    if (tabName === "courses") await loadCourses();
}

function bindEvents() {
    document.getElementById("modStatusFilter").onchange = loadModerationJobs;
    document.getElementById("empStatusFilter").onchange = loadEmployers;
    document.getElementById("seekerStatusFilter").onchange = loadSeekers;
    document.getElementById("btnFilterUsers").onclick = loadUsers;

    document.getElementById("btnExportExcel").onclick = async () => {
        try {
            showToast("Đang tổng hợp báo cáo Excel...", "info");
            await downloadProtectedFile("/api/v1/admin/reports/export/excel", "BaoCao-ViecLamAnSinh.xlsx");
            showToast("Đã tải báo cáo Excel (.xlsx) thành công!", "success");
        } catch (err) {
            showToast(err.message, "danger");
        }
    };

    document.getElementById("btnExportPdf").onclick = async () => {
        try {
            showToast("Đang xuất báo cáo PDF tiếng Việt...", "info");
            await downloadProtectedFile("/api/v1/admin/reports/export/pdf", "BaoCao-ViecLamAnSinh.pdf");
            showToast("Đã tải báo cáo PDF (.pdf) thành công!", "success");
        } catch (err) {
            showToast(err.message, "danger");
        }
    };

    document.getElementById("btnAddCourse").onclick = () => {
        selectedCourseSkillIds = new Set();
        document.getElementById("courseForm").reset();
        renderCourseSkillsPicker();
        bootstrap.Modal.getOrCreateInstance(document.getElementById("courseModal")).show();
    };

    document.getElementById("courseForm").onsubmit = async (e) => {
        e.preventDefault();
        try {
            const res = await apiRequest("/api/v1/admin/courses", {
                method: "POST",
                body: {
                    title: document.getElementById("cfTitle").value,
                    providerName: document.getElementById("cfProvider").value,
                    format: document.getElementById("cfFormat").value,
                    durationWeeks: Number(document.getElementById("cfWeeks").value || 4),
                    tuitionFee: Number(document.getElementById("cfFee").value || 0),
                    province: document.getElementById("cfProvince").value,
                    address: document.getElementById("cfAddress").value,
                    description: document.getElementById("cfDesc").value,
                    bhtnSupported: document.getElementById("cfBhtn").checked,
                    active: true,
                    skillIds: Array.from(selectedCourseSkillIds)
                }
            });
            showToast(res.message, "success");
            bootstrap.Modal.getInstance(document.getElementById("courseModal"))?.hide();
            loadCourses();
        } catch (err) {
            showToast(err.message, "danger");
        }
    };
}

async function loadDashboard() {
    try {
        const res = await apiRequest("/api/v1/admin/dashboard/stats");
        const s = res.data;

        document.getElementById("kpiCardsRow").innerHTML = `
            <div class="col-6 col-lg-3">
                <div class="kpi-card">
                    <div class="small text-muted fw-semibold">Người thất nghiệp</div>
                    <div class="kpi-value text-primary mt-1">${s.totalSeekers}</div>
                    <div class="small text-success mt-1">${s.verifiedSeekers} đã xác minh • ${s.pendingSeekers} chờ duyệt</div>
                </div>
            </div>
            <div class="col-6 col-lg-3">
                <div class="kpi-card">
                    <div class="small text-muted fw-semibold">Doanh nghiệp</div>
                    <div class="kpi-value text-success mt-1">${s.totalEmployers}</div>
                    <div class="small text-muted mt-1">${s.verifiedEmployers} xác thực • ${s.pendingEmployers} chờ duyệt</div>
                </div>
            </div>
            <div class="col-6 col-lg-3">
                <div class="kpi-card">
                    <div class="small text-muted fw-semibold">Tin tuyển dụng</div>
                    <div class="kpi-value text-warning-emphasis mt-1">${s.approvedJobs}</div>
                    <div class="small text-danger mt-1">${s.pendingJobs} tin đang chờ duyệt</div>
                </div>
            </div>
            <div class="col-6 col-lg-3">
                <div class="kpi-card">
                    <div class="small text-muted fw-semibold">Tỷ lệ kết nối thành công</div>
                    <div class="kpi-value text-success mt-1">${s.seekerPlacementRate}%</div>
                    <div class="small text-muted mt-1">${s.employedSeekersCount}/${s.totalSeekers} lao động đã có việc (${s.acceptedApplications}/${s.totalApplications} đơn)</div>
                </div>
            </div>
        `;

        renderChart("chartAge", "bar", {
            labels: s.ageDistribution.map(x => x.label),
            datasets: [{
                label: "Số người thất nghiệp",
                data: s.ageDistribution.map(x => x.count),
                backgroundColor: "#0f52ba",
                borderRadius: 6
            }]
        });

        renderChart("chartGender", "doughnut", {
            labels: s.genderDistribution.map(x => x.label),
            datasets: [{
                data: s.genderDistribution.map(x => x.count),
                backgroundColor: ["#2563eb", "#ec4899", "#94a3b8"]
            }]
        });

        renderChart("chartProvince", "bar", {
            labels: s.provinceDistribution.map(x => x.label),
            datasets: [{
                label: "Số người thất nghiệp",
                data: s.provinceDistribution.map(x => x.count),
                backgroundColor: "#15803d",
                borderRadius: 6
            }]
        }, { indexAxis: "y" });

        renderChart("chartStatus", "bar", {
            labels: s.applicationStatusDistribution.map(x => x.label),
            datasets: [{
                label: "Số đơn ứng tuyển",
                data: s.applicationStatusDistribution.map(x => x.count),
                backgroundColor: ["#64748b", "#0ea5e9", "#2563eb", "#16a34a", "#dc2626"],
                borderRadius: 6
            }]
        });

        renderChart("chartIndustry", "bar", {
            labels: s.industryStats.map(x => x.industryName),
            datasets: [
                { label: "Tin đang tuyển", data: s.industryStats.map(x => x.openJobs), backgroundColor: "#0f52ba", borderRadius: 4 },
                { label: "Tổng ứng tuyển", data: s.industryStats.map(x => x.totalApplications), backgroundColor: "#f59e0b", borderRadius: 4 },
                { label: "Được nhận việc", data: s.industryStats.map(x => x.acceptedApplications), backgroundColor: "#16a34a", borderRadius: 4 }
            ]
        });
    } catch (err) {
        showToast(err.message, "danger");
    }
}

function renderChart(canvasId, type, data, extraOptions = {}) {
    const ctx = document.getElementById(canvasId);
    if (!ctx) return;
    if (charts[canvasId]) charts[canvasId].destroy();
    charts[canvasId] = new Chart(ctx, {
        type,
        data,
        options: {
            responsive: true,
            plugins: { legend: { position: "bottom" } },
            ...extraOptions
        }
    });
}

async function loadModerationJobs() {
    const status = document.getElementById("modStatusFilter").value;
    const url = status ? `/api/v1/admin/jobs?status=${status}` : "/api/v1/admin/jobs";
    const box = document.getElementById("modJobsList");
    box.innerHTML = `<div class="app-card p-4 text-center text-muted">Đang tải danh sách tin...</div>`;
    try {
        const res = await apiRequest(url);
        const jobs = res.data || [];
        if (jobs.length === 0) {
            box.innerHTML = `<div class="app-card p-5 text-center text-muted">Không có tin tuyển dụng nào trong mục này.</div>`;
            return;
        }
        box.innerHTML = jobs.map(j => `
            <div class="app-card p-3 p-md-4 ${j.scamWarningFlags ? "border-danger border-2" : ""}">
                <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
                    <div>
                        <h5 class="fw-bold mb-1">${escapeHtml(j.title)}</h5>
                        <div class="small text-muted">
                            <strong>${escapeHtml(j.companyName)}</strong> • ${escapeHtml(j.workAddress)}
                            • <strong class="text-success">${formatSalary(j.salaryMin, j.salaryMax, j.salaryNegotiable)}</strong>
                            • Đăng lúc: ${formatDateTime(j.createdAt)}
                        </div>
                    </div>
                    <div>${statusBadgeHtml(j.status, j.statusLabel)}</div>
                </div>
                ${j.scamWarningFlags ? `
                    <div class="scam-alert mb-2">
                        <strong><i class="bi bi-shield-fill-exclamation me-1"></i>CẢNH BÁO TỰ ĐỘNG (ANTI-SCAM):</strong>
                        ${escapeHtml(j.scamWarningFlags)}
                    </div>` : ""}
                ${j.moderationNote ? `<div class="small text-muted mb-2"><strong>Ghi chú kiểm duyệt:</strong> ${escapeHtml(j.moderationNote)}</div>` : ""}
                <div class="d-flex flex-wrap gap-2 pt-2 border-top">
                    <button class="btn btn-success btn-sm" data-mod-approve="${j.id}"><i class="bi bi-check-lg"></i> Duyệt tin</button>
                    <button class="btn btn-danger btn-sm" data-mod-reject="${j.id}"><i class="bi bi-x-lg"></i> Từ chối (nhập lý do)</button>
                </div>
            </div>
        `).join("");

        box.querySelectorAll("[data-mod-approve]").forEach(b => {
            b.onclick = async () => {
                try {
                    const r = await apiRequest(`/api/v1/admin/jobs/${b.dataset.modApprove}/moderate`, {
                        method: "PATCH",
                        body: { approved: true, reason: "Tin tuyển dụng minh bạch, hợp lệ." }
                    });
                    showToast(r.message, "success");
                    loadModerationJobs();
                } catch (err) {
                    showToast(err.message, "danger");
                }
            };
        });
        box.querySelectorAll("[data-mod-reject]").forEach(b => {
            b.onclick = async () => {
                const reason = prompt("Nhập lý do từ chối tin tuyển dụng (chống lừa đảo / thiếu thông tin):", "Tin có dấu hiệu vi phạm quy định tuyển dụng / yêu cầu đặt cọc.");
                if (!reason) return;
                try {
                    const r = await apiRequest(`/api/v1/admin/jobs/${b.dataset.modReject}/moderate`, {
                        method: "PATCH",
                        body: { approved: false, reason }
                    });
                    showToast(r.message, "warning");
                    loadModerationJobs();
                } catch (err) {
                    showToast(err.message, "danger");
                }
            };
        });
    } catch (err) {
        box.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
    }
}

async function loadEmployers() {
    const status = document.getElementById("empStatusFilter").value;
    const url = status ? `/api/v1/admin/employers?status=${status}` : "/api/v1/admin/employers";
    const box = document.getElementById("adminEmployersList");
    try {
        const res = await apiRequest(url);
        const list = res.data || [];
        box.innerHTML = list.length === 0
            ? `<div class="app-card p-5 text-center text-muted">Không có doanh nghiệp nào.</div>`
            : list.map(e => `
                <div class="app-card p-3 p-md-4">
                    <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
                        <div>
                            <h5 class="fw-bold mb-1">${escapeHtml(e.companyName)}</h5>
                            <div class="small text-muted">MST: <strong>${escapeHtml(e.taxCode)}</strong> • ${escapeHtml(e.industryName || "Chưa chọn ngành")} • ${escapeHtml(e.province || "")}</div>
                            <div class="small text-muted">Liên hệ: ${escapeHtml(e.contactPerson || e.fullName)} (${escapeHtml(e.contactPhone || "")}) • ${escapeHtml(e.email)}</div>
                        </div>
                        <div>${statusBadgeHtml(e.verificationStatus, e.verificationStatusLabel)}</div>
                    </div>
                    ${e.verificationNote ? `<div class="small text-muted mb-2"><strong>Ghi chú:</strong> ${escapeHtml(e.verificationNote)}</div>` : ""}
                    <div class="d-flex flex-wrap gap-2 pt-2 border-top">
                        <button class="btn btn-outline-primary btn-sm" data-view-gpkd="${escapeHtml(e.businessLicenseUrl || "")}" data-view-name="${escapeHtml(e.companyName)}">
                            <i class="bi bi-file-earmark-image"></i> Xem GPKD
                        </button>
                        <button class="btn btn-success btn-sm" data-emp-verify="${e.id}"><i class="bi bi-patch-check"></i> Xác thực</button>
                        <button class="btn btn-danger btn-sm" data-emp-reject="${e.id}"><i class="bi bi-x-circle"></i> Từ chối</button>
                    </div>
                </div>`).join("");

        box.querySelectorAll("[data-view-gpkd]").forEach(b => {
            b.onclick = () => openDocumentModal("Giấy phép kinh doanh — " + b.dataset.viewName, b.dataset.viewGpkd);
        });
        box.querySelectorAll("[data-emp-verify]").forEach(b => {
            b.onclick = async () => {
                try {
                    const r = await apiRequest(`/api/v1/admin/employers/${b.dataset.empVerify}/verify`, {
                        method: "PATCH",
                        body: { approved: true, note: "GPKD và MST hợp lệ." }
                    });
                    showToast(r.message, "success");
                    loadEmployers();
                } catch (err) { showToast(err.message, "danger"); }
            };
        });
        box.querySelectorAll("[data-emp-reject]").forEach(b => {
            b.onclick = async () => {
                const note = prompt("Nhập lý do từ chối xác thực doanh nghiệp:", "Thông tin MST chưa khớp với Giấy phép kinh doanh.");
                if (!note) return;
                try {
                    const r = await apiRequest(`/api/v1/admin/employers/${b.dataset.empReject}/verify`, {
                        method: "PATCH",
                        body: { approved: false, note }
                    });
                    showToast(r.message, "warning");
                    loadEmployers();
                } catch (err) { showToast(err.message, "danger"); }
            };
        });
    } catch (err) {
        box.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
    }
}

async function loadSeekers() {
    const status = document.getElementById("seekerStatusFilter").value;
    const url = status ? `/api/v1/admin/seekers?status=${status}` : "/api/v1/admin/seekers";
    const box = document.getElementById("adminSeekersList");
    try {
        const res = await apiRequest(url);
        const list = res.data || [];
        box.innerHTML = list.length === 0
            ? `<div class="app-card p-5 text-center text-muted">Không có hồ sơ người thất nghiệp nào.</div>`
            : list.map(s => `
                <div class="app-card p-3 p-md-4">
                    <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
                        <div>
                            <h5 class="fw-bold mb-1">${escapeHtml(s.fullName)}
                                ${s.vneidVerified ? `<span class="badge bg-primary-subtle text-primary small ms-1">VNeID ✓</span>` : `<span class="badge bg-light text-muted border small ms-1">Chưa VNeID</span>`}
                            </h5>
                            <div class="small text-muted">CCCD: <strong>${escapeHtml(s.cccdNumber || "Chưa nhập")}</strong> • ${escapeHtml(s.genderLabel || "")} • Sinh: ${formatDate(s.dateOfBirth)} • ${escapeHtml(s.province || "")}</div>
                            <div class="small text-muted">Ngày nghỉ việc: ${formatDate(s.unemploymentStartDate)} • Lý do: ${escapeHtml(s.unemploymentReason || "Chưa khai báo")} • ${s.receivingBhtn ? "<strong class='text-success'>Hưởng BHTN</strong>" : "Không hưởng BHTN"}</div>
                        </div>
                        <div>${statusBadgeHtml(s.verificationStatus, s.verificationStatusLabel)}</div>
                    </div>
                    ${s.verificationNote ? `<div class="small text-muted mb-2"><strong>Ghi chú xác minh:</strong> ${escapeHtml(s.verificationNote)}</div>` : ""}
                    <div class="d-flex flex-wrap gap-2 pt-2 border-top">
                        <button class="btn btn-outline-primary btn-sm" data-view-proof="${escapeHtml(s.unemploymentProofUrl || "")}" data-proof-name="${escapeHtml(s.fullName)}">
                            <i class="bi bi-file-earmark-medical"></i> Xem minh chứng thất nghiệp
                        </button>
                        <button class="btn btn-success btn-sm" data-sk-verify="${s.id}"><i class="bi bi-check-circle"></i> Xác minh hợp lệ</button>
                        <button class="btn btn-danger btn-sm" data-sk-reject="${s.id}"><i class="bi bi-x-circle"></i> Từ chối</button>
                    </div>
                </div>`).join("");

        box.querySelectorAll("[data-view-proof]").forEach(b => {
            b.onclick = () => openDocumentModal("Minh chứng thất nghiệp — " + b.dataset.proofName, b.dataset.viewProof);
        });
        box.querySelectorAll("[data-sk-verify]").forEach(b => {
            b.onclick = async () => {
                try {
                    const r = await apiRequest(`/api/v1/admin/seekers/${b.dataset.skVerify}/verify`, {
                        method: "PATCH",
                        body: { approved: true, note: "Hồ sơ minh chứng tình trạng thất nghiệp hợp lệ." }
                    });
                    showToast(r.message, "success");
                    loadSeekers();
                } catch (err) { showToast(err.message, "danger"); }
            };
        });
        box.querySelectorAll("[data-sk-reject]").forEach(b => {
            b.onclick = async () => {
                const note = prompt("Nhập lý do từ chối xác minh thất nghiệp:", "Ảnh minh chứng bị mờ hoặc thiếu dấu xác nhận.");
                if (!note) return;
                try {
                    const r = await apiRequest(`/api/v1/admin/seekers/${b.dataset.skReject}/verify`, {
                        method: "PATCH",
                        body: { approved: false, note }
                    });
                    showToast(r.message, "warning");
                    loadSeekers();
                } catch (err) { showToast(err.message, "danger"); }
            };
        });
    } catch (err) {
        box.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
    }
}

async function loadUsers() {
    const params = new URLSearchParams();
    const kw = document.getElementById("userKeyword").value.trim();
    const role = document.getElementById("userRoleFilter").value;
    const status = document.getElementById("userStatusFilter").value;
    if (kw) params.set("keyword", kw);
    if (role) params.set("role", role);
    if (status) params.set("status", status);

    const tbody = document.getElementById("adminUsersTable");
    try {
        const res = await apiRequest("/api/v1/admin/users?" + params.toString());
        const users = res.data || [];
        tbody.innerHTML = users.map(u => `
            <tr>
                <td>
                    <div class="fw-bold">${escapeHtml(u.fullName)}</div>
                    <div class="text-muted">${escapeHtml(u.email)} • ${escapeHtml(u.phone)}</div>
                    ${u.lockReason ? `<div class="text-danger">Lý do khóa: ${escapeHtml(u.lockReason)}</div>` : ""}
                </td>
                <td><span class="badge bg-light text-dark border">${escapeHtml(u.roleLabel)}</span></td>
                <td>${statusBadgeHtml(u.status, u.statusLabel)}</td>
                <td>${formatDateTime(u.createdAt)}</td>
                <td class="text-end">
                    ${u.id === currentUser.id
                        ? `<span class="text-muted">Đang đăng nhập</span>`
                        : (u.status === "ACTIVE"
                            ? `<button class="btn btn-outline-danger btn-sm" data-lock-user="${u.id}"><i class="bi bi-lock"></i> Khóa</button>`
                            : `<button class="btn btn-outline-success btn-sm" data-unlock-user="${u.id}"><i class="bi bi-unlock"></i> Mở khóa</button>`)}
                </td>
            </tr>
        `).join("");

        tbody.querySelectorAll("[data-lock-user]").forEach(b => {
            b.onclick = async () => {
                const reason = prompt("Nhập lý do khóa tài khoản:", "Vi phạm quy định sử dụng nền tảng.");
                if (!reason) return;
                try {
                    const r = await apiRequest(`/api/v1/admin/users/${b.dataset.lockUser}/status`, {
                        method: "PATCH",
                        body: { status: "LOCKED", reason }
                    });
                    showToast(r.message, "warning");
                    loadUsers();
                } catch (err) { showToast(err.message, "danger"); }
            };
        });
        tbody.querySelectorAll("[data-unlock-user]").forEach(b => {
            b.onclick = async () => {
                try {
                    const r = await apiRequest(`/api/v1/admin/users/${b.dataset.unlockUser}/status`, {
                        method: "PATCH",
                        body: { status: "ACTIVE" }
                    });
                    showToast(r.message, "success");
                    loadUsers();
                } catch (err) { showToast(err.message, "danger"); }
            };
        });
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="5" class="text-danger p-3">${escapeHtml(err.message)}</td></tr>`;
    }
}

async function loadCourses() {
    const grid = document.getElementById("adminCoursesList");
    try {
        const res = await apiRequest("/api/v1/admin/courses");
        const courses = res.data || [];
        grid.innerHTML = courses.map(c => `
            <div class="col-md-6">
                <div class="app-card p-3 h-100 d-flex flex-column justify-content-between">
                    <div>
                        <div class="d-flex justify-content-between mb-1">
                            <span class="badge ${c.bhtnSupported ? "bg-success" : "bg-secondary"}">${c.bhtnSupported ? "Hỗ trợ BHTN" : "Khóa nghề"}</span>
                            <span class="small text-muted">${c.durationWeeks} tuần • ${escapeHtml(c.formatLabel)}</span>
                        </div>
                        <h6 class="fw-bold mb-1">${escapeHtml(c.title)}</h6>
                        <div class="small text-muted mb-2">${escapeHtml(c.providerName)} • ${escapeHtml(c.province || "Toàn quốc")} • ${formatMoney(c.tuitionFee)}</div>
                        <div class="d-flex flex-wrap gap-1 mb-2">
                            ${(c.skills || []).map(sk => `<span class="skill-chip">${escapeHtml(sk.name)}</span>`).join("")}
                        </div>
                    </div>
                    <div class="text-end pt-2 border-top">
                        <button class="btn btn-outline-danger btn-sm" data-del-course="${c.id}"><i class="bi bi-trash"></i> Xóa</button>
                    </div>
                </div>
            </div>
        `).join("");

        grid.querySelectorAll("[data-del-course]").forEach(b => {
            b.onclick = async () => {
                if (!confirm("Xóa khóa học nghề này?")) return;
                try {
                    await apiRequest(`/api/v1/admin/courses/${b.dataset.delCourse}`, { method: "DELETE" });
                    showToast("Đã xóa khóa học.", "success");
                    loadCourses();
                } catch (err) { showToast(err.message, "danger"); }
            };
        });
    } catch (err) {
        grid.innerHTML = `<div class="col-12 alert alert-danger">${escapeHtml(err.message)}</div>`;
    }
}

function renderCourseSkillsPicker() {
    const box = document.getElementById("courseSkillsPicker");
    box.innerHTML = allSkills.map(s => `
        <span class="skill-select-chip ${selectedCourseSkillIds.has(s.id) ? "active" : ""}" data-csk="${s.id}">
            ${escapeHtml(s.name)}
        </span>
    `).join("");
    box.querySelectorAll("[data-csk]").forEach(el => {
        el.onclick = () => {
            const id = Number(el.dataset.csk);
            if (selectedCourseSkillIds.has(id)) selectedCourseSkillIds.delete(id);
            else selectedCourseSkillIds.add(id);
            renderCourseSkillsPicker();
        };
    });
}

init();
