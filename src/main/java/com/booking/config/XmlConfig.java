package com.booking.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.xml.MappingJackson2XmlHttpMessageConverter;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class XmlConfig implements WebMvcConfigurer {

    private final Jackson2ObjectMapperBuilder builder;

    public XmlConfig(Jackson2ObjectMapperBuilder builder) {
        this.builder = builder;
    }

    @Override
    public void extendMessageConverters(
            List<HttpMessageConverter<?>> converters) {

        converters.removeIf(
                c -> c instanceof MappingJackson2XmlHttpMessageConverter);

        ObjectMapper xmlMapper = builder.createXmlMapper(true).build();
        xmlMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        converters.add(0, new XslXmlHttpMessageConverter(xmlMapper));
    }
}
