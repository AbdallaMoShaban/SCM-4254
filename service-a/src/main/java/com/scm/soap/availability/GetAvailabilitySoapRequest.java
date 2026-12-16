package com.scm.soap.availability;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {"resourceId"})
@XmlRootElement(name = "GetAvailabilitySoapRequest", namespace = "http://scm.com/soap/availability")
public class GetAvailabilitySoapRequest {
    @XmlElement(namespace = "http://scm.com/soap/availability", required = true)
    private String resourceId;

    public String getResourceId() { return resourceId; }
    public void setResourceId(String resourceId) { this.resourceId = resourceId; }
}
