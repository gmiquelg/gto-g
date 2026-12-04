package com.gtog.spot;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

/**
 * Adds an ETag to the format and spot answers, so a browser that asks again for a spot it has gets a 304 with no
 * body. They only change through migrations.
 */
@Component
public class FormatEtagFilter extends ShallowEtagHeaderFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/formats");
    }
}
