import { apiRequest } from "./api.js";
import { logout, roleHomeUrl, syncOptionalUser } from "./auth.js";
import { getCoordinates, populateProvinceSelect } from "./locations.js";
import { escapeHtml, formatMoney, formatSalary, matchBadgeHtml, showToast } from "./ui.js";

let currentUser = null;
let userCoords = null;

async function init() {
    currentUser = await syncOptionalUser();
    renderNavAuth();

    populateProvinceSelect(document.getElementById("filterProvince"), true);
    await loadIndustries();
    await loadJobs();
    await loadPublicCourses();

    document.getElementById("btnSearchJobs").addEventListener("click", loadJobs);
    document.getElementById("filterNoExp").addEventListener("change", loadJobs);
    document.getElementById("filterIndustry").addEventListener("change", loadJobs);
    document.getElementById("filterProvince").addEventListener("change", loadJobs);
    document.getElementById("filterRadius").addEventListener("change", loadJobs);
    document.getElementById("filterKeyword").addEventListener("keydown", e => {
        if (e.key === "Enter") loadJobs();
    });

    document.getElementById("btnUseGps").addEventListener("click", () => {
        const status = document.getElementById("gpsStatus");
        if (!navigator.geolocation) {
            // Fallback dùng tọa độ trung tâm Cầu Giấy Hà Nội để demo
            userCoords = { lat: 21.0338, lng: 105.7941 };
            status.textContent = "Đã dùng vị trí mặc định (Hà Nội)";
            loadJobs();
            return;
        }
        status.textContent = "Đang xác định vị trí...";
        navigator.geolocation.getCurrentPosition(
            pos => {
                userCoords = { lat: pos.coords.latitude, lng: pos.coords.longitude };
                status.textContent = `Đã định vị (${userCoords.lat.toFixed(3)}, ${userCoords.lng.toFixed(3)})`;
                if (!document.getElementById("filterRadius").value) {
                    document.getElementById("filterRadius").value = "15";
                }
                loadJobs();
            },
            () => {
                const prov = document.getElementById("filterProvince").value || "Hà Nội";
                userCoords = getCoordinates(prov);
                status.textContent = `Dùng tọa độ trung tâm ${prov}`;
                loadJobs();
            }
        );
    });
}

function renderNavAuth() {
    const area = document.getElementById("navAuthArea");
    if (!currentUser) return;
    area.innerHTML = `
        <a href="${roleHomeUrl(currentUser.role)}" class="btn btn-brand btn-sm">
            <i class="bi bi-speedometer2"></i> Vào trang ${escapeHtml(currentUser.fullName)}
        </a>
        <button id="btnNavLogout" class="btn btn-outline-danger btn-sm">Đăng xuất</button>`;
    document.getElementById("btnNavLogout").onclick = logout;
}

async function loadIndustries() {
    try {
        const res = await apiRequest("/api/v1/public/industries");
        const sel = document.getElementById("filterIndustry");
        res.data.forEach(i => {
            const opt = document.createElement("option");
            opt.value = i.id;
            opt.textContent = i.name;
            sel.appendChild(opt);
        });
    } catch {}
}

async function loadJobs() {
    const params = new URLSearchParams();
    const kw = document.getElementById("filterKeyword").value.trim();
    const prov = document.getElementById("filterProvince").value;
    const ind = document.getElementById("filterIndustry").value;
    const noExp = document.getElementById("filterNoExp").checked;
    const radius = document.getElementById("filterRadius").value;

    if (kw) params.set("keyword", kw);
    if (prov) params.set("province", prov);
    if (ind) params.set("industryId", ind);
    if (noExp) params.set("noExperienceRequired", "true");
    if (radius) {
        params.set("radiusKm", radius);
        const coords = userCoords || (prov ? getCoordinates(prov) : null);
        if (coords) {
            params.set("lat", coords.lat);
            params.set("lng", coords.lng);
        }
    }

    const grid = document.getElementById("jobsGrid");
    grid.innerHTML = `<div class="col-12 text-center py-5 text-muted">Đang tìm việc làm phù hợp...</div>`;

    try {
        const res = await apiRequest("/api/v1/public/jobs?" + params.toString());
        const jobs = res.data || [];
        document.getElementById("jobsCountLabel").textContent = `Tìm thấy ${jobs.length} việc làm đang mở tuyển`;

        if (jobs.length === 0) {
            grid.innerHTML = `<div class="col-12"><div class="app-card p-5 text-center text-muted">
                <i class="bi bi-search fs-1 d-block mb-2"></i>
                Không tìm thấy việc làm khớp bộ lọc hiện tại. Hãy thử mở rộng bán kính hoặc xóa bộ lọc.
            </div></div>`;
            return;
        }

        grid.innerHTML = jobs.map(j => `
            <div class="col-12 col-md-6">
                <div class="app-card app-card-hover p-3 h-100 d-flex flex-column justify-content-between">
                    <div>
                        <div class="d-flex justify-content-between align-items-start gap-2">
                            <div>
                                <h5 class="fw-bold mb-1 text-primary" style="cursor:pointer" data-view-job="${j.id}">
                                    ${escapeHtml(j.title)}
                                </h5>
                                <div class="small text-muted fw-semibold">
                                    <i class="bi bi-building me-1"></i>${escapeHtml(j.companyName)}
                                    ${j.companyVerified ? `<i class="bi bi-patch-check-fill text-success ms-1" title="Doanh nghiệp đã xác thực GPKD"></i>` : ""}
                                </div>
                            </div>
                            ${matchBadgeHtml(j.matching)}
                        </div>

                        <div class="d-flex flex-wrap gap-2 my-3 small">
                            <span class="badge bg-success-subtle text-success border border-success-subtle px-2 py-1">
                                <i class="bi bi-cash-coin me-1"></i>${formatSalary(j.salaryMin, j.salaryMax, j.salaryNegotiable)}
                            </span>
                            <span class="badge bg-light text-dark border px-2 py-1">
                                <i class="bi bi-geo-alt me-1"></i>${escapeHtml(j.district ? j.district + ", " + j.province : j.province)}
                                ${j.matching?.distanceKm != null ? ` (${j.matching.distanceKm} km)` : ""}
                            </span>
                            ${j.noExperienceRequired ? `<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle px-2 py-1">Không cần kinh nghiệm</span>` : ""}
                            <span class="badge bg-light text-secondary border px-2 py-1">${escapeHtml(j.employmentTypeLabel)}</span>
                        </div>

                        ${j.matching?.explanation ? `<div class="small text-muted bg-light rounded-3 p-2 mb-2"><i class="bi bi-cpu me-1 text-primary"></i>${escapeHtml(j.matching.explanation)}</div>` : ""}

                        <div class="d-flex flex-wrap gap-1 mb-3">
                            ${(j.requiredSkills || []).slice(0, 4).map(s => `<span class="skill-chip">${escapeHtml(s.skillName)}</span>`).join("")}
                        </div>
                    </div>

                    <div class="d-flex justify-content-between align-items-center pt-2 border-top gap-2">
                        <button class="btn btn-outline-primary btn-sm" data-view-job="${j.id}">
                            <i class="bi bi-info-circle"></i> Xem chi tiết
                        </button>
                        ${j.alreadyApplied
                            ? `<span class="badge bg-success px-3 py-2"><i class="bi bi-check2-circle me-1"></i>Đã ứng tuyển</span>`
                            : `<button class="btn btn-cta btn-sm" data-apply-job="${j.id}">
                                   <i class="bi bi-lightning-fill"></i> Ứng tuyển 1-click
                               </button>`}
                    </div>
                </div>
            </div>
        `).join("");

        grid.querySelectorAll("[data-view-job]").forEach(el => {
            el.addEventListener("click", () => openJobDetail(el.dataset.viewJob));
        });
        grid.querySelectorAll("[data-apply-job]").forEach(el => {
            el.addEventListener("click", () => handleQuickApply(el.dataset.applyJob));
        });
    } catch (err) {
        grid.innerHTML = `<div class="col-12 alert alert-danger">${escapeHtml(err.message)}</div>`;
    }
}

async function openJobDetail(jobId) {
    try {
        const res = await apiRequest(`/api/v1/public/jobs/${jobId}`);
        const d = res.data;
        const j = d.summary;

        document.getElementById("jobDetailTitle").textContent = j.title;
        document.getElementById("jobDetailBody").innerHTML = `
            <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3 pb-3 border-bottom">
                <div>
                    <div class="fw-bold fs-6">${escapeHtml(j.companyName)} ${j.companyVerified ? `<span class="badge bg-success-subtle text-success ms-1">Đã xác thực GPKD</span>` : ""}</div>
                    <div class="small text-muted"><i class="bi bi-geo-alt-fill text-danger me-1"></i>${escapeHtml(j.workAddress)}</div>
                </div>
                <div class="fs-5 fw-bold text-success">${formatSalary(j.salaryMin, j.salaryMax, j.salaryNegotiable)}</div>
            </div>

            ${j.matching && j.matching.totalScore > 0 ? `
                <div class="p-3 rounded-3 bg-primary-subtle bg-opacity-50 mb-3">
                    <div class="d-flex justify-content-between fw-bold mb-2">
                        <span>Độ phù hợp với hồ sơ của bạn</span>
                        <span class="text-primary">${j.matching.totalScore}%</span>
                    </div>
                    <div class="row g-2 small">
                        <div class="col-4">Kỹ năng (45%): <strong>${j.matching.skillScore}%</strong></div>
                        <div class="col-4">Khoảng cách (30%): <strong>${j.matching.distanceScore}%</strong></div>
                        <div class="col-4">Mức lương (25%): <strong>${j.matching.salaryScore}%</strong></div>
                    </div>
                    <div class="small mt-2">${escapeHtml(j.matching.explanation)}</div>
                </div>` : ""}

            <h6 class="fw-bold text-primary">Mô tả công việc</h6>
            <p class="mb-3" style="white-space:pre-line">${escapeHtml(d.description)}</p>

            <h6 class="fw-bold text-primary">Yêu cầu ứng viên</h6>
            <p class="mb-2" style="white-space:pre-line">${escapeHtml(d.requirements || "Không yêu cầu phức tạp")}</p>
            <div class="d-flex flex-wrap gap-1 mb-3">
                ${(j.requiredSkills || []).map(s => `<span class="skill-chip">${escapeHtml(s.skillName)} ${s.required ? "(Bắt buộc)" : "(Ưu tiên)"}</span>`).join("")}
            </div>

            <h6 class="fw-bold text-primary">Quyền lợi được hưởng</h6>
            <p class="mb-3" style="white-space:pre-line">${escapeHtml(d.benefits || "Trao đổi khi phỏng vấn")}</p>

            ${d.suggestedCourses && d.suggestedCourses.length > 0 ? `
                <div class="alert alert-warning border-warning mb-0">
                    <div class="fw-bold mb-2"><i class="bi bi-mortarboard-fill me-1"></i>Gợi ý khóa học nghề bù kỹ năng còn thiếu cho vị trí này:</div>
                    ${d.suggestedCourses.slice(0, 2).map(c => `
                        <div class="small mb-1">• <strong>${escapeHtml(c.title)}</strong> (${escapeHtml(c.providerName)}) — ${escapeHtml(c.reason)}</div>
                    `).join("")}
                </div>` : ""}
        `;

        document.getElementById("jobDetailFooterHint").textContent =
            `Liên hệ: ${d.contactPerson || "Phòng Nhân sự"} • ${d.contactPhone || ""}`;

        const actions = document.getElementById("jobDetailActions");
        if (j.alreadyApplied) {
            actions.innerHTML = `<span class="badge bg-success px-3 py-2">Bạn đã ứng tuyển tin này</span>`;
        } else {
            actions.innerHTML = `
                <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Đóng</button>
                <button type="button" class="btn btn-cta" id="btnModalApply">
                    <i class="bi bi-lightning-fill"></i> Ứng tuyển 1-click ngay
                </button>`;
            document.getElementById("btnModalApply").onclick = async () => {
                await handleQuickApply(j.id);
                bootstrap.Modal.getInstance(document.getElementById("jobDetailModal"))?.hide();
            };
        }

        bootstrap.Modal.getOrCreateInstance(document.getElementById("jobDetailModal")).show();
    } catch (err) {
        showToast(err.message, "danger");
    }
}

async function handleQuickApply(jobId) {
    if (!currentUser) {
        showToast("Vui lòng đăng nhập tài khoản Người tìm việc để ứng tuyển 1-click!", "info");
        setTimeout(() => { window.location.href = "/auth.html?demo=seeker"; }, 700);
        return;
    }
    if (currentUser.role !== "JOB_SEEKER") {
        showToast("Chỉ tài khoản Người thất nghiệp / Tìm việc mới có thể ứng tuyển.", "warning");
        return;
    }
    try {
        await apiRequest("/api/v1/seeker/applications", {
            method: "POST",
            body: { jobId: Number(jobId) }
        });
        showToast("Ứng tuyển 1-click thành công! Theo dõi trạng thái tại Cổng Người tìm việc.", "success");
        loadJobs();
    } catch (err) {
        showToast(err.message, "danger");
    }
}

async function loadPublicCourses() {
    const grid = document.getElementById("coursesGrid");
    try {
        const res = await apiRequest("/api/v1/public/courses");
        const courses = (res.data || []).slice(0, 6);
        grid.innerHTML = courses.map(c => `
            <div class="col-md-4">
                <div class="app-card p-3 h-100 d-flex flex-column justify-content-between">
                    <div>
                        <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                            <span class="badge ${c.bhtnSupported ? "bg-success-subtle text-success" : "bg-secondary-subtle text-secondary"}">
                                ${c.bhtnSupported ? "Hỗ trợ miễn phí BHTN" : "Học nghề ngắn hạn"}
                            </span>
                            <span class="small text-muted">${c.durationWeeks} tuần</span>
                        </div>
                        <h6 class="fw-bold mb-1">${escapeHtml(c.title)}</h6>
                        <div class="small text-muted mb-2"><i class="bi bi-building me-1"></i>${escapeHtml(c.providerName)}</div>
                        <div class="small mb-2"><i class="bi bi-geo-alt me-1"></i>${escapeHtml(c.province || "Toàn quốc")} • ${escapeHtml(c.formatLabel)}</div>
                    </div>
                    <div class="d-flex justify-content-between align-items-center pt-2 border-top small">
                        <strong class="text-success">${formatMoney(c.tuitionFee)}</strong>
                        <a href="/seeker.html#courses" class="fw-semibold text-decoration-none">Xem gợi ý →</a>
                    </div>
                </div>
            </div>
        `).join("");
    } catch {}
}

init();
