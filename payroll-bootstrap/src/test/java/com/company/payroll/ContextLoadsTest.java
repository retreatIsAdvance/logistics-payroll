package com.company.payroll;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:contextloads;DB_CLOSE_DELAY=-1",
        "payroll.demo-data=false"
})
class ContextLoadsTest {

    @Test
    void contextLoads() {
    }
}
