package ${package}.provider.admin.advice;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;
import ${package}.common.ApiResponse;
import ${package}.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class WebAdviceTest {
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc =
                MockMvcBuilders.standaloneSetup(new ProbeController())
                        .setMessageConverters(
                                new org.springframework.http.converter.StringHttpMessageConverter(),
                                new org.springframework.http.converter
                                        .ByteArrayHttpMessageConverter(),
                                new org.springframework.http.converter
                                        .ResourceHttpMessageConverter(),
                                new org.springframework.http.converter.json
                                        .MappingJackson2HttpMessageConverter())
                        .setControllerAdvice(new ResultAdvice(), new ErrorAdvice())
                        .build();
    }

    @Test
    void wrapsPlainJsonAndDoesNotDoubleWrap() throws Exception {
        mvc.perform(get("/probe/json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.name").value("Alice"));
        mvc.perform(get("/probe/wrapped"))
                .andExpect(jsonPath("$.data.name").value("Alice"))
                .andExpect(jsonPath("$.data.code").doesNotExist());
    }

    @Test
    void rawAndExplicitProtocolsRemainUnchanged() throws Exception {
        mvc.perform(get("/probe/text")).andExpect(content().string("raw"));
        mvc.perform(get("/probe/entity"))
                .andExpect(status().isAccepted())
                .andExpect(header().string("X-Probe", "kept"))
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.code").doesNotExist());
        mvc.perform(get("/probe/empty"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mvc.perform(get("/probe/binary")).andExpect(content().bytes(new byte[] {1, 2}));
        mvc.perform(get("/probe/resource")).andExpect(content().bytes(new byte[] {3, 4}));
        mvc.perform(get("/probe/null")).andExpect(content().string(""));
        mvc.perform(get("/probe/problem"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").doesNotExist());
    }

    @Test
    void errorsRetainStatusAndHideInternalDetails() throws Exception {
        mvc.perform(get("/probe/business"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REJECTED"));
        mvc.perform(get("/probe/failure"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Internal server error"));
        mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                                "/probe/json"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @RestController
    static class ProbeController {
        @GetMapping("/probe/json")
        Map<String, String> json() {
            return Map.of("name", "Alice");
        }

        @GetMapping("/probe/wrapped")
        ApiResponse<?> wrapped() {
            return ApiResponse.success(json());
        }

        @GetMapping("/probe/text")
        String text() {
            return "raw";
        }

        @GetMapping("/probe/entity")
        ResponseEntity<?> entity() {
            return ResponseEntity.accepted().header("X-Probe", "kept").body(json());
        }

        @GetMapping("/probe/empty")
        ResponseEntity<Void> empty() {
            return ResponseEntity.noContent().build();
        }

        @GetMapping("/probe/binary")
        byte[] binary() {
            return new byte[] {1, 2};
        }

        @GetMapping("/probe/resource")
        org.springframework.core.io.Resource resource() {
            return new org.springframework.core.io.ByteArrayResource(new byte[] {3, 4});
        }

        @GetMapping("/probe/null")
        Object nothing() {
            return null;
        }

        @GetMapping("/probe/problem")
        org.springframework.http.ProblemDetail problem() {
            return org.springframework.http.ProblemDetail.forStatus(400);
        }

        @GetMapping("/probe/business")
        Object business() {
            throw new BusinessException("REJECTED", "Rejected");
        }

        @GetMapping("/probe/failure")
        Object failure() {
            throw new IllegalStateException("password=secret");
        }
    }
}
