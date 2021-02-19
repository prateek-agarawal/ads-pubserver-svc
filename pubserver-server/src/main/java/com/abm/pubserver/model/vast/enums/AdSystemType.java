package com.abm.pubserver.model.vast.enums;

import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;
import javax.xml.bind.annotation.XmlType;
import javax.xml.bind.annotation.XmlValue;


@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "AdSystem_type", propOrder = {
        "value"
})
public class AdSystemType {

    @XmlValue
    protected String value;

    @XmlAttribute(name = "version")
    protected String version;
}
