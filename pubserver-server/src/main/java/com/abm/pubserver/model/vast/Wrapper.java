package com.abm.pubserver.model.vast;

import com.abm.pubserver.model.vast.enums.AdSystemType;
import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlSchemaType;
import javax.xml.bind.annotation.XmlType;
import java.util.List;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "adSystem",
        "vastAdTagURI",
        "error",
        "impression",
        "creatives",
        "extensions"
})
public class Wrapper {

    @XmlElement(name = "AdSystem", required = true)
    protected AdSystemType adSystem;

    @XmlElement(name = "VASTAdTagURI", required = true)
    @XmlSchemaType(name = "anyURI")
    protected String vastAdTagURI;

    @XmlElement(name = "Error")
    @XmlSchemaType(name = "anyURI")
    protected String error;

    @XmlElement(name = "Impression", required = true)
    @XmlSchemaType(name = "anyURI")
    protected List<String> impression;

    @XmlElement(name = "Creatives", required = true)
    protected WrapperCreatives creatives;

    @XmlElement(name = "Extensions")
    protected Extensions extensions;
}