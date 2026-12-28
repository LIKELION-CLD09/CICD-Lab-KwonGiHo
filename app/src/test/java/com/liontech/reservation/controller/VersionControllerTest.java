package com.liontech.reservation.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** DB·보안 설정 없이 /api/version 응답 형식만 확인하는 단위 테스트 (CI에서 외부 의존성 없이 실행). */
class VersionControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        VersionController controller = new VersionController();
        ReflectionTestUtils.setField(controller, "appVersion", "v1");
        ReflectionTestUtils.setField(controller, "appColor", "blue");
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void versionEndpointReturnsOkAndVersionField() throws Exception {
        mockMvc.perform(get("/api/version"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("WRONG_VERSION_FOR_TEST"))
                .andExpect(jsonPath("$.message").exists());
    }
}
