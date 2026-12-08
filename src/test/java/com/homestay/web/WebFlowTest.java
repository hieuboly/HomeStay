package com.homestay.web;

import com.homestay.room.HomestayService;
import com.homestay.room.Room;
import com.homestay.room.RoomService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class WebFlowTest {
    @Autowired MockMvc mvc;
    @Autowired HomestayService homestays;
    @Autowired RoomService rooms;
    @Autowired EntityManager entityManager;

    @Test
    void searchFiltersByCityAndReportsBadInput() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/homestays").param("city", "đà lạt").param("checkInDate", "").param("guestCount", "2"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Villa Sunset View")))
            .andExpect(content().string(not(containsString("Garden Studio"))));
        mvc.perform(get("/homestays").param("checkInDate", "2030-01-02").param("checkOutDate", "2030-01-03"))
            .andExpect(content().string(containsString("?checkInDate=2030-01-02&amp;checkOutDate=2030-01-03\"")));
        mvc.perform(get("/homestays").param("checkInDate", "2030-01-02"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Vui lòng chọn cả ngày đến và ngày đi.")));
        mvc.perform(get("/homestays").param("guestCount", "abc"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Thông tin tìm kiếm không hợp lệ.")));
    }

    @Test
    void missingAndHiddenRoomsAreNotFound() throws Exception {
        Room room = rooms.getAllRooms().getFirst();
        String homestayUrl = "/homestays/" + room.getHomestay().getId();
        mvc.perform(get("/rooms/" + room.getId())).andExpect(status().isOk());
        mvc.perform(get(homestayUrl)).andExpect(status().isOk())
            .andExpect(content().string(containsString("/booking/" + room.getId())));
        mvc.perform(post("/admin/rooms/{id}/active", room.getId()).param("active", "false")
            .with(user("admin").roles("ADMIN")).with(csrf())).andExpect(redirectedUrl("/admin/homestays"));
        entityManager.flush();
        mvc.perform(get("/rooms/" + room.getId())).andExpect(status().isNotFound());
        mvc.perform(get(homestayUrl)).andExpect(status().isOk())
            .andExpect(content().string(not(containsString("/booking/" + room.getId() + "\""))));
        mvc.perform(get("/rooms/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/homestays/999999")).andExpect(status().isNotFound());
    }

    @Test
    void guestReturnsToBookingPageAfterLoginThenBooksAndCancels() throws Exception {
        Long roomId = rooms.getAllRooms().getFirst().getId();
        mvc.perform(post("/register").with(csrf()).param("username", " guest1 ")
                .param("email", "guest1@test.vn").param("password", "password1"))
            .andExpect(redirectedUrl("/login?registered"));
        var session = (MockHttpSession) mvc.perform(get("/booking/" + roomId))
            .andExpect(redirectedUrl("/login")).andReturn().getRequest().getSession();
        session = (MockHttpSession) mvc.perform(post("/login").session(session).with(csrf())
                .param("username", "guest1").param("password", "password1"))
            .andExpect(redirectedUrlPattern("**/booking/" + roomId + "*")).andReturn().getRequest().getSession();

        LocalDate checkIn = LocalDate.now().plusDays(5);
        // Ngày chọn ở trang tìm kiếm được điền sẵn vào form.
        mvc.perform(get("/booking/" + roomId).session(session).param("checkInDate", checkIn.toString()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("value=\"" + checkIn + "\"")));
        // Số khách sai: form hiện lại và vẫn giữ ngày đã chọn.
        mvc.perform(post("/booking/" + roomId).session(session).with(csrf())
                .param("checkInDate", checkIn.toString()).param("checkOutDate", checkIn.plusDays(1).toString())
                .param("guestCount", "99").param("customerName", "A").param("customerPhone", "0900000000"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("value=\"" + checkIn + "\"")));
        String success = mvc.perform(post("/booking/" + roomId).session(session).with(csrf())
                .param("checkInDate", checkIn.toString()).param("checkOutDate", checkIn.plusDays(1).toString())
                .param("guestCount", "1").param("customerName", "A").param("customerPhone", "0900000000"))
            .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        mvc.perform(get(success).session(session)).andExpect(status().isOk())
            .andExpect(content().string(containsString("Chờ xác nhận")));
        mvc.perform(get(success).with(user("other"))).andExpect(status().isForbidden());

        String id = success.substring(success.lastIndexOf('/') + 1);
        mvc.perform(get("/profile").session(session)).andExpect(status().isOk())
            .andExpect(content().string(containsString("/bookings/" + id + "/cancel")));
        mvc.perform(get("/admin").with(user("admin").roles("ADMIN"))).andExpect(status().isOk())
            .andExpect(content().string(containsString("/admin/bookings/" + id + "/confirm")));
        mvc.perform(post("/bookings/" + id + "/cancel").session(session).with(csrf()))
            .andExpect(redirectedUrl("/profile"));
        entityManager.flush();
        mvc.perform(get("/profile").session(session))
            .andExpect(content().string(containsString("Đã hủy")));
    }

    @Test
    void onlyAdminsManageHomestaysAndLongImageUrlsAreStored() throws Exception {
        String url = "https://example.com/" + "a".repeat(900);
        var admin = user("admin").roles("ADMIN");
        mvc.perform(post("/admin/homestays").with(csrf()).with(admin).param("name", "Nhà Huế").param("city", "Huế")
                .param("address", "1 Lê Lợi").param("rating", "5").param("imageUrl", url))
            .andExpect(redirectedUrl("/admin/homestays"));
        Long homestayId = homestays.getAll().getLast().getId();
        var create = post("/admin/rooms").with(csrf()).param("title", "Long URL")
            .param("homestayId", homestayId.toString())
            .param("pricePerNight", "1000").param("maxGuests", "1").param("bedrooms", "1")
            .param("bathrooms", "1").param("imageUrl", url);
        mvc.perform(post("/admin/rooms").with(csrf()).with(admin).param("title", "Thiếu homestay"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("error-message")));
        mvc.perform(get("/admin").with(user("guest"))).andExpect(status().isForbidden());
        mvc.perform(create.with(admin)).andExpect(redirectedUrl("/admin/homestays"));
        assertThat(rooms.getAllRooms()).anyMatch(room -> url.equals(room.getImageUrl()) && room.isActive());
    }

    @Test
    void adminEditsHomestayAndRoom() throws Exception {
        var admin = user("admin").roles("ADMIN");
        Room room = rooms.getAllRooms().getFirst();
        Long homestayId = room.getHomestay().getId();
        Long otherHomestayId = homestays.getAll().getLast().getId();
        String homestayUrl = "/admin/homestays/" + homestayId + "/edit";
        String roomUrl = "/admin/rooms/" + room.getId() + "/edit";

        mvc.perform(get("/admin/homestays").with(admin)).andExpect(status().isOk())
            .andExpect(content().string(containsString(homestayUrl)))
            .andExpect(content().string(containsString(roomUrl)));
        mvc.perform(get(homestayUrl).with(admin)).andExpect(status().isOk())
            .andExpect(content().string(containsString("value=\"" + HtmlUtils.htmlEscape(room.getHomestay().getName()) + "\"")))
            .andExpect(content().string(containsString("action=\"" + homestayUrl + "\"")))
            .andExpect(content().string(containsString("_csrf")));
        mvc.perform(get(roomUrl).with(admin)).andExpect(status().isOk())
            .andExpect(content().string(containsString("value=\"" + HtmlUtils.htmlEscape(room.getTitle()) + "\"")))
            .andExpect(content().string(containsString("action=\"" + roomUrl + "\"")));
        mvc.perform(get(roomUrl).with(user("guest"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/rooms/999999/edit").with(admin)).andExpect(status().isNotFound());

        mvc.perform(post(homestayUrl).with(csrf()).with(admin).param("name", "Tên mới").param("city", "Huế")
                .param("address", "1 Lê Lợi").param("rating", "3").param("imageUrl", "x"))
            .andExpect(redirectedUrl("/admin/homestays"));
        mvc.perform(post(roomUrl).with(csrf()).with(admin).param("title", ""))
            .andExpect(status().isOk()).andExpect(content().string(containsString("error-message")));
        mvc.perform(post(roomUrl).with(csrf()).with(admin).param("title", "Phòng mới")
                .param("homestayId", otherHomestayId.toString()).param("pricePerNight", "123000")
                .param("maxGuests", "5").param("bedrooms", "2").param("bathrooms", "1").param("imageUrl", "x"))
            .andExpect(redirectedUrl("/admin/homestays"));

        entityManager.flush();
        entityManager.clear();
        Room saved = rooms.getRoom(room.getId());
        assertThat(saved.getTitle()).isEqualTo("Phòng mới");
        assertThat(saved.getPricePerNight()).isEqualByComparingTo("123000");
        assertThat(saved.getMaxGuests()).isEqualTo(5);
        assertThat(saved.getHomestay().getId()).isEqualTo(homestayId).isNotEqualTo(otherHomestayId);
        assertThat(saved.getHomestay().getName()).isEqualTo("Tên mới");
    }
}
