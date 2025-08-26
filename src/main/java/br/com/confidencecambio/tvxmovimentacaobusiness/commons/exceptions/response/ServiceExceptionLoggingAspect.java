package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

import lombok.extern.slf4j.Slf4j;
import net.logstash.logback.argument.StructuredArguments;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Slf4j
@Aspect
@Component
public class ServiceExceptionLoggingAspect {

    private static final String EX = "ex";
    private static final String EXCEPTION = "exception";
    private static final String STACKTRACE = "stacktrace";

    @AfterThrowing(pointcut = "within(@org.springframework.stereotype.Service *)", throwing = EX)
    public void logServiceException(final Throwable ex) {
        log.error("Exceção em classe @Service: {}",
                ex.getMessage(),
                StructuredArguments.keyValue(EXCEPTION, ex.getClass().getSimpleName()),
                StructuredArguments.keyValue(STACKTRACE, Arrays.toString(ex.getStackTrace()))
        );
    }

    @AfterThrowing(pointcut = "within(@org.springframework.stereotype.Repository *)", throwing = EX)
    public void logRepositoryException(final Throwable ex) {
        log.error("Exceção em classe @Repository: {}",
                ex.getMessage(),
                StructuredArguments.keyValue(EXCEPTION, ex.getClass().getSimpleName()),
                StructuredArguments.keyValue(STACKTRACE, Arrays.toString(ex.getStackTrace()))
        );
    }

    @AfterThrowing(pointcut = "within(@org.springframework.web.bind.annotation.RestController *)", throwing = EX)
    public void logRestControllerException(final Throwable ex) {
        log.error("Exceção em classe @RestController: {}",
                ex.getMessage(),
                StructuredArguments.keyValue(EXCEPTION, ex.getClass().getSimpleName()),
                StructuredArguments.keyValue(STACKTRACE, Arrays.toString(ex.getStackTrace()))
        );
    }
}
