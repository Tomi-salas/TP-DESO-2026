package com.deso.api.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Habilita la ejecución periódica de procesos automáticos (CU32 - Finalizar cuestionarios vencidos).
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
