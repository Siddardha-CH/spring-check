package springcheck;

import java.util.List;

public class Rules {
    public static List<Rule> all() {
        return List.of(
                new HardcodedSecretRule(),
                new FieldInjectionRule(),
                new PrivateTransactionalRule(),
                new PrivateAsyncRule(),
                new MissingValidRule(),
                new RequestMappingAnyMethodRule(),
                new SystemOutRule(),
                new OpenRequestsRule(),
                new EmptyCatchRule(),
                new CatchThrowableRule(),
                new PlainTextPasswordsRule(),
                new ErrorStacktraceRule(),
                new PrintStackTraceRule(),
                new ExceptionWithoutCauseRule(),
                new SqlConcatenationRule(),
                new TransactionalSelfCallRule(),
                new H2ConsoleRule(),
                new ActuatorShowValuesRule(),
                new EagerCollectionRule(),
                new ObjectMapperInMethodRule(),
                new OpenInViewRule(),
                new DatabaseWithoutSslRule(),
                new DebugLoggingRule(),
                new DataOnEntityRule(),
                new ShowSqlRule(),
                new StaticDateFormatRule(),
                new ThreadSleepRule(),
                new PermitAllPathsRule(),
                new OpenActuatorRule(),
                new SystemExitRule(),
                new PrivateCacheableRule(),
                new WeakHashRule(),
                new ErrorMessageRule(),
                new StaticValueRule(),
                new UnlimitedUploadRule(),
                new SecretInLogRule(),
                new OpenCorsRule(),
                new AutowiredStaticRule(),
                new HeadersDisabledRule());
    }
}
