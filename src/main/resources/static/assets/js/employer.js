import { apiRequest, downloadProtectedFile } from "./api.js";
import { logout, requireRole } from "./auth.js";
import { getCoordinates, populateDistrictSelect, populateProvinceSelect } from "./locations.js";
import {
    escapeHtml, formatDateTime, formatMoney, formatSalary,
    initNotificationBell, openDocumentModal, showToast, statusBadgeHtml
} from "./ui.js";

let currentUser = null;
let myProfile = null;
let myJobs = [];
let allSkills = [];
let selectedJobSkillIds = new Set();
let activePartnerId = null;
let activePartnerName = "";
let chatPollTimer = null;

async function init() {
    currentUser = await requireRole("EMPLOYER");
    if (!currentUser) return;

    document.getElementById("btnLogout").onclick = logout;
    initNotificationBell("notifBellBtn", "notifBadge", "notifList", "notifMarkAll");
    bindTabs();
    bindEvents();

    await loadCatalogs();
    await loadProfile();
    await loadMyJobs();

    const hashTab = window.location.hash?.replace("#", "");
    if (["jobs", "applications", "candidates", "profile", "messages"].includes(hashTab)) {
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

    if (tabName !== "messages" && chatPollTimer) {
        clearInterval(chatPollTimer);
        chatPollTimer = null;
    }

    if (tabName === "jobs") await loadMyJobs();
    if (tabName === "applications") await loadApplications();
    if (tabName === "candidates") await searchCandidates();
    if (tabName === "profile") await loadProfile();
    if (tabName === "messages") {
        await loadConversations();
        if (!chatPollTimer) {
            chatPollTimer = setInterval(() => {
                if (activePartnerId) loadThread(activePartnerId, activePartnerName, true);
            }, 5000);
        }
    }
}

function bindEvents() {
    document.getElementById("btnOpenNewJob").onclick = () => openJobModal(null);
    document.getElementById("appJobSelect").onchange = loadApplications;
    document.getElementById("filterAutoPassed").onchange = loadApplications;
    document.getElementById("btnSearchCandidates").onclick = searchCandidates;
    document.getElementById("candVerifiedOnly").onchange = searchCandidates;

    document.getElementById("epProvince").onchange = () => {
        populateDistrictSelect(document.getElementById("epDistrict"), document.getElementById("epProvince").value);
    };
    document.getElementById("jfProvince").onchange = () => {
        populateDistrictSelect(document.getElementById("jfDistrict"), document.getElementById("jfProvince").value);
    };

    document.getElementById("btnUploadGpkd").onclick = async () => {
        const input = document.getElementById("gpkdFileInput");
        if (!input.files || !input.files[0]) {
            showToast("Vui lòng chọn tệp Giấy phép kinh doanh trước.", "warning");
            return;
        }
        const fd = new FormData();
        fd.append("file", input.files[0]);
        try {
            const res = await apiRequest("/api/v1/employer/business-license", { method: "POST", body: fd });
            myProfile = res.data;
            populateProfile();
            showToast(res.message, "success");
        } catch (err) {
            showToast(err.message, "danger");
        }
    };

    document.getElementById("btnViewGpkd").onclick = () => {
        if (myProfile?.businessLicenseUrl) {
            openDocumentModal("Giấy phép kinh doanh doanh nghiệp", myProfile.businessLicenseUrl);
        }
    };

    document.getElementById("employerProfileForm").onsubmit = async (e) => {
        e.preventDefault();
        const prov = document.getElementById("epProvince").value;
        const dist = document.getElementById("epDistrict").value;
        const coords = getCoordinates(prov, dist);
        const indVal = document.getElementById("epIndustry").value;
        try {
            const res = await apiRequest("/api/v1/employer/profile", {
                method: "PUT",
                body: {
                    companyName: document.getElementById("epCompanyName").value,
                    taxCode: document.getElementById("epTaxCode").value,
                    industryId: indVal ? Number(indVal) : null,
                    companySize: document.getElementById("epSize").value,
                    website: document.getElementById("epWebsite").value,
                    contactPerson: document.getElementById("epContactPerson").value,
                    contactPhone: document.getElementById("epContactPhone").value,
                    province: prov,
                    district: dist,
                    addressDetail: document.getElementById("epAddress").value,
                    latitude: coords?.lat || null,
                    longitude: coords?.lng || null,
                    description: document.getElementById("epDescription").value
                }
            });
            myProfile = res.data;
            populateProfile();
            showToast(res.message, "success");
        } catch (err) {
            showToast(err.message, "danger");
        }
    };

    document.getElementById("jobUpsertForm").onsubmit = async (e) => {
        e.preventDefault();
        const jobId = document.getElementById("jfId").value;
        const prov = document.getElementById("jfProvince").value;
        const dist = document.getElementById("jfDistrict").value;
        const coords = getCoordinates(prov, dist);
        const indVal = document.getElementById("jfIndustry").value;
        const salMin = document.getElementById("jfSalMin").value;
        const salMax = document.getElementById("jfSalMax").value;
        const maxDist = document.getElementById("jfMaxDist").value;
        const minScore = document.getElementById("jfMinScore").value;

        const payload = {
            title: document.getElementById("jfTitle").value,
            industryId: indVal ? Number(indVal) : null,
            employmentType: document.getElementById("jfType").value,
            salaryMin: salMin ? Number(salMin) : null,
            salaryMax: salMax ? Number(salMax) : null,
            salaryNegotiable: !salMin && !salMax,
            positionsCount: Number(document.getElementById("jfPositions").value || 1),
            province: prov,
            district: dist,
            workAddress: document.getElementById("jfAddress").value,
            latitude: coords?.lat || null,
            longitude: coords?.lng || null,
            deadline: document.getElementById("jfDeadline").value || null,
            description: document.getElementById("jfDesc").value,
            requirements: document.getElementById("jfReq").value,
            benefits: document.getElementById("jfBenefits").value,
            noExperienceRequired: document.getElementById("jfNoExp").checked,
            minExperienceMonths: Number(document.getElementById("jfMinExp").value || 0),
            minEducationLevel: document.getElementById("jfMinEdu").value,
            autoFilterMaxDistanceKm: maxDist ? Number(maxDist) : null,
            autoFilterMinMatchScore: minScore ? Number(minScore) : null,
            requireVerifiedUnemployment: document.getElementById("jfRequireVerified").checked,
            skills: Array.from(selectedJobSkillIds).map(id => ({ skillId: id, required: true }))
        };

        try {
            const url = jobId ? `/api/v1/employer/jobs/${jobId}` : "/api/v1/employer/jobs";
            const method = jobId ? "PUT" : "POST";
            const res = await apiRequest(url, { method, body: payload });
            showToast(res.message, "success");
            bootstrap.Modal.getInstance(document.getElementById("jobFormModal"))?.hide();
            await loadMyJobs();
        } catch (err) {
            showToast(err.message, "danger");
        }
    };

    document.getElementById("interviewForm").onsubmit = async (e) => {
        e.preventDefault();
        const appId = document.getElementById("ivAppId").value;
        try {
            const res = await apiRequest(`/api/v1/employer/applications/${appId}/interview`, {
                method: "POST",
                body: {
                    scheduledAt: document.getElementById("ivTime").value,
                    interviewType: document.getElementById("ivType").value,
                    locationOrLink: document.getElementById("ivLocation").value,
                    interviewerName: document.getElementById("ivPerson").value,
                    interviewerPhone: document.getElementById("ivPhone").value,
                    notes: document.getElementById("ivNotes").value
                }
            });
            showToast(res.message, "success");
            bootstrap.Modal.getInstance(document.getElementById("interviewModal"))?.hide();
            await loadApplications();
        } catch (err) {
            showToast(err.message, "danger");
        }
    };

    document.getElementById("chatSendForm").onsubmit = async (e) => {
        e.preventDefault();
        const input = document.getElementById("chatMessageInput");
        const content = input.value.trim();
        if (!content || !activePartnerId) return;
        try {
            await apiRequest("/api/v1/messages", {
                method: "POST",
                body: { receiverId: activePartnerId, content }
            });
            input.value = "";
            await loadThread(activePartnerId, activePartnerName, true);
            await loadConversations();
        } catch (err) {
            showToast(err.message, "danger");
        }
    };
}

async function loadCatalogs() {
    const [indRes, skillRes] = await Promise.all([
        apiRequest("/api/v1/public/industries"),
        apiRequest("/api/v1/public/skills")
    ]);
    const inds = indRes.data || [];
    ["epIndustry", "jfIndustry"].forEach(id => {
        const sel = document.getElementById(id);
        sel.innerHTML = `<option value="">-- Chọn ngành nghề --</option>`;
        inds.forEach(i => sel.insertAdjacentHTML("beforeend", `<option value="${i.id}">${escapeHtml(i.name)}</option>`));
    });
    allSkills = skillRes.data || [];
    const candSkill = document.getElementById("candSkill");
    allSkills.forEach(s => candSkill.insertAdjacentHTML("beforeend", `<option value="${s.id}">${escapeHtml(s.name)}</option>`));
    populateProvinceSelect(document.getElementById("candProvince"), true);
}

async function loadProfile() {
    const res = await apiRequest("/api/v1/employer/profile");
    myProfile = res.data;
    populateProfile();
}

function populateProfile() {
    if (!myProfile) return;
    document.getElementById("headerCompanyName").textContent = myProfile.companyName;
    document.getElementById("sidebarCompany").textContent = myProfile.companyName;
    document.getElementById("sidebarTax").textContent = `MST: ${myProfile.taxCode}`;
    document.getElementById("empVerifyBadge").innerHTML = statusBadgeHtml(myProfile.verificationStatus, myProfile.verificationStatusLabel);

    const banner = document.getElementById("employerVerifyBanner");
    if (myProfile.verificationStatus === "VERIFIED") {
        banner.innerHTML = `<div class="alert alert-success py-2 small mb-0"><i class="bi bi-patch-check-fill me-1"></i>Doanh nghiệp đã được Cán bộ xác thực GPKD/MST — Bạn có thể đăng tin tuyển dụng và tìm kiếm ứng viên ngay.</div>`;
    } else if (myProfile.verificationStatus === "PENDING") {
        banner.innerHTML = `<div class="alert alert-warning py-2 small mb-0"><i class="bi bi-hourglass-split me-1"></i>Hồ sơ GPKD/MST của doanh nghiệp đang chờ Cán bộ quản lý xác thực. Bạn chỉ có thể đăng tin sau khi được duyệt.</div>`;
    } else {
        banner.innerHTML = `<div class="alert alert-danger py-2 small mb-0"><i class="bi bi-x-octagon-fill me-1"></i>Hồ sơ doanh nghiệp bị từ chối: <strong>${escapeHtml(myProfile.verificationNote || "")}</strong>. Vui lòng tải lại GPKD tại mục GPKD &amp; Hồ sơ DN.</div>`;
    }

    const noteEl = document.getElementById("empVerifyNote");
    if (myProfile.verificationStatus === "REJECTED" && myProfile.verificationNote) {
        noteEl.classList.remove("d-none");
        noteEl.innerHTML = `<strong>Lý do từ chối:</strong> ${escapeHtml(myProfile.verificationNote)}`;
    } else {
        noteEl.classList.add("d-none");
    }
    document.getElementById("btnViewGpkd").classList.toggle("d-none", !myProfile.businessLicenseUrl);

    document.getElementById("epCompanyName").value = myProfile.companyName || "";
    document.getElementById("epTaxCode").value = myProfile.taxCode || "";
    document.getElementById("epIndustry").value = myProfile.industryId || "";
    document.getElementById("epSize").value = myProfile.companySize || "";
    document.getElementById("epWebsite").value = myProfile.website || "";
    document.getElementById("epContactPerson").value = myProfile.contactPerson || "";
    document.getElementById("epContactPhone").value = myProfile.contactPhone || "";
    populateProvinceSelect(document.getElementById("epProvince"), false, myProfile.province || "Hà Nội");
    populateDistrictSelect(document.getElementById("epDistrict"), myProfile.province || "Hà Nội", myProfile.district || "");
    document.getElementById("epAddress").value = myProfile.addressDetail || "";
    document.getElementById("epDescription").value = myProfile.description || "";
}

async function loadMyJobs() {
    const res = await apiRequest("/api/v1/employer/jobs");
    myJobs = res.data || [];

    // Populate application filter dropdown
    const appSel = document.getElementById("appJobSelect");
    const prev = appSel.value;
    appSel.innerHTML = `<option value="">Tất cả các tin tuyển dụng (${myJobs.length})</option>`;
    myJobs.forEach(j => {
        appSel.insertAdjacentHTML("beforeend", `<option value="${j.id}">${escapeHtml(j.title)} (${j.applicantCount} đơn)</option>`);
    });
    if (prev) appSel.value = prev;

    const container = document.getElementById("employerJobsList");
    if (myJobs.length === 0) {
        container.innerHTML = `<div class="app-card p-5 text-center text-muted">Doanh nghiệp chưa đăng tin tuyển dụng nào.</div>`;
        return;
    }

    container.innerHTML = myJobs.map(j => `
        <div class="app-card p-3 p-md-4">
            <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
                <div>
                    <h5 class="fw-bold mb-1">${escapeHtml(j.title)}</h5>
                    <div class="small text-muted">
                        ${escapeHtml(j.district ? j.district + ", " + j.province : j.province)}
                        • <strong class="text-success">${formatSalary(j.salaryMin, j.salaryMax, j.salaryNegotiable)}</strong>
                        • ${j.viewsCount || 0} lượt xem • <strong class="text-primary">${j.applicantCount} ứng viên</strong>
                    </div>
                </div>
                <div>${statusBadgeHtml(j.status, j.statusLabel)}</div>
            </div>
            ${j.moderationNote ? `<div class="alert ${j.status === "REJECTED" ? "alert-danger" : "alert-light border"} small py-2 mb-2"><strong>Phản hồi Cán bộ kiểm duyệt:</strong> ${escapeHtml(j.moderationNote)}</div>` : ""}
            ${j.scamWarningFlags ? `<div class="scam-alert mb-2"><i class="bi bi-exclamation-triangle-fill me-1"></i>${escapeHtml(j.scamWarningFlags)}</div>` : ""}
            <div class="d-flex flex-wrap gap-2 pt-2 border-top">
                <button class="btn btn-brand btn-sm" data-view-apps="${j.id}"><i class="bi bi-people"></i> Xem ứng viên (${j.applicantCount})</button>
                <button class="btn btn-outline-primary btn-sm" data-edit-job="${j.id}"><i class="bi bi-pencil"></i> Sửa tin</button>
                ${j.status === "CLOSED"
                    ? `<button class="btn btn-outline-success btn-sm" data-toggle-close="${j.id}" data-close="false"><i class="bi bi-unlock"></i> Mở lại tin</button>`
                    : `<button class="btn btn-outline-secondary btn-sm" data-toggle-close="${j.id}" data-close="true"><i class="bi bi-lock"></i> Đóng tin</button>`}
            </div>
        </div>
    `).join("");

    container.querySelectorAll("[data-view-apps]").forEach(b => {
        b.onclick = () => {
            document.getElementById("appJobSelect").value = b.dataset.viewApps;
            switchTab("applications");
        };
    });
    container.querySelectorAll("[data-edit-job]").forEach(b => {
        b.onclick = async () => {
            const detailRes = await apiRequest(`/api/v1/public/jobs/${b.dataset.editJob}`);
            openJobModal(detailRes.data);
        };
    });
    container.querySelectorAll("[data-toggle-close]").forEach(b => {
        b.onclick = async () => {
            try {
                const res = await apiRequest(`/api/v1/employer/jobs/${b.dataset.toggleClose}/close?close=${b.dataset.close}`, { method: "PATCH" });
                showToast(res.message, "success");
                loadMyJobs();
            } catch (err) {
                showToast(err.message, "danger");
            }
        };
    });
}

function openJobModal(detail) {
    if (!detail && myProfile?.verificationStatus !== "VERIFIED") {
        showToast("Doanh nghiệp cần được Cán bộ xác thực GPKD/MST trước khi đăng tin mới.", "warning");
        return;
    }
    const j = detail?.summary;
    document.getElementById("jobModalTitle").textContent = j ? "Chỉnh sửa tin tuyển dụng" : "Đăng tin tuyển dụng mới";
    document.getElementById("jfId").value = j ? j.id : "";
    document.getElementById("jfTitle").value = j?.title || "";
    document.getElementById("jfIndustry").value = j?.industryId || myProfile?.industryId || "";
    document.getElementById("jfType").value = j?.employmentType || "FULL_TIME";
    document.getElementById("jfSalMin").value = j?.salaryMin ?? "";
    document.getElementById("jfSalMax").value = j?.salaryMax ?? "";
    document.getElementById("jfPositions").value = j?.positionsCount ?? 5;
    const prov = j?.province || myProfile?.province || "Hà Nội";
    populateProvinceSelect(document.getElementById("jfProvince"), false, prov);
    populateDistrictSelect(document.getElementById("jfDistrict"), prov, j?.district || myProfile?.district || "");
    document.getElementById("jfDeadline").value = j?.deadline || "";
    document.getElementById("jfAddress").value = j?.workAddress || myProfile?.addressDetail || "";
    document.getElementById("jfDesc").value = detail?.description || "";
    document.getElementById("jfReq").value = detail?.requirements || "";
    document.getElementById("jfBenefits").value = detail?.benefits || "";
    document.getElementById("jfNoExp").checked = j ? j.noExperienceRequired : true;
    document.getElementById("jfMinExp").value = j?.minExperienceMonths ?? 0;
    document.getElementById("jfMinEdu").value = j?.minEducationLevel || "NONE";
    document.getElementById("jfMaxDist").value = detail?.autoFilterMaxDistanceKm ?? "";
    document.getElementById("jfMinScore").value = detail?.autoFilterMinMatchScore ?? "";
    document.getElementById("jfRequireVerified").checked = !!detail?.requireVerifiedUnemployment;

    selectedJobSkillIds = new Set((j?.requiredSkills || []).map(s => s.skillId));
    renderJobSkillsChips();
    bootstrap.Modal.getOrCreateInstance(document.getElementById("jobFormModal")).show();
}

function renderJobSkillsChips() {
    const box = document.getElementById("jobSkillsBox");
    box.innerHTML = allSkills.map(s => `
        <span class="skill-select-chip ${selectedJobSkillIds.has(s.id) ? "active" : ""}" data-jsk="${s.id}">
            ${selectedJobSkillIds.has(s.id) ? `<i class="bi bi-check-lg me-1"></i>` : ""}${escapeHtml(s.name)}
        </span>
    `).join("");
    box.querySelectorAll("[data-jsk]").forEach(el => {
        el.onclick = () => {
            const id = Number(el.dataset.jsk);
            if (selectedJobSkillIds.has(id)) selectedJobSkillIds.delete(id);
            else selectedJobSkillIds.add(id);
            renderJobSkillsChips();
        };
    });
}

async function loadApplications() {
    const jobId = document.getElementById("appJobSelect").value;
    const onlyPassed = document.getElementById("filterAutoPassed").checked;
    const url = jobId
        ? `/api/v1/employer/jobs/${jobId}/applications?onlyAutoFilterPassed=${onlyPassed}`
        : `/api/v1/employer/applications?onlyAutoFilterPassed=${onlyPassed}`;

    const box = document.getElementById("employerAppsList");
    box.innerHTML = `<div class="app-card p-4 text-center text-muted">Đang tải danh sách ứng viên...</div>`;
    try {
        const res = await apiRequest(url);
        const apps = res.data || [];
        if (apps.length === 0) {
            box.innerHTML = `<div class="app-card p-5 text-center text-muted">Chưa có ứng viên nào khớp điều kiện lọc.</div>`;
            return;
        }
        box.innerHTML = apps.map(a => `
            <div class="app-card p-3 p-md-4">
                <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
                    <div>
                        <div class="d-flex flex-wrap align-items-center gap-2">
                            <h5 class="fw-bold mb-0">${escapeHtml(a.seekerName)}</h5>
                            <span class="badge bg-primary fs-6">${a.matchScore}% phù hợp</span>
                            ${a.autoFilterPassed
                                ? `<span class="badge bg-success-subtle text-success border border-success-subtle"><i class="bi bi-check-circle-fill me-1"></i>Đạt tiêu chí lọc tự động</span>`
                                : `<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle"><i class="bi bi-exclamation-circle me-1"></i>Chưa đạt lọc tự động</span>`}
                        </div>
                        <div class="small text-muted mt-1">
                            Ứng tuyển: <strong>${escapeHtml(a.jobTitle)}</strong> • ${escapeHtml(a.seekerPhone)} • ${escapeHtml(a.seekerProvince || "")}
                            ${a.distanceKm != null ? ` (cách ${a.distanceKm} km)` : ""}
                        </div>
                        <div class="small text-muted">Học vấn: ${escapeHtml(a.seekerEducationLabel)} • Kinh nghiệm: ${a.seekerExperienceMonths || 0} tháng • ${escapeHtml(a.autoFilterSummary || "")}</div>
                    </div>
                    <div>${statusBadgeHtml(a.status, a.statusLabel)}</div>
                </div>

                <div class="d-flex flex-wrap gap-1 mb-2">
                    ${(a.seekerSkills || []).map(sk => `<span class="skill-chip">${escapeHtml(sk)}</span>`).join("")}
                </div>
                ${a.coverNote ? `<div class="small bg-light rounded-3 p-2 mb-2"><em>"${escapeHtml(a.coverNote)}"</em></div>` : ""}

                ${(a.interviews && a.interviews.length > 0) ? `
                    <div class="alert alert-info py-2 small mb-2">
                        <i class="bi bi-calendar-event me-1"></i><strong>Lịch phỏng vấn:</strong> ${formatDateTime(a.interviews[0].scheduledAt)} — ${escapeHtml(a.interviews[0].locationOrLink)}
                    </div>` : ""}

                <div class="d-flex flex-wrap align-items-center justify-content-between gap-2 pt-2 border-top">
                    <div class="d-flex flex-wrap gap-2">
                        <button class="btn btn-outline-danger btn-sm" data-dl-cv="${a.seekerId}" data-cv-name="${escapeHtml(a.seekerName)}">
                            <i class="bi bi-file-earmark-pdf"></i> Tải CV PDF
                        </button>
                        <button class="btn btn-brand btn-sm" data-open-iv="${a.id}" data-iv-name="${escapeHtml(a.seekerName + " — " + a.jobTitle)}">
                            <i class="bi bi-calendar-plus"></i> Đặt lịch phỏng vấn
                        </button>
                        <button class="btn btn-outline-primary btn-sm" data-chat-seeker="${a.seekerUserId}" data-chat-sname="${escapeHtml(a.seekerName)}">
                            <i class="bi bi-chat-dots"></i> Nhắn tin
                        </button>
                    </div>
                    <div class="d-flex align-items-center gap-2">
                        <select class="form-select form-select-sm w-auto status-select" data-app-id="${a.id}" style="min-height:34px">
                            <option value="SUBMITTED" ${a.status === "SUBMITTED" ? "selected" : ""}>Đã gửi</option>
                            <option value="VIEWED" ${a.status === "VIEWED" ? "selected" : ""}>Đã xem</option>
                            <option value="INTERVIEW" ${a.status === "INTERVIEW" ? "selected" : ""}>Mời phỏng vấn</option>
                            <option value="ACCEPTED" ${a.status === "ACCEPTED" ? "selected" : ""}>Được nhận</option>
                            <option value="REJECTED" ${a.status === "REJECTED" ? "selected" : ""}>Từ chối</option>
                        </select>
                        <button class="btn btn-success btn-sm" data-save-status="${a.id}">Lưu trạng thái</button>
                    </div>
                </div>
            </div>
        `).join("");

        box.querySelectorAll("[data-dl-cv]").forEach(b => {
            b.onclick = async () => {
                try {
                    await downloadProtectedFile(`/api/v1/employer/candidates/${b.dataset.dlCv}/cv/pdf`, `CV-${b.dataset.cvName}.pdf`);
                    showToast("Đã tải CV PDF của ứng viên!", "success");
                } catch (err) {
                    showToast(err.message, "danger");
                }
            };
        });
        box.querySelectorAll("[data-open-iv]").forEach(b => {
            b.onclick = () => {
                document.getElementById("ivAppId").value = b.dataset.openIv;
                document.getElementById("ivCandidateLabel").textContent = "Ứng viên: " + b.dataset.ivName;
                document.getElementById("ivPerson").value = myProfile?.contactPerson || "";
                document.getElementById("ivPhone").value = myProfile?.contactPhone || "";
                document.getElementById("ivLocation").value = myProfile?.addressDetail || "";
                bootstrap.Modal.getOrCreateInstance(document.getElementById("interviewModal")).show();
            };
        });
        box.querySelectorAll("[data-save-status]").forEach(b => {
            b.onclick = async () => {
                const appId = b.dataset.saveStatus;
                const sel = box.querySelector(`.status-select[data-app-id="${appId}"]`);
                const note = prompt("Ghi chú gửi tới ứng viên (có thể bỏ trống):", "") ?? "";
                try {
                    const r = await apiRequest(`/api/v1/employer/applications/${appId}/status`, {
                        method: "PATCH",
                        body: { status: sel.value, employerNote: note }
                    });
                    showToast(r.message, "success");
                    loadApplications();
                } catch (err) {
                    showToast(err.message, "danger");
                }
            };
        });
        box.querySelectorAll("[data-chat-seeker]").forEach(b => {
            b.onclick = () => startChatWith(Number(b.dataset.chatSeeker), b.dataset.chatSname);
        });
    } catch (err) {
        box.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
    }
}

async function searchCandidates() {
    const params = new URLSearchParams();
    const kw = document.getElementById("candKeyword").value.trim();
    const prov = document.getElementById("candProvince").value;
    const sk = document.getElementById("candSkill").value;
    const ver = document.getElementById("candVerifiedOnly").checked;
    if (kw) params.set("keyword", kw);
    if (prov) params.set("province", prov);
    if (sk) params.set("skillId", sk);
    if (ver) params.set("verifiedOnly", "true");

    const grid = document.getElementById("candidatesList");
    grid.innerHTML = `<div class="col-12 app-card p-4 text-center text-muted">Đang tìm kiếm hồ sơ người lao động...</div>`;
    try {
        const res = await apiRequest("/api/v1/employer/candidates/search?" + params.toString());
        const list = res.data || [];
        if (list.length === 0) {
            grid.innerHTML = `<div class="col-12 app-card p-5 text-center text-muted">Không tìm thấy ứng viên phù hợp bộ lọc.</div>`;
            return;
        }
        grid.innerHTML = list.map(c => `
            <div class="col-md-6">
                <div class="app-card p-3 h-100 d-flex flex-column justify-content-between">
                    <div>
                        <div class="d-flex justify-content-between align-items-start gap-2 mb-1">
                            <div>
                                <h6 class="fw-bold mb-0">${escapeHtml(c.fullName)} ${c.vneidVerified ? `<i class="bi bi-patch-check-fill text-primary" title="Đã xác thực VNeID"></i>` : ""}</h6>
                                <div class="small text-muted">${escapeHtml(c.desiredJobTitle || "Lao động phổ thông")}</div>
                            </div>
                            ${statusBadgeHtml(c.verificationStatus, c.verificationStatus === "VERIFIED" ? "Đã xác minh TN" : c.verificationStatus)}
                        </div>
                        <div class="small text-muted mb-2">
                            ${escapeHtml(c.genderLabel)}${c.age ? `, ${c.age} tuổi` : ""} • ${escapeHtml(c.province || "")}
                            ${c.distanceKm != null ? ` (${c.distanceKm} km)` : ""} • KN: ${c.experienceMonths || 0} tháng
                        </div>
                        <div class="small mb-2"><strong>Lương mong muốn:</strong> ${c.expectedSalaryMin ? formatMoney(c.expectedSalaryMin) : "Thỏa thuận"} • ${escapeHtml(c.educationLabel)}</div>
                        <div class="d-flex flex-wrap gap-1 mb-2">
                            ${(c.skills || []).map(s => `<span class="skill-chip">${escapeHtml(s)}</span>`).join("")}
                        </div>
                    </div>
                    <div class="d-flex justify-content-between pt-2 border-top gap-2">
                        <button class="btn btn-outline-danger btn-sm" data-cand-cv="${c.seekerId}" data-cand-name="${escapeHtml(c.fullName)}">
                            <i class="bi bi-file-earmark-pdf"></i> Tải CV PDF
                        </button>
                        <button class="btn btn-brand btn-sm" data-cand-chat="${c.userId}" data-cand-name="${escapeHtml(c.fullName)}">
                            <i class="bi bi-chat-dots"></i> Nhắn tin mời việc
                        </button>
                    </div>
                </div>
            </div>
        `).join("");

        grid.querySelectorAll("[data-cand-cv]").forEach(b => {
            b.onclick = () => downloadProtectedFile(`/api/v1/employer/candidates/${b.dataset.candCv}/cv/pdf`, `CV-${b.dataset.candName}.pdf`);
        });
        grid.querySelectorAll("[data-cand-chat]").forEach(b => {
            b.onclick = () => startChatWith(Number(b.dataset.candChat), b.dataset.candName);
        });
    } catch (err) {
        grid.innerHTML = `<div class="col-12 alert alert-danger">${escapeHtml(err.message)}</div>`;
    }
}

async function startChatWith(partnerId, partnerName) {
    activePartnerId = partnerId;
    activePartnerName = partnerName;
    await switchTab("messages");
    await loadThread(partnerId, partnerName);
}

async function loadConversations() {
    const listEl = document.getElementById("chatConversationList");
    try {
        const res = await apiRequest("/api/v1/messages/conversations");
        const items = res.data || [];
        if (items.length === 0) {
            listEl.innerHTML = `<div class="p-3 small text-muted text-center">Chưa có hội thoại nào.</div>`;
            return;
        }
        listEl.innerHTML = items.map(c => `
            <div class="chat-item ${activePartnerId === c.partnerId ? "active" : ""}" data-conv-id="${c.partnerId}" data-conv-name="${escapeHtml(c.partnerName)}">
                <div class="d-flex justify-content-between align-items-center">
                    <strong class="small">${escapeHtml(c.partnerName)}</strong>
                    ${c.unreadCount > 0 ? `<span class="badge bg-danger rounded-pill">${c.unreadCount}</span>` : ""}
                </div>
                <div class="small text-muted text-truncate mt-1">${escapeHtml(c.lastMessage)}</div>
            </div>
        `).join("");
        listEl.querySelectorAll("[data-conv-id]").forEach(el => {
            el.onclick = () => loadThread(Number(el.dataset.convId), el.dataset.convName);
        });
    } catch {}
}

async function loadThread(partnerId, partnerName, silent = false) {
    activePartnerId = partnerId;
    activePartnerName = partnerName || activePartnerName;
    document.getElementById("chatHeader").textContent = activePartnerName || "Ứng viên";
    document.getElementById("chatMessageInput").disabled = false;
    document.getElementById("chatSendBtn").disabled = false;

    const box = document.getElementById("chatMessagesBox");
    if (!silent) box.innerHTML = `<div class="text-center text-muted small my-auto">Đang tải...</div>`;
    try {
        const res = await apiRequest(`/api/v1/messages/with/${partnerId}`);
        const msgs = res.data || [];
        box.innerHTML = msgs.length === 0
            ? `<div class="text-center text-muted small my-auto">Gửi lời chào hoặc mời ứng viên phỏng vấn ngay bên dưới.</div>`
            : msgs.map(m => {
                const mine = m.senderId === currentUser.id;
                return `<div class="chat-bubble ${mine ? "mine" : "theirs"}">
                    <div>${escapeHtml(m.content)}</div>
                    <div class="mt-1 opacity-75" style="font-size:0.7rem">${formatDateTime(m.createdAt)}</div>
                </div>`;
            }).join("");
        box.scrollTop = box.scrollHeight;
    } catch {}
}

init();
