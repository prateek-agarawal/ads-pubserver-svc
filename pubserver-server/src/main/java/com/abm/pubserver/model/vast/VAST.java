package com.abm.pubserver.model.vast;

import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlSchemaType;
import javax.xml.bind.annotation.XmlType;
import java.util.ArrayList;
import java.util.List;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "ad",
        "error"
})
@XmlRootElement(name = "VAST")
public class VAST {
    @XmlElement(name = "Ad")
    protected List<Ad> ad;

    @XmlAttribute(name = "version", required = true)
    protected String version;

    @XmlElement(name = "Error", nillable = true)
    @XmlSchemaType(name = "anyURI")
    protected List<String> error;


    public List<String> getError() {
        if (error == null) {
            error = new ArrayList<>();
        }
        return this.error;
    }

}
