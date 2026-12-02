package com.scm.servicea.soap;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

@EnableWs
@Configuration
public class WebServiceConfig {

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext context) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);
        servlet.setTransformWsdlLocations(true);
        return new ServletRegistrationBean<>(servlet, "/soap/*");
    }

    @Bean(name = "availability") // رابط الـ WSDL هيكون: http://localhost:8080/soap/availability.wsdl
    public DefaultWsdl11Definition defaultWsdl11Definition(XsdSchema availabilitySchema) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("AvailabilityPort");
        wsdl.setLocationUri("/soap");
        wsdl.setTargetNamespace("http://scm.com/soap/availability");
        wsdl.setSchema(availabilitySchema);
        return wsdl;
    }

    @Bean
    public XsdSchema availabilitySchema() {
        return new SimpleXsdSchema(new ClassPathResource("xsd/availability.xsd"));
    }
}