package com.abm.pubserver.model.vast;

import com.abm.pubserver.model.vast.enums.TrackingEvents;
import com.abm.pubserver.model.vast.enums.VideoClicksType;
import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlSchemaType;
import javax.xml.bind.annotation.XmlType;
import javax.xml.datatype.XMLGregorianCalendar;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "duration",
        "trackingEvents",
        "adParameters",
        "videoClicks",
        "mediaFiles"
})
public class InLineLinear {

    @XmlElement(name = "Duration", required = true)
    @XmlSchemaType(name = "time")
    protected XMLGregorianCalendar duration;

    @XmlElement(name = "TrackingEvents")
    protected TrackingEvents trackingEvents;

    @XmlElement(name = "AdParameters")
    protected String adParameters;

    @XmlElement(name = "VideoClicks")
    protected VideoClicksType videoClicks;

    @XmlElement(name = "MediaFiles")
    protected MediaFiles mediaFiles;
}