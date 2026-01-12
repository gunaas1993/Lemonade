package com.lemonade.model.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessRequestTest {

    @Test
    void hasText_returnsTrueWhenTextIsNotEmpty() {
        ProcessRequest request = new ProcessRequest();
        request.setText("hello world");
        
        assertThat(request.hasText()).isTrue();
    }

    @Test
    void hasText_returnsFalseWhenTextIsEmpty() {
        ProcessRequest request = new ProcessRequest();
        request.setText("");
        
        assertThat(request.hasText()).isFalse();
    }

    @Test
    void hasText_returnsFalseWhenTextIsNull() {
        ProcessRequest request = new ProcessRequest();
        
        assertThat(request.hasText()).isFalse();
    }

    @Test
    void hasText_returnsFalseWhenTextIsWhitespace() {
        ProcessRequest request = new ProcessRequest();
        request.setText("   ");
        
        assertThat(request.hasText()).isFalse();
    }

    @Test
    void hasFileUrl_returnsTrueWhenFileUrlIsNotEmpty() {
        ProcessRequest request = new ProcessRequest();
        request.setFileUrl("https://example.com/file.txt");
        
        assertThat(request.hasFileUrl()).isTrue();
    }

    @Test
    void hasFileUrl_returnsFalseWhenFileUrlIsEmpty() {
        ProcessRequest request = new ProcessRequest();
        request.setFileUrl("");
        
        assertThat(request.hasFileUrl()).isFalse();
    }

    @Test
    void hasFileUrl_returnsFalseWhenFileUrlIsNull() {
        ProcessRequest request = new ProcessRequest();
        
        assertThat(request.hasFileUrl()).isFalse();
    }

    @Test
    void hasFileUrl_returnsFalseWhenFileUrlIsWhitespace() {
        ProcessRequest request = new ProcessRequest();
        request.setFileUrl("   ");
        
        assertThat(request.hasFileUrl()).isFalse();
    }
}
