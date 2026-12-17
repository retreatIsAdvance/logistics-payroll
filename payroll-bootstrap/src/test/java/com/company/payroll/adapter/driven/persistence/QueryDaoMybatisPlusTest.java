package com.company.payroll.adapter.driven.persistence;

import com.company.payroll.application.exception.ExceptionQueryDao;
import com.company.payroll.application.payroll.query.PayrollQueryDao;
import com.company.payroll.application.scheme.query.SchemeAdminQueryDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.aop.support.AopUtils;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mybatisplusquery;DB_CLOSE_DELAY=-1",
        "payroll.demo-data=false"
})
class QueryDaoMybatisPlusTest {

    @Autowired
    private PayrollQueryDao payrollQueryDao;
    @Autowired
    private SchemeAdminQueryDao schemeAdminQueryDao;
    @Autowired
    private ExceptionQueryDao exceptionQueryDao;

    @Test
    void query_daos_are_implemented_with_mybatis_plus_and_can_query() {
        assertThat(AopUtils.getTargetClass(payrollQueryDao).getSimpleName()).isEqualTo("PayrollQueryDaoMybatisPlus");
        assertThat(AopUtils.getTargetClass(schemeAdminQueryDao).getSimpleName()).isEqualTo("SchemeAdminQueryDaoMybatisPlus");
        assertThat(AopUtils.getTargetClass(exceptionQueryDao).getSimpleName()).isEqualTo("ExceptionQueryDaoMybatisPlus");
        assertThat(payrollQueryDao.findRuns()).isEmpty();
        assertThat(schemeAdminQueryDao.findPayees()).isEmpty();
        assertThat(exceptionQueryDao.findAll()).isEmpty();
    }
}
