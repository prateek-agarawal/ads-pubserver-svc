package com.abm.pubserver.model.vast.enums;

import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlSchemaType;
import javax.xml.bind.annotation.XmlType;
import java.math.BigInteger;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "Companion_type", propOrder = {
        "staticResource",
        "iFrameResource",
        "htmlResource",
        "trackingEvents",
        "companionClickThrough",
        "altText",
        "adParameters"
})
public class CompanionType {

    @XmlElement(name = "StaticResource")
    protected StaticResource staticResource;

    @XmlElement(name = "IFrameResource")
    @XmlSchemaType(name = "anyURI")
    protected String iFrameResource;

    @XmlElement(name = "HTMLResource")
    protected String htmlResource;

    @XmlElement(name = "TrackingEvents")
    protected TrackingEvents trackingEvents;

    @XmlElement(name = "CompanionClickThrough")
    @XmlSchemaType(name = "anyURI")
    protected String companionClickThrough;

    @XmlElement(name = "AltText")
    protected String altText;

    @XmlElement(name = "AdParameters")
    protected String adParameters;

    @XmlAttribute(name = "id")
    protected String id;

    @XmlAttribute(name = "width", required = true)
    protected BigInteger width;

    @XmlAttribute(name = "height", required = true)
    protected BigInteger height;

    @XmlAttribute(name = "expandedWidth")
    protected BigInteger expandedWidth;

    @XmlAttribute(name = "expandedHeight")
    protected BigInteger expandedHeight;

    @XmlAttribute(name = "apiFramework")
    protected String apiFramework;
}
