package com.abm.pubserver.model.vast;

import com.abm.pubserver.model.vast.enums.TrackingEvents;
import com.abm.pubserver.model.vast.enums.NonLinearType;
import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlType;
import java.util.List;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "trackingEvents",
        "nonLinear"
})
public class NonLinearAds {

    @XmlElement(name = "TrackingEvents")
    protected TrackingEvents trackingEvents;

    @XmlElement(name = "NonLinear", required = true)
    protected List<NonLinearType> nonLinear;
}