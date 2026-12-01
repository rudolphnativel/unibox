package com.unibox.mail.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HtmlSanitizerTest {

    private final HtmlSanitizer sanitizer = new HtmlSanitizer();

    @Test
    void keepsFormattingAndRemovesActiveContent() {
        String clean =
                sanitizer.sanitize(
                        """
                        <p onclick="steal()">Hello <b>Jane</b></p>
                        <script>alert(1)</script>
                        <img src="https://tracker.example/pixel.gif">
                        <iframe src="https://evil.example"></iframe>
                        <a href="javascript:alert(1)">bad</a>
                        <a href="https://unibox.example">good</a>
                        """);

        assertThat(clean)
                .contains("<b>Jane</b>")
                .contains("https://unibox.example")
                .doesNotContain("onclick")
                .doesNotContain("<script")
                .doesNotContain("<img")
                .doesNotContain("<iframe")
                .doesNotContain("javascript:");
    }

    @Test
    void acceptsAMissingBody() {
        assertThat(sanitizer.sanitize(null)).isNull();
    }
}
