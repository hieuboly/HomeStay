package com.homestay;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** Báo lỗi nếu các module phụ thuộc vòng hoặc dùng phần nội bộ của nhau. */
class ModularityTest {

    @Test
    void modulesRespectBoundaries() {
        ApplicationModules.of(HomeStayApplication.class).verify();
    }
}
