import { apiRequest, saveSession } from "./api.js";
import { roleHomeUrl } from "./auth.js";
import { getCoordinates, populateDistrictSelect, populateProvinceSelect } from "./locations.js";
import { showToast } from "./ui.js";

async function init() {
    // Location selectors
    const rsProv = document.getElementById("rsProvince");
    const rsDist = document.getElementById("rsDistrict");
    populateProvinceSelect(rsProv, false, "Hà Nội");
    populateDistrictSelect(rsDist, "Hà Nội", "Cầu Giấy");
    rsProv.addEventListener("change", () => populateDistrictSelect(rsDist, rsProv.value));

    const reProv = document.getElementById("reProvince");
    const reDist = document.getElementById("reDistrict");
    populateProvinceSelect(reProv, false, "Hà Nội");
    populateDistrictSelect(reDist, "Hà Nội", "Cầu Giấy");
    reProv.addEventListener("change", () => populateDistrictSelect(reDist, reProv.value));

    // Load industries for employer registration
    try {
        const res = await apiRequest("/api/v1/public/industries");
        const sel = document.getElementById("reIndustry");
        sel.innerHTML = `<option value="">-- Chọn ngành nghề --</option>`;
        res.data.forEach(i => {
            sel.insertAdjacentHTML("beforeend", `<option value="${i.id}">${i.name}</option>`);
        });
    } catch {}

    // URL hash / query support
    if (window.location.hash === "#register") {
        document.querySelector('[data-bs-target="#tabRegSeeker"]')?.click();
    }
    const demo = new URLSearchParams(window.location.search).get("demo");
    if (demo === "seeker") fillDemo("nguyenvanan@gmail.com", "123456");
    if (demo === "employer") fillDemo("hr@logivina.vn", "123456");
    if (demo === "admin") fillDemo("admin@vieclamansinh.vn", "Admin@123");

    document.querySelectorAll("[data-demo-email]").forEach(btn => {
        btn.addEventListener("click", async () => {
            fillDemo(btn.dataset.demoEmail, btn.dataset.demoPass);
            await performLogin();
        });
    });

    document.getElementById("loginForm").addEventListener("submit", async e => {
        e.preventDefault();
        await performLogin();
    });

    document.getElementById("regSeekerForm").addEventListener("submit", async e => {
        e.preventDefault();
        const coords = getCoordinates(rsProv.value, rsDist.value);
        try {
            const res = await apiRequest("/api/v1/auth/register/seeker", {
                method: "POST",
                body: {
                    fullName: document.getElementById("rsFullName").value,
                    cccdNumber: document.getElementById("rsCccd").value.trim() || null,
                    phone: document.getElementById("rsPhone").value,
                    email: document.getElementById("rsEmail").value,
                    password: document.getElementById("rsPassword").value,
                    province: rsProv.value,
                    district: rsDist.value,
                    latitude: coords?.lat || null,
                    longitude: coords?.lng || null
                }
            });
            saveSession(res.data.token, res.data.user);
            showToast(res.message, "success");
            window.location.href = roleHomeUrl(res.data.user.role);
        } catch (err) {
            showToast(err.message, "danger");
        }
    });

    document.getElementById("regEmployerForm").addEventListener("submit", async e => {
        e.preventDefault();
        const coords = getCoordinates(reProv.value, reDist.value);
        try {
            const indVal = document.getElementById("reIndustry").value;
            const res = await apiRequest("/api/v1/auth/register/employer", {
                method: "POST",
                body: {
                    companyName: document.getElementById("reCompanyName").value,
                    taxCode: document.getElementById("reTaxCode").value,
                    fullName: document.getElementById("reFullName").value,
                    industryId: indVal ? Number(indVal) : null,
                    email: document.getElementById("reEmail").value,
                    phone: document.getElementById("rePhone").value,
                    password: document.getElementById("rePassword").value,
                    province: reProv.value,
                    district: reDist.value,
                    addressDetail: document.getElementById("reAddress").value,
                    latitude: coords?.lat || null,
                    longitude: coords?.lng || null
                }
            });
            saveSession(res.data.token, res.data.user);

            // Nếu đã chọn file GPKD -> tải lên ngay với JWT vừa tạo
            const fileInput = document.getElementById("reLicenseFile");
            if (fileInput.files && fileInput.files[0]) {
                const fd = new FormData();
                fd.append("file", fileInput.files[0]);
                await apiRequest("/api/v1/employer/business-license", { method: "POST", body: fd });
            }

            showToast(res.message, "success");
            window.location.href = roleHomeUrl(res.data.user.role);
        } catch (err) {
            showToast(err.message, "danger");
        }
    });
}

function fillDemo(email, pass) {
    document.getElementById("loginIdentifier").value = email;
    document.getElementById("loginPassword").value = pass;
}

async function performLogin() {
    try {
        const res = await apiRequest("/api/v1/auth/login", {
            method: "POST",
            body: {
                identifier: document.getElementById("loginIdentifier").value,
                password: document.getElementById("loginPassword").value
            }
        });
        saveSession(res.data.token, res.data.user);
        showToast("Đăng nhập thành công!", "success");
        window.location.href = roleHomeUrl(res.data.user.role);
    } catch (err) {
        showToast(err.message, "danger");
    }
}

init();
