package cn.elderpulse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DefaultProfileTest {
    @Autowired MockMvc mvc;

    @Test void demoDisabled() throws Exception {
        mvc.perform(get("/api/demo/records")).andExpect(status().isNotFound());
        mvc.perform(get("/index.html")).andExpect(status().isNotFound());
    }
}
