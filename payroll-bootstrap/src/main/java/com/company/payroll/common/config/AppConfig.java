package com.company.payroll.common.config;

import com.company.payroll.application.payroll.run.PayrollRunRuntime;
import com.company.payroll.domain.common.ClockPort;
import com.company.payroll.domain.tax.TaxSocialInputPort;
import org.springframework.beans.factory.annotation.Value;
import com.company.payroll.application.event.DomainEvents;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
@EnableScheduling
public class AppConfig {

    @Bean
    public ClockPort systemClock() {
        return Instant::now;
    }

    @Bean
    public PayrollRunRuntime payrollRunRuntime(DomainEvents events, TaxSocialInputPort taxSocialPort,
                                               @Value("${payroll.exempt-positions:}") String exemptPositionsCsv) {
        Set<String> exemptPositions = Arrays.stream(exemptPositionsCsv.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toUnmodifiableSet());
        return new PayrollRunRuntime(events, taxSocialPort, exemptPositions);
    }
}
