import { apiRequest, downloadProtectedFile } from "./api.js";
import { logout, requireRole } from "./auth.js";
import { getCoordinates, populateDistrictSelect, populateProvinceSelect } from "./locations.js";
import {
    escapeHtml, formatDate, formatDateTime, formatMoney, formatSalary,
    initNotificationBell, matchBadgeHtml, openDocumentModal,
    renderPipelineHtml, showToast, statusBadgeHtml
} from "./ui.js";

let currentUser = null;
let myProfile = null;
let allSkills = [];
let selectedSkillIds = new Set();
let activePartnerId = null;
let activePartnerName = "";
let chatPollTimer = null;

async function init() {
    currentUser = await requireRole("JOB_SEEKER");
    if (!currentUser) return;

    document.getElementById("headerUserName").textContent = currentUser.fullName;
    document.getElementById("sidebarName").textContent = currentUser.fullName;
    document.getElementById("btnLogout").onclick = logout;

    initNotificationBell("notifBellBtn", "notifBadge", "notifList", "notifMarkAll");
    bindTabs();
    bindEvents();

    await loadCatalogs();
    await loadProfile();
    await loadRecommendedJobs();

    const hashTab = window.location.hash?.replace("#", "");
    if (["jobs", "applications", "profile", "cv", "courses", "messages"].includes(hashTab)) {
        switchTab(hashTab);
    }
}

function bindTabs() {
    document.querySelectorAll("[data-tab]").forEach(btn => {
        btn.addEventListener("click", () => switchTab(btn.dataset.tab));
    });
}

async function switchTab(tabName) {
    document.querySelectorAll("[data-tab]").forEach(b => {
        b.classList.toggle("active", b.dataset.tab === tabName);
    });
    document.querySelectorAll(".tab-panel").forEach(p => {
        p.classList.toggle("d-none", p.id !== `panel-${tabName}`);
    });
    window.history.replaceState(null, "", `#${tabName}`);

    if (tabName !== "messages" && chatPollTimer) {
        clearInterval(chatPollTimer);
        chatPollTimer = null;
    }

    if (tabName === "jobs") await loadRecommendedJobs();
    if (tabName === "applications") await loadApplications();
    if (tabName === "profile") await loadProfile();
    if (tabName === "cv") renderCvPreview();
    if (tabName === "courses") await loadRecommendedCourses();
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
    document.getElementById("btnReloadRecJobs").onclick = loadRecommendedJobs;
    document.getElementById("recRadiusFilter").onchange = loadRecommendedJobs;
    document.getElementById("recNoExpFilter").onchange = loadRecommendedJobs;
    document.getElementById("btnReloadApps").onclick = loadApplications;
    document.getElementById("btnEditProfileFromCv").onclick = () => switchTab("profile");

    document.getElementById("pfProvince").addEventListener("change", () => {
        const prov = document.getElementById("pfProvince").value;
        populateDistrictSelect(document.getElementById("pfDistrict"), prov);
        syncCoordsFromSelect();
    });
    document.getElementById("pfDistrict").addEventListener("change", syncCoordsFromSelect);

    document.getElementById("btnProfileGps").onclick = () => {
        if (!navigator.geolocation) {
            showToast("Trình duyệt không hỗ trợ GPS, hệ thống sẽ dùng tọa độ theo Quận/Huyện.", "info");
            return;
        }
        navigator.geolocation.getCurrentPosition(
            pos => {
                document.getElementById("pfLat").value = pos.coords.latitude;
                document.getElementById("pfLng").value = pos.coords.longitude;
                showToast("Đã lấy tọa độ GPS thành công! Nhấn Lưu hồ sơ để áp dụng.", "success");
            },
            () => showToast("Không thể truy cập GPS. Hãy chọn Tỉnh/Quận để tự gán tọa độ.", "warning")
        );
    };

    // VNeID Mock OTP
    document.getElementById("btnRequestVneidOtp").onclick = async () => {
        const cccd = document.getElementById("vneidCccdInput").value.trim();
        try {
            const res = await apiRequest("/api/v1/auth/vneid/request-otp", {
                method: "POST",
                body: { cccdNumber: cccd }
            });
            const box = document.getElementById("vneidDemoBox");
            box.classList.remove("d-none");
            box.innerHTML = `<i class="bi bi-key-fill me-1"></i><strong>${escapeHtml(res.data.message)}</strong>
                (Mã OTP demo: <span class="badge bg-primary fs-6">${escapeHtml(res.data.demoOtp)}</span>)`;
            document.getElementById("vneidOtpInput").value = res.data.demoOtp;
            showToast("Đã sinh mã OTP VNeID mô phỏng!", "info");
        } catch (err) {
            showToast(err.message, "danger");
        }
    };

    document.getElementById("btnVerifyVneidOtp").onclick = async () => {
        const cccd = document.getElementById("vneidCccdInput").value.trim();
        const otp = document.getElementById("vneidOtpInput").value.trim();
        try {
            const res = await apiRequest("/api/v1/auth/vneid/verify-otp", {
                method: "POST",
                body: { cccdNumber: cccd, otpCode: otp }
            });
            showToast(res.message, "success");
            document.getElementById("vneidDemoBox").classList.add("d-none");
            await loadProfile();
        } catch (err) {
            showToast(err.message, "danger");
        }
    };

    // Unemployment Proof Upload
    document.getElementById("btnUploadProof").onclick = async () => {
        const fileInput = document.getElementById("proofFileInput");
        if (!fileInput.files || !fileInput.files[0]) {
            showToast("Vui lòng chọn file ảnh hoặc PDF minh chứng thất nghiệp trước.", "warning");
            return;
        }
        const fd = new FormData();
        fd.append("file", fileInput.files[0]);
        try {
            const res = await apiRequest("/api/v1/seeker/unemployment-proof", { method: "POST", body: fd });
            showToast(res.message, "success");
            myProfile = res.data;
            populateProfileForm();
        } catch (err) {
            showToast(err.message, "danger");
        }
    };

    document.getElementById("btnViewProof").onclick = () => {
        if (myProfile?.unemploymentProofUrl) {
            openDocumentModal("Minh chứng tình trạng thất nghiệp", myProfile.unemploymentProofUrl);
        }
    };

    document.getElementById("btnAddWorkRow").onclick = () => addWorkHistoryRow();

    document.getElementById("seekerProfileForm").onsubmit = async (e) => {
        e.preventDefault();
        const workHistory = [];
        document.querySelectorAll(".work-row").forEach(row => {
            const company = row.querySelector(".wh-company").value.trim();
            const role = row.querySelector(".wh-role").value.trim();
            const period = row.querySelector(".wh-period").value.trim();
            const description = row.querySelector(".wh-desc").value.trim();
            if (company || role) {
                workHistory.push({ company, role, period, description });
            }
        });

        const skillsPayload = Array.from(selectedSkillIds).map(id => ({
            skillId: id,
            proficiencyLevel: "INTERMEDIATE"
        }));

        const prov = document.getElementById("pfProvince").value;
        const dist = document.getElementById("pfDistrict").value;
        let lat = parseFloat(document.getElementById("pfLat").value);
        let lng = parseFloat(document.getElementById("pfLng").value);
        if (Number.isNaN(lat) || Number.isNaN(lng)) {
            const c = getCoordinates(prov, dist);
            lat = c?.lat || null;
            lng = c?.lng || null;
        }

        const indVal = document.getElementById("pfDesiredIndustry").value;
        const salVal = document.getElementById("pfSalaryMin").value;

        try {
            const res = await apiRequest("/api/v1/seeker/profile", {
                method: "PUT",
                body: {
                    fullName: document.getElementById("pfFullName").value,
                    phone: document.getElementById("pfPhone").value,
                    dateOfBirth: document.getElementById("pfDob").value || null,
                    gender: document.getElementById("pfGender").value,
                    educationLevel: document.getElementById("pfEducation").value,
                    province: prov,
                    district: dist,
                    ward: document.getElementById("pfWard").value,
                    addressDetail: document.getElementById("pfAddress").value,
                    latitude: lat,
                    longitude: lng,
                    desiredJobTitle: document.getElementById("pfDesiredTitle").value,
                    desiredIndustryId: indVal ? Number(indVal) : null,
                    expectedSalaryMin: salVal ? Number(salVal) : null,
                    experienceMonths: Number(document.getElementById("pfExpMonths").value || 0),
                    desiredRadiusKm: Number(document.getElementById("pfRadiusKm").value || 15),
                    unemploymentStartDate: document.getElementById("pfUnempDate").value || null,
                    unemploymentReason: document.getElementById("pfUnempReason").value,
                    receivingBhtn: document.getElementById("pfBhtn").checked,
                    seekingJob: document.getElementById("pfSeeking").checked,
                    bio: document.getElementById("pfBio").value,
                    skills: skillsPayload,
                    workHistory
                }
            });
            myProfile = res.data;
            document.getElementById("headerUserName").textContent = myProfile.fullName;
            document.getElementById("sidebarName").textContent = myProfile.fullName;
            showToast(res.message, "success");
            populateProfileForm();
        } catch (err) {
            showToast(err.message, "danger");
        }
    };

    document.getElementById("btnDownloadCvPdf").onclick = async () => {
        try {
            showToast("Đang tạo file CV PDF tiếng Việt...", "info");
            await downloadProtectedFile("/api/v1/seeker/cv/pdf", `CV-${myProfile?.fullName || "ViecLamAnSinh"}.pdf`);
            showToast("Tải CV PDF thành công!", "success");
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

function syncCoordsFromSelect() {
    const c = getCoordinates(
        document.getElementById("pfProvince").value,
        document.getElementById("pfDistrict").value
    );
    if (c) {
        document.getElementById("pfLat").value = c.lat;
        document.getElementById("pfLng").value = c.lng;
    }
}

async function loadCatalogs() {
    const [indRes, skillRes] = await Promise.all([
        apiRequest("/api/v1/public/industries"),
        apiRequest("/api/v1/public/skills")
    ]);
    const indSel = document.getElementById("pfDesiredIndustry");
    indSel.innerHTML = `<option value="">-- Chọn ngành nghề mong muốn --</option>`;
    (indRes.data || []).forEach(i => {
        indSel.insertAdjacentHTML("beforeend", `<option value="${i.id}">${escapeHtml(i.name)}</option>`);
    });
    allSkills = skillRes.data || [];
}

async function loadProfile() {
    const res = await apiRequest("/api/v1/seeker/profile");
    myProfile = res.data;
    populateProfileForm();
    renderStatusBanner();
}

function renderStatusBanner() {
    if (!myProfile) return;
    const banner = document.getElementById("seekerStatusBanner");
    const items = [];
    if (!myProfile.vneidVerified) {
        items.push(`Bạn chưa xác thực định danh <strong>CCCD/VNeID</strong>.`);
    }
    if (myProfile.verificationStatus === "UNSUBMITTED") {
        items.push(`Bạn chưa tải lên <strong>minh chứng thất nghiệp</strong> để được ưu tiên hỗ trợ.`);
    } else if (myProfile.verificationStatus === "REJECTED") {
        items.push(`Minh chứng thất nghiệp cần cập nhật lại: <strong>${escapeHtml(myProfile.verificationNote || "")}</strong>`);
    }

    if (items.length === 0) {
        banner.innerHTML = `
            <div class="alert alert-success d-flex flex-wrap justify-content-between align-items-center gap-2 py-2 mb-0">
                <div class="small"><i class="bi bi-patch-check-fill me-1"></i>
                    Hồ sơ của bạn đã định danh <strong>VNeID</strong> và ở trạng thái: ${statusBadgeHtml(myProfile.verificationStatus, myProfile.verificationStatusLabel)}
                </div>
                <button class="btn btn-sm btn-success" id="btnBannerCv"><i class="bi bi-file-earmark-pdf"></i> Xem &amp; Tải CV PDF</button>
            </div>`;
        document.getElementById("btnBannerCv").onclick = () => switchTab("cv");
    } else {
        banner.innerHTML = `
            <div class="alert alert-warning d-flex flex-wrap justify-content-between align-items-center gap-2 py-2 mb-0">
                <div class="small"><i class="bi bi-exclamation-triangle-fill me-1"></i>${items.join(" ")}</div>
                <button class="btn btn-sm btn-warning fw-bold" id="btnGoProfile">Hoàn thiện hồ sơ ngay</button>
            </div>`;
        document.getElementById("btnGoProfile").onclick = () => switchTab("profile");
    }
}

function populateProfileForm() {
    if (!myProfile) return;
    document.getElementById("sidebarSub").textContent = myProfile.desiredJobTitle || "Người tìm việc";

    // VNeID status
    document.getElementById("vneidCccdInput").value = myProfile.cccdNumber || "";
    document.getElementById("vneidStatusBadge").innerHTML = myProfile.vneidVerified
        ? `<span class="badge bg-success px-3 py-2"><i class="bi bi-patch-check-fill me-1"></i>Đã xác thực VNeID</span>`
        : `<span class="badge bg-warning-subtle text-warning-emphasis px-3 py-2">Chưa xác thực VNeID</span>`;

    // Proof status
    document.getElementById("proofStatusBadge").innerHTML = statusBadgeHtml(myProfile.verificationStatus, myProfile.verificationStatusLabel);
    const noteBox = document.getElementById("proofNoteBox");
    if (myProfile.verificationStatus === "REJECTED" && myProfile.verificationNote) {
        noteBox.classList.remove("d-none");
        noteBox.innerHTML = `<strong>Lý do từ chối:</strong> ${escapeHtml(myProfile.verificationNote)}`;
    } else {
        noteBox.classList.add("d-none");
    }
    document.getElementById("btnViewProof").classList.toggle("d-none", !myProfile.unemploymentProofUrl);

    // Profile fields
    document.getElementById("pfFullName").value = myProfile.fullName || "";
    document.getElementById("pfPhone").value = myProfile.phone || "";
    document.getElementById("pfDob").value = myProfile.dateOfBirth || "";
    document.getElementById("pfGender").value = myProfile.gender || "MALE";
    document.getElementById("pfEducation").value = myProfile.educationLevel || "HIGH_SCHOOL";
    populateProvinceSelect(document.getElementById("pfProvince"), false, myProfile.province || "Hà Nội");
    populateDistrictSelect(document.getElementById("pfDistrict"), myProfile.province || "Hà Nội", myProfile.district || "");
    document.getElementById("pfWard").value = myProfile.ward || "";
    document.getElementById("pfAddress").value = myProfile.addressDetail || "";
    document.getElementById("pfLat").value = myProfile.latitude ?? "";
    document.getElementById("pfLng").value = myProfile.longitude ?? "";
    document.getElementById("pfDesiredTitle").value = myProfile.desiredJobTitle || "";
    document.getElementById("pfDesiredIndustry").value = myProfile.desiredIndustryId || "";
    document.getElementById("pfSalaryMin").value = myProfile.expectedSalaryMin ?? "";
    document.getElementById("pfExpMonths").value = myProfile.experienceMonths ?? 0;
    document.getElementById("pfRadiusKm").value = myProfile.desiredRadiusKm ?? 15;
    document.getElementById("pfUnempDate").value = myProfile.unemploymentStartDate || "";
    document.getElementById("pfUnempReason").value = myProfile.unemploymentReason || "";
    document.getElementById("pfBhtn").checked = !!myProfile.receivingBhtn;
    document.getElementById("pfSeeking").checked = !!myProfile.seekingJob;
    document.getElementById("pfBio").value = myProfile.bio || "";

    // Skill selector chips
    selectedSkillIds = new Set((myProfile.skills || []).map(s => s.skillId));
    renderSkillChips();

    // Work history rows
    const whContainer = document.getElementById("workHistoryRows");
    whContainer.innerHTML = "";
    const hist = myProfile.workHistory || [];
    if (hist.length === 0) {
        addWorkHistoryRow();
    } else {
        hist.forEach(item => addWorkHistoryRow(item));
    }
}

function renderSkillChips() {
    const box = document.getElementById("skillSelectorBox");
    box.innerHTML = allSkills.map(s => `
        <span class="skill-select-chip ${selectedSkillIds.has(s.id) ? "active" : ""}" data-skill-id="${s.id}">
            ${selectedSkillIds.has(s.id) ? `<i class="bi bi-check-lg me-1"></i>` : ""}${escapeHtml(s.name)}
        </span>
    `).join("");

    box.querySelectorAll("[data-skill-id]").forEach(el => {
        el.onclick = () => {
            const id = Number(el.dataset.skillId);
            if (selectedSkillIds.has(id)) selectedSkillIds.delete(id);
            else selectedSkillIds.add(id);
            renderSkillChips();
        };
    });
}

function addWorkHistoryRow(item = {}) {
    const box = document.getElementById("workHistoryRows");
    const div = document.createElement("div");
    div.className = "work-row p-3 bg-light rounded-3 border";
    div.innerHTML = `
        <div class="row g-2">
            <div class="col-md-4"><input type="text" class="form-control wh-company" placeholder="Tên công ty / xưởng" value="${escapeHtml(item.company || "")}"></div>
            <div class="col-md-4"><input type="text" class="form-control wh-role" placeholder="Vị trí công việc" value="${escapeHtml(item.role || "")}"></div>
            <div class="col-md-3"><input type="text" class="form-control wh-period" placeholder="VD: 01/2023 - 09/2026" value="${escapeHtml(item.period || "")}"></div>
            <div class="col-md-1 d-grid"><button type="button" class="btn btn-outline-danger btn-remove-wh"><i class="bi bi-trash"></i></button></div>
            <div class="col-12"><input type="text" class="form-control wh-desc" placeholder="Mô tả công việc chính đã làm..." value="${escapeHtml(item.description || "")}"></div>
        </div>`;
    div.querySelector(".btn-remove-wh").onclick = () => div.remove();
    box.appendChild(div);
}

async function loadRecommendedJobs() {
    const container = document.getElementById("recommendedJobsList");
    container.innerHTML = `<div class="app-card p-4 text-center text-muted">Đang tính điểm phù hợp các công việc...</div>`;

    const params = new URLSearchParams();
    const radius = document.getElementById("recRadiusFilter").value;
    const noExp = document.getElementById("recNoExpFilter").checked;
    if (radius) params.set("maxDistanceKm", radius);
    if (noExp) params.set("noExperienceRequired", "true");

    try {
        const res = await apiRequest("/api/v1/seeker/jobs/recommended?" + params.toString());
        const jobs = res.data || [];
        if (jobs.length === 0) {
            container.innerHTML = `<div class="app-card p-5 text-center text-muted">Không có việc làm nào khớp bộ lọc bán kính/kinh nghiệm hiện tại.</div>`;
            return;
        }

        container.innerHTML = jobs.map(j => {
            const m = j.matching;
            return `
            <div class="app-card app-card-hover p-3 p-md-4">
                <div class="d-flex justify-content-between align-items-start gap-3">
                    <div class="flex-grow-1">
                        <div class="d-flex flex-wrap align-items-center gap-2 mb-1">
                            <h5 class="fw-bold mb-0 text-primary" style="cursor:pointer" data-job-detail="${j.id}">${escapeHtml(j.title)}</h5>
                            ${j.noExperienceRequired ? `<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle">Không cần kinh nghiệm</span>` : ""}
                        </div>
                        <div class="small fw-semibold text-muted mb-2">
                            <i class="bi bi-building me-1"></i>${escapeHtml(j.companyName)}
                            ${j.companyVerified ? `<i class="bi bi-patch-check-fill text-success ms-1"></i>` : ""}
                            • <i class="bi bi-geo-alt me-1"></i>${escapeHtml(j.district ? j.district + ", " + j.province : j.province)}
                            ${m?.distanceKm != null ? `<strong class="text-primary">(${m.distanceKm} km)</strong>` : ""}
                        </div>
                        <div class="fw-bold text-success mb-2">
                            <i class="bi bi-cash-coin me-1"></i>${formatSalary(j.salaryMin, j.salaryMax, j.salaryNegotiable)}
                            <span class="badge bg-light text-dark border ms-2 fw-normal">${escapeHtml(j.employmentTypeLabel)}</span>
                        </div>
                    </div>
                    ${matchBadgeHtml(m)}
                </div>

                ${m ? `
                <div class="bg-light rounded-3 p-2 px-3 mb-3 border">
                    <div class="row g-2 small">
                        <div class="col-4">
                            <div class="d-flex justify-content-between"><span>Kỹ năng</span><strong>${m.skillScore}%</strong></div>
                            <div class="score-bar-track"><div class="score-bar-fill bg-primary" style="width:${m.skillScore}%"></div></div>
                        </div>
                        <div class="col-4">
                            <div class="d-flex justify-content-between"><span>Khoảng cách</span><strong>${m.distanceScore}%</strong></div>
                            <div class="score-bar-track"><div class="score-bar-fill bg-success" style="width:${m.distanceScore}%"></div></div>
                        </div>
                        <div class="col-4">
                            <div class="d-flex justify-content-between"><span>Mức lương</span><strong>${m.salaryScore}%</strong></div>
                            <div class="score-bar-track"><div class="score-bar-fill bg-warning" style="width:${m.salaryScore}%"></div></div>
                        </div>
                    </div>
                    <div class="d-flex flex-wrap gap-1 mt-2">
                        ${(m.matchedSkills || []).map(s => `<span class="skill-chip matched"><i class="bi bi-check2"></i>${escapeHtml(s)}</span>`).join("")}
                        ${(m.missingSkills || []).map(s => `<span class="skill-chip missing"><i class="bi bi-mortarboard"></i>Thiếu: ${escapeHtml(s)}</span>`).join("")}
                    </div>
                </div>` : ""}

                <div class="d-flex flex-wrap justify-content-between align-items-center gap-2">
                    <div class="d-flex gap-2">
                        <button class="btn btn-outline-primary btn-sm" data-job-detail="${j.id}"><i class="bi bi-eye"></i> Chi tiết</button>
                        <button class="btn btn-outline-secondary btn-sm" data-chat-partner="${j.employerUserId}" data-chat-name="${escapeHtml(j.companyName)}">
                            <i class="bi bi-chat-dots"></i> Nhắn tin NTD
                        </button>
                    </div>
                    ${j.alreadyApplied
                        ? `<span class="badge bg-success px-3 py-2"><i class="bi bi-check-circle-fill me-1"></i>Đã ứng tuyển</span>`
                        : `<button class="btn btn-cta btn-sm" data-apply="${j.id}"><i class="bi bi-lightning-fill"></i> Ứng tuyển 1-click</button>`}
                </div>
            </div>`;
        }).join("");

        container.querySelectorAll("[data-apply]").forEach(b => {
            b.onclick = () => applyJob(b.dataset.apply);
        });
        container.querySelectorAll("[data-job-detail]").forEach(b => {
            b.onclick = () => openJobDetailModal(b.dataset.jobDetail);
        });
        container.querySelectorAll("[data-chat-partner]").forEach(b => {
            b.onclick = () => startChatWith(Number(b.dataset.chatPartner), b.dataset.chatName);
        });
    } catch (err) {
        container.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
    }
}

async function applyJob(jobId) {
    try {
        const res = await apiRequest("/api/v1/seeker/applications", {
            method: "POST",
            body: { jobId: Number(jobId) }
        });
        showToast(res.message, "success");
        await loadRecommendedJobs();
    } catch (err) {
        showToast(err.message, "danger");
    }
}

async function openJobDetailModal(jobId) {
    try {
        const res = await apiRequest(`/api/v1/public/jobs/${jobId}`);
        const d = res.data;
        const j = d.summary;

        document.getElementById("seekerJobModalTitle").textContent = j.title;
        document.getElementById("seekerJobModalBody").innerHTML = `
            <div class="mb-3 pb-2 border-bottom d-flex justify-content-between flex-wrap gap-2">
                <div>
                    <div class="fw-bold">${escapeHtml(j.companyName)}</div>
                    <div class="small text-muted"><i class="bi bi-geo-alt-fill text-danger me-1"></i>${escapeHtml(j.workAddress)}</div>
                </div>
                <div class="fw-bold text-success fs-5">${formatSalary(j.salaryMin, j.salaryMax, j.salaryNegotiable)}</div>
            </div>
            <h6 class="fw-bold text-primary">Mô tả công việc</h6>
            <p style="white-space:pre-line">${escapeHtml(d.description)}</p>
            <h6 class="fw-bold text-primary">Yêu cầu</h6>
            <p style="white-space:pre-line">${escapeHtml(d.requirements || "Không yêu cầu phức tạp")}</p>
            <h6 class="fw-bold text-primary">Quyền lợi</h6>
            <p style="white-space:pre-line">${escapeHtml(d.benefits || "Theo quy định công ty")}</p>
            ${d.suggestedCourses?.length ? `
                <div class="alert alert-warning mb-0">
                    <div class="fw-bold mb-2"><i class="bi bi-mortarboard-fill me-1"></i>Khóa học nghề giúp bổ sung kỹ năng còn thiếu cho công việc này:</div>
                    ${d.suggestedCourses.map(c => `
                        <div class="small mb-1">• <strong>${escapeHtml(c.title)}</strong> (${escapeHtml(c.providerName)}) — ${escapeHtml(c.reason)}</div>
                    `).join("")}
                </div>` : ""}
        `;
        const footer = document.getElementById("seekerJobModalFooter");
        footer.innerHTML = `
            <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Đóng</button>
            ${j.alreadyApplied
                ? `<span class="badge bg-success px-3 py-2">Đã ứng tuyển</span>`
                : `<button type="button" class="btn btn-cta" id="btnDetailApply"><i class="bi bi-lightning-fill"></i> Ứng tuyển 1-click</button>`}
        `;
        const applyBtn = document.getElementById("btnDetailApply");
        if (applyBtn) {
            applyBtn.onclick = async () => {
                await applyJob(j.id);
                bootstrap.Modal.getInstance(document.getElementById("seekerJobModal"))?.hide();
            };
        }
        bootstrap.Modal.getOrCreateInstance(document.getElementById("seekerJobModal")).show();
    } catch (err) {
        showToast(err.message, "danger");
    }
}

async function loadApplications() {
    const box = document.getElementById("myApplicationsList");
    box.innerHTML = `<div class="app-card p-4 text-center text-muted">Đang tải danh sách đơn ứng tuyển...</div>`;
    try {
        const res = await apiRequest("/api/v1/seeker/applications");
        const apps = res.data || [];
        if (apps.length === 0) {
            box.innerHTML = `<div class="app-card p-5 text-center text-muted">Bạn chưa ứng tuyển việc làm nào. Hãy quay lại mục <strong>Việc làm gợi ý</strong> để ứng tuyển 1-click!</div>`;
            return;
        }

        box.innerHTML = apps.map(a => `
            <div class="app-card p-3 p-md-4">
                <div class="d-flex flex-wrap justify-content-between align-items-start gap-2">
                    <div>
                        <h5 class="fw-bold mb-1">${escapeHtml(a.jobTitle)}</h5>
                        <div class="small text-muted fw-semibold">
                            <i class="bi bi-building me-1"></i>${escapeHtml(a.companyName)} • ${escapeHtml(a.jobProvince)}
                            • <span class="text-success">${formatSalary(a.salaryMin, a.salaryMax, a.salaryNegotiable)}</span>
                        </div>
                        <div class="small text-muted mt-1">
                            Ngày nộp: ${formatDateTime(a.appliedAt)} • Độ phù hợp: <strong class="text-primary">${a.matchScore}%</strong>
                        </div>
                    </div>
                    <div class="d-flex align-items-center gap-2">
                        ${statusBadgeHtml(a.status, a.statusLabel)}
                        <button class="btn btn-outline-primary btn-sm" data-app-chat="${a.employerUserId}" data-app-cname="${escapeHtml(a.companyName)}">
                            <i class="bi bi-chat-dots"></i> Nhắn tin
                        </button>
                    </div>
                </div>

                ${renderPipelineHtml(a.status)}

                ${a.employerNote ? `<div class="alert alert-light border mt-3 mb-0 small"><strong>Phản hồi nhà tuyển dụng:</strong> ${escapeHtml(a.employerNote)}</div>` : ""}

                ${(a.interviews && a.interviews.length > 0) ? a.interviews.map(iv => `
                    <div class="alert alert-primary mt-3 mb-0 small">
                        <div class="fw-bold mb-1"><i class="bi bi-calendar-check-fill me-1"></i>Lịch phỏng vấn (${escapeHtml(iv.interviewTypeLabel)}) — ${formatDateTime(iv.scheduledAt)}</div>
                        <div><strong>Địa điểm / Link:</strong> ${escapeHtml(iv.locationOrLink)}</div>
                        ${iv.interviewerName ? `<div><strong>Người liên hệ:</strong> ${escapeHtml(iv.interviewerName)} ${iv.interviewerPhone ? `(${escapeHtml(iv.interviewerPhone)})` : ""}</div>` : ""}
                        ${iv.notes ? `<div><strong>Lưu ý:</strong> ${escapeHtml(iv.notes)}</div>` : ""}
                    </div>
                `).join("") : ""}
            </div>
        `).join("");

        box.querySelectorAll("[data-app-chat]").forEach(btn => {
            btn.onclick = () => startChatWith(Number(btn.dataset.appChat), btn.dataset.appCname);
        });
    } catch (err) {
        box.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
    }
}

function renderCvPreview() {
    if (!myProfile) return;
    const p = myProfile;
    const container = document.getElementById("cvPreviewContainer");
    const addr = [p.addressDetail, p.ward, p.district, p.province].filter(Boolean).join(", ") || "Chưa cập nhật";
    container.innerHTML = `
        <div class="cv-preview-sheet">
            <div class="cv-preview-header">
                <h3 class="fw-bold mb-1">${escapeHtml(p.fullName.toUpperCase())}</h3>
                <div class="opacity-75">${escapeHtml(p.desiredJobTitle || "Người lao động tìm kiếm việc làm")}</div>
                <div class="d-flex flex-wrap gap-2 mt-2 small">
                    ${p.vneidVerified ? `<span class="badge bg-success"><i class="bi bi-patch-check-fill me-1"></i>Đã định danh VNeID</span>` : ""}
                    ${p.verificationStatus === "VERIFIED" ? `<span class="badge bg-info text-dark">Đã xác minh hồ sơ thất nghiệp</span>` : ""}
                    ${p.receivingBhtn ? `<span class="badge bg-warning text-dark">Diện hỗ trợ BHTN</span>` : ""}
                </div>
            </div>
            <div class="p-4">
                <div class="row g-2 small bg-light p-3 rounded-3 border mb-4">
                    <div class="col-md-6"><strong>Điện thoại:</strong> ${escapeHtml(p.phone)}</div>
                    <div class="col-md-6"><strong>Email:</strong> ${escapeHtml(p.email)}</div>
                    <div class="col-md-6"><strong>Ngày sinh / Giới tính:</strong> ${formatDate(p.dateOfBirth)} (${escapeHtml(p.genderLabel || "Chưa rõ")})</div>
                    <div class="col-md-6"><strong>Trình độ:</strong> ${escapeHtml(p.educationLabel)}</div>
                    <div class="col-md-6"><strong>Kinh nghiệm:</strong> ${p.experienceMonths || 0} tháng</div>
                    <div class="col-md-6"><strong>Lương kỳ vọng:</strong> ${p.expectedSalaryMin ? formatMoney(p.expectedSalaryMin) + "/tháng" : "Thỏa thuận"}</div>
                    <div class="col-12"><strong>Địa chỉ:</strong> ${escapeHtml(addr)}</div>
                </div>

                <h6 class="fw-bold text-primary border-bottom pb-1">MỤC TIÊU &amp; GIỚI THIỆU BẢN THÂN</h6>
                <p class="small mb-4">${escapeHtml(p.bio || "Chưa có giới thiệu bản thân.")}</p>

                <h6 class="fw-bold text-primary border-bottom pb-1">KỸ NĂNG NGHỀ NGHIỆP</h6>
                <div class="d-flex flex-wrap gap-2 mb-4">
                    ${(p.skills || []).length > 0
                        ? p.skills.map(s => `<span class="skill-chip">${escapeHtml(s.skillName)}</span>`).join("")
                        : `<span class="small text-muted">Sẵn sàng học việc và được đào tạo trực tiếp.</span>`}
                </div>

                <h6 class="fw-bold text-primary border-bottom pb-1">KINH NGHIỆM LÀM VIỆC</h6>
                ${(p.workHistory || []).length > 0
                    ? p.workHistory.map(w => `
                        <div class="mb-3">
                            <div class="fw-bold small">${escapeHtml(w.role)} — ${escapeHtml(w.company)} <span class="text-muted fw-normal">(${escapeHtml(w.period)})</span></div>
                            <div class="small text-muted">• ${escapeHtml(w.description)}</div>
                        </div>`).join("")
                    : `<p class="small text-muted">Ứng tuyển vị trí không yêu cầu kinh nghiệm.</p>`}
            </div>
        </div>`;
}

async function loadRecommendedCourses() {
    const grid = document.getElementById("recommendedCoursesList");
    grid.innerHTML = `<div class="col-12 app-card p-4 text-center text-muted">Đang phân tích kỹ năng còn thiếu và tìm khóa học phù hợp...</div>`;
    try {
        const res = await apiRequest("/api/v1/seeker/courses/recommended");
        const courses = res.data || [];
        if (courses.length === 0) {
            grid.innerHTML = `<div class="col-12 app-card p-5 text-center text-muted">Tuyệt vời! Bạn đã sở hữu đầy đủ các kỹ năng phổ biến cho ngành nghề mong muốn.</div>`;
            return;
        }
        grid.innerHTML = courses.map(c => `
            <div class="col-md-6">
                <div class="app-card p-3 h-100 d-flex flex-column justify-content-between">
                    <div>
                        <div class="d-flex justify-content-between align-items-center gap-2 mb-2">
                            <span class="badge ${c.bhtnSupported ? "bg-success" : "bg-secondary"}">
                                ${c.bhtnSupported ? "Miễn phí / Hỗ trợ BHTN" : "Đào tạo nghề ngắn hạn"}
                            </span>
                            <span class="small fw-semibold text-primary">${c.durationWeeks} tuần • ${escapeHtml(c.formatLabel)}</span>
                        </div>
                        <h6 class="fw-bold mb-1">${escapeHtml(c.title)}</h6>
                        <div class="small text-muted mb-2"><i class="bi bi-building me-1"></i>${escapeHtml(c.providerName)} • ${escapeHtml(c.province || "Toàn quốc")}</div>
                        <div class="small bg-warning-subtle text-warning-emphasis rounded-3 p-2 mb-2">
                            <i class="bi bi-lightbulb-fill me-1"></i>${escapeHtml(c.reason)}
                        </div>
                        <div class="d-flex flex-wrap gap-1 mb-2">
                            ${(c.coveredMissingSkills || []).map(sk => `<span class="skill-chip missing">+ ${escapeHtml(sk)}</span>`).join("")}
                        </div>
                    </div>
                    <div class="d-flex justify-content-between align-items-center pt-2 border-top">
                        <strong class="text-success small">${formatMoney(c.tuitionFee)}</strong>
                        ${c.enrolled
                            ? `<span class="badge bg-success-subtle text-success px-3 py-2"><i class="bi bi-check2-circle me-1"></i>${escapeHtml(c.enrollmentStatus || "Đã đăng ký")}</span>`
                            : `<button class="btn btn-brand btn-sm" data-enroll-course="${c.courseId}"><i class="bi bi-journal-plus"></i> Đăng ký học nghề</button>`}
                    </div>
                </div>
            </div>
        `).join("");

        grid.querySelectorAll("[data-enroll-course]").forEach(btn => {
            btn.onclick = async () => {
                try {
                    const r = await apiRequest(`/api/v1/seeker/courses/${btn.dataset.enrollCourse}/enroll`, { method: "POST" });
                    showToast(r.message, "success");
                    loadRecommendedCourses();
                } catch (err) {
                    showToast(err.message, "danger");
                }
            };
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
            listEl.innerHTML = `<div class="p-3 small text-muted text-center">Chưa có hội thoại nào. Hãy bấm "Nhắn tin NTD" ở danh sách việc làm!</div>`;
            return;
        }
        listEl.innerHTML = items.map(c => `
            <div class="chat-item ${activePartnerId === c.partnerId ? "active" : ""}" data-conv-id="${c.partnerId}" data-conv-name="${escapeHtml(c.partnerName + " — " + c.partnerSubtitle)}">
                <div class="d-flex justify-content-between align-items-center">
                    <strong class="small">${escapeHtml(c.partnerName)}</strong>
                    ${c.unreadCount > 0 ? `<span class="badge bg-danger rounded-pill">${c.unreadCount}</span>` : ""}
                </div>
                <div class="text-primary" style="font-size:0.76rem">${escapeHtml(c.partnerSubtitle)}</div>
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
    document.getElementById("chatHeader").textContent = activePartnerName || "Hội thoại";
    document.getElementById("chatMessageInput").disabled = false;
    document.getElementById("chatSendBtn").disabled = false;

    const box = document.getElementById("chatMessagesBox");
    if (!silent) box.innerHTML = `<div class="text-center text-muted small my-auto">Đang tải tin nhắn...</div>`;
    try {
        const res = await apiRequest(`/api/v1/messages/with/${partnerId}`);
        const msgs = res.data || [];
        if (msgs.length === 0) {
            box.innerHTML = `<div class="text-center text-muted small my-auto">Bắt đầu trao đổi với nhà tuyển dụng ngay bên dưới.</div>`;
        } else {
            box.innerHTML = msgs.map(m => {
                const mine = m.senderId === currentUser.id;
                return `
                    <div class="chat-bubble ${mine ? "mine" : "theirs"}">
                        <div>${escapeHtml(m.content)}</div>
                        <div class="mt-1 opacity-75" style="font-size:0.7rem">${formatDateTime(m.createdAt)}</div>
                    </div>`;
            }).join("");
            box.scrollTop = box.scrollHeight;
        }
    } catch {}
}

init();
