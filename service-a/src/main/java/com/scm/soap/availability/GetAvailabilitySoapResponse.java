package com.scm.soap.availability;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {"resourceId", "initialCapacity", "remainingCapacity"})
@XmlRootElement(name = "GetAvailabilitySoapResponse", namespace = "http://scm.com/soap/availability")
public class GetAvailabilitySoapResponse {
    @XmlElement(namespace = "http://scm.com/soap/availability", required = true)
    private String resourceId;
    @XmlElement(namespace = "http://scm.com/soap/availability")
    private int initialCapacity;
    @XmlElement(namespace = "http://scm.com/soap/availability")
    private int remainingCapacity;

    public String getResourceId() { return resourceId; }
    public void setResourceId(String resourceId) { this.resourceId = resourceId; }
    public int getInitialCapacity() { return initialCapacity; }
    public void setInitialCapacity(int initialCapacity) { this.initialCapacity = initialCapacity; }
    public int getRemainingCapacity() { return remainingCapacity; }
    public void setRemainingCapacity(int remainingCapacity) { this.remainingCapacity = remainingCapacity; }
}
