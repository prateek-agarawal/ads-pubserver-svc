package com.abm.pubserver.model.vast;

import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlType;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "inLine",
        "wrapper"
})
public class Ad {
    @XmlAttribute(name = "id", required = true)
    protected String id;

    @XmlElement(name = "InLine")
    protected InLine inLine;

    @XmlElement(name = "Wrapper")
    protected Wrapper wrapper;
}