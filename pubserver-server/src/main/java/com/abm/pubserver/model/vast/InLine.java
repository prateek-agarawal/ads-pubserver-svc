package com.abm.pubserver.model.vast;

import com.abm.pubserver.model.vast.enums.AdSystemType;
import com.abm.pubserver.model.vast.enums.ImpressionType;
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
        "adTitle",
        "description",
        "survey",
        "VASTAdTagURI",
        "error",
        "impression",
        "creatives",
        "extensions"
})
public class InLine {

    @XmlElement(name = "AdSystem", required = true)
    protected AdSystemType adSystem;

    @XmlElement(name = "AdTitle", required = true)
    protected String adTitle;

    @XmlElement(name = "Description")
    protected String description;

    @XmlElement(name = "Survey")
    @XmlSchemaType(name = "anyURI")
    protected String survey;

    @XmlElement(name = "VASTAdTagURI")
    @XmlSchemaType(name = "anyURI")
    protected String VASTAdTagURI;

    @XmlElement(name = "Error")
    @XmlSchemaType(name = "anyURI")
    protected String error;

    @XmlElement(name = "Impression", required = true)
    protected List<ImpressionType> impression;

    @XmlElement(name = "Creatives", required = true)
    protected InLineCreatives creatives;

    @XmlElement(name = "Extensions")
    protected Extensions extensions;
}