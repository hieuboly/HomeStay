// Ngày nhận không ở quá khứ, ngày trả luôn sau ngày nhận, và tạm tính tiền ở form đặt phòng.
const pad = n => String(n).padStart(2, '0');
const toIso = d => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const nextDay = iso => {
    const [y, m, d] = iso.split('-').map(Number);
    return toIso(new Date(y, m - 1, d + 1));
};

document.querySelectorAll('form').forEach(form => {
    const checkIn = form.elements.checkInDate;
    const checkOut = form.elements.checkOutDate;
    if (!checkIn || !checkOut) return;

    const today = toIso(new Date());
    const total = document.querySelector('[data-price-per-night]');
    const update = () => {
        checkIn.min = today;
        checkOut.min = nextDay(checkIn.value || today);
        if (checkIn.value && checkOut.value && checkOut.value <= checkIn.value) {
            checkOut.value = nextDay(checkIn.value);
        }
        if (total) {
            const nights = Math.round((Date.parse(checkOut.value) - Date.parse(checkIn.value)) / 86400000);
            total.textContent = nights > 0
                ? `${(nights * Number(total.dataset.pricePerNight)).toLocaleString('vi-VN')}đ (${nights} đêm)`
                : 'Chọn ngày để xem';
        }
    };
    // Chỉ chỉnh khi người dùng chọn xong, để không sửa ngày lúc họ còn đang gõ.
    checkIn.addEventListener('blur', update);
    checkOut.addEventListener('blur', update);
    checkOut.addEventListener('change', update);
    update();
});
