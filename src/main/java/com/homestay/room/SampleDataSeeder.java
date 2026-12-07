package com.homestay.room;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/** Tạo homestay mẫu khi database còn trống. */
@Component
@ConditionalOnProperty("app.seed.rooms")
class SampleDataSeeder implements CommandLineRunner {

    private final HomestayRepository homestays;
    private final RoomRepository rooms;

    SampleDataSeeder(HomestayRepository homestays, RoomRepository rooms) {
        this.homestays = homestays;
        this.rooms = rooms;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (homestays.count() > 0) {
            return;
        }
        Homestay sunset = homestay("Villa Sunset View", "Đà Lạt", "12 Đường Hoa Hồng", 5,
            "Homestay sang trọng với view núi và hồ nước, rất phù hợp cho gia đình.", "photo-1505693416388-ac5ce068fe85");
        room(sunset, "Phòng gia đình hướng hồ", "1200000", 4, 2, 2, "Phòng rộng, ban công nhìn ra hồ.");
        room(sunset, "Phòng đôi hướng núi", "700000", 2, 1, 1, "Phòng ấm cúng, cửa sổ nhìn ra núi.");

        Homestay pine = homestay("Cozy Pine House", "Nha Trang", "34 Đường Biển Xanh", 4,
            "Căn nhà ấm cúng gần biển, thích hợp để nghỉ dưỡng thoải mái.", "photo-1494526585095-c41746248156");
        room(pine, "Phòng ba gần biển", "950000", 3, 1, 1, "Đi bộ ra biển chỉ vài phút.");
        room(pine, "Phòng đôi tiêu chuẩn", "600000", 2, 1, 1, "Gọn gàng, đầy đủ tiện nghi.");

        Homestay mountain = homestay("Mountain Retreat", "Sapa", "56 Đường Mây Núi", 5,
            "Không gian yên bình trên cao nguyên, lý tưởng cho cặp đôi.", "photo-1445019980597-93fa8acb246c");
        room(mountain, "Nguyên căn trên núi", "1400000", 2, 1, 1, "Thuê trọn căn, riêng tư tuyệt đối.");

        Homestay garden = homestay("Garden Studio", "Hội An", "78 Đường Phố Cổ", 4,
            "Studio xanh mát, gần phố cổ.", "photo-1484154218962-a197022b5858");
        room(garden, "Studio sân vườn", "850000", 2, 1, 1, "Nhìn ra khu vườn xanh mát.");
    }

    private Homestay homestay(String name, String city, String address, int rating, String description, String photo) {
        return homestays.save(Homestay.builder().name(name).city(city).address(address).rating(rating)
            .description(description)
            .imageUrl("https://images.unsplash.com/" + photo + "?auto=format&fit=crop&w=900&q=80")
            .build());
    }

    private void room(Homestay homestay, String title, String price, int guests, int bedrooms, int bathrooms,
                      String description) {
        rooms.save(Room.builder().homestay(homestay).title(title).pricePerNight(new BigDecimal(price))
            .maxGuests(guests).bedrooms(bedrooms).bathrooms(bathrooms).description(description)
            .imageUrl(homestay.getImageUrl()).build());
    }
}
