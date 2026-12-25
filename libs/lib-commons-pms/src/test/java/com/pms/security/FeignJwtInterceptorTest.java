package com.pms.security;

import static org.assertj.core.api.Assertions.assertThat;

import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

class FeignJwtInterceptorTest {

  private final RequestTemplate template = new RequestTemplate();

  @AfterEach
  void resetRequest() {
    RequestContextHolder.resetRequestAttributes();
  }

  @Test
  void propagatesBearerToken() {
    inboundAuthorization("Bearer abc");

    new FeignJwtInterceptor().apply(template);

    assertThat(template.headers().get("Authorization")).containsExactly("Bearer abc");
  }

  @Test
  void doesNotPropagateOtherSchemes() {
    inboundAuthorization("Basic abc");

    new FeignJwtInterceptor().apply(template);

    assertThat(template.headers()).doesNotContainKey("Authorization");
  }

  @Test
  void doesNothingOutsideARequest() {
    new FeignJwtInterceptor().apply(template);

    assertThat(template.headers()).isEmpty();
  }

  private static void inboundAuthorization(String value) {
    var request = new MockHttpServletRequest();
    request.addHeader("Authorization", value);
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
  }
}
