package cn.elderpulse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class DemoTest {
    @Autowired MockMvc mvc;

    @Test void sampleContract() throws Exception {
        mvc.perform(get("/api/demo/records").header("Origin", "http://localhost:5173"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
            .andExpect(jsonPath("$.code").value(0))
            .andExpect(jsonPath("$.data.length()").value(3))
            .andExpect(jsonPath("$.data[0].source").value("ELDER"))
            .andExpect(jsonPath("$.data[1].source").value("FAMILY"))
            .andExpect(jsonPath("$.data[2].source").value("DOCTOR"));
    }

    @Test void sampleIsReadOnly() throws Exception {
        mvc.perform(post("/api/demo/records"))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath("$.code").value(405));
    }
}
