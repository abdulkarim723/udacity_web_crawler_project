package com.udacity.webcrawler.profiler;
import java.time.Instant;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.time.Clock;
import java.util.Objects;
import java.time.Duration;
import java.lang.reflect.InvocationTargetException;

/**
 * A method interceptor that checks whether {@link Method}s are annotated with the {@link Profiled}
 * annotation. If they are, the method interceptor records how long the method invocation took.
 */
final class ProfilingMethodInterceptor implements InvocationHandler {

  private final Clock clock;
  private final Object delegate;
  private final ProfilingState profilingState;

  ProfilingMethodInterceptor(Clock clock, Object delegate, ProfilingState profilingState) {
      this.clock = Objects.requireNonNull(clock);
      this.delegate = Objects.requireNonNull(delegate);
      this.profilingState = Objects.requireNonNull(profilingState);
  }

  @Override
  public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
    if (method.isAnnotationPresent(Profiled.class)) {
      Instant start = clock.instant();

      try {
        return method.invoke(delegate, args);
      } catch (InvocationTargetException e) {
        throw e.getCause();
      } finally {
        Instant end = clock.instant();
        profilingState.record(
          delegate.getClass(),
          method,
          Duration.between(start, end));
      }

    } else {
      try {
        return method.invoke(delegate, args);
      } catch (InvocationTargetException e) {
        throw e.getCause();
      }
    }
  }

}
