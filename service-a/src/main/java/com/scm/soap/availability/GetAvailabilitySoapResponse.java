package com.scm.soap.availability;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {"resourceId", "initialCapacity", "remainingCapacity"})
@XmlRootElement(name = "GetAvailabilitySoapResponse", namespace = "http://scm.com/soap/availability")
public class GetAvailabilitySoapResponse {

    @XmlElement(namespace = "http://scm.com/soap/availability", required = true)
    protected String resourceId;

    @XmlElement(namespace = "http://scm.com/soap/availability")
    protected int initialCapacity;

    @XmlElement(namespace = "http://scm.com/soap/availability")
    protected int remainingCapacity;

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String value) {
        this.resourceId = value;
    }

    public int getInitialCapacity() {
        return initialCapacity;
    }

    public void setInitialCapacity(int value) {
        this.initialCapacity = value;
    }

    public int getRemainingCapacity() {
        return remainingCapacity;
    }

    public void setRemainingCapacity(int value) {
        this.remainingCapacity = value;
    }
}