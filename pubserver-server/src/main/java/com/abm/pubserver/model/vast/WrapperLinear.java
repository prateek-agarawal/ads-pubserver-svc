package com.abm.pubserver.model.vast;

import com.abm.pubserver.model.vast.enums.TrackingEvents;
import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlType;


@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "trackingEvents",
        "videoClicks"
})
public class WrapperLinear {

    @XmlElement(name = "TrackingEvents")
    protected TrackingEvents trackingEvents;

    @XmlElement(name = "VideoClicks")
    protected VideoClicks videoClicks;
}