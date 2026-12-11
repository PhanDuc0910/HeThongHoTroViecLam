// Danh mục Tỉnh/Thành phố & Quận/Huyện trọng điểm kèm tọa độ (lat, lng) phục vụ thuật toán Haversine
export const VIETNAM_LOCATIONS = {
    "Hà Nội": {
        lat: 21.0285, lng: 105.8542,
        districts: {
            "Cầu Giấy": { lat: 21.0338, lng: 105.7941 },
            "Đông Anh": { lat: 21.1435, lng: 105.7862 },
            "Nam Từ Liêm": { lat: 21.0295, lng: 105.7745 },
            "Hoàng Mai": { lat: 20.9805, lng: 105.8412 },
            "Thanh Xuân": { lat: 20.9950, lng: 105.8095 },
            "Long Biên": { lat: 21.0365, lng: 105.8950 },
            "Hà Đông": { lat: 20.9718, lng: 105.7788 },
            "Đống Đa": { lat: 21.0181, lng: 105.8290 }
        }
    },
    "TP. Hồ Chí Minh": {
        lat: 10.7769, lng: 106.7009,
        districts: {
            "Quận Tân Bình": { lat: 10.8015, lng: 106.6472 },
            "Quận Gò Vấp": { lat: 10.8270, lng: 106.6880 },
            "Quận Bình Thạnh": { lat: 10.8038, lng: 106.7090 },
            "Quận 12": { lat: 10.8588, lng: 106.6256 },
            "TP. Thủ Đức": { lat: 10.8494, lng: 106.7537 },
            "Quận Bình Tân": { lat: 10.7652, lng: 106.6038 },
            "Quận 7": { lat: 10.7340, lng: 106.7218 }
        }
    },
    "Bắc Ninh": {
        lat: 21.1861, lng: 106.0763,
        districts: {
            "Yên Phong": { lat: 21.1964, lng: 105.9830 },
            "TP. Bắc Ninh": { lat: 21.1780, lng: 106.0680 },
            "Từ Sơn": { lat: 21.1167, lng: 105.9639 },
            "Quế Võ": { lat: 21.1552, lng: 106.1583 }
        }
    },
    "Bình Dương": {
        lat: 10.9804, lng: 106.6519,
        districts: {
            "Thuận An": { lat: 10.9167, lng: 106.7185 },
            "Dĩ An": { lat: 10.8825, lng: 106.7520 },
            "Thủ Dầu Một": { lat: 10.9804, lng: 106.6519 },
            "Bến Cát": { lat: 11.1582, lng: 106.5973 }
        }
    },
    "Đà Nẵng": {
        lat: 16.0544, lng: 108.2022,
        districts: {
            "Liên Chiểu": { lat: 16.0748, lng: 108.1510 },
            "Hải Châu": { lat: 16.0678, lng: 108.2208 },
            "Thanh Khê": { lat: 16.0630, lng: 108.1870 },
            "Sơn Trà": { lat: 16.0862, lng: 108.2485 }
        }
    },
    "Hải Phòng": {
        lat: 20.8449, lng: 106.6881,
        districts: {
            "An Dương": { lat: 20.8480, lng: 106.5920 },
            "Lê Chân": { lat: 20.8465, lng: 106.6780 },
            "Hải An": { lat: 20.8350, lng: 106.7420 },
            "Thủy Nguyên": { lat: 20.9310, lng: 106.6650 }
        }
    },
    "Đồng Nai": {
        lat: 10.9574, lng: 106.8427,
        districts: {
            "Biên Hòa": { lat: 10.9574, lng: 106.8427 },
            "Long Thành": { lat: 10.7850, lng: 106.9550 },
            "Nhơn Trạch": { lat: 10.6920, lng: 106.8660 }
        }
    }
};

export function populateProvinceSelect(selectEl, includeAllOption = false, selectedValue = "") {
    if (!selectEl) return;
    selectEl.innerHTML = "";
    if (includeAllOption) {
        selectEl.insertAdjacentHTML("beforeend", `<option value="">Tất cả tỉnh/thành</option>`);
    } else {
        selectEl.insertAdjacentHTML("beforeend", `<option value="">-- Chọn Tỉnh/Thành phố --</option>`);
    }
    Object.keys(VIETNAM_LOCATIONS).forEach(p => {
        const opt = document.createElement("option");
        opt.value = p;
        opt.textContent = p;
        if (p === selectedValue) opt.selected = true;
        selectEl.appendChild(opt);
    });
}

export function populateDistrictSelect(selectEl, province, selectedDistrict = "") {
    if (!selectEl) return;
    selectEl.innerHTML = `<option value="">-- Chọn Quận/Huyện --</option>`;
    const prov = VIETNAM_LOCATIONS[province];
    if (!prov) return;
    Object.keys(prov.districts).forEach(d => {
        const opt = document.createElement("option");
        opt.value = d;
        opt.textContent = d;
        if (d === selectedDistrict) opt.selected = true;
        selectEl.appendChild(opt);
    });
}

export function getCoordinates(province, district) {
    const prov = VIETNAM_LOCATIONS[province];
    if (!prov) return null;
    if (district && prov.districts[district]) {
        return prov.districts[district];
    }
    return { lat: prov.lat, lng: prov.lng };
}
