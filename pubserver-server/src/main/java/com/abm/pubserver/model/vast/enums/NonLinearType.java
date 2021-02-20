package com.abm.pubserver.model.vast.enums;

import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlSchemaType;
import javax.xml.bind.annotation.XmlType;
import javax.xml.datatype.XMLGregorianCalendar;
import java.math.BigInteger;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "NonLinear_type", propOrder = {
        "staticResource",
        "iFrameResource",
        "htmlResource",
        "nonLinearClickThrough",
        "adParameters"
})
public class NonLinearType {

    @XmlElement(name = "StaticResource")
    protected StaticResource staticResource;

    @XmlElement(name = "IFrameResource")
    @XmlSchemaType(name = "anyURI")
    protected String iFrameResource;

    @XmlElement(name = "HTMLResource")
    protected String htmlResource;

    @XmlElement(name = "NonLinearClickThrough")
    @XmlSchemaType(name = "anyURI")
    protected String nonLinearClickThrough;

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

    @XmlAttribute(name = "scalable")
    protected Boolean scalable;

    @XmlAttribute(name = "maintainAspectRatio")
    protected Boolean maintainAspectRatio;

    @XmlAttribute(name = "minSuggestedDuration")
    @XmlSchemaType(name = "time")
    protected XMLGregorianCalendar minSuggestedDuration;

    @XmlAttribute(name = "apiFramework")
    protected String apiFramework;
}
