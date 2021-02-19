package com.abm.pubserver.model.vast;

import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;
import javax.xml.bind.annotation.XmlSchemaType;
import javax.xml.bind.annotation.XmlType;
import javax.xml.bind.annotation.XmlValue;
import javax.xml.bind.annotation.adapters.CollapsedStringAdapter;
import javax.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.math.BigInteger;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "value"
})
public class MediaFile {

    @XmlValue
    @XmlSchemaType(name = "anyURI")
    protected String value;

    @XmlAttribute(name = "id")
    protected String id;

    @XmlAttribute(name = "delivery", required = true)
    @XmlJavaTypeAdapter(CollapsedStringAdapter.class)
    protected String delivery;

    @XmlAttribute(name = "type", required = true)
    protected String type;

    @XmlAttribute(name = "bitrate")
    protected BigInteger bitrate;

    @XmlAttribute(name = "width", required = true)
    protected BigInteger width;

    @XmlAttribute(name = "height", required = true)
    protected BigInteger height;

    @XmlAttribute(name = "scalable")
    protected Boolean scalable;

    @XmlAttribute(name = "maintainAspectRatio")
    protected Boolean maintainAspectRatio;

    @XmlAttribute(name = "apiFramework")
    protected String apiFramework;
}