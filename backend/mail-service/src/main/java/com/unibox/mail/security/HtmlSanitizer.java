package com.unibox.mail.security;

import org.owasp.html.PolicyFactory;
import org.owasp.html.Sanitizers;
import org.springframework.stereotype.Component;

/**
 * Keeps the formatting of received HTML and removes everything that could run code or track the
 * reader: scripts, event handlers, forms, iframes and remote images.
 */
@Component
public class HtmlSanitizer {

    private static final PolicyFactory POLICY =
            Sanitizers.FORMATTING
                    .and(Sanitizers.BLOCKS)
                    .and(Sanitizers.LINKS)
                    .and(Sanitizers.TABLES)
                    .and(Sanitizers.STYLES);

    public String sanitize(String html) {
        return html == null ? null : POLICY.sanitize(html);
    }
}
